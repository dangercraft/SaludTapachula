package com.tapachula.salud.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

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

class UserHealthPrefsManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "salud_tapachula_user_prefs"
        private const val KEY_FAVORITOS = "centros_favoritos_ids"
        private const val KEY_FICHA_ICE = "ficha_medica_ice_json"
        private const val KEY_MAPA_SOLO_OFFLINE = "mapa_solo_offline"
        private const val KEY_LARGE_TEXT = "modo_letra_grande"
        private const val KEY_TIENE_MASCOTAS = "tiene_mascotas"
        private const val KEY_MASCOTAS_JSON = "mascotas_json"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _favoritosIds = MutableStateFlow(cargarFavoritos())
    val favoritosIds: StateFlow<Set<String>> = _favoritosIds.asStateFlow()

    private val _fichaIce = MutableStateFlow(cargarFichaIce())
    val fichaIce: StateFlow<FichaMedicaIce> = _fichaIce.asStateFlow()

    private val _mapaSoloOffline = MutableStateFlow(prefs.getBoolean(KEY_MAPA_SOLO_OFFLINE, false))
    val mapaSoloOffline: StateFlow<Boolean> = _mapaSoloOffline.asStateFlow()

    private val _largeTextMode = MutableStateFlow(prefs.getBoolean(KEY_LARGE_TEXT, false))
    val largeTextMode: StateFlow<Boolean> = _largeTextMode.asStateFlow()

    private val _tieneMascotas = MutableStateFlow(prefs.getBoolean(KEY_TIENE_MASCOTAS, false))
    val tieneMascotas: StateFlow<Boolean> = _tieneMascotas.asStateFlow()

    private val _mascotas = MutableStateFlow(cargarMascotas())
    val mascotas: StateFlow<List<MascotaPerfil>> = _mascotas.asStateFlow()

    fun toggleLargeTextMode() {
        val next = !_largeTextMode.value
        prefs.edit().putBoolean(KEY_LARGE_TEXT, next).apply()
        _largeTextMode.value = next
    }

    fun setTieneMascotas(tiene: Boolean) {
        prefs.edit().putBoolean(KEY_TIENE_MASCOTAS, tiene).apply()
        _tieneMascotas.value = tiene
    }

    fun guardarMascota(nombre: String, especie: String, ultimaVacuna: String, ultimaDesparasitacion: String) {
        val limpia = nombre.trim().ifBlank { "Mi mascota" }
        val nueva = MascotaPerfil(
            id = "pet_${System.currentTimeMillis()}",
            nombre = limpia,
            especie = especie.trim().ifBlank { "Perro" },
            ultimaVacuna = ultimaVacuna.trim(),
            ultimaDesparasitacion = ultimaDesparasitacion.trim()
        )
        val lista = _mascotas.value + nueva
        persistirMascotas(lista)
    }

    fun eliminarMascota(id: String) {
        persistirMascotas(_mascotas.value.filterNot { it.id == id })
    }

    private fun persistirMascotas(lista: List<MascotaPerfil>) {
        val arr = JSONArray()
        lista.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("nombre", m.nombre)
                    put("especie", m.especie)
                    put("ultimaVacuna", m.ultimaVacuna)
                    put("ultimaDesparasitacion", m.ultimaDesparasitacion)
                }
            )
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

    fun toggleMapaSoloOffline() {
        val next = !_mapaSoloOffline.value
        prefs.edit().putBoolean(KEY_MAPA_SOLO_OFFLINE, next).apply()
        _mapaSoloOffline.value = next
    }

    fun calcularCacheMapaMb(): Double {
        val dir = java.io.File(appContext.filesDir, "osmdroid")
        if (!dir.exists()) return 0.0
        val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return bytes / (1024.0 * 1024.0)
    }

    private fun cargarFavoritos(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITOS, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavorito(centroId: String) {
        val actual = _favoritosIds.value.toMutableSet()
        if (!actual.add(centroId)) {
            actual.remove(centroId)
        }
        prefs.edit().putStringSet(KEY_FAVORITOS, actual).apply()
        _favoritosIds.value = actual
    }

    fun esFavorito(centroId: String): Boolean = _favoritosIds.value.contains(centroId)

    private fun cargarFichaIce(): FichaMedicaIce {
        val raw = prefs.getString(KEY_FICHA_ICE, null) ?: return FichaMedicaIce()
        return runCatching {
            val json = JSONObject(raw)
            FichaMedicaIce(
                nombreCompleto = json.optString("nombreCompleto", ""),
                tipoSangre = json.optString("tipoSangre", ""),
                alergias = json.optString("alergias", ""),
                padecimientos = json.optString("padecimientos", ""),
                nssOCurp = json.optString("nssOCurp", ""),
                contactoNombre = json.optString("contactoNombre", ""),
                contactoTelefono = json.optString("contactoTelefono", "")
            )
        }.getOrDefault(FichaMedicaIce())
    }

    fun guardarFichaIce(ficha: FichaMedicaIce) {
        val json = JSONObject().apply {
            put("nombreCompleto", ficha.nombreCompleto.trim())
            put("tipoSangre", ficha.tipoSangre.trim())
            put("alergias", ficha.alergias.trim())
            put("padecimientos", ficha.padecimientos.trim())
            put("nssOCurp", ficha.nssOCurp.trim())
            put("contactoNombre", ficha.contactoNombre.trim())
            put("contactoTelefono", ficha.contactoTelefono.trim())
        }
        prefs.edit().putString(KEY_FICHA_ICE, json.toString()).apply()
        _fichaIce.value = ficha.copy(
            nombreCompleto = ficha.nombreCompleto.trim(),
            tipoSangre = ficha.tipoSangre.trim(),
            alergias = ficha.alergias.trim(),
            padecimientos = ficha.padecimientos.trim(),
            nssOCurp = ficha.nssOCurp.trim(),
            contactoNombre = ficha.contactoNombre.trim(),
            contactoTelefono = ficha.contactoTelefono.trim()
        )
    }

    fun generarTextoCompartibleIce(): String {
        val f = _fichaIce.value
        return buildString {
            appendLine("🆘 *FICHA MÉDICA DE EMERGENCIA (ICE)*")
            if (f.nombreCompleto.isNotBlank()) appendLine("Paciente: ${f.nombreCompleto}")
            if (f.tipoSangre.isNotBlank()) appendLine("Tipo de sangre: ${f.tipoSangre}")
            if (f.alergias.isNotBlank()) appendLine("Alergias: ${f.alergias}")
            if (f.padecimientos.isNotBlank()) appendLine("Padecimientos / Medicación: ${f.padecimientos}")
            if (f.nssOCurp.isNotBlank()) appendLine("NSS / CURP: ${f.nssOCurp}")
            if (f.contactoNombre.isNotBlank() || f.contactoTelefono.isNotBlank()) {
                append("Contacto de emergencia: ${f.contactoNombre} (${f.contactoTelefono})")
            }
        }.trim()
    }
}
