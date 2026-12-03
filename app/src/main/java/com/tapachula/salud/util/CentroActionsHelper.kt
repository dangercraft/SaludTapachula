package com.tapachula.salud.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.tapachula.salud.data.local.FichaMedicaIce
import com.tapachula.salud.data.local.LecturaVital
import com.tapachula.salud.data.local.TipoSignoVital
import com.tapachula.salud.domain.model.CentroSalud
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDateTime
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class EstadoHorario(val etiqueta: String) {
    ABIERTO_24H("Abierto 24h"),
    ABIERTO("Abierto ahora"),
    CERRADO("Cerrado ahora"),
    CONSULTAR("Ver horario")
}

object CentroActionsHelper {

    fun normalizarTexto(texto: String): String {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
    }

    fun llamar(context: Context, telefono: String) {
        if (telefono.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telefono"))
        runCatching { context.startActivity(intent) }
    }

    /** Marca automáticamente al 911 tras enviar SOS (usa CALL_PHONE si está permitido, o abre marcador listo). */
    fun llamarEmergenciaDirecta(context: Context) {
        val tieneCallPhone = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (tieneCallPhone) {
            val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:911")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(callIntent) }.isSuccess) {
                return
            }
        }
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(dialIntent) }
    }

    fun abrirEnlace(context: Context, url: String) {
        if (url.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    /** Devuelve el número listo para WhatsApp (52 + 10 dígitos) en unidades locales que atienden citas/informes por mensaje. */
    fun numeroWhatsApp(centro: CentroSalud): String? {
        if (centro.tipo !in setOf(
                TipoCentro.CLINICA_PRIVADA,
                TipoCentro.LABORATORIO,
                TipoCentro.DENTAL,
                TipoCentro.ESPECIALIDADES,
                TipoCentro.VETERINARIA
            )
        ) {
            return null
        }
        val candidatos = listOfNotNull(centro.telefonoAlternativo, centro.telefono)
        for (raw in candidatos) {
            val digits = raw.filter { it.isDigit() }
            if (digits.length == 10 && !digits.startsWith("800") && !digits.startsWith("900") && !digits.startsWith("55")) {
                return "52$digits"
            }
        }
        return null
    }

    fun abrirWhatsApp(context: Context, centro: CentroSalud, strings: AppStrings = StringsEs) {
        val num = numeroWhatsApp(centro) ?: return
        val msg = Uri.encode(strings.fmt("whatsapp_prefill", centro.nombre))
        abrirEnlace(context, "https://wa.me/$num?text=$msg")
    }

    fun abrirReporteWebSevillaLabs(
        context: Context,
        centro: CentroSalud,
        motivo: String,
        detalle: String
    ) {
        val url = "https://sevillalabs.org/?reportar=1" +
            "&centro=${Uri.encode(centro.nombre)}" +
            "&id=${Uri.encode(centro.id)}" +
            "&motivo=${Uri.encode(motivo)}" +
            "&detalle=${Uri.encode(detalle)}#reportar"
        abrirEnlace(context, url)
    }

    fun compartirNotaMedicaRapida(
        context: Context,
        sintoma: String,
        duracion: String,
        intensidad: String,
        notasExtra: String,
        fichaIce: FichaMedicaIce,
        lecturasVitales: List<LecturaVital>,
        strings: AppStrings = StringsEs
    ) {
        val texto = buildString {
            appendLine("📋 *${strings["doctor_note_share_header"]}*")
            appendLine("• ${strings["doctor_note_symptom_label"]}: $sintoma")
            if (duracion.isNotBlank()) appendLine("• ${strings["doctor_note_duration"]}: $duracion")
            if (intensidad.isNotBlank()) appendLine("• ${strings["doctor_note_intensity"]}: $intensidad")
            if (notasExtra.isNotBlank()) appendLine("• ${strings["doctor_note_extra"]}: $notasExtra")
            if (fichaIce.estaCompleta()) {
                appendLine()
                appendLine(strings["share_sos_ice_header"])
                if (fichaIce.nombreCompleto.isNotBlank()) appendLine("• ${strings.fmt("share_patient", fichaIce.nombreCompleto)}")
                if (fichaIce.tipoSangre.isNotBlank()) appendLine("• ${strings.fmt("share_blood", fichaIce.tipoSangre)}")
                if (fichaIce.alergias.isNotBlank()) appendLine("• ${strings.fmt("share_allergies", fichaIce.alergias)}")
                if (fichaIce.padecimientos.isNotBlank()) appendLine("• ${strings.fmt("share_conditions", fichaIce.padecimientos)}")
            }
            val recientes = lecturasVitales.sortedByDescending { it.timestampMs }.take(3)
            if (recientes.isNotEmpty()) {
                appendLine()
                appendLine("🩺 *${strings["doctor_note_vitals_header"]}*")
                recientes.forEach { v ->
                    val valTxt = when (v.tipo) {
                        TipoSignoVital.PRESION -> "${v.valorPrincipal.toInt()}/${(v.valorSecundario ?: 80.0).toInt()} mmHg"
                        TipoSignoVital.GLUCOSA -> "${v.valorPrincipal.toInt()} mg/dL"
                        TipoSignoVital.TEMPERATURA -> "${v.valorPrincipal} °C"
                    }
                    appendLine("• ${strings.tipoSignoVital(v.tipo)}: $valTxt")
                }
            }
        }.trim()
        compartirTexto(context, texto, strings["doctor_note_title"])
    }

    fun comoLlegar(context: Context, centro: CentroSalud) {
        val gmmUri = Uri.parse(
            "geo:${centro.latitud},${centro.longitud}?q=${centro.latitud},${centro.longitud}(${Uri.encode(centro.nombre)})"
        )
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmUri)
        runCatching {
            context.startActivity(mapIntent)
        }.onFailure {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${centro.latitud},${centro.longitud}")
            )
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun compartirCentro(context: Context, centro: CentroSalud, strings: AppStrings = StringsEs) {
        val sb = StringBuilder()
        sb.appendLine("🏥 *${centro.nombre}*")
        sb.appendLine(strings.fmt("share_center_cat", strings.tipoCentro(centro.tipo)))
        sb.appendLine(strings.fmt("share_center_addr", centro.direccion))
        if (centro.telefono.isNotBlank()) {
            sb.appendLine(strings.fmt("share_center_phone", centro.telefono))
        }
        sb.appendLine(strings.fmt("share_center_sched", strings.tr(centro.horario)))
        sb.append(strings.fmt("share_center_gps", "https://maps.google.com/?q=${centro.latitud},${centro.longitud}"))
        compartirTexto(context, sb.toString(), strings["share_center_chooser"])
    }

    fun reportarCambioCentro(
        context: Context,
        centro: CentroSalud,
        motivo: String,
        detalle: String,
        strings: AppStrings = StringsEs
    ) {
        val texto = buildString {
            appendLine(strings["share_report_header"])
            appendLine(strings.fmt("share_report_unit", centro.nombre, centro.id))
            appendLine(strings.fmt("share_report_reason", motivo))
            if (detalle.isNotBlank()) appendLine(strings.fmt("share_report_detail", detalle))
            append(
                strings.fmt(
                    "share_report_phone",
                    centro.telefono.ifBlank { strings["share_report_no_phone"] }
                )
            )
        }
        compartirTexto(context, texto, strings["share_report_chooser"])
    }

    fun compartirTexto(context: Context, texto: String, chooserTitle: String = "Compartir") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        }
    }

    fun crearIntentAlertaSos(
        fichaIce: FichaMedicaIce,
        ubicacion: Pair<Double, Double>?,
        strings: AppStrings = StringsEs
    ): Intent {
        val mensaje = buildString {
            appendLine(strings["share_sos_header"])
            appendLine(strings["share_sos_need_help"])
            if (ubicacion != null) {
                appendLine(
                    strings.fmt("share_sos_gps", "https://maps.google.com/?q=${ubicacion.first},${ubicacion.second}")
                )
            } else {
                appendLine(strings["share_sos_no_gps"])
            }
            if (fichaIce.estaCompleta()) {
                appendLine()
                appendLine(strings["share_sos_ice_header"])
                if (fichaIce.nombreCompleto.isNotBlank()) appendLine("• " + strings.fmt("share_patient", fichaIce.nombreCompleto))
                if (fichaIce.tipoSangre.isNotBlank()) appendLine("• " + strings.fmt("share_blood", fichaIce.tipoSangre))
                if (fichaIce.alergias.isNotBlank()) appendLine("• " + strings.fmt("share_allergies", fichaIce.alergias))
                if (fichaIce.padecimientos.isNotBlank()) appendLine("• " + strings.fmt("share_conditions", fichaIce.padecimientos))
                if (fichaIce.nssOCurp.isNotBlank()) appendLine("• " + strings.fmt("share_nss", fichaIce.nssOCurp))
                if (fichaIce.contactoNombre.isNotBlank() || fichaIce.contactoTelefono.isNotBlank()) {
                    append("• " + strings.fmt("share_contact", "${fichaIce.contactoNombre} ${fichaIce.contactoTelefono}".trim()))
                }
            }
        }.trim()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, mensaje)
        }
        return Intent.createChooser(sendIntent, strings["share_sos_chooser"])
    }

    fun enviarAlertaSos(
        context: Context,
        fichaIce: FichaMedicaIce,
        ubicacion: Pair<Double, Double>?,
        strings: AppStrings = StringsEs
    ) {
        val chooser = crearIntentAlertaSos(fichaIce, ubicacion, strings)
        runCatching { context.startActivity(chooser) }
    }

    private val STOPWORDS_BUSQUEDA = setOf(
        "de", "la", "el", "los", "las", "un", "una", "unos", "unas", "y", "o", "en",
        "con", "sin", "por", "para", "del", "al", "me", "mi", "mis", "se", "su", "tengo",
        "siento", "duele", "duelen", "dolor", "mucho", "mucha", "muy", "poco", "algo",
        "estoy", "hace", "desde", "ayer", "hoy", "dias", "dia", "donde", "hacen", "hacer",
        "sacar", "sacarme", "puedo", "necesito", "quiero", "busco", "buscar", "lugar", "lugares",
        "the", "my", "have", "has", "feel", "feeling", "with", "and", "or", "in", "for", "of", "a", "an", "where"
    )

    /** Abreviaturas médicas cortas (2 letras) que no deben descartarse en búsquedas. */
    private val ABREVIATURAS_CORTAS = mapOf(
        "rx" to "rayos x",
        "tc" to "tomografia",
        "rm" to "resonancia",
        "pa" to "presion arterial",
        "iv" to "suero",
        "dx" to "diagnostico"
    )

    private fun variantesToken(tok: String): List<String> {
        val out = mutableListOf(tok)
        if (tok.length >= 5 && tok.endsWith("es")) out.add(tok.dropLast(2))
        if (tok.length >= 4 && tok.endsWith("s")) out.add(tok.dropLast(1))
        if (tok.length >= 5 && tok.endsWith("ando")) out.add(tok.dropLast(4))
        if (tok.length >= 5 && tok.endsWith("iendo")) out.add(tok.dropLast(5))
        return out.distinct()
    }

    /**
     * Mapa completo de síntomas y necesidades cotidianas (español + inglés) -> palabras clave REALES
     * presentes en los 82 centros médicos de SaludTapachulaRepository.
     */
    private val MAPA_SINTOMAS_SERVICIOS: List<Pair<List<String>, List<String>>> = listOf(
        // 1. Urgencias vitales, pecho, corazón, accidentes, fracturas, heridas, sangrado
        listOf(
            "pecho", "infarto", "corazon", "taquicardia", "palpitacion", "desmayo", "inconsciente",
            "accidente", "choque", "atropell", "fractura", "hueso", "roto", "golpe", "caida",
            "herida", "cortada", "sangrado", "hemorragia", "sutura", "puntada", "trauma",
            "convulsion", "epilepsia", "ahogo", "atragant", "asfixia", "falta de aire", "no puedo respirar",
            "cuesta respirar", "respirar", "falta aire", "sangrado nasal", "sangra nariz", "epistaxis",
            "emergency", "accident", "heart", "chest", "stroke", "bleeding", "fracture", "broken",
            "faint", "seizure", "choking", "breath", "red cross", "ambulancia", "ambulance"
        ) to listOf("urgencias", "hospital", "cirugia", "traumatologia", "cruz roja", "ambulancias", "quirofano", "primeros auxilios"),

        // 2. Dengue, fiebre, temperatura, deshidratación, golpe de calor, Zika, Chikungunya
        listOf(
            "dengue", "fiebre", "calentura", "temperatura", "escalofrio", "cuerpo cortado",
            "detras de los ojos", "zika", "chikungunya", "paludismo", "malaria", "mosquito",
            "suero", "deshidratacion", "golpe de calor", "insolacion", "calor", "bochorno",
            "anemia", "fatiga", "cansancio", "debilidad", "agotamiento",
            "fever", "chills", "heatstroke", "dehydration", "temperature", "fatigue", "weakness"
        ) to listOf("dengue", "vida suero", "urgencias", "consulta medica", "medicina general", "primer nivel", "farmacia", "hospital"),

        // 3. Respiratorio: tos, gripe, catarro, garganta, anginas, asma, COVID, influenza, oído, congestión, flemas
        listOf(
            "tos", "gripe", "gripa", "resfriado", "catarro", "mocos", "congestion", "flujo nasal",
            "flema", "flemas", "tragar", "garganta", "angina", "anginas", "amigdal", "faringitis",
            "laringitis", "ronquera", "afonia", "sinusitis", "rinitis", "bronquitis", "bronquios",
            "neumonia", "asma", "silbido", "covid", "influenza", "coronavirus", "oido", "oreja", "otitis",
            "taponado", "cough", "cold", "flu", "sore throat", "throat", "asthma", "earache", "ear", "sinus", "phlegm"
        ) to listOf("consulta medica", "medicina general", "medicina familiar", "otorrinolaringologia", "primer contacto", "urgencias", "farmacia", "consultorio"),

        // 4. Dolor de cabeza, migraña, mareo, vértigo, neurológico
        listOf(
            "cabeza", "migrana", "jaqueca", "cefalea", "mareo", "vertigo", "zumbido", "tinnitus",
            "vista borrosa", "entumecimiento", "hormigueo", "paralisis", "neurolog", "insomnio",
            "dormir", "desvelo", "presion baja", "hipotension",
            "headache", "migraine", "dizzy", "dizziness", "vertigo", "numbness", "insomnia"
        ) to listOf("urgencias", "consulta medica", "medicina interna", "medicina general", "neurocirugia", "otorrinolaringologia", "especialidades", "hospital"),

        // 5. Estómago, diarrea, vómito, náuseas, gastritis, colitis, intoxicación, abdomen, hemorroides, parásitos
        listOf(
            "estomago", "panza", "abdomen", "abdominal", "vientre", "diarrea", "vomito", "nausea",
            "gastritis", "colitis", "agruras", "acidez", "reflujo", "estrenimiento", "gases", "inflamacion",
            "intoxicacion", "empacho", "colico", "apendic", "higado", "vesicula", "ulcera",
            "hemorroides", "almorranas", "parasitos", "lombrices", "amibas", "desparasit", "tifoidea", "salmonela",
            "stomach", "diarrhea", "vomit", "nausea", "belly", "abdominal", "gastritis", "heartburn", "constipation", "food poisoning"
        ) to listOf("gastroenterologia", "consulta medica", "medicina general", "vida suero", "urgencias", "cirugia", "farmacia", "primer contacto"),

        // 6. Picadura de alacrán, serpiente, insecto, quemaduras, curaciones
        listOf(
            "alacran", "escorpion", "serpiente", "vibora", "arana", "picadura", "mordedura",
            "abeja", "avispa", "veneno", "faboterapico", "quemadura", "ampolla", "curacion", "venda",
            "garrapata", "scorpion", "snake", "bite", "sting", "burn", "wound", "dressing"
        ) to listOf("urgencias", "hospital", "curaciones", "primeros auxilios", "cruz roja", "centro de salud"),

        // 7. Embarazo, parto, ginecología, control prenatal, menstruación, infección vaginal
        listOf(
            "embarazo", "embarazada", "parto", "contracciones", "bebe", "prenatal", "gineco",
            "obstetric", "menstruacion", "regla", "colico menstrual", "menopausia", "preeclampsia",
            "mastografia", "papanicolaou", "flujo vaginal", "infeccion vaginal", "candidiasis",
            "planificacion", "anticonceptiv", "maternidad",
            "pregnant", "pregnancy", "maternity", "baby", "obgyn", "prenatal", "labor"
        ) to listOf("ginecologia", "obstetricia", "materno", "prenatal", "maternidad", "neonatologia", "embarazo", "reproductiva"),

        // 8. Pediatría, niños, recién nacidos, control de niño sano
        listOf(
            "pediatra", "pediatria", "nino", "nina", "infantil", "hijo", "hija",
            "recien nacido", "lactante", "panal", "varicela", "sarampion", "paperas",
            "pediatric", "pediatrician", "child", "children", "kid", "infant", "newborn"
        ) to listOf("pediatria", "nino sano", "materno-infantil", "neonatologia", "vacunacion", "consulta medica", "hospital"),

        // 9. Diabetes, glucosa, azúcar, presión arterial, hipertensión
        listOf(
            "diabetes", "diabetico", "azucar", "insulina", "glucosa", "hipoglucemia", "hiperglucemia",
            "presion", "hipertension", "tension", "colesterol", "trigliceridos",
            "blood pressure", "hypertension", "sugar", "glucose", "insulin"
        ) to listOf("diabetes", "glucosa", "hipertension", "presion", "medicina interna", "endocrinologia", "consulta medica", "farmacia", "laboratorio"),

        // 10. Piel, alergias, ronchas, comezón, salpullido, dermatología, hongos, piojos, herpes
        listOf(
            "alergia", "alergico", "roncha", "salpullido", "sarpullido", "comezon", "picazon",
            "piel", "dermatolog", "hongo", "hongos", "micosis", "pie de atleta", "unas", "caspa",
            "infeccion piel", "acne", "lunar", "manchas", "eczema", "urticaria", "granos",
            "herpes", "piojos", "sarna", "llagas", "aftas", "fuego labial",
            "allergy", "rash", "itch", "hives", "skin", "dermatolog", "acne", "fungus"
        ) to listOf("dermatologia", "piel", "dermocosmetica", "acne", "consulta medica", "especialidades", "farmacia"),

        // 11. Ojos, conjuntivitis, vista, oftalmología, cataratas, glaucoma, lentes
        listOf(
            "ojo", "ojos", "conjuntivitis", "lagana", "vista", "oftalmolog", "ardor ojos",
            "orzuelo", "perrilla", "catarata", "cataratas", "glaucoma", "retina", "cornea", "lentes", "optica", "miopia",
            "eye", "eyes", "pink eye", "vision", "ophthalmolog", "cataract", "glasses"
        ) to listOf("oftalmologia", "ojos", "ocular", "cataratas", "glaucoma", "optica", "visual"),

        // 12. Espalda, rodilla, músculos, articulaciones, torceduras, esguinces, fisioterapia
        listOf(
            "espalda", "lumbar", "lumbalgia", "ciatica", "cintura", "cuello", "torticolis",
            "rodilla", "tobillo", "hombro", "brazo", "codo", "muneca", "cadera", "pierna", "pie", "talon",
            "torcedura", "esguince", "luxacion", "muscular", "contractura", "calambre", "tendinitis",
            "articulacion", "artritis", "reuma", "fascitis",
            "fisioterapia", "rehabilitacion", "quiropractico", "terapia fisica", "ortoped",
            "back pain", "knee", "ankle", "shoulder", "neck", "sprain", "muscle", "joint", "physiotherapy", "orthoped"
        ) to listOf("traumatologia", "ortopedia", "fisioterapia", "rehabilitacion", "quiropracticos", "urgencias", "hospital"),

        // 13. Orina, riñón, infección urinaria, próstata, urología
        listOf(
            "orina", "orinar", "ardor al orinar", "rinon", "urinaria", "cistitis", "vejiga",
            "prostata", "urolog", "piedras", "calculo", "calculos", "ardor orinar",
            "urine", "urinary", "uti", "kidney", "bladder", "urolog"
        ) to listOf("urologia", "prostata", "rinon", "urinarias", "laboratorio", "medicina interna", "hospital"),

        // 14. Salud mental: ansiedad, depresión, estrés, pánico, psicología, psiquiatría
        listOf(
            "ansiedad", "depresion", "estres", "panico", "tristeza", "nervios", "psicolog", "psiquiatr",
            "mental", "suicidio", "adiccion", "crisis emocional", "tdah", "terapia", "angustia",
            "anxiety", "depression", "stress", "panic", "mental", "psycholog", "psychiatr"
        ) to listOf("psicologia", "psicoterapia", "psiquiatria", "salud mental", "ansiedad", "depresion"),

        // 15. Muelas, dientes, dental, odontología, ortodoncia, endodoncia
        listOf(
            "muela", "diente", "dientes", "encia", "encias", "dental", "dentista", "odontolog", "caries",
            "ortodoncia", "brackets", "endodoncia", "limpieza dental", "blanqueamiento", "bruxismo",
            "tooth", "toothache", "dental", "dentist", "gums", "orthodont"
        ) to listOf("dental", "odontologia", "endodoncia", "ortodoncia", "dentales"),

        // 16. Estudios, rayos X, laboratorio, análisis de sangre, ultrasonido, TAC, resonancia, Salud Digna, LASE/LACER
        listOf(
            "rayos x", "rayos", "rx", "radiografia", "placa", "ultrasonido", "ecografia", "tomografia", "tac",
            "resonancia", "laboratorio", "analisis", "biometria", "quimica sanguinea", "sangre", "prueba",
            "estudio", "electro", "electrocardiograma", "checkup", "check up",
            "salud digna", "lase", "lacer", "chopo", "diagnolab", "clidi", "preciado", "zwali", "diagnocenter",
            "mastografia", "densitometria", "papanicolaou", "examen de orina",
            "x-ray", "xray", "ultrasound", "scan", "lab", "laboratory", "blood test", "mri", "ct"
        ) to listOf("laboratorio", "analisis clinicos", "imagenologia", "rayos x", "ultrasonido", "tomografia", "resonancia", "salud digna", "lacer"),

        // 17. Várices, barices, angiología, flebología, circulación, piernas hinchadas, pie diabético
        listOf(
            "varices", "varice", "barices", "barice", "angiolog", "flebolog", "vascular",
            "circulacion", "piernas hinchadas", "hinchazon", "venas", "escleroterapia", "pie diabetico", "trombosis",
            "varicose", "vascular", "veins", "circulation", "swollen legs"
        ) to listOf("varices", "angiologia", "vascular", "flebologia", "escleroterapia", "doppler"),

        // 18. Endocrinología, tiroides, hormonas, obesidad, gastroenterología, cardiología, otorrino
        listOf(
            "tiroides", "endocrinolog", "hormona", "hormonal", "metabolismo", "obesidad", "crecimiento",
            "hipotiroidismo", "hipertiroidismo", "thyroid", "endocrinolog", "hormone"
        ) to listOf("endocrinologia", "tiroides", "diabetes", "hormonales", "metabolismo"),
        listOf(
            "cardiolog", "ecocardiograma", "holter", "arritmia", "soplo", "cardiologist"
        ) to listOf("cardiologia", "corazon", "electrocardiograma", "hipertension"),
        listOf(
            "gastroenterolog", "endoscopia", "colonoscopia", "ulcera", "gastroenterologist"
        ) to listOf("gastroenterologia", "endoscopia", "gastritis", "colitis"),
        listOf(
            "otorrino", "otorrinolaringolog", "vertigo", "ronquido", "auditiv", "ent"
        ) to listOf("otorrinolaringologia", "oido", "nariz", "garganta", "sinusitis"),

        // 19. Vacunas, inyecciones, cartilla, inmunización
        listOf(
            "vacuna", "vacunacion", "inyeccion", "inyecciones", "inmunizacion", "cartilla", "tetanos", "bcg", "vph",
            "vaccine", "vaccination", "shot", "injection", "immunization"
        ) to listOf("vacunacion", "vacunas", "inyecciones", "centro de salud", "farmacia", "jurisdiccion"),

        // 20. Farmacia, medicamentos, recetas, genéricos, antibióticos
        listOf(
            "farmacia", "medicamento", "medicina", "pastilla", "receta", "generico", "antibiotico",
            "jarabe", "pomada", "botiquin", "insumo", "domicilio",
            "pharmacy", "drugstore", "medicine", "prescription", "pills", "antibiotic"
        ) to listOf("farmacia", "medicamentos", "recetas", "genericos", "superfarmacia"),

        // 21. Mascotas, veterinaria, rabia, esterilización
        listOf(
            "esterilizacion", "rabia", "antirrabica", "perro", "gato", "mascota", "animal", "veterinari",
            "cachorro", "desparasit", "pet", "dog", "cat", "vet", "rabies"
        ) to listOf("veterinaria", "mascotas", "antirrabica", "perros", "gatos", "salud animal")
    )

    /**
     * Coincidencia léxica segura sin colisiones por subcadena:
     * - Frases multi-palabra: requieren coincidencia en límites de palabra dentro de [queryNormalizada].
     * - Triggers cortos (<= 4 caracteres, ej. "tos", "pie", "ojo", "ct", "ent", "cat", "flu", "ear", "lab", "sien"):
     *   solo coinciden como palabra completa (evita "piel"->"pie", "siento"->"sien"/"ent", "catarata"->"cat",
     *   "fractura"->"ct", "bultos"->"tos", "flujo"->"flu", "labios"->"lab", "piojos"->"ojo").
     * - Triggers largos (>= 5 caracteres): coinciden al inicio de una palabra (raíces como "dermatolog", "amigdal")
     *   o con prefijo del usuario >= 5 caracteres.
     */
    fun coincideTriggerSeguro(
        queryNormalizada: String,
        tokens: List<String>,
        trigger: String
    ): Boolean {
        val t = trigger.trim()
        if (t.isEmpty()) return false
        if (t.contains(' ')) {
            val regex = Regex("(^|[^a-z0-9])${Regex.escape(t)}([^a-z0-9]|$)")
            return regex.containsMatchIn(queryNormalizada)
        }
        val expandedTokens = if (tokens.isNotEmpty()) {
            tokens
        } else {
            queryNormalizada.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        }
        return if (t.length <= 4) {
            expandedTokens.any { tok ->
                tok == t || (t.length == 4 && variantesToken(tok).any { it == t })
            }
        } else {
            expandedTokens.any { tok ->
                variantesToken(tok).any { v ->
                    v == t || v.startsWith(t) || (v.length >= 5 && t.startsWith(v))
                }
            }
        }
    }

    /** Detecta si la consulta del usuario corresponde a un síntoma clínico o estudio médico. */
    fun esBusquedaDeSintoma(query: String): Boolean {
        val norm = normalizarTexto(query.trim())
        if (norm.length < 2) return false
        if (norm in ABREVIATURAS_CORTAS.keys) return true
        if (norm.length < 3) return false
        val rawTokens = norm.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val palabrasSintoma = setOf(
            "dolor", "duele", "duelen", "sintoma", "sintomas", "malestar", "arde", "ardor",
            "pica", "picazon", "comezon", "sangrado", "sangra", "hinchazon", "hinchado",
            "pain", "ache", "symptom", "symptoms"
        )
        if (rawTokens.any { it in palabrasSintoma }) {
            return true
        }
        return MAPA_SINTOMAS_SERVICIOS.take(21).any { (triggers, _) ->
            triggers.any { t -> coincideTriggerSeguro(norm, rawTokens, t) }
        }
    }

    /**
     * Calcula el puntaje de relevancia de un centro médico frente a la consulta del usuario.
     * Devuelve 0 si no coincide, o un puntaje positivo mayor mientras más directo sea el resultado
     * (ej. al buscar "rayos x", Laboratorios e Imagenología aparecen primero que Hospitales generales).
     */
    fun puntajeCoincidenciaCentro(
        centro: CentroSalud,
        queryNormalizada: String,
        strings: AppStrings = StringsEs
    ): Int {
        val rawClean = queryNormalizada.trim()
        if (rawClean.isBlank()) return 1

        // Expande abreviaturas médicas cortas como "rx" -> "rayos x"
        val cleanQuery = ABREVIATURAS_CORTAS[rawClean] ?: rawClean

        val nombreNorm = normalizarTexto(centro.nombre)
        val tipoNorm = normalizarTexto("${centro.tipo.etiqueta} ${strings.tipoCentro(centro.tipo)}")
        val serviciosNorm = normalizarTexto("${centro.servicios.joinToString(" ")} ${centro.servicios.joinToString(" ") { strings.tr(it) }}")
        val restoNorm = normalizarTexto("${centro.localidad} ${strings.tr(centro.localidad)} ${centro.direccion} ${centro.horario} ${strings.tr(centro.horario)}")
        val haystack = "$nombreNorm $tipoNorm $serviciosNorm $restoNorm"

        var score = 0

        // 1) Coincidencia directa de la frase completa
        if (nombreNorm.contains(cleanQuery)) score += 140
        if (tipoNorm.contains(cleanQuery)) score += 110
        if (serviciosNorm.contains(cleanQuery)) score += 95
        if (restoNorm.contains(cleanQuery)) score += 35

        // 2) Coincidencia multi-palabra con tolerancia de plurales
        val rawTokens = cleanQuery.split(Regex("[\\s,.;:!?¿¡/\\-]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { ABREVIATURAS_CORTAS[it] ?: it }

        val tokens = rawTokens
            .flatMap { it.split(" ") }
            .filter { it.length >= 2 && it !in STOPWORDS_BUSQUEDA }
            .distinct()

        if (tokens.isNotEmpty() && tokens.all { tok ->
                variantesToken(tok).any { v -> haystack.contains(v) }
            }
        ) {
            val enNombre = tokens.count { tok -> variantesToken(tok).any { nombreNorm.contains(it) } }
            val enServicios = tokens.count { tok -> variantesToken(tok).any { serviciosNorm.contains(it) } }
            score += 45 + enNombre * 25 + enServicios * 15
        }

        // 3) Expansión inteligente por síntomas, estudios y especialidades (con límites de palabra seguros)
        val todosTokensQuery = cleanQuery.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val gruposCoincidentes = MAPA_SINTOMAS_SERVICIOS.mapIndexedNotNull { idx, (triggers, targets) ->
            val match = triggers.any { trigger ->
                coincideTriggerSeguro(cleanQuery, todosTokensQuery, trigger)
            }
            if (match) idx to targets else null
        }

        if (gruposCoincidentes.isNotEmpty()) {
            val palabrasExtra = gruposCoincidentes.flatMap { it.second }.distinct()
            val hitsNombre = palabrasExtra.count { nombreNorm.contains(it) }
            val hitsTipo = palabrasExtra.count { tipoNorm.contains(it) }
            val hitsServicios = palabrasExtra.count { serviciosNorm.contains(it) }
            val hitsResto = palabrasExtra.count { restoNorm.contains(it) }

            if (hitsNombre + hitsTipo + hitsServicios + hitsResto > 0) {
                score += hitsNombre * 35 + hitsTipo * 30 + hitsServicios * 22 + hitsResto * 8

                // Afinidad prioritaria por categoría real del establecimiento (basada en targets semánticos)
                val targetsSet = palabrasExtra.toSet()
                if (("rayos x" in targetsSet || "imagenologia" in targetsSet || "analisis clinicos" in targetsSet) &&
                    centro.tipo == com.tapachula.salud.domain.model.TipoCentro.LABORATORIO
                ) {
                    score += 120
                }
                if (("dental" in targetsSet || "odontologia" in targetsSet) &&
                    centro.tipo == com.tapachula.salud.domain.model.TipoCentro.DENTAL
                ) {
                    score += 120
                }
                if (("veterinaria" in targetsSet || "salud animal" in targetsSet) &&
                    centro.tipo == com.tapachula.salud.domain.model.TipoCentro.VETERINARIA
                ) {
                    score += 120
                }
                if (("superfarmacia" in targetsSet || "genericos" in targetsSet) &&
                    centro.tipo == com.tapachula.salud.domain.model.TipoCentro.FARMACIA_CLINICA
                ) {
                    score += 80
                }
                if (targetsSet.any {
                        it in setOf(
                            "dermatologia", "oftalmologia", "traumatologia", "fisioterapia",
                            "urologia", "psicologia", "psiquiatria", "varices", "angiologia",
                            "endocrinologia", "cardiologia", "gastroenterologia", "otorrinolaringologia",
                            "ginecologia"
                        )
                    } && centro.tipo == com.tapachula.salud.domain.model.TipoCentro.ESPECIALIDADES
                ) {
                    score += 75
                }
                if (("ambulancias" in targetsSet || "quirofano" in targetsSet) &&
                    (centro.tipo == com.tapachula.salud.domain.model.TipoCentro.HOSPITAL_URGENCIAS ||
                        centro.tipo == com.tapachula.salud.domain.model.TipoCentro.CRUZ_ROJA)
                ) {
                    score += 70
                }
            }
        }

        // 4) Respaldo amigable para consultas genéricas de malestar ("dolor de ...", "me duele ...", "enfermo")
        if (score == 0 && (cleanQuery.contains("dolor") || cleanQuery.contains("duele") || cleanQuery.contains("malestar") ||
                    cleanQuery.contains("enferm") || cleanQuery.contains("sintoma") || cleanQuery.contains("pain") ||
                    cleanQuery.contains("sick"))
        ) {
            if (listOf("urgencias", "consulta medica", "medicina general", "primer contacto", "hospital")
                    .any { haystack.contains(it) }
            ) {
                score += 15
            }
        }

        return score
    }

    /** Expande términos cotidianos o síntomas (en español, inglés o idioma activo) al catálogo médico. */
    fun coincidePorSintomaOServicio(
        centro: CentroSalud,
        queryNormalizada: String,
        strings: AppStrings = StringsEs
    ): Boolean = puntajeCoincidenciaCentro(centro, queryNormalizada, strings) > 0

    fun tienePermisoUbicacion(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun obtenerUltimaUbicacion(context: Context): Pair<Double, Double>? {
        if (!tienePermisoUbicacion(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var bestLocation: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (bestLocation == null || loc.accuracy < bestLocation.accuracy) {
                bestLocation = loc
            }
        }
        return bestLocation?.let { it.latitude to it.longitude }
    }

    fun calcularDistanciaKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatearDistancia(distanciaKm: Double, strings: AppStrings = StringsEs): String {
        return strings.distancia(distanciaKm)
    }

    /** Evalúa de forma aproximada si la unidad atiende en el día y hora actual de Tapachula. */
    fun evaluarEstadoHorario(centro: CentroSalud, ahora: LocalDateTime = LocalDateTime.now()): EstadoHorario {
        val texto = normalizarTexto(centro.horario)
        if (centro.esUrgencias24h || texto.contains("24 horas") || texto.contains("24h")) {
            return EstadoHorario.ABIERTO_24H
        }

        val day = ahora.dayOfWeek
        val soloLunesAViernes = texto.contains("lunes a viernes") && !texto.contains("sabado") && !texto.contains("domingo")
        if (soloLunesAViernes && (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY)) {
            return EstadoHorario.CERRADO
        }

        val lunesASabado = texto.contains("lunes a sabado") && !texto.contains("domingo")
        if (lunesASabado && day == DayOfWeek.SUNDAY) {
            return EstadoHorario.CERRADO
        }

        val segmentParaHoy = if (day == DayOfWeek.SATURDAY && texto.contains("sabado")) {
            texto.substringAfter("sabado")
        } else if (day == DayOfWeek.SUNDAY && texto.contains("domingo")) {
            texto.substringAfter("domingo")
        } else {
            texto
        }

        val match = Regex("""(\d{1,2}):(\d{2})\s*[-–a]\s*(\d{1,2}):(\d{2})""").find(segmentParaHoy)
            ?: return EstadoHorario.CONSULTAR

        val hInicio = match.groupValues[1].toIntOrNull() ?: return EstadoHorario.CONSULTAR
        val mInicio = match.groupValues[2].toIntOrNull() ?: 0
        val hFin = match.groupValues[3].toIntOrNull() ?: return EstadoHorario.CONSULTAR
        val mFin = match.groupValues[4].toIntOrNull() ?: 0

        val minutosAhora = ahora.hour * 60 + ahora.minute
        val minutosInicio = hInicio * 60 + mInicio
        val minutosFin = if (hFin <= hInicio) (hFin + 24) * 60 + mFin else hFin * 60 + mFin

        return if (minutosAhora in minutosInicio..minutosFin) {
            EstadoHorario.ABIERTO
        } else {
            EstadoHorario.CERRADO
        }
    }
}
