package com.tapachula.salud.data.clima

import android.content.Context
import com.tapachula.salud.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class NivelAlertaClima { NORMAL, PRECAUCION, ALTA }

data class ClimaSaludTapachula(
    val temperaturaC: Double,
    val sensacionTermicaC: Double,
    val humedadPct: Int,
    val indiceUv: Double,
    val precipitacionMm: Double,
    val weatherCode: Int,
    val actualizadoMs: Long
) {
    val nivelAlerta: NivelAlertaClima
        get() = when {
            sensacionTermicaC >= 38.0 || indiceUv >= 10.0 || precipitacionMm >= 8.0 -> NivelAlertaClima.ALTA
            sensacionTermicaC >= 34.0 || indiceUv >= 7.0 || precipitacionMm >= 0.5 -> NivelAlertaClima.PRECAUCION
            else -> NivelAlertaClima.NORMAL
        }

    val alertaCalor: Boolean get() = sensacionTermicaC >= 34.0 || temperaturaC >= 33.0
    val alertaUv: Boolean get() = indiceUv >= 7.0
    val alertaLluviaDengue: Boolean get() = precipitacionMm >= 0.5 || weatherCode in setOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)
}

class ClimaSaludManager(context: Context) {

    companion object {
        private const val OPEN_METEO_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=14.9056&longitude=-92.2636&current=temperature_2m,relative_humidity_2m,apparent_temperature,uv_index,precipitation,weather_code&timezone=America%2FMexico_City"
        private const val PREFS_NAME = "salud_tapachula_clima_prefs"
        private const val KEY_JSON = "clima_last_json"
        private const val CACHE_TTL_MS = 30L * 60L * 1000L
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _clima = MutableStateFlow(cargarCache())
    val clima: StateFlow<ClimaSaludTapachula?> = _clima.asStateFlow()

    suspend fun actualizarSiNecesario(forzar: Boolean = false) = withContext(Dispatchers.IO) {
        val current = _clima.value
        val now = System.currentTimeMillis()
        if (!forzar && current != null && now - current.actualizadoMs < CACHE_TTL_MS) return@withContext

        runCatching {
            val conn = (URL(OPEN_METEO_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "SaludTapachula/${BuildConfig.VERSION_NAME} (Android)")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val cur = JSONObject(raw).optJSONObject("current") ?: return@withContext
                    val parsed = ClimaSaludTapachula(
                        temperaturaC = cur.optDouble("temperature_2m", 28.0),
                        sensacionTermicaC = cur.optDouble("apparent_temperature", 30.0),
                        humedadPct = cur.optInt("relative_humidity_2m", 70),
                        indiceUv = cur.optDouble("uv_index", 0.0),
                        precipitacionMm = cur.optDouble("precipitation", 0.0),
                        weatherCode = cur.optInt("weather_code", 0),
                        actualizadoMs = now
                    )
                    guardarCache(parsed)
                    _clima.value = parsed
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun guardarCache(c: ClimaSaludTapachula) {
        val obj = JSONObject().apply {
            put("t", c.temperaturaC)
            put("st", c.sensacionTermicaC)
            put("h", c.humedadPct)
            put("uv", c.indiceUv)
            put("p", c.precipitacionMm)
            put("wc", c.weatherCode)
            put("ts", c.actualizadoMs)
        }
        prefs.edit().putString(KEY_JSON, obj.toString()).apply()
    }

    private fun cargarCache(): ClimaSaludTapachula? {
        val raw = prefs.getString(KEY_JSON, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            ClimaSaludTapachula(
                temperaturaC = o.optDouble("t"),
                sensacionTermicaC = o.optDouble("st"),
                humedadPct = o.optInt("h"),
                indiceUv = o.optDouble("uv"),
                precipitacionMm = o.optDouble("p"),
                weatherCode = o.optInt("wc"),
                actualizadoMs = o.optLong("ts")
            )
        }.getOrNull()
    }
}
