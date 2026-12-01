package com.tapachula.salud.data.cartilla

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.text.Normalizer
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CartillaPortadaOcrResult(
    val rawText: String,
    val tipoCartilla: CartillaTipo? = null,
    val nombreCompleto: String = "",
    val curp: String = "",
    val nssAfiliacion: String = "",
    val unidadMedica: String = "",
    val consultorio: String = "",
    val fechaNacimiento: String = "",
    val tipoSangre: String = "",
    val domicilio: String = "",
    val camposDetectados: Int = 0
)

data class CartillaVacunasOcrResult(
    val rawText: String,
    val vacunasDetectadas: List<VacunaRegistro>
)

object CartillaOcrParser {

    private val CURP_REGEX = Regex("""\b[A-Z]{4}[0-9O]{6}[HM][A-Z]{2}[A-Z]{3}[A-Z0-9]{2}\b""")
    private val NSS_11_REGEX = Regex("""\b\d{11}\b""")
    private val NSS_LABELED_REGEX = Regex("""(?:NSS|AFILIACI[OÓ]N|EXPEDIENTE|REGISTRO|NO\.?\s*AFIL\.?)\s*[:#\-]?\s*([A-Z0-9\-/]{6,20})""", RegexOption.IGNORE_CASE)
    private val DATE_REGEX = Regex("""\b(\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}|\d{1,2}\s+(?:ENE|FEB|MAR|ABR|MAY|JUN|JUL|AGO|SEP|OCT|NOV|DIC)[A-Z]*\.?\s+\d{2,4})\b""", RegexOption.IGNORE_CASE)
    private val BLOOD_REGEX = Regex("""\b(AB|A|B|O)\s*([+-]|POS(?:ITIVO)?|NEG(?:ATIVO)?)\b""", RegexOption.IGNORE_CASE)
    private val DOSE_REGEX = Regex("""\b(1[ªa°.]?\s*(?:DOSIS)?|2[ªa°.]?\s*(?:DOSIS)?|3[ªa°.]?\s*(?:DOSIS)?|4[ªa°.]?\s*(?:DOSIS)?|PRIMERA|SEGUNDA|TERCERA|CUARTA|[UÚ]NICA|REFUERZO|ANUAL|ADICIONAL|AL\s+NACER)\b""", RegexOption.IGNORE_CASE)
    private val LOT_REGEX = Regex("""(?:LOTE|LOT\.?)\s*[:#\-]?\s*([A-Z0-9\-]{3,16})""", RegexOption.IGNORE_CASE)

    private data class VacunaCatalogItem(
        val canonicalName: String,
        val patterns: List<String>
    )

    private val MEXICAN_VACCINES = listOf(
        VacunaCatalogItem("BCG (Tuberculosis)", listOf("bcg", "tuberculosis")),
        VacunaCatalogItem("Hepatitis B", listOf("hepatitis b", "hep b", "hepb")),
        VacunaCatalogItem("Hexavalente Acelular", listOf("hexavalente", "dpab", "dpat")),
        VacunaCatalogItem("Pentavalente Acelular", listOf("pentavalente")),
        VacunaCatalogItem("Rotavirus", listOf("rotavirus", "rota")),
        VacunaCatalogItem("Neumocócica Conjugada", listOf("neumococica conjugada", "neumococo", "neumococica", "pcv13", "pcv", "antinemococica", "antineumococica")),
        VacunaCatalogItem("Influenza Estacional", listOf("influenza", "gripe estacional")),
        VacunaCatalogItem("SRP (Triple Viral)", listOf("srp", "triple viral", "sarampion, rubeola", "sarampion rubeola")),
        VacunaCatalogItem("SR (Doble Viral)", listOf("doble viral", " sr ", "sarampion y rubeola")),
        VacunaCatalogItem("DPT (Difteria, Tosferina, Tétanos)", listOf("dpt", "tosferina")),
        VacunaCatalogItem("Td (Tétanos y Difteria)", listOf("tetanos", "td ", " td", "difteria y tetanos", "toxoide tetanico")),
        VacunaCatalogItem("Tdpa (Embarazo / Refuerzo)", listOf("tdpa")),
        VacunaCatalogItem("VPH (Virus del Papiloma Humano)", listOf("vph", "papiloma")),
        VacunaCatalogItem("COVID-19", listOf("covid", "sars-cov", "pfizer", "moderna", "astrazeneca", "abdala", "sputnik", "sinovac", "cansino")),
        VacunaCatalogItem("Hepatitis A", listOf("hepatitis a", "hep a")),
        VacunaCatalogItem("Varicela", listOf("varicela")),
        VacunaCatalogItem("Fiebre Amarilla", listOf("fiebre amarilla")),
        VacunaCatalogItem("Antirrábica Humana", listOf("antirrabica", "rabia")),
        VacunaCatalogItem("Meningocócica", listOf("meningococo", "meningococica")),
        VacunaCatalogItem("Herpes Zóster", listOf("herpes zoster", "zoster"))
    )

    suspend fun extractTextFromFile(context: Context, imageFile: File): String {
        val image = InputImage.fromFilePath(context, Uri.fromFile(imageFile))
        return recognizeText(image)
    }

    suspend fun extractTextFromUri(context: Context, uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        return recognizeText(image)
    }

    private suspend fun recognizeText(image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(visionText.text)
                }
                .addOnFailureListener { err ->
                    recognizer.close()
                    if (cont.isActive) cont.resumeWithException(err)
                }
        }

    fun parsearPrimeraHoja(rawText: String): CartillaPortadaOcrResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val normalizedUpper = stripAccents(rawText).uppercase()

        // 1. Tipo de cartilla
        val tipoCartilla = when {
            normalizedUpper.contains("ADULTO MAYOR") || normalizedUpper.contains("60 ANOS") || normalizedUpper.contains("60 Y MAS") -> CartillaTipo.ADULTO_MAYOR
            normalizedUpper.contains("ADOLESCENTE") || normalizedUpper.contains("10 A 19") -> CartillaTipo.ADOLESCENTES
            normalizedUpper.contains("NINAS Y NINOS") || normalizedUpper.contains("0 A 9") -> CartillaTipo.NINOS
            normalizedUpper.contains("MUJER") -> CartillaTipo.MUJER
            normalizedUpper.contains("HOMBRE") -> CartillaTipo.HOMBRE
            else -> null
        }

        // 2. CURP
        val curpRaw = CURP_REGEX.find(normalizedUpper.replace(" ", ""))?.value
            ?: CURP_REGEX.find(normalizedUpper)?.value
            ?: ""
        val curp = if (curpRaw.length == 18) {
            // Corrige 'O' por '0' en posiciones numéricas 4..9
            curpRaw.substring(0, 4) + curpRaw.substring(4, 10).replace('O', '0') + curpRaw.substring(10)
        } else ""

        // 3. NSS / Afiliación
        val nssLabeled = NSS_LABELED_REGEX.find(rawText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val nss11 = NSS_11_REGEX.find(rawText.replace("-", "").replace(" ", ""))?.value.orEmpty()
        val nss = when {
            nssLabeled.length >= 6 && nssLabeled != curp -> nssLabeled
            nss11.isNotBlank() -> nss11
            else -> ""
        }

        // 4. Tipo de sangre
        val bloodMatch = BLOOD_REGEX.find(rawText)
        val tipoSangre = if (bloodMatch != null) {
            val grp = bloodMatch.groupValues[1].uppercase()
            val rhRaw = bloodMatch.groupValues[2].uppercase()
            val rh = if (rhRaw.startsWith("-") || rhRaw.startsWith("NEG")) "-" else "+"
            "$grp$rh"
        } else ""

        // 5. Nombre completo (busca etiquetas NOMBRE / APELLIDO PATERNO / MATERNO)
        var nombre = ""
        val nombreParts = mutableListOf<String>()
        for (i in lines.indices) {
            val u = stripAccents(lines[i]).uppercase()
            when {
                u.startsWith("NOMBRE") && !u.contains("UNIDAD") && !u.contains("INSTITUCION") -> {
                    val after = lines[i].substringAfter(":", "").trim()
                    val candidate = after.ifBlank { lines.getOrNull(i + 1).orEmpty() }
                    if (isLikelyPersonName(candidate)) nombreParts.add(candidate)
                }
                u.contains("APELLIDO PATERNO") || u.contains("PRIMER APELLIDO") -> {
                    val after = lines[i].substringAfter(":", "").trim()
                    val candidate = after.ifBlank { lines.getOrNull(i + 1).orEmpty() }
                    if (isLikelyPersonName(candidate)) nombreParts.add(candidate)
                }
                u.contains("APELLIDO MATERNO") || u.contains("SEGUNDO APELLIDO") -> {
                    val after = lines[i].substringAfter(":", "").trim()
                    val candidate = after.ifBlank { lines.getOrNull(i + 1).orEmpty() }
                    if (isLikelyPersonName(candidate)) nombreParts.add(candidate)
                }
            }
        }
        if (nombreParts.isNotEmpty()) {
            nombre = nombreParts.distinct().joinToString(" ").trim()
        }

        // 6. Unidad médica / Clínica / UMF
        var unidadMedica = ""
        for (i in lines.indices) {
            val u = stripAccents(lines[i]).uppercase()
            if (u.contains("UNIDAD MEDICA") || u.contains("CLINICA") || u.contains("UMF") ||
                u.contains("CENTRO DE SALUD") || u.contains("HOSPITAL")
            ) {
                val after = lines[i].substringAfter(":", "").trim()
                unidadMedica = if (after.length >= 4) {
                    after
                } else if (u.startsWith("UNIDAD MEDICA") && i + 1 < lines.size) {
                    lines[i + 1]
                } else {
                    lines[i]
                }
                break
            }
        }

        // 7. Consultorio
        var consultorio = ""
        for (i in lines.indices) {
            val u = stripAccents(lines[i]).uppercase()
            if (u.contains("CONSULTORIO")) {
                val after = lines[i].substringAfter(":", "").trim()
                    .ifBlank { lines[i].replace(Regex("CONSULTORIO", RegexOption.IGNORE_CASE), "").trim() }
                consultorio = after.ifBlank { lines.getOrNull(i + 1).orEmpty() }.take(24)
                break
            }
        }

        // 8. Fecha de nacimiento
        var fechaNac = ""
        for (i in lines.indices) {
            val u = stripAccents(lines[i]).uppercase()
            if (u.contains("NACIMIENTO") || u.contains("FECHA DE NAC")) {
                val block = lines[i] + " " + lines.getOrNull(i + 1).orEmpty()
                DATE_REGEX.find(block)?.value?.let { fechaNac = it }
                break
            }
        }
        if (fechaNac.isBlank()) {
            // También se puede inferir del CURP si existe (AAMMDD)
            if (curp.length == 18) {
                val yy = curp.substring(4, 6).toIntOrNull()
                val mm = curp.substring(6, 8).toIntOrNull()
                val dd = curp.substring(8, 10).toIntOrNull()
                if (yy != null && mm != null && dd != null && mm in 1..12 && dd in 1..31) {
                    val century = if (curp[16].isDigit()) 1900 else 2000
                    fechaNac = String.format("%02d/%02d/%04d", dd, mm, century + yy)
                }
            }
        }

        // 9. Domicilio
        var domicilio = ""
        for (i in lines.indices) {
            val u = stripAccents(lines[i]).uppercase()
            if (u.contains("DOMICILIO") || u.contains("CALLE") || u.contains("COLONIA") || u.contains("DIRECCION")) {
                val after = lines[i].substringAfter(":", "").trim()
                domicilio = if (after.length >= 5) after else lines.getOrNull(i + 1).orEmpty()
                if (domicilio.isNotBlank()) break
            }
        }

        val count = listOf(nombre, curp, nss, unidadMedica, consultorio, fechaNac, tipoSangre, domicilio)
            .count { it.isNotBlank() } + if (tipoCartilla != null) 1 else 0

        return CartillaPortadaOcrResult(
            rawText = rawText,
            tipoCartilla = tipoCartilla,
            nombreCompleto = nombre,
            curp = curp,
            nssAfiliacion = nss,
            unidadMedica = unidadMedica,
            consultorio = consultorio,
            fechaNacimiento = fechaNac,
            tipoSangre = tipoSangre,
            domicilio = domicilio,
            camposDetectados = count
        )
    }

    fun parsearVacunas(rawText: String): CartillaVacunasOcrResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val found = mutableListOf<VacunaRegistro>()
        val seenKeys = hashSetOf<String>()

        for (i in lines.indices) {
            val lineNorm = " ${stripAccents(lines[i]).lowercase()} "
            val matchedCatalog = MEXICAN_VACCINES.firstOrNull { item ->
                item.patterns.any { pat -> lineNorm.contains(pat) }
            } ?: continue

            // Revisa la misma línea y las 2 líneas contiguas (en tablas de cartilla, fecha/lote suele aparecer a un lado o abajo)
            val contextWindow = buildString {
                append(lines[i])
                if (i + 1 < lines.size) append(" ").append(lines[i + 1])
                if (i + 2 < lines.size) append(" ").append(lines[i + 2])
            }

            val dosis = DOSE_REGEX.find(contextWindow)?.value?.trim().orEmpty()
            val fecha = DATE_REGEX.find(contextWindow)?.value?.trim().orEmpty()
            val lote = LOT_REGEX.find(contextWindow)?.groupValues?.getOrNull(1)?.trim().orEmpty()

            val dedupeKey = "${matchedCatalog.canonicalName}|$dosis|$fecha".lowercase()
            if (seenKeys.add(dedupeKey)) {
                found.add(
                    VacunaRegistro(
                        id = UUID.randomUUID().toString(),
                        nombre = matchedCatalog.canonicalName,
                        dosis = dosis.ifBlank { "Aplicada" },
                        fecha = fecha,
                        lote = lote,
                        notas = "",
                        extraidaPorOcr = true
                    )
                )
            }
        }

        return CartillaVacunasOcrResult(
            rawText = rawText,
            vacunasDetectadas = found
        )
    }

    private fun isLikelyPersonName(text: String): Boolean {
        val t = text.trim()
        if (t.length < 3 || t.length > 70) return false
        val u = stripAccents(t).uppercase()
        val badHeaders = listOf("CARTILLA", "NACIONAL", "SALUD", "CURP", "IMSS", "ISSSTE", "SECRETARIA", "DATOS", "IDENTIFICACION", "DOMICILIO", "UNIDAD")
        if (badHeaders.any { u.contains(it) }) return false
        return t.any { it.isLetter() } && t.count { it.isDigit() } <= 2
    }

    private fun stripAccents(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }
}
