package com.tapachula.salud.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Xml
import androidx.core.text.HtmlCompat
import com.tapachula.salud.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class ResultadoOrientacionOnline(
    val guia: GuiaSintomaOrientacion,
    val fuenteNombre: String,
    val fuenteUrl: String,
    val esIngles: Boolean
)

sealed class EstadoBusquedaOnline {
    data object Idle : EstadoBusquedaOnline()
    data object Offline : EstadoBusquedaOnline()
    data object Cargando : EstadoBusquedaOnline()
    data class Exito(val resultado: ResultadoOrientacionOnline) : EstadoBusquedaOnline()
    data object SinResultados : EstadoBusquedaOnline()
    data class Error(val mensaje: String) : EstadoBusquedaOnline()
}

/**
 * Buscador médico en línea (cuando el teléfono tiene Wi-Fi o datos móviles).
 * Consulta sin llaves API las fuentes públicas oficiales MedlinePlus (NIH) y Wikipedia,
 * validando relevancia clínica real para evitar artículos irrelevantes o resultados erróneos.
 */
object OnlineSintomasSearcher {

    private val cache = ConcurrentHashMap<String, ResultadoOrientacionOnline>()

    private val STOPWORDS_ONLINE = setOf(
        "de", "la", "el", "los", "las", "un", "una", "unos", "unas", "y", "o", "en",
        "con", "sin", "por", "para", "del", "al", "me", "mi", "mis", "se", "su", "es",
        "tengo", "siento", "estoy", "duele", "duelen", "mucho", "mucha", "muy", "poco",
        "como", "que", "cual", "porque", "hace", "desde", "ayer", "hoy", "dias", "dia",
        "sintoma", "sintomas", "curar", "quitar", "remedio", "ayuda", "busco", "quiero",
        "necesito", "puedo", "salio", "salieron", "nota", "noto", "mal", "bien",
        "the", "my", "have", "has", "feel", "feeling", "with", "and", "or", "in", "for",
        "of", "a", "an", "what", "how", "why", "symptom", "symptoms", "help", "cure"
    )

    private val CONSULTAS_NO_CLINICAS = setOf(
        "hola", "buenas", "gracias", "hospital", "clinica", "farmacia", "doctor", "medico",
        "tapachula", "chiapas", "imss", "issste", "isstech", "salud digna", "cruz roja",
        "laboratorio", "urgencias", "citas", "ambulancia", "telefono", "horario", "mapa"
    )

    private val INDICADORES_MEDICOS_ES = listOf(
        "enfermedad", "trastorno", "afeccion", "sindrome", "infeccion", "inflamacion",
        "sintoma", "dolor", "lesion", "organo", "tratamiento", "diagnostico", "medico",
        "medica", "clinico", "clinica", "piel", "sangre", "virus", "bacteria", "hongo",
        "parasito", "nervio", "musculo", "hueso", "articulacion", "estomago", "corazon",
        "pulmon", "rinon", "higado", "intestino", "cerebro", "glandula", "hormona",
        "alergia", "medicamento", "cirugia", "terapia", "patologia", "cronica", "aguda",
        "fiebre", "ulcera", "tumor", "quiste", "fractura", "hemorragia", "herida", "salud"
    )

    private val INDICADORES_MEDICOS_EN = listOf(
        "disease", "disorder", "condition", "syndrome", "infection", "inflammation",
        "symptom", "pain", "injury", "organ", "treatment", "diagnosis", "medical",
        "clinical", "skin", "blood", "virus", "bacteria", "fungus", "nerve", "muscle",
        "bone", "joint", "stomach", "heart", "lung", "kidney", "liver", "intestine",
        "brain", "gland", "hormone", "allergy", "medication", "surgery", "therapy",
        "pathology", "chronic", "acute", "fever", "ulcer", "tumor", "cyst", "fracture"
    )

    private val TITULOS_GENERICOS_WIKI = setOf(
        "medicina", "salud", "sintoma", "enfermedad", "dolor", "tratamiento", "diagnostico",
        "medicine", "health", "symptom", "disease", "pain", "treatment", "diagnosis", "human"
    )

    fun tieneConexionInternet(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasCap = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        return hasCap && hasTransport
    }

    /** Extrae los términos médicos nucleares eliminando muletillas conversacionales. */
    internal fun extraerNucleoClinico(query: String): Pair<String, List<String>> {
        val norm = CentroActionsHelper.normalizarTexto(query.trim())
        val tokens = norm.split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOPWORDS_ONLINE }
            .distinct()
        val nucleo = tokens.joinToString(" ").ifBlank { norm }
        return nucleo to tokens
    }

    /** Verifica si la consulta realmente parece un síntoma/enfermedad y no el nombre de una clínica o saludo. */
    internal fun esConsultaValidaParaBusquedaOnline(query: String): Boolean {
        val norm = CentroActionsHelper.normalizarTexto(query.trim())
        if (norm.length < 3) return false
        if (norm in CONSULTAS_NO_CLINICAS) return false
        val (_, tokens) = extraerNucleoClinico(norm)
        if (tokens.isEmpty()) return false
        if (tokens.all { it in CONSULTAS_NO_CLINICAS }) return false
        return true
    }

    /** Evalúa relevancia real entre los términos buscados y un candidato (título + resumen). */
    internal fun calcularRelevanciaCandidato(
        coreTokens: List<String>,
        titulo: String,
        resumen: String
    ): Int {
        if (coreTokens.isEmpty()) return 0
        val titleNorm = CentroActionsHelper.normalizarTexto(titulo)
        val titleWords = titleNorm.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val sumNorm = CentroActionsHelper.normalizarTexto(resumen)
        val sumWords = sumNorm.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

        var titleMatches = 0
        var summaryMatches = 0
        for (tok in coreTokens) {
            val inTitle = CentroActionsHelper.coincideTriggerSeguro(titleNorm, titleWords, tok)
            val inSum = CentroActionsHelper.coincideTriggerSeguro(sumNorm, sumWords, tok)
            if (inTitle) titleMatches++
            if (inSum) summaryMatches++
        }

        if (titleMatches == 0 && summaryMatches == 0) return 0
        // Si el usuario buscó varias palabras, exige que al menos la mitad aparezca o haya match directo en título
        if (coreTokens.size >= 2 && titleMatches == 0 && summaryMatches * 2 < coreTokens.size) {
            return 0
        }

        var score = titleMatches * 40 + summaryMatches * 15
        val joined = coreTokens.joinToString(" ")
        if (titleNorm == joined) score += 60
        else if (titleNorm.contains(joined)) score += 30
        return score
    }

    /** Verifica que un artículo de Wikipedia sea genuinamente médico y no una película, persona o página genérica. */
    internal fun esArticuloMedicoValido(
        coreTokens: List<String>,
        titulo: String,
        descripcion: String,
        extracto: String,
        pageType: String,
        esIngles: Boolean
    ): Boolean {
        if (pageType.equals("disambiguation", ignoreCase = true)) return false
        val titleNorm = CentroActionsHelper.normalizarTexto(titulo)
        val coreJoined = coreTokens.joinToString(" ")
        if (titleNorm in TITULOS_GENERICOS_WIKI && coreJoined != titleNorm) return false

        val relevancia = calcularRelevanciaCandidato(coreTokens, titulo, "$descripcion $extracto")
        if (relevancia < 25) return false

        val textoNorm = CentroActionsHelper.normalizarTexto("$descripcion $extracto")
        val palabras = textoNorm.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val indicadores = if (esIngles) INDICADORES_MEDICOS_EN else INDICADORES_MEDICOS_ES
        val hitsMedicos = indicadores.count { ind ->
            CentroActionsHelper.coincideTriggerSeguro(textoNorm, palabras, ind)
        }
        return hitsMedicos >= 2
    }

    suspend fun buscarOrientacionEnLinea(
        context: Context,
        query: String,
        languageCode: String
    ): EstadoBusquedaOnline = withContext(Dispatchers.IO) {
        val limpia = query.trim()
        if (limpia.length < 3) return@withContext EstadoBusquedaOnline.Idle
        if (!esConsultaValidaParaBusquedaOnline(limpia)) return@withContext EstadoBusquedaOnline.SinResultados
        if (!tieneConexionInternet(context)) return@withContext EstadoBusquedaOnline.Offline

        val usarIngles = languageCode.startsWith("en", ignoreCase = true)
        val (nucleo, coreTokens) = extraerNucleoClinico(limpia)
        val cacheKey = "${if (usarIngles) "en" else "es"}|$nucleo"
        cache[cacheKey]?.let {
            return@withContext EstadoBusquedaOnline.Exito(it)
        }

        val resultado = runCatching {
            consultarMedlinePlus(limpia, nucleo, coreTokens, usarIngles)
                ?: consultarWikipedia(limpia, nucleo, coreTokens, usarIngles)
        }.getOrElse { err ->
            return@withContext EstadoBusquedaOnline.Error(
                err.localizedMessage ?: "Error al consultar orientación en línea"
            )
        }

        if (resultado != null) {
            cache[cacheKey] = resultado
            EstadoBusquedaOnline.Exito(resultado)
        } else {
            EstadoBusquedaOnline.SinResultados
        }
    }

    private data class MedlineDoc(
        val title: String,
        val summary: String,
        val altTitle: String,
        val url: String
    )

    private fun consultarMedlinePlus(
        queryOriginal: String,
        nucleo: String,
        coreTokens: List<String>,
        usarIngles: Boolean
    ): ResultadoOrientacionOnline? {
        val db = if (usarIngles) "healthTopics" else "healthTopicsSpanish"
        val encoded = URLEncoder.encode(nucleo, "UTF-8")
        val url = "https://wsearch.nlm.nih.gov/ws/query?db=$db&term=$encoded&retmax=5"
        val xmlText = fetchHttpText(url, accept = "application/xml, text/xml")
        if (xmlText.isBlank()) return null

        val docs = mutableListOf<MedlineDoc>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlText))

        var insideDoc = false
        var currentDocUrl = ""
        var currentTitle = ""
        var currentAltTitle = ""
        var currentSummary = ""
        var currentContentName = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "document" -> {
                            insideDoc = true
                            currentDocUrl = parser.getAttributeValue(null, "url").orEmpty()
                            currentTitle = ""
                            currentAltTitle = ""
                            currentSummary = ""
                        }
                        "content" -> if (insideDoc) {
                            currentContentName = parser.getAttributeValue(null, "name").orEmpty()
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideDoc) {
                        val txt = parser.text.orEmpty()
                        when (currentContentName) {
                            "title" -> currentTitle += txt
                            "altTitle" -> currentAltTitle += " $txt"
                            "FullSummary" -> currentSummary += txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "content" -> currentContentName = ""
                        "document" -> {
                            val cleanTitle = limpiarHtml(currentTitle)
                            val cleanAlt = limpiarHtml(currentAltTitle)
                            val cleanSum = limpiarHtml(currentSummary)
                            if (cleanTitle.isNotBlank() && cleanSum.length > 40) {
                                docs.add(MedlineDoc(cleanTitle, cleanSum, cleanAlt, currentDocUrl))
                            }
                            insideDoc = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        if (docs.isEmpty()) return null

        // Elegir el documento con mayor relevancia real contra los tokens clínicos del usuario
        val mejor = docs
            .map { doc ->
                val rel = calcularRelevanciaCandidato(
                    coreTokens = coreTokens,
                    titulo = "${doc.title} ${doc.altTitle}",
                    resumen = doc.summary
                )
                doc to rel
            }
            .filter { it.second >= 15 }
            .maxByOrNull { it.second }
            ?.first ?: return null

        return construirResultadoDesdeTexto(
            query = queryOriginal,
            titulo = mejor.title,
            resumenCompleto = mejor.summary,
            fuenteNombre = "MedlinePlus (NIH)",
            fuenteUrl = mejor.url.ifBlank { "https://medlineplus.gov/spanish/" },
            esIngles = usarIngles
        )
    }

    private fun consultarWikipedia(
        queryOriginal: String,
        nucleo: String,
        coreTokens: List<String>,
        usarIngles: Boolean
    ): ResultadoOrientacionOnline? {
        val lang = if (usarIngles) "en" else "es"
        val encoded = URLEncoder.encode(nucleo, "UTF-8")
        val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&format=json&utf8=1&srlimit=5"
        val searchRaw = fetchHttpText(searchUrl, accept = "application/json")
        if (searchRaw.isBlank()) return null

        val searchArr = JSONObject(searchRaw)
            .optJSONObject("query")
            ?.optJSONArray("search") ?: return null
        if (searchArr.length() == 0) return null

        var bestResult: Pair<ResultadoOrientacionOnline, Int>? = null
        val maxToCheck = minOf(searchArr.length(), 4)
        for (i in 0 until maxToCheck) {
            val pageTitle = searchArr.optJSONObject(i)?.optString("title")?.takeIf { it.isNotBlank() }
                ?: continue
            val encodedTitle = URLEncoder.encode(pageTitle.replace(" ", "_"), "UTF-8")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
            val sumRaw = fetchHttpText(summaryUrl, accept = "application/json")
            if (sumRaw.isBlank()) continue

            val sumJson = runCatching { JSONObject(sumRaw) }.getOrNull() ?: continue
            val pageType = sumJson.optString("type", "")
            val title = sumJson.optString("title", pageTitle)
            val description = sumJson.optString("description", "")
            val extract = sumJson.optString("extract", "").trim()
            if (extract.length < 40) continue

            if (!esArticuloMedicoValido(coreTokens, title, description, extract, pageType, usarIngles)) {
                continue
            }

            val score = calcularRelevanciaCandidato(coreTokens, title, "$description $extract")
            val pageUrl = sumJson.optJSONObject("content_urls")
                ?.optJSONObject("desktop")
                ?.optString("page")
                ?.takeIf { it.isNotBlank() }
                ?: "https://$lang.wikipedia.org/wiki/$encodedTitle"

            val res = construirResultadoDesdeTexto(
                query = queryOriginal,
                titulo = title,
                resumenCompleto = extract,
                fuenteNombre = if (usarIngles) "Wikipedia Health" else "Wikipedia Salud",
                fuenteUrl = pageUrl,
                esIngles = usarIngles
            )
            if (bestResult == null || score > bestResult.second) {
                bestResult = res to score
            }
        }

        return bestResult?.first
    }

    private fun construirResultadoDesdeTexto(
        query: String,
        titulo: String,
        resumenCompleto: String,
        fuenteNombre: String,
        fuenteUrl: String,
        esIngles: Boolean
    ): ResultadoOrientacionOnline {
        val oraciones = resumenCompleto
            .replace(Regex("\\s+"), " ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 20 }

        val quePuedeSer = oraciones.take(3).joinToString(" ").ifBlank {
            resumenCompleto.take(320)
        }

        val consejosDetectados = oraciones.drop(1).filter { s ->
            val l = CentroActionsHelper.normalizarTexto(s)
            l.contains("tratamiento") || l.contains("sintoma") || l.contains("medic") ||
                l.contains("cuidado") || l.contains("prevencion") || l.contains("diagnostico") ||
                l.contains("consulta") || l.contains("tratarse") || l.contains("alivia") ||
                l.contains("treatment") || l.contains("symptom") || l.contains("doctor") || l.contains("care")
        }.take(2)

        val normResumen = CentroActionsHelper.normalizarTexto("$titulo $resumenCompleto $query")
        val tokensResumen = normResumen.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val urgente = listOf(
            "infarto", "emergencia", "urgencia", "hemorragia", "embolia", "shock",
            "anafilaxia", "convulsion", "respirar", "heart attack", "stroke", "emergency"
        ).any { CentroActionsHelper.coincideTriggerSeguro(normResumen, tokensResumen, it) }

        val especialidadSugerida = inferirEspecialidadTapachula(normResumen, tokensResumen, esIngles)

        val pasos = if (esIngles) {
            buildList {
                addAll(consejosDetectados)
                add("Write down when \"$query\" started, how intense it is, and any fever or medication you have taken.")
                add("Stay hydrated with clean water or oral rehydration solution and rest until evaluated.")
                add("Schedule a checkup at your Tapachula clinic or $especialidadSugerida.")
            }.distinct().take(4)
        } else {
            buildList {
                addAll(consejosDetectados)
                add("Anota desde cuándo comenzó \"$query\", qué tan intenso es y si has tenido fiebre o tomado algún medicamento.")
                add("Mantente hidratado con agua limpia o Vida Suero Oral y guarda reposo mientras acudes a valoración.")
                add("Acude a consulta en tu Centro de Salud, clínica familiar o con $especialidadSugerida en Tapachula.")
            }.distinct().take(4)
        }

        val queEvitar = if (esIngles) {
            "Do NOT self-medicate with antibiotics or strong painkillers (avoid aspirin/ibuprofen if you have fever in Tapachula due to dengue risk)."
        } else {
            "NO te automediques antibióticos ni analgésicos fuertes sin receta (en Tapachula evita aspirina o ibuprofeno si hay fiebre por riesgo de dengue) ni apliques remedios caseros sin indicación."
        }

        val senalesAlarma = if (esIngles) {
            "High fever (>38.5 °C), chest pain, trouble breathing, fainting, heavy bleeding, or rapidly worsening pain: go to the ER or call 911 immediately."
        } else {
            "Fiebre alta (>38.5 °C), dolor de pecho, dificultad para respirar, desmayo, sangrado abundante o dolor que empeora rápido: acude a Urgencias o llama al 911."
        }

        val guia = GuiaSintomaOrientacion(
            id = "online_${CentroActionsHelper.normalizarTexto(titulo).take(32).replace(" ", "_")}",
            emoji = "🌐",
            urgencia = if (urgente) UrgenciaSintoma.NARANJA else UrgenciaSintoma.VERDE,
            titulo = titulo,
            quePuedeSer = quePuedeSer,
            queHacerAntes = pasos,
            queEvitar = queEvitar,
            senalesAlarma = senalesAlarma,
            llamar911Recomendado = urgente,
            triggers = listOf(CentroActionsHelper.normalizarTexto(query))
        )

        return ResultadoOrientacionOnline(
            guia = guia,
            fuenteNombre = fuenteNombre,
            fuenteUrl = fuenteUrl,
            esIngles = esIngles
        )
    }

    private fun inferirEspecialidadTapachula(norm: String, tokens: List<String>, esIngles: Boolean): String {
        fun hasAny(list: List<String>) = list.any { CentroActionsHelper.coincideTriggerSeguro(norm, tokens, it) }
        return when {
            hasAny(listOf("piel", "dermat", "sarpullido", "hongo", "skin", "rash")) ->
                if (esIngles) "a Dermatologist" else "Dermatología"
            hasAny(listOf("corazon", "cardio", "arritmia", "presion", "heart")) ->
                if (esIngles) "a Cardiologist" else "Cardiología"
            hasAny(listOf("estomago", "gastr", "higado", "intestin", "colon", "stomach")) ->
                if (esIngles) "a Gastroenterologist" else "Gastroenterología"
            hasAny(listOf("hueso", "articul", "espalda", "rodilla", "fractur", "tendon", "bone", "joint")) ->
                if (esIngles) "an Orthopedist" else "Traumatología u Ortopedia"
            hasAny(listOf("ojo", "ojos", "vista", "retina", "eye", "eyes", "vision")) ->
                if (esIngles) "an Ophthalmologist" else "Oftalmología"
            hasAny(listOf("oido", "nariz", "garganta", "sinus", "ear", "throat")) ->
                if (esIngles) "an ENT Specialist" else "Otorrinolaringología"
            hasAny(listOf("orina", "rinon", "prostata", "kidney", "urinary")) ->
                if (esIngles) "a Urologist" else "Urología"
            hasAny(listOf("embaraz", "utero", "ovario", "menstru", "pregnan", "gyne")) ->
                if (esIngles) "a Gynecologist" else "Ginecología"
            hasAny(listOf("tiroides", "diabet", "hormon", "thyroid")) ->
                if (esIngles) "an Endocrinologist" else "Endocrinología"
            hasAny(listOf("sangre", "radiograf", "ultrasonido", "tomograf", "resonanc", "blood", "x-ray")) ->
                if (esIngles) "a Clinical Lab / Imaging Center" else "Laboratorio Clínico o Imagenología"
            else -> if (esIngles) "a General Physician" else "Médico General / Medicina Familiar"
        }
    }

    private fun limpiarHtml(raw: String): String {
        val spanned = HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
        return spanned
            .replace(Regex("\\[\\d+\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun fetchHttpText(urlString: String, accept: String): String {
        var currentUrl = urlString
        repeat(4) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SaludTapachula/${BuildConfig.VERSION_NAME} (Android)")
                setRequestProperty("Accept", accept)
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return ""
                    currentUrl = loc
                } else if (code in 200..299) {
                    return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    return ""
                }
            } finally {
                conn.disconnect()
            }
        }
        return ""
    }
}
