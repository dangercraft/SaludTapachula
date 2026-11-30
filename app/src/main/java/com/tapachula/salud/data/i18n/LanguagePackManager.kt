package com.tapachula.salud.data.i18n

import android.content.Context
import com.tapachula.salud.BuildConfig
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import com.tapachula.salud.widget.SaludWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.coroutineContext

data class LanguageDownloadState(
    val isDownloading: Boolean = false,
    val targetLanguage: WorldLanguage? = null,
    val progress: Int = 0,
    val errorMessage: String? = null
)

class LanguagePackManager(
    context: Context,
    private val repository: SaludTapachulaRepository
) {
    companion object {
        private const val PREFS_NAME = "salud_tapachula_lang_prefs"
        private const val KEY_ACTIVE_LANG = "active_language_code"
        private const val KEY_ONBOARDING_DONE = "language_onboarding_done_v1"
        private const val CDN_BASE_URL =
            "https://raw.githubusercontent.com/dangercraft/SaludTapachula/main/lang_packs"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val packsDir = File(appContext.filesDir, "lang_packs").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeDownloadJob: Job? = null

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_DONE, false))
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _downloadedPackCodes = MutableStateFlow(scanDownloadedPacks())
    val downloadedPackCodes: StateFlow<Set<String>> = _downloadedPackCodes.asStateFlow()

    private val _activeLanguageCode = MutableStateFlow(loadInitialLanguageCode())
    val activeLanguageCode: StateFlow<String> = _activeLanguageCode.asStateFlow()

    private val _activeStrings = MutableStateFlow(loadAppStringsForCode(_activeLanguageCode.value))
    val activeStrings: StateFlow<AppStrings> = _activeStrings.asStateFlow()

    private val _downloadState = MutableStateFlow(LanguageDownloadState())
    val downloadState: StateFlow<LanguageDownloadState> = _downloadState.asStateFlow()

    val currentStrings: AppStrings
        get() = _activeStrings.value

    private fun loadInitialLanguageCode(): String {
        val saved = prefs.getString(KEY_ACTIVE_LANG, "es") ?: "es"
        if (saved == "es") return "es"
        return if (isPackDownloaded(saved)) saved else "es"
    }

    private fun packFile(code: String): File {
        val safe = code.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(packsDir, "$safe.json")
    }

    private fun scanDownloadedPacks(): Set<String> {
        val files = packsDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptySet()
        return files.mapNotNull { file ->
            runCatching {
                val obj = JSONObject(file.readText(Charsets.UTF_8))
                val schema = obj.optInt("schemaVersion", 0)
                val code = obj.optString("code", file.nameWithoutExtension)
                val map = obj.optJSONObject("strings")
                if (schema >= AppStrings.PACK_SCHEMA_VERSION && map != null && map.length() > 50) {
                    code
                } else {
                    null
                }
            }.getOrNull()
        }.toSet()
    }

    fun isPackDownloaded(code: String): Boolean {
        if (code == "es") return true
        val file = packFile(code)
        if (!file.exists()) return false
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val schema = obj.optInt("schemaVersion", 0)
            val map = obj.optJSONObject("strings")
            schema >= AppStrings.PACK_SCHEMA_VERSION && map != null && map.length() > 50
        }.getOrDefault(false)
    }

    fun getPackSizeKb(code: String): Int {
        if (code == "es") return 0
        val file = packFile(code)
        if (!file.exists()) return 0
        return ((file.length() + 1023L) / 1024L).toInt().coerceAtLeast(1)
    }

    fun getTotalDownloadedKb(): Int {
        val files = packsDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return 0
        val bytes = files.sumOf { it.length() }
        return if (bytes == 0L) 0 else ((bytes + 1023L) / 1024L).toInt().coerceAtLeast(1)
    }

    private fun loadAppStringsForCode(code: String): AppStrings {
        if (code == "es") return StringsEs
        val lang = LanguageCatalog.findByCode(code)
        val file = packFile(code)
        if (!file.exists()) return StringsEs
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val strObj = obj.getJSONObject("strings")
            val map = HashMap<String, String>(strObj.length() + 16)
            val keys = strObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = strObj.optString(k, "")
            }
            AppStrings(
                languageCode = lang.code,
                languageNativeName = lang.nativeName,
                isRtl = lang.isRtl,
                translations = map
            )
        }.getOrDefault(StringsEs)
    }

    fun activateLanguageIfAvailable(code: String, markOnboardingDone: Boolean = true): Boolean {
        if (code != "es" && !isPackDownloaded(code)) return false
        val appStrings = loadAppStringsForCode(code)
        prefs.edit().apply {
            putString(KEY_ACTIVE_LANG, code)
            if (markOnboardingDone) putBoolean(KEY_ONBOARDING_DONE, true)
            apply()
        }
        _activeLanguageCode.value = code
        _activeStrings.value = appStrings
        if (markOnboardingDone) {
            _onboardingCompleted.value = true
        }
        runCatching { SaludWidgetProvider.actualizarTodos(appContext) }
        return true
    }

    fun deleteDownloadedPack(code: String) {
        if (code == "es") return
        runCatching { packFile(code).delete() }
        _downloadedPackCodes.value = scanDownloadedPacks()
        if (_activeLanguageCode.value.equals(code, ignoreCase = true)) {
            activateLanguageIfAvailable("es", markOnboardingDone = _onboardingCompleted.value)
        }
    }

    fun clearDownloadError() {
        _downloadState.update { it.copy(errorMessage = null) }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        _downloadState.value = LanguageDownloadState()
    }

    /**
     * Descarga bajo demanda el paquete de idioma elegido (primero desde el CDN ligero de GitHub
     * si existe paquete curado, o traduciendo dinámicamente por lotes para cualquier idioma del mundo),
     * lo guarda localmente para uso 100% offline y cambia toda la app de inmediato.
     */
    fun downloadAndActivateLanguage(
        lang: WorldLanguage,
        forceRedownload: Boolean = false,
        markOnboardingDone: Boolean = true,
        onComplete: () -> Unit = {}
    ) {
        if (lang.code == "es") {
            activateLanguageIfAvailable("es", markOnboardingDone)
            onComplete()
            return
        }
        if (!forceRedownload && isPackDownloaded(lang.code)) {
            activateLanguageIfAvailable(lang.code, markOnboardingDone)
            onComplete()
            return
        }

        activeDownloadJob?.cancel()
        _downloadState.value = LanguageDownloadState(
            isDownloading = true,
            targetLanguage = lang,
            progress = 5,
            errorMessage = null
        )

        activeDownloadJob = scope.launch {
            runCatching {
                val allEntries = AppStrings.collectAllTranslatableEntries(repository)
                var translatedMap: MutableMap<String, String>? = null
                var sourceTag = "live_translate"

                // 1) Intentar paquete curado pre-construido desde GitHub CDN (~0.5 s, 1 sola petición)
                if (lang.hasCuratedPack) {
                    _downloadState.update { it.copy(progress = 25) }
                    val cdnMap = runCatching { fetchCuratedPackFromCdn(lang.code) }.getOrNull()
                    if (cdnMap != null && cdnMap.size >= 150) {
                        translatedMap = cdnMap.toMutableMap()
                        sourceTag = "github_cdn"
                        // Traducir únicamente claves nuevas que pudieran faltar respecto al catálogo actual
                        val missing = allEntries.filterKeys { !translatedMap!!.containsKey(it) }
                        if (missing.isNotEmpty()) {
                            val patched = translateEntriesInBatches(missing, lang.code, 60, 95)
                            translatedMap.putAll(patched)
                        }
                        _downloadState.update { it.copy(progress = 98) }
                    }
                }

                // 2) Traducción universal bajo demanda para cualquier idioma del mundo
                if (translatedMap == null) {
                    translatedMap = translateEntriesInBatches(allEntries, lang.code, 8, 96).toMutableMap()
                }

                if (translatedMap.size < 50) {
                    throw IllegalStateException("El paquete descargado está incompleto.")
                }

                savePackToDisk(lang, translatedMap, sourceTag)
                val updatedCodes = scanDownloadedPacks()
                val loadedStrings = loadAppStringsForCode(lang.code)

                prefs.edit().apply {
                    putString(KEY_ACTIVE_LANG, lang.code)
                    if (markOnboardingDone) putBoolean(KEY_ONBOARDING_DONE, true)
                    apply()
                }

                _downloadedPackCodes.value = updatedCodes
                _activeLanguageCode.value = lang.code
                _activeStrings.value = loadedStrings
                if (markOnboardingDone) {
                    _onboardingCompleted.value = true
                }
                _downloadState.value = LanguageDownloadState(
                    isDownloading = false,
                    targetLanguage = lang,
                    progress = 100,
                    errorMessage = null
                )
                runCatching { SaludWidgetProvider.actualizarTodos(appContext) }
            }.onSuccess {
                withContext(Dispatchers.Main) {
                    onComplete()
                }
            }.onFailure { err ->
                if (coroutineContext.isActive) {
                    _downloadState.update {
                        it.copy(
                            isDownloading = false,
                            progress = 0,
                            errorMessage = err.localizedMessage
                                ?: currentStrings["lang_error_no_net"]
                        )
                    }
                }
            }
        }
    }

    private fun fetchCuratedPackFromCdn(code: String): Map<String, String>? {
        val conn = (URL("$CDN_BASE_URL/$code.json").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SaludTapachula/${BuildConfig.VERSION_NAME}")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val obj = JSONObject(raw)
            if (obj.optInt("schemaVersion", 0) < AppStrings.PACK_SCHEMA_VERSION) return null
            val strObj = obj.optJSONObject("strings") ?: return null
            val result = HashMap<String, String>(strObj.length() + 16)
            val keys = strObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = strObj.optString(k, "")
                if (v.isNotBlank()) result[k] = v
            }
            return result
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun translateEntriesInBatches(
        entries: Map<String, String>,
        targetCode: String,
        startProgress: Int,
        endProgress: Int
    ): Map<String, String> {
        val list = entries.entries.map { it.key to it.value }
        val batches = mutableListOf<List<Pair<String, String>>>()
        var current = mutableListOf<Pair<String, String>>()
        var currentLen = 0

        for (pair in list) {
            val cleanLen = pair.second.length + 2
            if (current.isNotEmpty() && (current.size >= 36 || currentLen + cleanLen > 3400)) {
                batches.add(current)
                current = mutableListOf()
                currentLen = 0
            }
            current.add(pair)
            currentLen += cleanLen
        }
        if (current.isNotEmpty()) batches.add(current)

        val result = HashMap<String, String>(entries.size + 16)
        val totalBatches = batches.size.coerceAtLeast(1)

        batches.forEachIndexed { idx, batch ->
            if (!coroutineContext.isActive) return result
            if (idx > 0) delay(150)
            val translatedBatch = translateBatchAligned(batch, targetCode)
            result.putAll(translatedBatch)
            val pct = startProgress + (((idx + 1) * (endProgress - startProgress)) / totalBatches)
            _downloadState.update { it.copy(progress = pct.coerceIn(startProgress, endProgress)) }
        }
        return result
    }

    private fun translateBatchAligned(
        batch: List<Pair<String, String>>,
        targetCode: String
    ): Map<String, String> {
        if (batch.isEmpty()) return emptyMap()

        // Escapa saltos internos y protege marcadores {0}, {1}, {2}
        val escapedLines = batch.map { (_, text) ->
            text.replace("\r\n", "\n")
                .replace("\n", " ⏎ ")
                .replace("{0}", "⟦0⟧")
                .replace("{1}", "⟦1⟧")
                .replace("{2}", "⟦2⟧")
        }

        val translatedBlock = callTranslateEndpoint(escapedLines.joinToString("\n"), targetCode)
        val outLines = translatedBlock.split("\n")

        if (outLines.size == batch.size) {
            val map = HashMap<String, String>(batch.size)
            for (i in batch.indices) {
                val cleaned = restorePlaceholders(outLines[i].trim(), batch[i].second)
                map[batch[i].first] = cleaned
            }
            return map
        }

        // Si el motor alteró la cantidad de líneas, divide en dos mitades recursivamente para garantizar alineación 1:1
        if (batch.size == 1) {
            return mapOf(batch[0].first to restorePlaceholders(translatedBlock.trim(), batch[0].second))
        }
        val mid = batch.size / 2
        val left = translateBatchAligned(batch.subList(0, mid), targetCode)
        val right = translateBatchAligned(batch.subList(mid, batch.size), targetCode)
        return left + right
    }

    private fun restorePlaceholders(translated: String, original: String): String {
        var out = translated
            .replace(" ⏎ ", "\n")
            .replace("⏎", "\n")
            .replace(Regex("⟦\\s*0\\s*⟧"), "{0}")
            .replace(Regex("⟦\\s*1\\s*⟧"), "{1}")
            .replace(Regex("⟦\\s*2\\s*⟧"), "{2}")
            .replace(Regex("\\{\\s*0\\s*\\}"), "{0}")
            .replace(Regex("\\{\\s*1\\s*\\}"), "{1}")
            .replace(Regex("\\{\\s*2\\s*\\}"), "{2}")
            .trim()
        // Verificar que si el original tenía {0}, {1}, {2} no se haya perdido ninguno
        for (ph in listOf("{0}", "{1}", "{2}")) {
            if (original.contains(ph) && !out.contains(ph)) {
                return original
            }
        }
        return out.ifBlank { original }
    }

    private fun callTranslateEndpoint(text: String, targetCode: String): String {
        val urlStr =
            "https://translate.googleapis.com/translate_a/single?client=gtx&sl=es&tl=${
                URLEncoder.encode(targetCode, "UTF-8")
            }&dt=t"
        val body = "q=${URLEncoder.encode(text, "UTF-8")}".toByteArray(Charsets.UTF_8)

        var lastError: Throwable? = null
        repeat(2) { attempt ->
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 20_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
            }
            try {
                conn.outputStream.use { it.write(body) }
                val code = conn.responseCode
                if (code in 200..299) {
                    val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val root = JSONArray(raw)
                    val segments = root.getJSONArray(0)
                    val sb = StringBuilder()
                    for (i in 0 until segments.length()) {
                        val seg = segments.optJSONArray(i) ?: continue
                        val piece = seg.optString(0, "")
                        if (piece != "null") sb.append(piece)
                    }
                    return sb.toString()
                } else {
                    lastError = IllegalStateException("HTTP $code")
                }
            } catch (e: Throwable) {
                lastError = e
            } finally {
                conn.disconnect()
            }
            if (attempt == 0) Thread.sleep(400)
        }
        throw lastError ?: IllegalStateException("Error de red al descargar idioma.")
    }

    private fun savePackToDisk(lang: WorldLanguage, map: Map<String, String>, sourceTag: String) {
        val root = JSONObject().apply {
            put("schemaVersion", AppStrings.PACK_SCHEMA_VERSION)
            put("code", lang.code)
            put("nativeName", lang.nativeName)
            put("source", sourceTag)
            put("updatedAtMs", System.currentTimeMillis())
            val strObj = JSONObject()
            map.forEach { (k, v) -> strObj.put(k, v) }
            put("strings", strObj)
        }
        val target = packFile(lang.code)
        val tmp = File(packsDir, "${target.name}.tmp")
        tmp.writeText(root.toString(), Charsets.UTF_8)
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            target.writeText(root.toString(), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
