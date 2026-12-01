package com.tapachula.salud.data.cartilla

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.tapachula.salud.data.local.FichaMedicaIce
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class CartillaTipo(val labelKey: String) {
    NINOS("cartilla_tipo_ninos"),
    ADOLESCENTES("cartilla_tipo_adol"),
    MUJER("cartilla_tipo_mujer"),
    HOMBRE("cartilla_tipo_hombre"),
    ADULTO_MAYOR("cartilla_tipo_mayor")
}

data class VacunaRegistro(
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val dosis: String = "",
    val fecha: String = "",
    val lote: String = "",
    val notas: String = "",
    val extraidaPorOcr: Boolean = false
)

data class CartillaDigitalPerfil(
    val perfil: String = "Personal",
    val tipoCartilla: CartillaTipo = CartillaTipo.HOMBRE,
    val nombreCompleto: String = "",
    val curp: String = "",
    val nssAfiliacion: String = "",
    val unidadMedica: String = "",
    val consultorio: String = "",
    val fechaNacimiento: String = "",
    val tipoSangre: String = "",
    val domicilio: String = "",
    val fotoPortadaPath: String = "",
    val fotosVacunasPaths: List<String> = emptyList(),
    val vacunas: List<VacunaRegistro> = emptyList(),
    val updatedAtMs: Long = 0L
) {
    fun tieneDatosPortada(): Boolean =
        nombreCompleto.isNotBlank() || curp.isNotBlank() || nssAfiliacion.isNotBlank() || fotoPortadaPath.isNotBlank()
}

class CartillaDigitalManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "salud_tapachula_cartilla_prefs"
        private const val KEY_CARTILLAS_MAP = "cartillas_por_perfil_json"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val imagesDir = File(appContext.filesDir, "cartillas").apply { mkdirs() }

    private val _cartillas = MutableStateFlow(cargarCartillas())
    val cartillas: StateFlow<Map<String, CartillaDigitalPerfil>> = _cartillas.asStateFlow()

    fun obtenerCartilla(perfil: String): CartillaDigitalPerfil =
        _cartillas.value[perfil] ?: CartillaDigitalPerfil(perfil = perfil)

    fun guardarCartilla(cartilla: CartillaDigitalPerfil) {
        val actualizada = cartilla.copy(
            nombreCompleto = cartilla.nombreCompleto.trim(),
            curp = cartilla.curp.trim().uppercase(),
            nssAfiliacion = cartilla.nssAfiliacion.trim(),
            unidadMedica = cartilla.unidadMedica.trim(),
            consultorio = cartilla.consultorio.trim(),
            fechaNacimiento = cartilla.fechaNacimiento.trim(),
            tipoSangre = cartilla.tipoSangre.trim().uppercase(),
            domicilio = cartilla.domicilio.trim(),
            updatedAtMs = System.currentTimeMillis()
        )
        val mapa = _cartillas.value.toMutableMap()
        mapa[actualizada.perfil] = actualizada
        persistir(mapa)
        _cartillas.value = mapa
    }

    fun crearArchivoTemporalFoto(prefijo: String): File =
        File(imagesDir, "${prefijo}_${System.currentTimeMillis()}.jpg")

    /** Copia y comprime una imagen elegida de galería al almacenamiento privado de la app. */
    fun importarImagenDesdeUri(uri: Uri, prefijo: String): File? {
        return runCatching {
            val input = appContext.contentResolver.openInputStream(uri) ?: return null
            val bytes = input.use { it.readBytes() }
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            var sample = 1
            while (opts.outWidth / sample > 1800 || opts.outHeight / sample > 1800) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            val dest = crearArchivoTemporalFoto(prefijo)
            FileOutputStream(dest).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bmp.recycle()
            dest
        }.getOrNull()
    }

    fun agregarVacuna(perfil: String, vacuna: VacunaRegistro) {
        val actual = obtenerCartilla(perfil)
        val lista = actual.vacunas.toMutableList()
        val idx = lista.indexOfFirst { it.id == vacuna.id }
        if (idx >= 0) lista[idx] = vacuna else lista.add(0, vacuna)
        guardarCartilla(actual.copy(vacunas = lista))
    }

    fun agregarVacunasOcr(perfil: String, nuevas: List<VacunaRegistro>, fotoPath: String?): Int {
        val actual = obtenerCartilla(perfil)
        val fotos = actual.fotosVacunasPaths.toMutableList()
        if (!fotoPath.isNullOrBlank() && fotoPath !in fotos) {
            fotos.add(0, fotoPath)
        }
        val existentes = actual.vacunas.map {
            "${it.nombre.lowercase()}|${it.dosis.lowercase()}|${it.fecha.lowercase()}"
        }.toMutableSet()

        val lista = actual.vacunas.toMutableList()
        var added = 0
        nuevas.forEach { v ->
            val key = "${v.nombre.lowercase()}|${v.dosis.lowercase()}|${v.fecha.lowercase()}"
            if (existentes.add(key)) {
                lista.add(0, v)
                added++
            }
        }
        guardarCartilla(actual.copy(fotosVacunasPaths = fotos, vacunas = lista))
        return added
    }

    fun eliminarVacuna(perfil: String, vacunaId: String) {
        val actual = obtenerCartilla(perfil)
        guardarCartilla(actual.copy(vacunas = actual.vacunas.filterNot { it.id == vacunaId }))
    }

    fun eliminarFotoVacuna(perfil: String, ruta: String) {
        val actual = obtenerCartilla(perfil)
        runCatching { File(ruta).delete() }
        guardarCartilla(actual.copy(fotosVacunasPaths = actual.fotosVacunasPaths.filterNot { it == ruta }))
    }

    fun sincronizarConFichaIce(perfil: String, prefsManager: UserHealthPrefsManager) {
        val c = obtenerCartilla(perfil)
        val iceActual = prefsManager.obtenerFichaDePerfil(perfil)
        val nssCurpCombinado = listOf(c.nssAfiliacion, c.curp).filter { it.isNotBlank() }.joinToString(" / ")
        val nuevaIce = FichaMedicaIce(
            nombreCompleto = c.nombreCompleto.ifBlank { iceActual.nombreCompleto },
            tipoSangre = c.tipoSangre.ifBlank { iceActual.tipoSangre },
            alergias = iceActual.alergias,
            padecimientos = iceActual.padecimientos,
            nssOCurp = nssCurpCombinado.ifBlank { iceActual.nssOCurp },
            contactoNombre = iceActual.contactoNombre,
            contactoTelefono = iceActual.contactoTelefono
        )
        prefsManager.guardarFichaIce(nuevaIce, perfil)
    }

    fun generarTextoCompartible(perfil: String, strings: AppStrings): String {
        val c = obtenerCartilla(perfil)
        val sb = StringBuilder()
        sb.appendLine(strings.fmt("cartilla_share_header", strings.perfilNombre(perfil)))
        sb.appendLine("${strings["cartilla_tipo_label"]}: ${strings[c.tipoCartilla.labelKey]}")
        if (c.nombreCompleto.isNotBlank()) sb.appendLine(strings.fmt("share_patient", c.nombreCompleto))
        if (c.curp.isNotBlank()) sb.appendLine("CURP: ${c.curp}")
        if (c.nssAfiliacion.isNotBlank()) sb.appendLine("${strings["cartilla_nss_label"]}: ${c.nssAfiliacion}")
        if (c.unidadMedica.isNotBlank()) sb.appendLine("${strings["cartilla_unidad_label"]}: ${c.unidadMedica}")
        if (c.tipoSangre.isNotBlank()) sb.appendLine(strings.fmt("share_blood", c.tipoSangre))
        if (c.vacunas.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("💉 ${strings.fmt("cartilla_tab_vacunas", c.vacunas.size)}:")
            c.vacunas.forEach { v ->
                val detail = listOf(v.dosis, v.fecha, if (v.lote.isNotBlank()) "Lote ${v.lote}" else "")
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                sb.appendLine("• ${v.nombre}${if (detail.isNotBlank()) " — $detail" else ""}")
            }
        }
        return sb.toString().trim()
    }

    fun exportarJsonObjeto(): JSONObject {
        val root = JSONObject()
        _cartillas.value.forEach { (perfil, c) ->
            root.put(perfil, serializeCartilla(c))
        }
        return root
    }

    fun importarDesdeJsonObjeto(root: JSONObject) {
        val mapa = _cartillas.value.toMutableMap()
        val keys = root.keys()
        while (keys.hasNext()) {
            val perfil = keys.next()
            val obj = root.optJSONObject(perfil) ?: continue
            mapa[perfil] = deserializeCartilla(perfil, obj)
        }
        persistir(mapa)
        _cartillas.value = mapa
    }

    private fun serializeCartilla(c: CartillaDigitalPerfil): JSONObject = JSONObject().apply {
        put("tipo", c.tipoCartilla.name)
        put("nombre", c.nombreCompleto)
        put("curp", c.curp)
        put("nss", c.nssAfiliacion)
        put("unidad", c.unidadMedica)
        put("consultorio", c.consultorio)
        put("fechaNac", c.fechaNacimiento)
        put("sangre", c.tipoSangre)
        put("domicilio", c.domicilio)
        put("fotoPortada", c.fotoPortadaPath)
        put("fotosVacunas", JSONArray(c.fotosVacunasPaths))
        put("updatedAtMs", c.updatedAtMs)
        val vacArr = JSONArray()
        c.vacunas.forEach { v ->
            vacArr.put(JSONObject().apply {
                put("id", v.id)
                put("nombre", v.nombre)
                put("dosis", v.dosis)
                put("fecha", v.fecha)
                put("lote", v.lote)
                put("notas", v.notas)
                put("ocr", v.extraidaPorOcr)
            })
        }
        put("vacunas", vacArr)
    }

    private fun deserializeCartilla(perfil: String, obj: JSONObject): CartillaDigitalPerfil {
        val tipo = runCatching { CartillaTipo.valueOf(obj.optString("tipo", "HOMBRE")) }
            .getOrDefault(CartillaTipo.HOMBRE)
        val fotos = mutableListOf<String>()
        val fotosArr = obj.optJSONArray("fotosVacunas")
        if (fotosArr != null) {
            for (i in 0 until fotosArr.length()) {
                val p = fotosArr.optString(i, "")
                if (p.isNotBlank() && File(p).exists()) fotos.add(p)
            }
        }
        val vacs = mutableListOf<VacunaRegistro>()
        val vacArr = obj.optJSONArray("vacunas")
        if (vacArr != null) {
            for (i in 0 until vacArr.length()) {
                val vo = vacArr.optJSONObject(i) ?: continue
                vacs.add(
                    VacunaRegistro(
                        id = vo.optString("id", UUID.randomUUID().toString()),
                        nombre = vo.optString("nombre", ""),
                        dosis = vo.optString("dosis", ""),
                        fecha = vo.optString("fecha", ""),
                        lote = vo.optString("lote", ""),
                        notas = vo.optString("notas", ""),
                        extraidaPorOcr = vo.optBoolean("ocr", false)
                    )
                )
            }
        }
        val portada = obj.optString("fotoPortada", "")
        return CartillaDigitalPerfil(
            perfil = perfil,
            tipoCartilla = tipo,
            nombreCompleto = obj.optString("nombre", ""),
            curp = obj.optString("curp", ""),
            nssAfiliacion = obj.optString("nss", ""),
            unidadMedica = obj.optString("unidad", ""),
            consultorio = obj.optString("consultorio", ""),
            fechaNacimiento = obj.optString("fechaNac", ""),
            tipoSangre = obj.optString("sangre", ""),
            domicilio = obj.optString("domicilio", ""),
            fotoPortadaPath = if (portada.isNotBlank() && File(portada).exists()) portada else "",
            fotosVacunasPaths = fotos,
            vacunas = vacs,
            updatedAtMs = obj.optLong("updatedAtMs", 0L)
        )
    }

    private fun persistir(mapa: Map<String, CartillaDigitalPerfil>) {
        val root = JSONObject()
        mapa.forEach { (k, v) -> root.put(k, serializeCartilla(v)) }
        prefs.edit().putString(KEY_CARTILLAS_MAP, root.toString()).apply()
    }

    private fun cargarCartillas(): Map<String, CartillaDigitalPerfil> {
        val raw = prefs.getString(KEY_CARTILLAS_MAP, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val mapa = linkedMapOf<String, CartillaDigitalPerfil>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val p = keys.next()
                val obj = root.optJSONObject(p) ?: continue
                mapa[p] = deserializeCartilla(p, obj)
            }
            mapa
        }.getOrDefault(emptyMap())
    }
}
