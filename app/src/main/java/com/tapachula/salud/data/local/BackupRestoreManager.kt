package com.tapachula.salud.data.local

import android.content.Context
import android.net.Uri
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import org.json.JSONObject

/**
 * Respaldo y restauración local en JSON (vía SAF de Android, sin permisos extra de almacenamiento)
 * cubriendo Ficha ICE, perfiles familiares, signos vitales, mascotas, favoritos, alarmas y Cartilla Digital.
 */
object BackupRestoreManager {

    private const val BACKUP_SCHEMA = 1

    fun exportarRespaldoAJson(
        context: Context,
        uri: Uri,
        userPrefs: UserHealthPrefsManager,
        alarmManager: MedicationAlarmManager,
        cartillaManager: CartillaDigitalManager
    ): Result<Int> = runCatching {
        val root = JSONObject().apply {
            put("app", "SaludTapachula")
            put("schemaVersion", BACKUP_SCHEMA)
            put("exportedAtMs", System.currentTimeMillis())
            put("userPrefs", userPrefs.exportarPreferenciasJson())
            put("alarms", alarmManager.exportarAlarmasJson())
            put("cartillas", cartillaManager.exportarJsonObjeto())
        }
        val content = root.toString(2)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("No se pudo abrir archivo de destino")
        content.length
    }

    fun importarRespaldoDesdeJson(
        context: Context,
        uri: Uri,
        userPrefs: UserHealthPrefsManager,
        alarmManager: MedicationAlarmManager,
        cartillaManager: CartillaDigitalManager
    ): Result<Boolean> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: throw IllegalStateException("Archivo vacío")

        val root = JSONObject(raw)
        if (root.optString("app") != "SaludTapachula") {
            throw IllegalArgumentException("El archivo no es un respaldo válido de Salud Tapachula.")
        }

        root.optJSONObject("userPrefs")?.let { userPrefs.importarPreferenciasJson(it) }
        root.optJSONObject("alarms")?.let { alarmManager.importarAlarmasJson(it) }
        root.optJSONObject("cartillas")?.let { cartillaManager.importarDesdeJsonObjeto(it) }
        true
    }
}
