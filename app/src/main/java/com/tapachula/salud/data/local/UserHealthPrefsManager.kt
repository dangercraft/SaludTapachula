package com.tapachula.salud.data.local

import android.content.Context
import android.net.Uri
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FichaMedicaIce(
    val nombreCompleto: String = "",
    val tipoSangre: String = "",
    val alergias: String = "",
    val padecimientos: String = "",
    val nssOCurp: String = "",
    val contactoNombre: String = "",
    val contactoTelefono: String = ""
) {
    fun estaCompleta(): Boolean =
        nombreCompleto.isNotBlank() || tipoSangre.isNotBlank() || contactoTelefono.isNotBlank()
}

data class MascotaPerfil(
    val id: String,
    val nombre: String,
    val especie: String = "Perro",
    val ultimaVacuna: String = "",
    val ultimaDesparasitacion: String = ""
)

enum class TipoSignoVital(val etiqueta: String, val unidad: String) {
    PRESION("Presión arterial", "mmHg"),
    GLUCOSA("Glucosa", "mg/dL"),
    TEMPERATURA("Temperatura", "°C")
}

enum class SemaforoVital(val etiqueta: String) {
    NORMAL("Normal"),
    PRECAUCION("Precaución"),
    URGENCIA("Acudir a urgencias")
}

data class LecturaVital(
    val id: Long,
    val perfil: String,
    val tipo: TipoSignoVital,
    val valorPrincipal: Double,
    val valorSecundario: Double? = null,
    val contexto: String = "",
    val timestampMs: Long
)

data class RecetaGuardada(
    val id: String,
    val titulo: String,
    val notas: String,
    val rutaArchivo: String,
    val fechaMs: Long
)

class UserHealthPrefsManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "salud_tapachula_user_prefs"
        private const val KEY_FAVORITOS = "centros_favoritos_ids"
        private const val KEY_FICHA_ICE = "ficha_medica_ice_json"
        private const val KEY_FICHAS_MAP = "fichas_medicas_por_perfil_json"
        private const val KEY_PERFILES_LISTA = "perfiles_familiares_json"
        private const val KEY_PERFIL_ACTIVO = "perfil_familiar_activo"
        private const val KEY_MAPA_SOLO_OFFLINE = "mapa_solo_offline"
        private const val KEY_LARGE_TEXT = "modo_letra_grande"
        private const val KEY_IDIOMA = "idioma_codigo"
        private const val KEY_TIENE_MASCOTAS = "tiene_mascotas"
        private const val KEY_MASCOTAS_JSON = "mascotas_json"
        private const val KEY_VITALES_JSON = "signos_vitales_json"
        private const val KEY_RECETAS_JSON = "recetas_guardadas_json"
        private const val KEY_HISTORIAL_BUSQUEDAS = "historial_busquedas_json"
        private const val KEY_MOCHILA_ITEMS = "mochila_emergencia_items_set"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _favoritosIds = MutableStateFlow(cargarFavoritos())
    val favoritosIds: StateFlow<Set<String>> = _favoritosIds.asStateFlow()

    private val _mochilaItemsMarcados = MutableStateFlow(
        prefs.getStringSet(KEY_MOCHILA_ITEMS, emptySet())?.toSet() ?: emptySet()
    )
    val mochilaItemsMarcados: StateFlow<Set<String>> = _mochilaItemsMarcados.asStateFlow()

    fun toggleMochilaItem(itemId: String) {
        val next = _mochilaItemsMarcados.value.toMutableSet()
        if (!next.add(itemId)) next.remove(itemId)
        prefs.edit().putStringSet(KEY_MOCHILA_ITEMS, next).apply()
        _mochilaItemsMarcados.value = next
    }

    private val _perfilesFamiliares = MutableStateFlow(cargarPerfilesFamiliares())
    val perfilesFamiliares: StateFlow<List<String>> = _perfilesFamiliares.asStateFlow()

    private val _perfilActivo = MutableStateFlow(
        prefs.getString(KEY_PERFIL_ACTIVO, "Personal") ?: "Personal"
    )
    val perfilActivo: StateFlow<String> = _perfilActivo.asStateFlow()

    private val _fichasPorPerfil = MutableStateFlow(cargarFichasPorPerfil())
    private val _fichaIce = MutableStateFlow(
        _fichasPorPerfil.value[_perfilActivo.value] ?: FichaMedicaIce()
    )
    val fichaIce: StateFlow<FichaMedicaIce> = _fichaIce.asStateFlow()

    private val _mapaSoloOffline = MutableStateFlow(prefs.getBoolean(KEY_MAPA_SOLO_OFFLINE, false))
    val mapaSoloOffline: StateFlow<Boolean> = _mapaSoloOffline.asStateFlow()

    private val _largeTextMode = MutableStateFlow(prefs.getBoolean(KEY_LARGE_TEXT, false))
    val largeTextMode: StateFlow<Boolean> = _largeTextMode.asStateFlow()

    private val _idiomaCodigo = MutableStateFlow(prefs.getString(KEY_IDIOMA, "es") ?: "es")
    val idiomaCodigo: StateFlow<String> = _idiomaCodigo.asStateFlow()

    private val _tieneMascotas = MutableStateFlow(prefs.getBoolean(KEY_TIENE_MASCOTAS, false))
    val tieneMascotas: StateFlow<Boolean> = _tieneMascotas.asStateFlow()

    private val _mascotas = MutableStateFlow(cargarMascotas())
    val mascotas: StateFlow<List<MascotaPerfil>> = _mascotas.asStateFlow()

    private val _lecturasVitales = MutableStateFlow(cargarVitales())
    val lecturasVitales: StateFlow<List<LecturaVital>> = _lecturasVitales.asStateFlow()

    private val _recetasGuardadas = MutableStateFlow(cargarRecetas())
    val recetasGuardadas: StateFlow<List<RecetaGuardada>> = _recetasGuardadas.asStateFlow()

    private val _historialBusquedas = MutableStateFlow(cargarHistorialBusquedas())
    val historialBusquedas: StateFlow<List<String>> = _historialBusquedas.asStateFlow()

    fun registrarBusquedaReciente(query: String) {
        val limpia = query.trim()
        if (limpia.length < 2) return
        val actual = _historialBusquedas.value
            .filterNot { it.equals(limpia, ignoreCase = true) }
        val nueva = (listOf(limpia) + actual).take(5)
        prefs.edit().putString(KEY_HISTORIAL_BUSQUEDAS, JSONArray(nueva).toString()).apply()
        _historialBusquedas.value = nueva
    }

    fun limpiarHistorialBusquedas() {
        prefs.edit().remove(KEY_HISTORIAL_BUSQUEDAS).apply()
        _historialBusquedas.value = emptyList()
    }

    private fun cargarHistorialBusquedas(): List<String> {
        val raw = prefs.getString(KEY_HISTORIAL_BUSQUEDAS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun toggleIdioma() {
        val next = if (_idiomaCodigo.value == "es") "en" else "es"
        prefs.edit().putString(KEY_IDIOMA, next).apply()
        _idiomaCodigo.value = next
    }

    fun toggleLargeTextMode() {
        val next = !_largeTextMode.value
        prefs.edit().putBoolean(KEY_LARGE_TEXT, next).apply()
        _largeTextMode.value = next
    }

    fun setTieneMascotas(tiene: Boolean) {
        prefs.edit().putBoolean(KEY_TIENE_MASCOTAS, tiene).apply()
        _tieneMascotas.value = tiene
    }

    fun toggleMapaSoloOffline() {
        val next = !_mapaSoloOffline.value
        prefs.edit().putBoolean(KEY_MAPA_SOLO_OFFLINE, next).apply()
        _mapaSoloOffline.value = next
    }

    fun calcularCacheMapaMb(): Double {
        val dir = File(appContext.filesDir, "osmdroid")
        if (!dir.exists()) return 0.0
        val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return bytes / (1024.0 * 1024.0)
    }

    // --- Perfiles Familiares + Ficha ICE ---
    fun seleccionarPerfil(nombre: String) {
        val limpio = nombre.trim().ifBlank { "Personal" }
        prefs.edit().putString(KEY_PERFIL_ACTIVO, limpio).apply()
        _perfilActivo.value = limpio
        _fichaIce.value = _fichasPorPerfil.value[limpio] ?: FichaMedicaIce()
    }

    fun agregarPerfilFamiliar(nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isBlank()) return
        if (_perfilesFamiliares.value.any { it.equals(limpio, ignoreCase = true) }) {
            seleccionarPerfil(_perfilesFamiliares.value.first { it.equals(limpio, ignoreCase = true) })
            return
        }
        val nueva = _perfilesFamiliares.value + limpio
        prefs.edit().putString(KEY_PERFILES_LISTA, JSONArray(nueva).toString()).apply()
        _perfilesFamiliares.value = nueva
        seleccionarPerfil(limpio)
    }

    fun guardarFichaIce(ficha: FichaMedicaIce, perfil: String = _perfilActivo.value) {
        val limpia = ficha.copy(
            nombreCompleto = ficha.nombreCompleto.trim(),
            tipoSangre = ficha.tipoSangre.trim(),
            alergias = ficha.alergias.trim(),
            padecimientos = ficha.padecimientos.trim(),
            nssOCurp = ficha.nssOCurp.trim(),
            contactoNombre = ficha.contactoNombre.trim(),
            contactoTelefono = ficha.contactoTelefono.trim()
        )
        val mapa = _fichasPorPerfil.value.toMutableMap()
        mapa[perfil] = limpia
        val rootObj = JSONObject()
        mapa.forEach { (k, v) -> rootObj.put(k, fichaToJson(v)) }
        prefs.edit().putString(KEY_FICHAS_MAP, rootObj.toString()).apply()
        _fichasPorPerfil.value = mapa
        if (perfil == _perfilActivo.value) {
            _fichaIce.value = limpia
        }
    }

    fun generarTextoCompartibleIce(strings: AppStrings = StringsEs): String {
        val f = _fichaIce.value
        return buildString {
            appendLine(strings.fmt("share_ice_header", strings.perfilNombre(_perfilActivo.value)))
            if (f.nombreCompleto.isNotBlank()) appendLine(strings.fmt("share_patient", f.nombreCompleto))
            if (f.tipoSangre.isNotBlank()) appendLine(strings.fmt("share_blood", f.tipoSangre))
            if (f.alergias.isNotBlank()) appendLine(strings.fmt("share_allergies", f.alergias))
            if (f.padecimientos.isNotBlank()) appendLine(strings.fmt("share_conditions", f.padecimientos))
            if (f.nssOCurp.isNotBlank()) appendLine(strings.fmt("share_nss", f.nssOCurp))
            if (f.contactoNombre.isNotBlank() || f.contactoTelefono.isNotBlank()) {
                append(strings.fmt("share_contact", "${f.contactoNombre} (${f.contactoTelefono})".trim()))
            }
        }.trim()
    }

    // --- Signos Vitales ---
    fun evaluarSemaforo(lectura: LecturaVital): SemaforoVital {
        return when (lectura.tipo) {
            TipoSignoVital.PRESION -> {
                val sis = lectura.valorPrincipal
                val dia = lectura.valorSecundario ?: 80.0
                when {
                    sis >= 180 || dia >= 110 || sis < 85 -> SemaforoVital.URGENCIA
                    sis >= 135 || dia >= 88 || sis < 95 -> SemaforoVital.PRECAUCION
                    else -> SemaforoVital.NORMAL
                }
            }
            TipoSignoVital.GLUCOSA -> {
                val g = lectura.valorPrincipal
                when {
                    g >= 250 || g < 60 -> SemaforoVital.URGENCIA
                    g >= 140 || g < 75 -> SemaforoVital.PRECAUCION
                    else -> SemaforoVital.NORMAL
                }
            }
            TipoSignoVital.TEMPERATURA -> {
                val t = lectura.valorPrincipal
                when {
                    t >= 39.2 || t < 35.0 -> SemaforoVital.URGENCIA
                    t >= 37.6 -> SemaforoVital.PRECAUCION
                    else -> SemaforoVital.NORMAL
                }
            }
        }
    }

    fun agregarLecturaVital(
        tipo: TipoSignoVital,
        valorPrincipal: Double,
        valorSecundario: Double?,
        contexto: String
    ) {
        val nueva = LecturaVital(
            id = System.currentTimeMillis(),
            perfil = _perfilActivo.value,
            tipo = tipo,
            valorPrincipal = valorPrincipal,
            valorSecundario = valorSecundario,
            contexto = contexto.trim(),
            timestampMs = System.currentTimeMillis()
        )
        val lista = (listOf(nueva) + _lecturasVitales.value).take(150)
        persistirVitales(lista)
    }

    fun eliminarLecturaVital(id: Long) {
        persistirVitales(_lecturasVitales.value.filterNot { it.id == id })
    }

    fun generarTextoVitales(strings: AppStrings = StringsEs): String {
        val items = _lecturasVitales.value.take(40)
        if (items.isEmpty()) return strings["share_vitals_empty"]
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", strings.locale)
        return buildString {
            appendLine(strings["share_vitals_header"])
            items.forEach { l ->
                val valorStr = if (l.tipo == TipoSignoVital.PRESION && l.valorSecundario != null) {
                    "${l.valorPrincipal.toInt()}/${l.valorSecundario.toInt()} ${l.tipo.unidad}"
                } else {
                    "${l.valorPrincipal} ${l.tipo.unidad}"
                }
                val sem = strings.semaforoVital(evaluarSemaforo(l))
                appendLine("• ${fmt.format(Date(l.timestampMs))} [${strings.perfilNombre(l.perfil)}] ${strings.tipoSignoVital(l.tipo)}: $valorStr ($sem)")
            }
        }.trim()
    }

    // --- Álbum de Recetas / Carnets ---
    fun guardarRecetaDesdeUri(uri: Uri, titulo: String, notas: String): Boolean {
        return runCatching {
            val dir = File(appContext.filesDir, "recetas").apply { mkdirs() }
            val id = "rec_${System.currentTimeMillis()}"
            val dest = File(dir, "$id.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: return false
            registrarReceta(id, titulo, notas, dest.absolutePath)
            true
        }.getOrDefault(false)
    }

    fun guardarRecetaDesdeArchivo(archivoExistente: File, titulo: String, notas: String) {
        val id = "rec_${System.currentTimeMillis()}"
        registrarReceta(id, titulo, notas, archivoExistente.absolutePath)
    }

    private fun registrarReceta(id: String, titulo: String, notas: String, ruta: String) {
        val nueva = RecetaGuardada(
            id = id,
            titulo = titulo.trim().ifBlank { "Receta médica" },
            notas = notas.trim(),
            rutaArchivo = ruta,
            fechaMs = System.currentTimeMillis()
        )
        persistirRecetas(listOf(nueva) + _recetasGuardadas.value)
    }

    fun eliminarReceta(id: String) {
        val target = _recetasGuardadas.value.find { it.id == id }
        target?.let { runCatching { File(it.rutaArchivo).delete() } }
        persistirRecetas(_recetasGuardadas.value.filterNot { it.id == id })
    }

    // --- Mascotas ---
    fun guardarMascota(nombre: String, especie: String, ultimaVacuna: String, ultimaDesparasitacion: String) {
        val limpia = nombre.trim().ifBlank { "Mi mascota" }
        val nueva = MascotaPerfil(
            id = "pet_${System.currentTimeMillis()}",
            nombre = limpia,
            especie = especie.trim().ifBlank { "Perro" },
            ultimaVacuna = ultimaVacuna.trim(),
            ultimaDesparasitacion = ultimaDesparasitacion.trim()
        )
        persistirMascotas(_mascotas.value + nueva)
    }

    fun eliminarMascota(id: String) {
        persistirMascotas(_mascotas.value.filterNot { it.id == id })
    }

    // --- Favoritos ---
    fun toggleFavorito(centroId: String) {
        val actual = _favoritosIds.value.toMutableSet()
        if (!actual.add(centroId)) actual.remove(centroId)
        prefs.edit().putStringSet(KEY_FAVORITOS, actual).apply()
        _favoritosIds.value = actual
    }

    fun esFavorito(centroId: String): Boolean = _favoritosIds.value.contains(centroId)

    // --- Serialización interna ---
    private fun cargarFavoritos(): Set<String> =
        prefs.getStringSet(KEY_FAVORITOS, emptySet())?.toSet() ?: emptySet()

    private fun cargarPerfilesFamiliares(): List<String> {
        val defaults = listOf("Personal", "Mamá", "Papá")
        val raw = prefs.getString(KEY_PERFILES_LISTA, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i).trim()
                    if (p.isNotBlank()) add(p)
                }
            }.ifEmpty { defaults }
        }.getOrDefault(defaults)
    }

    private fun cargarFichasPorPerfil(): Map<String, FichaMedicaIce> {
        val rawMap = prefs.getString(KEY_FICHAS_MAP, null)
        if (!rawMap.isNullOrBlank()) {
            return runCatching {
                val obj = JSONObject(rawMap)
                buildMap {
                    obj.keys().forEach { key ->
                        put(key, jsonToFicha(obj.getJSONObject(key)))
                    }
                }
            }.getOrDefault(emptyMap())
        }
        // Migración desde v1.4.x
        val legacyRaw = prefs.getString(KEY_FICHA_ICE, null) ?: return emptyMap()
        return runCatching {
            mapOf("Personal" to jsonToFicha(JSONObject(legacyRaw)))
        }.getOrDefault(emptyMap())
    }

    private fun fichaToJson(ficha: FichaMedicaIce) = JSONObject().apply {
        put("nombreCompleto", ficha.nombreCompleto)
        put("tipoSangre", ficha.tipoSangre)
        put("alergias", ficha.alergias)
        put("padecimientos", ficha.padecimientos)
        put("nssOCurp", ficha.nssOCurp)
        put("contactoNombre", ficha.contactoNombre)
        put("contactoTelefono", ficha.contactoTelefono)
    }

    private fun jsonToFicha(json: JSONObject) = FichaMedicaIce(
        nombreCompleto = json.optString("nombreCompleto", ""),
        tipoSangre = json.optString("tipoSangre", ""),
        alergias = json.optString("alergias", ""),
        padecimientos = json.optString("padecimientos", ""),
        nssOCurp = json.optString("nssOCurp", ""),
        contactoNombre = json.optString("contactoNombre", ""),
        contactoTelefono = json.optString("contactoTelefono", "")
    )

    private fun persistirMascotas(lista: List<MascotaPerfil>) {
        val arr = JSONArray()
        lista.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("nombre", m.nombre)
                put("especie", m.especie)
                put("ultimaVacuna", m.ultimaVacuna)
                put("ultimaDesparasitacion", m.ultimaDesparasitacion)
            })
        }
        prefs.edit().putString(KEY_MASCOTAS_JSON, arr.toString()).apply()
        _mascotas.value = lista
    }

    private fun cargarMascotas(): List<MascotaPerfil> {
        val raw = prefs.getString(KEY_MASCOTAS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        MascotaPerfil(
                            id = o.optString("id"),
                            nombre = o.optString("nombre", "Mascota"),
                            especie = o.optString("especie", "Perro"),
                            ultimaVacuna = o.optString("ultimaVacuna", ""),
                            ultimaDesparasitacion = o.optString("ultimaDesparasitacion", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistirVitales(lista: List<LecturaVital>) {
        val arr = JSONArray()
        lista.forEach { l ->
            arr.put(JSONObject().apply {
                put("id", l.id)
                put("perfil", l.perfil)
                put("tipo", l.tipo.name)
                put("valorPrincipal", l.valorPrincipal)
                put("valorSecundario", l.valorSecundario ?: JSONObject.NULL)
                put("contexto", l.contexto)
                put("timestampMs", l.timestampMs)
            })
        }
        prefs.edit().putString(KEY_VITALES_JSON, arr.toString()).apply()
        _lecturasVitales.value = lista
    }

    private fun cargarVitales(): List<LecturaVital> {
        val raw = prefs.getString(KEY_VITALES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val tipo = TipoSignoVital.values().find { it.name == o.optString("tipo") }
                        ?: TipoSignoVital.PRESION
                    val sec = if (o.isNull("valorSecundario")) null else o.optDouble("valorSecundario")
                    add(
                        LecturaVital(
                            id = o.optLong("id"),
                            perfil = o.optString("perfil", "Personal"),
                            tipo = tipo,
                            valorPrincipal = o.optDouble("valorPrincipal"),
                            valorSecundario = sec,
                            contexto = o.optString("contexto", ""),
                            timestampMs = o.optLong("timestampMs")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistirRecetas(lista: List<RecetaGuardada>) {
        val arr = JSONArray()
        lista.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("titulo", r.titulo)
                put("notas", r.notas)
                put("rutaArchivo", r.rutaArchivo)
                put("fechaMs", r.fechaMs)
            })
        }
        prefs.edit().putString(KEY_RECETAS_JSON, arr.toString()).apply()
        _recetasGuardadas.value = lista
    }

    fun obtenerFichaDePerfil(perfil: String): FichaMedicaIce =
        _fichasPorPerfil.value[perfil] ?: FichaMedicaIce()

    fun exportarPreferenciasJson(): JSONObject = JSONObject().apply {
        put("favoritos", JSONArray(_favoritosIds.value.toList()))
        put("perfiles", prefs.getString(KEY_PERFILES_LISTA, "[\"Personal\",\"Mamá\",\"Papá\"]"))
        put("perfilActivo", _perfilActivo.value)
        put("fichasMap", prefs.getString(KEY_FICHAS_MAP, "{}"))
        put("mascotas", prefs.getString(KEY_MASCOTAS_JSON, "[]"))
        put("vitales", prefs.getString(KEY_VITALES_JSON, "[]"))
        put("mapaSoloOffline", _mapaSoloOffline.value)
        put("largeTextMode", _largeTextMode.value)
        put("tieneMascotas", _tieneMascotas.value)
    }

    fun importarPreferenciasJson(obj: JSONObject) {
        val editor = prefs.edit()
        obj.optJSONArray("favoritos")?.let { arr ->
            val set = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { set.add(it) }
            }
            editor.putStringSet(KEY_FAVORITOS, set)
        }
        obj.optString("perfiles", "").takeIf { it.startsWith("[") }?.let { editor.putString(KEY_PERFILES_LISTA, it) }
        obj.optString("perfilActivo", "").takeIf { it.isNotBlank() }?.let { editor.putString(KEY_PERFIL_ACTIVO, it) }
        obj.optString("fichasMap", "").takeIf { it.startsWith("{") }?.let { editor.putString(KEY_FICHAS_MAP, it) }
        obj.optString("mascotas", "").takeIf { it.startsWith("[") }?.let { editor.putString(KEY_MASCOTAS_JSON, it) }
        obj.optString("vitales", "").takeIf { it.startsWith("[") }?.let { editor.putString(KEY_VITALES_JSON, it) }
        if (obj.has("mapaSoloOffline")) editor.putBoolean(KEY_MAPA_SOLO_OFFLINE, obj.optBoolean("mapaSoloOffline"))
        if (obj.has("largeTextMode")) editor.putBoolean(KEY_LARGE_TEXT, obj.optBoolean("largeTextMode"))
        if (obj.has("tieneMascotas")) editor.putBoolean(KEY_TIENE_MASCOTAS, obj.optBoolean("tieneMascotas"))
        editor.apply()

        _favoritosIds.value = cargarFavoritos()
        _perfilesFamiliares.value = cargarPerfilesFamiliares()
        _perfilActivo.value = prefs.getString(KEY_PERFIL_ACTIVO, "Personal") ?: "Personal"
        _fichasPorPerfil.value = cargarFichasPorPerfil()
        _fichaIce.value = _fichasPorPerfil.value[_perfilActivo.value] ?: FichaMedicaIce()
        _mascotas.value = cargarMascotas()
        _lecturasVitales.value = cargarVitales()
        _mapaSoloOffline.value = prefs.getBoolean(KEY_MAPA_SOLO_OFFLINE, false)
        _largeTextMode.value = prefs.getBoolean(KEY_LARGE_TEXT, false)
        _tieneMascotas.value = prefs.getBoolean(KEY_TIENE_MASCOTAS, false)
    }

    private fun cargarRecetas(): List<RecetaGuardada> {
        val raw = prefs.getString(KEY_RECETAS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ruta = o.optString("rutaArchivo")
                    if (ruta.isNotBlank() && File(ruta).exists()) {
                        add(
                            RecetaGuardada(
                                id = o.optString("id"),
                                titulo = o.optString("titulo", "Receta médica"),
                                notas = o.optString("notas", ""),
                                rutaArchivo = ruta,
                                fechaMs = o.optLong("fechaMs")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
