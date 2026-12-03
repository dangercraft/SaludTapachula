package com.tapachula.salud.data.sismos

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Xml
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tapachula.salud.BuildConfig
import com.tapachula.salud.MainActivity
import com.tapachula.salud.presentation.navigation.Screen
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import com.tapachula.salud.util.CentroActionsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class SismoEvento(
    val id: String,
    val magnitud: Double,
    val lugar: String,
    val region: String,
    val pais: String, // "MX", "GT", "SV"
    val timestampMs: Long,
    val profundidadKm: Double,
    val latitud: Double,
    val longitud: Double,
    val distanciaTapachulaKm: Double,
    val fuente: String,
    val codigoFuente: String,
    val verificadoPor: List<String>,
    val urlOficial: String
)

data class SismoConfig(
    val notificacionesActivas: Boolean = true,
    val radioKm: Int = 300, // 0 = Todo México / Región
    val magnitudMinima: Double = 4.0,
    val silencioNocturno: Boolean = false
)

data class SismosUiState(
    val eventos: List<SismoEvento> = emptyList(),
    val cargando: Boolean = false,
    val ultimaActualizacionMs: Long = 0L,
    val fuenteActiva: String = "",
    val error: String? = null,
    val config: SismoConfig = SismoConfig()
)

class SismosManager(
    context: Context,
    private val stringsProvider: () -> AppStrings = { StringsEs }
) {

    companion object {
        const val TAPACHULA_LAT = 14.9056
        const val TAPACHULA_LON = -92.2636

        const val PROXY_HTTPS_URL = "https://sismos.sevillalabs.org/api/sismos"
        const val SSN_RSS_URL = "http://www.ssn.unam.mx/rss/ultimos-sismos.xml"
        const val USGS_API_URL =
            "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&latitude=$TAPACHULA_LAT&longitude=$TAPACHULA_LON&maxradiuskm=450&limit=25&orderby=time"
        const val EMSC_API_URL =
            "https://www.seismicportal.eu/fdsnws/event/1/query?limit=25&lat=$TAPACHULA_LAT&lon=$TAPACHULA_LON&maxradius=4.5&format=json"
        const val INSIVUMEH_PORTAL_URL = "https://insivumeh.gob.gt/mapa-sismos/"
        const val SSN_PORTAL_URL = "http://www.ssn.unam.mx/"

        const val CHANNEL_ID = "sismos_tapachula_v1"
        const val ACTION_CHECK_SISMOS = "com.tapachula.salud.ACTION_CHECK_SISMOS"
        private const val CHECK_REQUEST_CODE = 8421

        private const val PREFS_NAME = "salud_tapachula_sismos_prefs"
        private const val KEY_CACHE_JSON = "sismos_cache_json"
        private const val KEY_LAST_UPDATE = "sismos_last_update_ms"
        private const val KEY_LAST_SOURCE = "sismos_last_source"
        private const val KEY_NOTIFIED_IDS = "sismos_notified_ids"
        private const val KEY_CFG_ENABLED = "cfg_enabled"
        private const val KEY_CFG_RADIUS = "cfg_radius_km"
        private const val KEY_CFG_MIN_MAG = "cfg_min_mag"
        private const val KEY_CFG_QUIET = "cfg_quiet_night"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val _uiState = MutableStateFlow(
        SismosUiState(
            eventos = cargarCache(),
            ultimaActualizacionMs = prefs.getLong(KEY_LAST_UPDATE, 0L),
            fuenteActiva = prefs.getString(KEY_LAST_SOURCE, "").orEmpty(),
            config = cargarConfig()
        )
    )
    val uiState: StateFlow<SismosUiState> = _uiState.asStateFlow()

    init {
        asegurarCanalNotificacion()
        if (_uiState.value.config.notificacionesActivas) {
            programarMonitoreoPeriodico()
        }
    }

    fun asegurarCanalNotificacion() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val s = stringsProvider()
        val channel = NotificationChannel(
            CHANNEL_ID,
            s["sismos_notif_channel_name"],
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = s["sismos_notif_channel_desc"]
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300, 150, 300, 150, 450)
        }
        nm.createNotificationChannel(channel)
    }

    fun actualizarConfig(nueva: SismoConfig) {
        prefs.edit()
            .putBoolean(KEY_CFG_ENABLED, nueva.notificacionesActivas)
            .putInt(KEY_CFG_RADIUS, nueva.radioKm)
            .putFloat(KEY_CFG_MIN_MAG, nueva.magnitudMinima.toFloat())
            .putBoolean(KEY_CFG_QUIET, nueva.silencioNocturno)
            .apply()
        _uiState.value = _uiState.value.copy(config = nueva)
        if (nueva.notificacionesActivas) {
            programarMonitoreoPeriodico()
        } else {
            cancelarMonitoreoPeriodico()
        }
    }

    fun programarMonitoreoPeriodico() {
        val pi = crearPendingIntentChequeo()
        alarmManager.cancel(pi)
        val triggerAt = System.currentTimeMillis() + AlarmManager.INTERVAL_FIFTEEN_MINUTES
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_FIFTEEN_MINUTES,
            pi
        )
    }

    fun cancelarMonitoreoPeriodico() {
        alarmManager.cancel(crearPendingIntentChequeo())
    }

    private fun crearPendingIntentChequeo(): PendingIntent {
        val intent = Intent(appContext, SismoCheckReceiver::class.java).apply {
            action = ACTION_CHECK_SISMOS
        }
        return PendingIntent.getBroadcast(
            appContext,
            CHECK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Consulta sismos (primero proxy HTTPS sevillalabs.org, con respaldo directo SSN + USGS + EMSC). */
    suspend fun actualizarSismos(forzar: Boolean = false): List<SismoEvento> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forzar && _uiState.value.eventos.isNotEmpty() && now - _uiState.value.ultimaActualizacionMs < 60_000L) {
            return@withContext _uiState.value.eventos
        }

        _uiState.value = _uiState.value.copy(cargando = true, error = null)

        var fuenteUsada = ""
        var lista: List<SismoEvento> = emptyList()

        // 1) Intento primario: Proxy HTTPS unificado en sismos.sevillalabs.org
        val fromProxy = runCatching { consultarProxySevillaLabs(forzar) }.getOrNull()
        if (!fromProxy.isNullOrEmpty()) {
            lista = fromProxy
            fuenteUsada = "sismos.sevillalabs.org (SSN · USGS · Red CA)"
        } else {
            // 2) Respaldo autónomo en paralelo: SSN México + USGS + EMSC (Guatemala / Centroamérica)
            val fallback = coroutineScope {
                val ssnDef = async { runCatching { consultarSsnDirecto() }.getOrDefault(emptyList()) }
                val usgsDef = async { runCatching { consultarUsgsDirecto() }.getOrDefault(emptyList()) }
                val emscDef = async { runCatching { consultarEmscDirecto() }.getOrDefault(emptyList()) }

                val ssn = ssnDef.await()
                val usgs = usgsDef.await()
                val emsc = emscDef.await()

                val fuentesActivas = buildList {
                    if (ssn.isNotEmpty()) add("SSN México")
                    if (usgs.isNotEmpty()) add("USGS")
                    if (emsc.isNotEmpty()) add("EMSC / Guatemala")
                }
                fuenteUsada = fuentesActivas.joinToString(" · ")
                deduplicarEventos(ssn + usgs + emsc)
            }
            lista = fallback
        }

        if (lista.isNotEmpty()) {
            guardarCache(lista, now, fuenteUsada)
            // En primera carga histórica marcamos eventos viejos como ya vistos para evitar spam de notificaciones
            if (prefs.getStringSet(KEY_NOTIFIED_IDS, null) == null) {
                val seedIds = lista.map { it.id }.toSet()
                prefs.edit().putStringSet(KEY_NOTIFIED_IDS, seedIds).apply()
            }
            _uiState.value = _uiState.value.copy(
                eventos = lista,
                cargando = false,
                ultimaActualizacionMs = now,
                fuenteActiva = fuenteUsada,
                error = null
            )
        } else {
            val s = stringsProvider()
            _uiState.value = _uiState.value.copy(
                cargando = false,
                error = s["sismos_err_conn"]
            )
        }

        lista
    }

    /** Ejecutado en segundo plano cada ~15 min por SismoCheckReceiver. */
    suspend fun verificarYNotificarEnSegundoPlano() {
        val cfg = cargarConfig()
        if (!cfg.notificacionesActivas) return

        val eventos = actualizarSismos(forzar = true)
        if (eventos.isEmpty()) return

        val notified = prefs.getStringSet(KEY_NOTIFIED_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val seisHorasMs = 6L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        val enHorarioSilencioso = cfg.silencioNocturno && esHorarioNocturno()

        val nuevosRelevantes = eventos.filter { ev ->
            val yaNotificado = notified.contains(ev.id)
            val reciente = (now - ev.timestampMs) in 0..seisHorasMs
            val cumpleMag = ev.magnitud >= cfg.magnitudMinima
            val cumpleRadio = cfg.radioKm == 0 || ev.distanciaTapachulaKm <= cfg.radioKm
            val permitePorHora = !enHorarioSilencioso || ev.magnitud >= 5.5
            !yaNotificado && reciente && cumpleMag && cumpleRadio && permitePorHora
        }

        if (nuevosRelevantes.isNotEmpty()) {
            // Notifica el más reciente/fuerte para no saturar
            val principal = nuevosRelevantes.maxByOrNull { it.magnitud } ?: nuevosRelevantes.first()
            mostrarNotificacionSismo(principal)
            nuevosRelevantes.forEach { notified.add(it.id) }
            // Mantiene el set acotado a los últimos 80 IDs
            val trimmed = notified.toList().takeLast(80).toSet()
            prefs.edit().putStringSet(KEY_NOTIFIED_IDS, trimmed).apply()
        }
    }

    private fun esHorarioNocturno(): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h >= 23 || h < 6
    }

    private fun mostrarNotificacionSismo(sismo: SismoEvento) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        asegurarCanalNotificacion()
        val s = stringsProvider()
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_ROUTE, Screen.Sismos.route)
        }
        val openPi = PendingIntent.getActivity(
            appContext,
            sismo.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val magStr = String.format(Locale.US, "%.1f", sismo.magnitud)
        val distStr = "${sismo.distanciaTapachulaKm.roundToInt()} km"
        val horaStr = formatearHoraLocal(sismo.timestampMs)
        val titulo = s.fmt("sismos_notif_title", magStr, sismo.lugar)
        val cuerpo = s.fmt("sismos_notif_body", distStr, "${sismo.profundidadKm.roundToInt()} km", horaStr, sismo.fuente)

        val notif = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(sismo.id.hashCode(), notif)
        }
    }

    private fun consultarProxySevillaLabs(forzar: Boolean): List<SismoEvento> {
        val url = if (forzar) "$PROXY_HTTPS_URL?refresh=1" else PROXY_HTTPS_URL
        val raw = fetchText(url, "application/json", timeoutMs = 4500)
        if (raw.isBlank()) return emptyList()
        val root = JSONObject(raw)
        if (!root.optBoolean("ok", false)) return emptyList()
        val arr = root.optJSONArray("events") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val verArr = o.optJSONArray("verifiedBy")
                val verList = buildList {
                    if (verArr != null) {
                        for (j in 0 until verArr.length()) {
                            val v = verArr.optString(j)
                            if (v.isNotBlank()) add(v)
                        }
                    }
                }
                add(
                    SismoEvento(
                        id = o.optString("id"),
                        magnitud = o.optDouble("magnitude", 0.0),
                        lugar = o.optString("place"),
                        region = o.optString("region"),
                        pais = o.optString("country", "MX"),
                        timestampMs = o.optLong("timestampMs", 0L),
                        profundidadKm = o.optDouble("depthKm", 0.0),
                        latitud = o.optDouble("lat", 0.0),
                        longitud = o.optDouble("lon", 0.0),
                        distanciaTapachulaKm = o.optDouble("distanceTapachulaKm", 0.0),
                        fuente = o.optString("source", "SSN México"),
                        codigoFuente = o.optString("sourceCode", "SSN"),
                        verificadoPor = verList.ifEmpty { listOf(o.optString("source", "SSN")) },
                        urlOficial = o.optString("url", SSN_PORTAL_URL)
                    )
                )
            }
        }
    }

    private fun consultarSsnDirecto(): List<SismoEvento> {
        val xml = fetchText(SSN_RSS_URL, "application/xml, text/xml")
        if (xml.isBlank()) return emptyList()
        val out = mutableListOf<SismoEvento>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var insideItem = false
        var currentTag = ""
        var title = ""
        var desc = ""
        var link = ""
        var latStr = ""
        var lonStr = ""

        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT-6")
        }

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "item") {
                        insideItem = true
                        title = ""
                        desc = ""
                        link = ""
                        latStr = ""
                        lonStr = ""
                    }
                }
                XmlPullParser.TEXT -> if (insideItem) {
                    val t = parser.text.orEmpty()
                    when (currentTag) {
                        "title" -> title += t
                        "description" -> desc += t
                        "link" -> link += t
                        "geo:lat" -> latStr += t
                        "geo:long" -> lonStr += t
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "item" && insideItem) {
                        val cleanTitle = title.replace(Regex("\\s+"), " ").trim()
                        val magMatch = Regex("^(\\d+(?:\\.\\d+)?)\\s*,\\s*(.+)$").find(cleanTitle)
                        val lat = latStr.trim().toDoubleOrNull()
                        val lon = lonStr.trim().toDoubleOrNull()
                        if (magMatch != null && lat != null && lon != null) {
                            val mag = magMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                            val place = magMatch.groupValues[2].trim()
                            val dateMatch = Regex("Fecha:\\s*(\\d{4}-\\d{2}-\\d{2}\\s+\\d{2}:\\d{2}:\\d{2})").find(desc)
                            val ts = dateMatch?.groupValues?.get(1)?.let {
                                runCatching { dateFmt.parse(it)?.time }.getOrNull()
                            } ?: System.currentTimeMillis()
                            val depth = Regex("Profundidad:\\s*(\\d+(?:\\.\\d+)?)\\s*km", RegexOption.IGNORE_CASE)
                                .find(desc)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                            val dist = CentroActionsHelper.calcularDistanciaKm(TAPACHULA_LAT, TAPACHULA_LON, lat, lon)
                            out.add(
                                SismoEvento(
                                    id = "ssn_${ts}_${(lat * 100).roundToInt()}_${(lon * 100).roundToInt()}",
                                    magnitud = mag,
                                    lugar = place,
                                    region = if (place.uppercase(Locale.US).contains("CHIS")) "Chiapas, México" else "México",
                                    pais = "MX",
                                    timestampMs = ts,
                                    profundidadKm = depth,
                                    latitud = lat,
                                    longitud = lon,
                                    distanciaTapachulaKm = (dist * 10.0).roundToInt() / 10.0,
                                    fuente = "SSN México",
                                    codigoFuente = "SSN",
                                    verificadoPor = listOf("SSN"),
                                    urlOficial = link.trim().ifBlank { SSN_PORTAL_URL }
                                )
                            )
                        }
                        insideItem = false
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun consultarUsgsDirecto(): List<SismoEvento> {
        val raw = fetchText(USGS_API_URL, "application/json")
        if (raw.isBlank()) return emptyList()
        val features = JSONObject(raw).optJSONArray("features") ?: return emptyList()
        return buildList {
            for (i in 0 until features.length()) {
                val f = features.optJSONObject(i) ?: continue
                val props = f.optJSONObject("properties") ?: continue
                val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val lon = coords.optDouble(0, Double.NaN)
                val lat = coords.optDouble(1, Double.NaN)
                val depth = if (coords.length() >= 3) coords.optDouble(2, 0.0) else 0.0
                val mag = props.optDouble("mag", Double.NaN)
                if (lat.isNaN() || lon.isNaN() || mag.isNaN()) continue
                val place = props.optString("place", "Frontera Chiapas / Guatemala").trim()
                val isGt = place.contains("guatemala", ignoreCase = true)
                val dist = CentroActionsHelper.calcularDistanciaKm(TAPACHULA_LAT, TAPACHULA_LON, lat, lon)
                add(
                    SismoEvento(
                        id = "usgs_${f.optString("id", props.optLong("time").toString())}",
                        magnitud = (mag * 10.0).roundToInt() / 10.0,
                        lugar = place,
                        region = if (isGt) "Guatemala / Frontera Sur" else "Chiapas / Pacífico",
                        pais = if (isGt) "GT" else "MX",
                        timestampMs = props.optLong("time", System.currentTimeMillis()),
                        profundidadKm = (depth * 10.0).roundToInt() / 10.0,
                        latitud = lat,
                        longitud = lon,
                        distanciaTapachulaKm = (dist * 10.0).roundToInt() / 10.0,
                        fuente = "USGS",
                        codigoFuente = "USGS",
                        verificadoPor = listOf("USGS"),
                        urlOficial = props.optString("url", "https://earthquake.usgs.gov/")
                    )
                )
            }
        }
    }

    private fun consultarEmscDirecto(): List<SismoEvento> {
        val raw = fetchText(EMSC_API_URL, "application/json")
        if (raw.isBlank()) return emptyList()
        val features = JSONObject(raw).optJSONArray("features") ?: return emptyList()
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return buildList {
            for (i in 0 until features.length()) {
                val f = features.optJSONObject(i) ?: continue
                val props = f.optJSONObject("properties") ?: continue
                val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val lon = coords.optDouble(0, Double.NaN)
                val lat = coords.optDouble(1, Double.NaN)
                val depth = abs(props.optDouble("depth", if (coords.length() >= 3) coords.optDouble(2, 0.0) else 0.0))
                val mag = props.optDouble("mag", Double.NaN)
                if (lat.isNaN() || lon.isNaN() || mag.isNaN()) continue
                val regionRaw = props.optString("flynn_region", "Centroamérica / Chiapas").trim()
                val auth = props.optString("auth", "EMSC").uppercase(Locale.US)
                val isGt = regionRaw.contains("guatemala", ignoreCase = true)
                val isSv = regionRaw.contains("salvador", ignoreCase = true)
                val pais = when {
                    isGt -> "GT"
                    isSv -> "SV"
                    else -> "MX"
                }
                val sourceLabel = when (auth) {
                    "UNM" -> "SSN / EMSC"
                    "INET", "MARN" -> "Red Centroamérica ($auth)"
                    else -> "EMSC ($auth)"
                }
                val timeRaw = props.optString("time", "").substringBefore('.').removeSuffix("Z")
                val ts = runCatching { isoFmt.parse(timeRaw)?.time }.getOrNull() ?: System.currentTimeMillis()
                val dist = CentroActionsHelper.calcularDistanciaKm(TAPACHULA_LAT, TAPACHULA_LON, lat, lon)
                val unid = props.optString("unid", "")
                add(
                    SismoEvento(
                        id = "emsc_${f.optString("id", unid.ifBlank { ts.toString() })}",
                        magnitud = (mag * 10.0).roundToInt() / 10.0,
                        lugar = regionRaw,
                        region = if (isGt) "Guatemala (Frontera Sur)" else regionRaw,
                        pais = pais,
                        timestampMs = ts,
                        profundidadKm = (depth * 10.0).roundToInt() / 10.0,
                        latitud = lat,
                        longitud = lon,
                        distanciaTapachulaKm = (dist * 10.0).roundToInt() / 10.0,
                        fuente = sourceLabel,
                        codigoFuente = if (isGt) "GT_NET" else auth,
                        verificadoPor = listOf(if (auth == "UNM") "SSN" else sourceLabel),
                        urlOficial = if (unid.isNotBlank()) {
                            "https://www.emsc-csem.org/Earthquake_information/earthquake.php?id=$unid"
                        } else {
                            "https://www.emsc-csem.org/"
                        }
                    )
                )
            }
        }
    }

    private fun deduplicarEventos(todos: List<SismoEvento>): List<SismoEvento> {
        fun prio(e: SismoEvento) = when (e.codigoFuente) {
            "SSN" -> 3
            "USGS" -> 2
            else -> 1
        }
        val ordenados = todos.sortedWith(compareByDescending<SismoEvento> { prio(it) }.thenByDescending { it.timestampMs })
        val merged = mutableListOf<SismoEvento>()
        for (ev in ordenados) {
            val idx = merged.indexOfFirst { m ->
                abs(m.timestampMs - ev.timestampMs) <= 120_000L &&
                    CentroActionsHelper.calcularDistanciaKm(m.latitud, m.longitud, ev.latitud, ev.longitud) <= 85.0
            }
            if (idx >= 0) {
                val cur = merged[idx]
                val tags = (cur.verificadoPor + ev.verificadoPor).distinct()
                val pais = if (ev.pais == "GT" && cur.pais != "GT") "GT" else cur.pais
                merged[idx] = cur.copy(verificadoPor = tags, pais = pais)
            } else {
                merged.add(ev)
            }
        }
        return merged.sortedByDescending { it.timestampMs }.take(40)
    }

    private fun fetchText(urlStr: String, accept: String, timeoutMs: Int = 8000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SaludTapachula/${BuildConfig.VERSION_NAME} (Android)")
            setRequestProperty("Accept", accept)
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                ""
            }
        } finally {
            conn.disconnect()
        }
    }

    fun formatearHoraLocal(timestampMs: Long): String {
        val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    private fun cargarConfig(): SismoConfig = SismoConfig(
        notificacionesActivas = prefs.getBoolean(KEY_CFG_ENABLED, true),
        radioKm = prefs.getInt(KEY_CFG_RADIUS, 300),
        magnitudMinima = prefs.getFloat(KEY_CFG_MIN_MAG, 4.0f).toDouble(),
        silencioNocturno = prefs.getBoolean(KEY_CFG_QUIET, false)
    )

    private fun guardarCache(lista: List<SismoEvento>, ts: Long, fuente: String) {
        val arr = JSONArray()
        lista.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("mag", e.magnitud)
                put("lugar", e.lugar)
                put("region", e.region)
                put("pais", e.pais)
                put("ts", e.timestampMs)
                put("prof", e.profundidadKm)
                put("lat", e.latitud)
                put("lon", e.longitud)
                put("dist", e.distanciaTapachulaKm)
                put("fuente", e.fuente)
                put("cod", e.codigoFuente)
                put("ver", JSONArray(e.verificadoPor))
                put("url", e.urlOficial)
            })
        }
        prefs.edit()
            .putString(KEY_CACHE_JSON, arr.toString())
            .putLong(KEY_LAST_UPDATE, ts)
            .putString(KEY_LAST_SOURCE, fuente)
            .apply()
    }

    private fun cargarCache(): List<SismoEvento> {
        val raw = prefs.getString(KEY_CACHE_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val vArr = o.optJSONArray("ver")
                    val vers = buildList {
                        if (vArr != null) {
                            for (j in 0 until vArr.length()) add(vArr.optString(j))
                        }
                    }
                    add(
                        SismoEvento(
                            id = o.optString("id"),
                            magnitud = o.optDouble("mag"),
                            lugar = o.optString("lugar"),
                            region = o.optString("region"),
                            pais = o.optString("pais", "MX"),
                            timestampMs = o.optLong("ts"),
                            profundidadKm = o.optDouble("prof"),
                            latitud = o.optDouble("lat"),
                            longitud = o.optDouble("lon"),
                            distanciaTapachulaKm = o.optDouble("dist"),
                            fuente = o.optString("fuente"),
                            codigoFuente = o.optString("cod"),
                            verificadoPor = vers,
                            urlOficial = o.optString("url")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
