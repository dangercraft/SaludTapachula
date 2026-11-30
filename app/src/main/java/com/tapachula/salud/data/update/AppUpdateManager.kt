package com.tapachula.salud.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.tapachula.salud.BuildConfig
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.domain.model.CentroSalud
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AvisoCampana(
    val id: String,
    val titulo: String,
    val detalle: String,
    val vigencia: String
)

data class RemoteManifest(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val catalogRevision: Int,
    val changelog: String,
    val publishedAt: String,
    val apkUrl: String?,
    val extraCentros: List<CentroSalud>,
    val avisos: List<AvisoCampana> = emptyList()
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val isDownloadingApk: Boolean = false,
    val downloadProgress: Int = 0,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val appliedCatalogRevision: Int = AppUpdateManager.BASE_CATALOG_REVISION,
    val appliedExtraCount: Int = 0,
    val activeAvisos: List<AvisoCampana> = emptyList(),
    val lastCheckAt: String? = null,
    val manifestUrl: String = AppUpdateManager.DEFAULT_MANIFEST_URL,
    val latestManifest: RemoteManifest? = null,
    val hasApkUpdate: Boolean = false,
    val hasCatalogUpdate: Boolean = false,
    val downloadedApkPath: String? = null,
    val statusKey: String = "ota_idle",
    val statusArgs: List<String> = emptyList(),
    val statusMessage: String = "",
    val errorMessage: String? = null
)

class AppUpdateManager(
    context: Context,
    private val repository: SaludTapachulaRepository,
    private val stringsProvider: () -> AppStrings = { StringsEs }
) {
    companion object {
        const val DEFAULT_MANIFEST_URL = "https://textdb.dev/api/data/salud_tapachula_ota_v1"
        const val BASE_CATALOG_REVISION = 1
        private const val PREFS_NAME = "salud_tapachula_ota_prefs"
        private const val KEY_MANIFEST_URL = "manifest_url"
        private const val KEY_CATALOG_REV = "catalog_revision"
        private const val KEY_EXTRA_CENTROS_JSON = "extra_centros_json"
        private const val KEY_AVISOS_JSON = "avisos_json"
        private const val KEY_LAST_CHECK = "last_check_at"
        private const val KEY_LAST_AUTO_CHECK_MS = "last_auto_check_ms"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    init {
        cargarEstadoGuardado()
    }

    private fun cargarEstadoGuardado() {
        val savedUrl = prefs.getString(KEY_MANIFEST_URL, DEFAULT_MANIFEST_URL)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_MANIFEST_URL
        val savedRevision = prefs.getInt(KEY_CATALOG_REV, BASE_CATALOG_REVISION)
        val savedCentrosJson = prefs.getString(KEY_EXTRA_CENTROS_JSON, null)
        val savedAvisosJson = prefs.getString(KEY_AVISOS_JSON, null)
        val lastCheck = prefs.getString(KEY_LAST_CHECK, null)

        val extraCentros = if (!savedCentrosJson.isNullOrBlank()) {
            runCatching { parseCentrosJsonArray(JSONArray(savedCentrosJson)) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val avisosGuardados = if (!savedAvisosJson.isNullOrBlank()) {
            runCatching { parseAvisosJsonArray(JSONArray(savedAvisosJson)) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        if (extraCentros.isNotEmpty()) {
            repository.aplicarCentrosOta(extraCentros)
        }

        _uiState.update {
            it.copy(
                manifestUrl = savedUrl,
                appliedCatalogRevision = savedRevision,
                appliedExtraCount = extraCentros.size,
                activeAvisos = avisosGuardados,
                lastCheckAt = lastCheck
            )
        }
    }

    fun actualizarManifestUrl(nuevaUrl: String) {
        val limpia = nuevaUrl.trim().ifBlank { DEFAULT_MANIFEST_URL }
        prefs.edit().putString(KEY_MANIFEST_URL, limpia).apply()
        _uiState.update {
            it.copy(
                manifestUrl = limpia,
                errorMessage = null,
                statusKey = "ota_url_saved",
                statusArgs = emptyList(),
                statusMessage = ""
            )
        }
    }

    fun restaurarUrlOficial() {
        actualizarManifestUrl(DEFAULT_MANIFEST_URL)
    }

    /** Comprueba actualizaciones OTA en segundo plano al abrir la app si ya pasó el intervalo (12 h). */
    fun verificarSiTocaAutoChequeo(intervaloHoras: Long = 12L) {
        val ahora = System.currentTimeMillis()
        val ultimo = prefs.getLong(KEY_LAST_AUTO_CHECK_MS, 0L)
        if (ahora - ultimo < intervaloHoras * 3600_000L) return
        prefs.edit().putLong(KEY_LAST_AUTO_CHECK_MS, ahora).apply()
        buscarActualizaciones(autoAplicarCatalogo = true)
    }

    fun buscarActualizaciones(autoAplicarCatalogo: Boolean = true) {
        if (_uiState.value.isChecking || _uiState.value.isDownloadingApk) return

        val urlObjetivo = _uiState.value.manifestUrl
        _uiState.update {
            it.copy(
                isChecking = true,
                errorMessage = null,
                statusKey = "ota_checking",
                statusArgs = emptyList(),
                statusMessage = ""
            )
        }

        scope.launch {
            runCatching {
                val rawJson = fetchTextWithRedirects(urlObjetivo)
                if (rawJson.isBlank()) {
                    throw IllegalStateException(stringsProvider()["ota_empty_resp"])
                }
                val json = JSONObject(rawJson)
                parseManifest(json)
            }.onSuccess { manifest ->
                val ahora = SimpleDateFormat("dd/MM/yyyy HH:mm", stringsProvider().locale).format(Date())
                val revActual = _uiState.value.appliedCatalogRevision
                val hayApkNueva = manifest.latestVersionCode > BuildConfig.VERSION_CODE &&
                        !manifest.apkUrl.isNullOrBlank()
                val hayCatalogoNuevo = manifest.catalogRevision > revActual

                var nuevaRevAplicada = revActual
                var nuevosExtrasAplicados = _uiState.value.appliedExtraCount

                if (autoAplicarCatalogo && (hayCatalogoNuevo || manifest.extraCentros.isNotEmpty() || manifest.avisos.isNotEmpty())) {
                    repository.aplicarCentrosOta(manifest.extraCentros)
                    nuevaRevAplicada = maxOf(revActual, manifest.catalogRevision)
                    nuevosExtrasAplicados = manifest.extraCentros.size
                    prefs.edit()
                        .putInt(KEY_CATALOG_REV, nuevaRevAplicada)
                        .putString(KEY_EXTRA_CENTROS_JSON, centrosToJsonArray(manifest.extraCentros).toString())
                        .putString(KEY_AVISOS_JSON, avisosToJsonArray(manifest.avisos).toString())
                        .apply()
                } else if (autoAplicarCatalogo) {
                    prefs.edit()
                        .putString(KEY_AVISOS_JSON, avisosToJsonArray(manifest.avisos).toString())
                        .apply()
                }

                prefs.edit().putString(KEY_LAST_CHECK, ahora).apply()

                val (sKey, sArgs) = when {
                    hayApkNueva && hayCatalogoNuevo -> "ota_upd_both" to listOf("$nuevaRevAplicada", manifest.latestVersionName)
                    hayCatalogoNuevo -> "ota_upd_cat" to listOf("$nuevaRevAplicada")
                    hayApkNueva -> "ota_upd_apk" to listOf(manifest.latestVersionName)
                    else -> "ota_up_to_date" to listOf(BuildConfig.VERSION_NAME, "$nuevaRevAplicada")
                }

                _uiState.update {
                    it.copy(
                        isChecking = false,
                        latestManifest = manifest,
                        appliedCatalogRevision = nuevaRevAplicada,
                        appliedExtraCount = nuevosExtrasAplicados,
                        activeAvisos = manifest.avisos,
                        lastCheckAt = ahora,
                        hasApkUpdate = hayApkNueva,
                        hasCatalogUpdate = false,
                        statusKey = sKey,
                        statusArgs = sArgs,
                        statusMessage = "",
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        errorMessage = error.localizedMessage ?: stringsProvider()["ota_err_conn"],
                        statusKey = "ota_err_conn",
                        statusArgs = emptyList(),
                        statusMessage = ""
                    )
                }
            }
        }
    }

    fun descargarEInstalarApk() {
        val manifest = _uiState.value.latestManifest ?: return
        val apkUrl = manifest.apkUrl?.takeIf { it.isNotBlank() } ?: return
        if (_uiState.value.isDownloadingApk) return

        _uiState.update {
            it.copy(
                isDownloadingApk = true,
                downloadProgress = 0,
                errorMessage = null,
                statusKey = "ota_downloading",
                statusArgs = listOf(manifest.latestVersionName),
                statusMessage = ""
            )
        }

        scope.launch {
            runCatching {
                val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { it.delete() }
                val destino = File(updatesDir, "SaludTapachula_v${manifest.latestVersionName}.apk")
                downloadFileWithProgress(apkUrl, destino) { porcentaje ->
                    _uiState.update { it.copy(downloadProgress = porcentaje) }
                }
                destino
            }.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        isDownloadingApk = false,
                        downloadProgress = 100,
                        downloadedApkPath = apkFile.absolutePath,
                        statusKey = "ota_download_done",
                        statusArgs = emptyList(),
                        statusMessage = "",
                        errorMessage = null
                    )
                }
                abrirInstaladorApk(apkFile)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isDownloadingApk = false,
                        errorMessage = error.localizedMessage ?: stringsProvider()["ota_download_fail"],
                        statusKey = "ota_download_fail",
                        statusArgs = emptyList(),
                        statusMessage = ""
                    )
                }
            }
        }
    }

    fun reabrirInstaladorDescargado() {
        val path = _uiState.value.downloadedApkPath ?: return
        val file = File(path)
        if (file.exists()) {
            abrirInstaladorApk(file)
        }
    }

    fun abrirInstaladorApk(apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !appContext.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(permIntent)
            _uiState.update {
                it.copy(
                    statusKey = "ota_perm_install",
                    statusArgs = emptyList(),
                    statusMessage = ""
                )
            }
            return
        }

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        appContext.startActivity(installIntent)
    }

    private fun fetchTextWithRedirects(urlString: String): String {
        var currentUrl = urlString
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SaludTapachula/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Accept", "application/json, text/plain, */*")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirección sin destino (HTTP $code)")
                    currentUrl = loc
                } else if (code in 200..299) {
                    return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    throw IllegalStateException("Servidor respondió HTTP $code")
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Demasiadas redirecciones al consultar actualizaciones.")
    }

    private fun downloadFileWithProgress(
        urlString: String,
        destino: File,
        onProgress: (Int) -> Unit
    ) {
        var currentUrl = urlString
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SaludTapachula/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirección inválida al descargar APK")
                    currentUrl = loc
                    return@repeat
                }
                if (code !in 200..299) {
                    throw IllegalStateException("Error HTTP $code al descargar APK")
                }

                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                val buffer = ByteArray(8 * 1024)
                conn.inputStream.use { input ->
                    FileOutputStream(destino).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                                onProgress(pct)
                            }
                        }
                    }
                }
                onProgress(100)
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Demasiadas redirecciones al descargar el APK.")
    }

    private fun parseManifest(json: JSONObject): RemoteManifest {
        val versionCode = json.optInt("versionCode", BuildConfig.VERSION_CODE)
        val versionName = json.optString("versionName", BuildConfig.VERSION_NAME)
            .ifBlank { BuildConfig.VERSION_NAME }
        val catalogRev = json.optInt("catalogRevision", BASE_CATALOG_REVISION)
        val changelog = json.optString("changelog", "Sin notas de versión adicionales.")
        val publishedAt = json.optString("publishedAt", "")
        val apkUrl = json.optString("apkUrl", "").takeIf { it.isNotBlank() && it != "null" }
        val extraCentros = json.optJSONArray("extraCentros")?.let { parseCentrosJsonArray(it) }
            ?: emptyList()
        val avisos = json.optJSONArray("avisos")?.let { parseAvisosJsonArray(it) }
            ?: emptyList()

        return RemoteManifest(
            latestVersionCode = versionCode,
            latestVersionName = versionName,
            catalogRevision = catalogRev,
            changelog = changelog,
            publishedAt = publishedAt,
            apkUrl = apkUrl,
            extraCentros = extraCentros,
            avisos = avisos
        )
    }

    private fun parseAvisosJsonArray(array: JSONArray): List<AvisoCampana> {
        val list = mutableListOf<AvisoCampana>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val titulo = obj.optString("titulo").trim()
            val detalle = obj.optString("detalle").trim()
            if (titulo.isBlank() || detalle.isBlank()) continue
            list.add(
                AvisoCampana(
                    id = obj.optString("id", "aviso_$i"),
                    titulo = titulo,
                    detalle = detalle,
                    vigencia = obj.optString("vigencia", "Tapachula")
                )
            )
        }
        return list
    }

    private fun avisosToJsonArray(avisos: List<AvisoCampana>): JSONArray {
        val array = JSONArray()
        avisos.forEach { a ->
            array.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("titulo", a.titulo)
                    put("detalle", a.detalle)
                    put("vigencia", a.vigencia)
                }
            )
        }
        return array
    }

    private fun parseCentrosJsonArray(array: JSONArray): List<CentroSalud> {
        val list = mutableListOf<CentroSalud>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val nombre = obj.optString("nombre").trim()
            if (id.isBlank() || nombre.isBlank()) continue

            val tipoStr = obj.optString("tipo", TipoCentro.CLINICA_PRIVADA.name)
            val tipo = TipoCentro.values().find { it.name == tipoStr } ?: TipoCentro.CLINICA_PRIVADA

            val serviciosArr = obj.optJSONArray("servicios")
            val servicios = mutableListOf<String>()
            if (serviciosArr != null) {
                for (j in 0 until serviciosArr.length()) {
                    val s = serviciosArr.optString(j).trim()
                    if (s.isNotBlank()) servicios.add(s)
                }
            }

            list.add(
                CentroSalud(
                    id = id,
                    nombre = nombre,
                    tipo = tipo,
                    direccion = obj.optString("direccion", "Tapachula, Chiapas"),
                    localidad = obj.optString("localidad", "Tapachula"),
                    telefono = obj.optString("telefono", "911"),
                    telefonoAlternativo = obj.optString("telefonoAlternativo", "")
                        .takeIf { it.isNotBlank() && it != "null" },
                    horario = obj.optString("horario", "Consultar horario por teléfono"),
                    servicios = servicios.ifEmpty { listOf("Atención Médica") },
                    latitud = obj.optDouble("latitud", 14.9056),
                    longitud = obj.optDouble("longitud", -92.2636),
                    esUrgencias24h = obj.optBoolean("esUrgencias24h", false),
                    enlaceCitasWeb = obj.optString("enlaceCitasWeb", "")
                        .takeIf { it.isNotBlank() && it != "null" }
                )
            )
        }
        return list
    }

    private fun centrosToJsonArray(centros: List<CentroSalud>): JSONArray {
        val array = JSONArray()
        centros.forEach { c ->
            val obj = JSONObject().apply {
                put("id", c.id)
                put("nombre", c.nombre)
                put("tipo", c.tipo.name)
                put("direccion", c.direccion)
                put("localidad", c.localidad)
                put("telefono", c.telefono)
                put("telefonoAlternativo", c.telefonoAlternativo)
                put("horario", c.horario)
                put("servicios", JSONArray(c.servicios))
                put("latitud", c.latitud)
                put("longitud", c.longitud)
                put("esUrgencias24h", c.esUrgencias24h)
                put("enlaceCitasWeb", c.enlaceCitasWeb)
            }
            array.put(obj)
        }
        return array
    }
}
