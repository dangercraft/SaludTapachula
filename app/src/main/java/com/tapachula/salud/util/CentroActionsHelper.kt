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
import com.tapachula.salud.domain.model.CentroSalud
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
        "con", "por", "para", "del", "al", "me", "mi", "mis", "se", "su", "tengo",
        "siento", "duele", "duelen", "dolor", "mucho", "mucha", "muy", "poco", "algo",
        "the", "my", "have", "has", "feel", "feeling", "with", "and", "or", "in", "for", "of", "a", "an"
    )

    /**
     * Mapa completo de síntomas y necesidades cotidianas (español + inglés) -> palabras clave REALES
     * presentes en los 32 centros médicos de SaludTapachulaRepository.
     */
    private val MAPA_SINTOMAS_SERVICIOS: List<Pair<List<String>, List<String>>> = listOf(
        // 1. Urgencias vitales, pecho, corazón, accidentes, fracturas, heridas, sangrado
        listOf(
            "pecho", "infarto", "corazon", "taquicardia", "palpitacion", "desmayo", "inconsciente",
            "accidente", "choque", "atropell", "fractura", "hueso", "roto", "golpe", "caida",
            "herida", "cortada", "sangrado", "hemorragia", "sutura", "puntada", "trauma",
            "convulsion", "epilepsia", "ahogo", "atragant", "asfixia", "falta de aire", "no puedo respirar",
            "emergency", "accident", "heart", "chest", "stroke", "bleeding", "fracture", "broken",
            "faint", "seizure", "choking", "breath", "red cross", "ambulancia", "ambulance"
        ) to listOf("urgencias", "hospital", "cirugia", "traumatologia", "cruz roja", "ambulancias", "quirofano", "primeros auxilios"),

        // 2. Dengue, fiebre, temperatura, deshidratación, golpe de calor, Zika, Chikungunya
        listOf(
            "dengue", "fiebre", "calentura", "temperatura", "escalofrio", "cuerpo cortado",
            "detras de los ojos", "zika", "chikungunya", "paludismo", "malaria", "mosquito",
            "suero", "deshidratacion", "golpe de calor", "insolacion", "calor", "bochorno",
            "fever", "chills", "heatstroke", "dehydration", "temperature"
        ) to listOf("dengue", "vida suero", "urgencias", "consulta medica", "medicina general", "primer nivel", "farmacia", "hospital"),

        // 3. Respiratorio: tos, gripe, catarro, garganta, anginas, asma, COVID, influenza, oído, congestión
        listOf(
            "tos", "gripe", "gripa", "resfriado", "catarro", "mocos", "congestion", "flujo nasal",
            "garganta", "anginas", "amigdal", "ronquera", "sinusitis", "bronquitis", "neumonia",
            "asma", "silbido", "covid", "influenza", "coronavirus", "oido", "oreja", "otitis",
            "cough", "cold", "flu", "sore throat", "throat", "asthma", "earache", "ear", "sinus"
        ) to listOf("consulta medica", "medicina general", "medicina familiar", "primer contacto", "urgencias", "farmacia", "consultorio"),

        // 4. Dolor de cabeza, migraña, mareo, vértigo, neurológico
        listOf(
            "cabeza", "migrana", "jaqueca", "mareo", "vertigo", "zumbido", "vista borrosa",
            "entumecimiento", "hormigueo", "paralisis", "neurolog", "insomnio",
            "headache", "migraine", "dizzy", "dizziness", "vertigo", "numbness"
        ) to listOf("urgencias", "consulta medica", "medicina interna", "medicina general", "neurocirugia", "especialidades", "hospital"),

        // 5. Estómago, diarrea, vómito, náuseas, gastritis, colitis, intoxicación, abdomen
        listOf(
            "estomago", "panza", "abdomen", "abdominal", "vientre", "diarrea", "vomito", "nausea",
            "gastritis", "colitis", "agruras", "acidez", "reflujo", "estreñimiento", "estrenimiento",
            "intoxicacion", "empacho", "colico", "apendic", "higado", "vesicula",
            "stomach", "diarrhea", "vomit", "nausea", "belly", "abdominal", "gastritis", "food poisoning"
        ) to listOf("consulta medica", "medicina general", "vida suero", "urgencias", "cirugia", "farmacia", "primer contacto"),

        // 6. Picadura de alacrán, serpiente, insecto, quemaduras, curaciones
        listOf(
            "alacran", "escorpion", "serpiente", "vibora", "arana", "araña", "picadura", "mordedura",
            "abeja", "avispa", "veneno", "faboterapico", "quemadura", "ampolla", "curacion", "venda",
            "scorpion", "snake", "bite", "sting", "burn", "wound", "dressing"
        ) to listOf("urgencias", "hospital", "curaciones", "primeros auxilios", "cruz roja", "centro de salud"),

        // 7. Embarazo, parto, ginecología, control prenatal, menstruación
        listOf(
            "embarazo", "embarazada", "parto", "contracciones", "bebe", "prenatal", "gineco",
            "obstetric", "menstruacion", "regla", "preeclampsia", "mastografia", "papanicolaou",
            "planificacion", "anticonceptiv", "maternidad",
            "pregnant", "pregnancy", "maternity", "baby", "obgyn", "prenatal", "labor"
        ) to listOf("ginecologia", "obstetricia", "materno", "prenatal", "maternidad", "neonatologia", "embarazo", "reproductiva"),

        // 8. Pediatría, niños, recién nacidos, control de niño sano
        listOf(
            "pediatra", "pediatria", "nino", "niño", "nina", "niña", "infantil", "hijo", "hija",
            "recien nacido", "lactante", "pañal", "panal",
            "pediatric", "pediatrician", "child", "children", "kid", "infant", "newborn"
        ) to listOf("pediatria", "nino sano", "materno-infantil", "neonatologia", "vacunacion", "consulta medica", "hospital"),

        // 9. Diabetes, glucosa, azúcar, presión arterial, hipertensión
        listOf(
            "diabetes", "diabetico", "azucar", "insulina", "glucosa", "hipoglucemia", "hiperglucemia",
            "presion", "hipertension", "tension", "colesterol", "trigliceridos",
            "blood pressure", "hypertension", "sugar", "glucose", "insulin"
        ) to listOf("diabetes", "glucosa", "hipertension", "presion", "medicina interna", "consulta medica", "farmacia", "laboratorio"),

        // 10. Piel, alergias, ronchas, comezón, salpullido, dermatología, hongos
        listOf(
            "alergia", "alergico", "roncha", "salpullido", "sarpullido", "comezon", "picazon",
            "piel", "dermatolog", "hongo", "infeccion piel", "acne", "lunar", "manchas", "eczema", "urticaria", "granos",
            "allergy", "rash", "itch", "hives", "skin", "dermatolog", "acne"
        ) to listOf("dermatologia", "piel", "dermocosmetica", "acne", "consulta medica", "especialidades", "farmacia"),

        // 11. Ojos, conjuntivitis, vista, oftalmología, cataratas, glaucoma, lentes
        listOf(
            "ojo", "ojos", "conjuntivitis", "lagaña", "lagana", "vista", "oftalmolog", "ardor ojos",
            "catarata", "cataratas", "glaucoma", "retina", "cornea", "lentes", "optica", "miopia",
            "eye", "eyes", "pink eye", "vision", "ophthalmolog", "cataract", "glasses"
        ) to listOf("oftalmologia", "ojos", "ocular", "cataratas", "glaucoma", "optica", "visual"),

        // 12. Espalda, rodilla, músculos, articulaciones, torceduras, esguinces, fisioterapia
        listOf(
            "espalda", "lumbar", "cintura", "cuello", "rodilla", "tobillo", "hombro", "muneca", "muñeca",
            "torcedura", "esguince", "luxacion", "muscular", "calambre", "articulacion", "artritis", "reuma",
            "fisioterapia", "rehabilitacion", "quiropractico", "terapia fisica", "ortoped",
            "back pain", "knee", "ankle", "sprain", "muscle", "joint", "physiotherapy", "orthoped"
        ) to listOf("traumatologia", "ortopedia", "fisioterapia", "rehabilitacion", "quiropracticos", "urgencias", "hospital"),

        // 13. Orina, riñón, infección urinaria, próstata, urología
        listOf(
            "orina", "orinar", "ardor al orinar", "rinon", "riñon", "urinaria", "cistitis", "vejiga",
            "prostata", "urolog", "piedras", "calculo",
            "urine", "urinary", "uti", "kidney", "bladder", "urolog"
        ) to listOf("urologia", "prostata", "rinon", "urinarias", "laboratorio", "medicina interna", "hospital"),

        // 14. Salud mental: ansiedad, depresión, estrés, pánico, psicología, psiquiatría
        listOf(
            "ansiedad", "depresion", "estres", "panico", "tristeza", "nervios", "psicolog", "psiquiatr",
            "mental", "suicidio", "adiccion", "crisis emocional", "tdah", "terapia",
            "anxiety", "depression", "stress", "panic", "mental", "psycholog", "psychiatr"
        ) to listOf("psicologia", "psicoterapia", "psiquiatria", "salud mental", "ansiedad", "depresion"),

        // 15. Muelas, dientes, dental, odontología, ortodoncia, endodoncia
        listOf(
            "muela", "diente", "dientes", "encia", "encias", "dental", "dentista", "odontolog", "caries",
            "ortodoncia", "brackets", "endodoncia", "limpieza dental", "blanqueamiento",
            "tooth", "toothache", "dental", "dentist", "gums", "orthodont"
        ) to listOf("dental", "odontologia", "endodoncia", "ortodoncia", "dentales"),

        // 16. Estudios, rayos X, laboratorio, análisis de sangre, ultrasonido, TAC, resonancia, Salud Digna, LASE/LACER
        listOf(
            "rayos x", "radiografia", "placa", "ultrasonido", "ecografia", "tomografia", "tac",
            "resonancia", "laboratorio", "analisis", "biometria", "sangre", "prueba", "estudio", "electro",
            "salud digna", "lase", "lacer", "chopo", "diagnolab", "mastografia", "densitometria", "papanicolaou",
            "x-ray", "xray", "ultrasound", "scan", "lab", "laboratory", "blood test", "mri", "ct"
        ) to listOf("laboratorio", "analisis clinicos", "imagenologia", "rayos x", "ultrasonido", "tomografia", "resonancia", "salud digna", "lacer"),

        // 17. Várices, barices, angiología, flebología, circulación, piernas hinchadas, pie diabético
        listOf(
            "varices", "varice", "barices", "barice", "angiolog", "flebolog", "vascular",
            "circulacion", "piernas hinchadas", "venas", "escleroterapia", "pie diabetico", "trombosis",
            "varicose", "vascular", "veins", "circulation", "swollen legs"
        ) to listOf("varices", "angiologia", "vascular", "flebologia", "escleroterapia", "doppler"),

        // 18. Endocrinología, tiroides, hormonas, obesidad, gastroenterología, cardiología, otorrino
        listOf(
            "tiroides", "endocrinolog", "hormona", "hormonal", "metabolismo", "obesidad", "crecimiento",
            "thyroid", "endocrinolog", "hormone"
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

    /** Detecta si la consulta del usuario corresponde a un síntoma clínico para mostrar ayuda contextual de Triaje. */
    fun esBusquedaDeSintoma(query: String): Boolean {
        val norm = normalizarTexto(query.trim())
        if (norm.length < 3) return false
        if (norm.contains("dolor") || norm.contains("duele") || norm.contains("sintoma") || norm.contains("malestar") || norm.contains("pain")) {
            return true
        }
        // Revisar los primeros 15 grupos (síntomas humanos, excluyendo estudios/vacunas/farmacia/mascotas)
        return MAPA_SINTOMAS_SERVICIOS.take(15).any { (triggers, _) ->
            triggers.any { t -> norm.contains(t) }
        }
    }

    /** Expande términos cotidianos o síntomas (en español, inglés o idioma activo) al catálogo médico. */
    fun coincidePorSintomaOServicio(
        centro: CentroSalud,
        queryNormalizada: String,
        strings: AppStrings = StringsEs
    ): Boolean {
        val cleanQuery = queryNormalizada.trim()
        if (cleanQuery.isBlank()) return true

        val translatedServices = centro.servicios.joinToString(" ") { strings.tr(it) }
        val haystack = normalizarTexto(
            "${centro.nombre} ${centro.tipo.etiqueta} ${strings.tipoCentro(centro.tipo)} " +
                "${centro.localidad} ${strings.tr(centro.localidad)} ${centro.direccion} " +
                "${centro.horario} ${strings.tr(centro.horario)} " +
                "${centro.servicios.joinToString(" ")} $translatedServices"
        )

        // 1) Coincidencia directa exacta
        if (haystack.contains(cleanQuery)) return true

        // 2) Coincidencia multi-palabra (ej. "hospital sur", "farmacia 24", "clinica centro")
        val tokens = cleanQuery.split(Regex("[\\s,.;:!?¿¡/\\-]+"))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in STOPWORDS_BUSQUEDA }

        if (tokens.isNotEmpty() && tokens.all { tok -> haystack.contains(tok) }) {
            return true
        }

        // 3) Expansión inteligente por síntomas y necesidades médicas (150+ términos ES/EN)
        val palabrasExtra = MAPA_SINTOMAS_SERVICIOS
            .filter { (triggers, _) ->
                triggers.any { trigger ->
                    cleanQuery.contains(trigger) || tokens.any { tok ->
                        tok.length >= 3 && (tok.contains(trigger) || (trigger.length >= 4 && trigger.startsWith(tok)))
                    }
                }
            }
            .flatMap { it.second }
            .distinct()

        if (palabrasExtra.isNotEmpty()) {
            return palabrasExtra.any { haystack.contains(it) }
        }

        // 4) Respaldo amigable para consultas genéricas de malestar ("dolor de ...", "me duele ...", "enfermo")
        if (cleanQuery.contains("dolor") || cleanQuery.contains("duele") || cleanQuery.contains("malestar") ||
            cleanQuery.contains("enferm") || cleanQuery.contains("sintoma") || cleanQuery.contains("pain") ||
            cleanQuery.contains("sick")
        ) {
            return listOf("urgencias", "consulta medica", "medicina general", "primer contacto", "hospital")
                .any { haystack.contains(it) }
        }

        return false
    }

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
