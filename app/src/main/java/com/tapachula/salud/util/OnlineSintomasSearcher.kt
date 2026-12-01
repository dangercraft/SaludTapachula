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
 * y convierte el resumen clínico en consejos estructurados antes de acudir a consulta en Tapachula.
 */
object OnlineSintomasSearcher {

    private val cache = ConcurrentHashMap<String, ResultadoOrientacionOnline>()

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

    suspend fun buscarOrientacionEnLinea(
        context: Context,
        query: String,
        languageCode: String
    ): EstadoBusquedaOnline = withContext(Dispatchers.IO) {
        val limpia = query.trim()
        if (limpia.length < 3) return@withContext EstadoBusquedaOnline.Idle
        if (!tieneConexionInternet(context)) return@withContext EstadoBusquedaOnline.Offline

        val usarIngles = languageCode.startsWith("en", ignoreCase = true)
        val cacheKey = "${if (usarIngles) "en" else "es"}|${CentroActionsHelper.normalizarTexto(limpia)}"
        cache[cacheKey]?.let {
            return@withContext EstadoBusquedaOnline.Exito(it)
        }

        val resultado = runCatching {
            consultarMedlinePlus(limpia, usarIngles)
                ?: consultarWikipedia(limpia, usarIngles)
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

    private fun consultarMedlinePlus(query: String, usarIngles: Boolean): ResultadoOrientacionOnline? {
        val db = if (usarIngles) "healthTopics" else "healthTopicsSpanish"
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://wsearch.nlm.nih.gov/ws/query?db=$db&term=$encoded&retmax=3"
        val xmlText = fetchHttpText(url, accept = "application/xml, text/xml")
        if (xmlText.isBlank()) return null

        var bestUrl = ""
        var bestTitle = ""
        var bestSummary = ""

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlText))

        var insideDoc = false
        var currentDocUrl = ""
        var currentTitle = ""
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
                            "FullSummary" -> currentSummary += txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "content" -> currentContentName = ""
                        "document" -> {
                            val cleanTitle = limpiarHtml(currentTitle)
                            val cleanSum = limpiarHtml(currentSummary)
                            if (cleanTitle.isNotBlank() && cleanSum.length > 40 && bestTitle.isBlank()) {
                                bestTitle = cleanTitle
                                bestSummary = cleanSum
                                bestUrl = currentDocUrl
                            }
                            insideDoc = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        if (bestTitle.isBlank() || bestSummary.isBlank()) return null

        return construirResultadoDesdeTexto(
            query = query,
            titulo = bestTitle,
            resumenCompleto = bestSummary,
            fuenteNombre = "MedlinePlus (NIH)",
            fuenteUrl = bestUrl.ifBlank { "https://medlineplus.gov/spanish/" },
            esIngles = usarIngles
        )
    }

    private fun consultarWikipedia(query: String, usarIngles: Boolean): ResultadoOrientacionOnline? {
        val lang = if (usarIngles) "en" else "es"
        val hint = if (usarIngles) "$query symptom medical" else "$query síntoma medicina salud"
        val encoded = URLEncoder.encode(hint, "UTF-8")
        val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&format=json&utf8=1&srlimit=3"
        val searchRaw = fetchHttpText(searchUrl, accept = "application/json")
        if (searchRaw.isBlank()) return null

        val searchArr = JSONObject(searchRaw)
            .optJSONObject("query")
            ?.optJSONArray("search") ?: return null
        if (searchArr.length() == 0) return null

        val pageTitle = searchArr.optJSONObject(0)?.optString("title")?.takeIf { it.isNotBlank() }
            ?: return null
        val encodedTitle = URLEncoder.encode(pageTitle.replace(" ", "_"), "UTF-8")
        val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
        val sumRaw = fetchHttpText(summaryUrl, accept = "application/json")
        if (sumRaw.isBlank()) return null

        val sumJson = JSONObject(sumRaw)
        val extract = sumJson.optString("extract").trim()
        if (extract.length < 40) return null
        val pageUrl = sumJson.optJSONObject("content_urls")
            ?.optJSONObject("desktop")
            ?.optString("page")
            ?.takeIf { it.isNotBlank() }
            ?: "https://$lang.wikipedia.org/wiki/$encodedTitle"

        return construirResultadoDesdeTexto(
            query = query,
            titulo = sumJson.optString("title", pageTitle),
            resumenCompleto = extract,
            fuenteNombre = if (usarIngles) "Wikipedia Health" else "Wikipedia Salud",
            fuenteUrl = pageUrl,
            esIngles = usarIngles
        )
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
        val urgente = listOf(
            "infarto", "emergencia", "urgencia", "hemorragia", "embolia", "shock",
            "anafilaxia", "convulsion", "respirar", "hearth attack", "stroke", "emergency"
        ).any { normResumen.contains(it) }

        val especialidadSugerida = inferirEspecialidadTapachula(normResumen, esIngles)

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

    private fun inferirEspecialidadTapachula(norm: String, esIngles: Boolean): String {
        return when {
            listOf("piel", "dermat", "sarpullido", "hongo", "skin", "rash").any { norm.contains(it) } ->
                if (esIngles) "a Dermatologist" else "Dermatología"
            listOf("corazon", "cardio", "arritmia", "presion", "heart").any { norm.contains(it) } ->
                if (esIngles) "a Cardiologist" else "Cardiología"
            listOf("estomago", "gastr", "higado", "intestin", "colon", "stomach").any { norm.contains(it) } ->
                if (esIngles) "a Gastroenterologist" else "Gastroenterología"
            listOf("hueso", "articul", "espalda", "rodilla", "fractur", "tendon", "bone", "joint").any { norm.contains(it) } ->
                if (esIngles) "an Orthopedist" else "Traumatología u Ortopedia"
            listOf("ojo", "vista", "retina", "eye", "vision").any { norm.contains(it) } ->
                if (esIngles) "an Ophthalmologist" else "Oftalmología"
            listOf("oido", "nariz", "garganta", "sinus", "ear", "throat").any { norm.contains(it) } ->
                if (esIngles) "an ENT Specialist" else "Otorrinolaringología"
            listOf("orina", "rinon", "prostata", "kidney", "urinary").any { norm.contains(it) } ->
                if (esIngles) "a Urologist" else "Urología"
            listOf("embaraz", "utero", "ovario", "menstru", "pregnan", "gyne").any { norm.contains(it) } ->
                if (esIngles) "a Gynecologist" else "Ginecología"
            listOf("tiroides", "diabet", "hormon", "thyroid").any { norm.contains(it) } ->
                if (esIngles) "an Endocrinologist" else "Endocrinología"
            listOf("sangre", "radiograf", "ultrasonido", "tomograf", "resonanc", "blood", "x-ray").any { norm.contains(it) } ->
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
