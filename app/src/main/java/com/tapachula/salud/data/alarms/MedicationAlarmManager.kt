package com.tapachula.salud.data.alarms

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tapachula.salud.MainActivity
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import com.tapachula.salud.widget.SaludWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TipoRecordatorio(val etiqueta: String) {
    MEDICAMENTO("Medicamento"),
    CITA("Cita médica"),
    MASCOTA("Mascota / Vet")
}

data class RegistroToma(
    val id: Long,
    val recordatorioId: Int,
    val nombre: String,
    val dosis: String,
    val tipo: TipoRecordatorio,
    val perfilPersona: String = "Personal",
    val timestampMs: Long
)

data class RecordatorioMedicamento(
    val id: Int,
    val nombre: String,
    val dosis: String,
    val notas: String,
    val tipo: TipoRecordatorio,
    val cadaHoras: Int, // 6, 8, 12, 24, 720 (30d), 4320 (6m), o 0 si es recordatorio único
    val hora: Int,
    val minuto: Int,
    val siguienteDisparoMs: Long,
    val ultimaTomaMs: Long? = null,
    val activo: Boolean = true,
    val perfilPersona: String = "Personal",
    val pastillasRestantes: Int? = null,
    val avisoResurtidoUmbral: Int = 3
)

class MedicationAlarmManager(
    context: Context,
    private val stringsProvider: () -> AppStrings = { StringsEs }
) {

    companion object {
        const val CHANNEL_ID = "medicamentos_alarmas_v1"
        const val ACTION_TRIGGER = "com.tapachula.salud.ACTION_MED_ALARM_TRIGGER"
        const val ACTION_MARK_TAKEN = "com.tapachula.salud.ACTION_MED_MARK_TAKEN"
        const val ACTION_SNOOZE = "com.tapachula.salud.ACTION_MED_SNOOZE"
        const val EXTRA_REMINDER_ID = "reminder_id"

        private const val PREFS_NAME = "salud_tapachula_alarms_prefs"
        private const val KEY_LISTA = "recordatorios_json"
        private const val KEY_HISTORIAL = "historial_tomas_json"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val _recordatorios = MutableStateFlow(cargarRecordatorios())
    val recordatorios: StateFlow<List<RecordatorioMedicamento>> = _recordatorios.asStateFlow()

    private val _historialTomas = MutableStateFlow(cargarHistorialTomas())
    val historialTomas: StateFlow<List<RegistroToma>> = _historialTomas.asStateFlow()

    init {
        asegurarCanalNotificacion()
    }

    fun asegurarCanalNotificacion() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val s = stringsProvider()
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) {
            if (existing.name != s["notif_channel_name"] || existing.description != s["notif_channel_desc"]) {
                existing.name = s["notif_channel_name"]
                existing.description = s["notif_channel_desc"]
                manager.createNotificationChannel(existing)
            }
            return
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val canal = NotificationChannel(
            CHANNEL_ID,
            s["notif_channel_name"],
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = s["notif_channel_desc"]
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 180, 350)
            setSound(alarmSound, audioAttrs)
        }
        manager.createNotificationChannel(canal)
    }

    fun puedeProgramarAlarmasExactas(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun guardarRecordatorio(
        idExistente: Int? = null,
        nombre: String,
        dosis: String,
        notas: String,
        tipo: TipoRecordatorio,
        cadaHoras: Int,
        hora: Int,
        minuto: Int,
        perfilPersona: String = "Personal",
        pastillasRestantes: Int? = null,
        avisoResurtidoUmbral: Int = 3
    ): RecordatorioMedicamento {
        val nuevoId = idExistente ?: ((System.currentTimeMillis() % 1_000_000L).toInt().coerceAtLeast(100))
        val disparo = calcularProximoDisparo(hora, minuto, cadaHoras)

        val nuevo = RecordatorioMedicamento(
            id = nuevoId,
            nombre = nombre.trim(),
            dosis = dosis.trim().ifBlank { if (tipo == TipoRecordatorio.CITA) "Consulta médica" else "1 dosis" },
            notas = notas.trim(),
            tipo = tipo,
            cadaHoras = cadaHoras,
            hora = hora,
            minuto = minuto,
            siguienteDisparoMs = disparo,
            ultimaTomaMs = _recordatorios.value.find { it.id == idExistente }?.ultimaTomaMs,
            activo = true,
            perfilPersona = perfilPersona.trim().ifBlank { "Personal" },
            pastillasRestantes = pastillasRestantes,
            avisoResurtidoUmbral = avisoResurtidoUmbral.coerceAtLeast(1)
        )

        val actualizada = _recordatorios.value.filterNot { it.id == nuevoId } + nuevo
        persistirYActualizar(actualizada.sortedBy { it.siguienteDisparoMs })
        programarAlarma(nuevo)
        return nuevo
    }

    fun alternarActivo(id: Int) {
        val actual = _recordatorios.value.find { it.id == id } ?: return
        val ahoraActivo = !actual.activo
        val nuevoDisparo = if (ahoraActivo) {
            if (actual.siguienteDisparoMs > System.currentTimeMillis()) {
                actual.siguienteDisparoMs
            } else {
                calcularProximoDisparo(actual.hora, actual.minuto, actual.cadaHoras)
            }
        } else {
            actual.siguienteDisparoMs
        }
        val actualizado = actual.copy(activo = ahoraActivo, siguienteDisparoMs = nuevoDisparo)
        persistirYActualizar(
            (_recordatorios.value.filterNot { it.id == id } + actualizado).sortedBy { it.siguienteDisparoMs }
        )
        if (ahoraActivo) {
            programarAlarma(actualizado)
        } else {
            cancelarAlarma(id)
        }
    }

    fun marcarComoTomado(id: Int) {
        val actual = _recordatorios.value.find { it.id == id } ?: return
        val ahora = System.currentTimeMillis()
        val stockRestante = actual.pastillasRestantes?.let { (it - 1).coerceAtLeast(0) }
        val actualizado = if (actual.cadaHoras > 0) {
            val proximo = calcularSiguienteDesde(ahora, actual.cadaHoras, actual.hora, actual.minuto)
            actual.copy(
                ultimaTomaMs = ahora,
                siguienteDisparoMs = proximo,
                activo = true,
                pastillasRestantes = stockRestante
            )
        } else {
            actual.copy(
                ultimaTomaMs = ahora,
                activo = false,
                pastillasRestantes = stockRestante
            )
        }
        registrarEnBitacora(actual, ahora)
        persistirYActualizar(
            (_recordatorios.value.filterNot { it.id == id } + actualizado).sortedBy { it.siguienteDisparoMs }
        )
        if (actualizado.activo) {
            programarAlarma(actualizado)
        } else {
            cancelarAlarma(id)
        }
        NotificationManagerCompat.from(appContext).cancel(id)
    }

    private fun registrarEnBitacora(r: RecordatorioMedicamento, timestampMs: Long) {
        val limite30Dias = timestampMs - 30L * 24L * 3600_000L
        val nuevo = RegistroToma(
            id = timestampMs,
            recordatorioId = r.id,
            nombre = r.nombre,
            dosis = r.dosis,
            tipo = r.tipo,
            perfilPersona = r.perfilPersona,
            timestampMs = timestampMs
        )
        val actualizada = (listOf(nuevo) + _historialTomas.value)
            .filter { it.timestampMs >= limite30Dias }
            .take(200)
        persistirHistorial(actualizada)
    }

    fun limpiarBitacora() {
        persistirHistorial(emptyList())
    }

    fun generarTextoBitacora(strings: AppStrings = stringsProvider()): String {
        val items = _historialTomas.value
        if (items.isEmpty()) return strings["share_log_empty"]
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", strings.locale)
        return buildString {
            appendLine(strings["share_log_header"])
            items.take(50).forEach { reg ->
                appendLine("• ${fmt.format(Date(reg.timestampMs))} [${strings.perfilNombre(reg.perfilPersona)}] — ${reg.nombre} (${reg.dosis}) [${strings.tipoRecordatorio(reg.tipo)}]")
            }
        }.trim()
    }

    fun posponer10Min(id: Int) {
        val actual = _recordatorios.value.find { it.id == id } ?: return
        val proximo = System.currentTimeMillis() + 10 * 60 * 1000L
        val actualizado = actual.copy(siguienteDisparoMs = proximo, activo = true)
        persistirYActualizar(
            (_recordatorios.value.filterNot { it.id == id } + actualizado).sortedBy { it.siguienteDisparoMs }
        )
        programarAlarma(actualizado)
        NotificationManagerCompat.from(appContext).cancel(id)
    }

    fun eliminarRecordatorio(id: Int) {
        cancelarAlarma(id)
        NotificationManagerCompat.from(appContext).cancel(id)
        persistirYActualizar(_recordatorios.value.filterNot { it.id == id })
    }

    fun reprogramarTodosActivos() {
        val ahora = System.currentTimeMillis()
        val lista = _recordatorios.value.map { r ->
            if (!r.activo) r
            else if (r.siguienteDisparoMs <= ahora && r.cadaHoras > 0) {
                r.copy(siguienteDisparoMs = calcularSiguienteDesde(ahora, r.cadaHoras, r.hora, r.minuto))
            } else r
        }
        persistirYActualizar(lista)
        lista.filter { it.activo }.forEach { programarAlarma(it) }
    }

    fun mostrarNotificacionAlarma(id: Int) {
        val recordatorio = _recordatorios.value.find { it.id == id } ?: return
        asegurarCanalNotificacion()

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            appContext,
            id,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = Intent(appContext, MedicationAlarmReceiver::class.java).apply {
            action = ACTION_MARK_TAKEN
            putExtra(EXTRA_REMINDER_ID, id)
        }
        val takenPending = PendingIntent.getBroadcast(
            appContext,
            id + 10_000,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(appContext, MedicationAlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_REMINDER_ID, id)
        }
        val snoozePending = PendingIntent.getBroadcast(
            appContext,
            id + 20_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val strings = stringsProvider()
        val perfilLabel = strings.perfilNombre(recordatorio.perfilPersona)
        val titulo = when (recordatorio.tipo) {
            TipoRecordatorio.CITA -> strings.fmt("notif_title_cita", perfilLabel, recordatorio.nombre)
            TipoRecordatorio.MASCOTA -> strings.fmt("notif_title_mascota", recordatorio.nombre)
            TipoRecordatorio.MEDICAMENTO -> strings.fmt("notif_title_med", perfilLabel, recordatorio.nombre)
        }
        val detalle = buildString {
            append(recordatorio.dosis)
            if (recordatorio.notas.isNotBlank()) append(" · ${recordatorio.notas}")
            val stock = recordatorio.pastillasRestantes
            if (stock != null && stock <= recordatorio.avisoResurtidoUmbral) {
                append(" · " + strings.fmt("notif_restock", stock))
            }
        }

        val notif = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titulo)
            .setContentText(detalle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detalle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, strings["notif_action_taken"], takenPending)
            .addAction(0, strings["notif_action_snooze"], snoozePending)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(id, notif)
        }

        // Si es recurrente, deja programada automáticamente la siguiente toma por si el usuario no interactúa
        if (recordatorio.cadaHoras > 0) {
            val proximo = System.currentTimeMillis() + recordatorio.cadaHoras * 3600_000L
            val actualizado = recordatorio.copy(siguienteDisparoMs = proximo)
            persistirYActualizar(
                (_recordatorios.value.filterNot { it.id == id } + actualizado).sortedBy { it.siguienteDisparoMs }
            )
            programarAlarma(actualizado)
        }
    }

    private fun programarAlarma(recordatorio: RecordatorioMedicamento) {
        if (!recordatorio.activo) return
        val intent = Intent(appContext, MedicationAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER
            putExtra(EXTRA_REMINDER_ID, recordatorio.id)
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            recordatorio.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = recordatorio.siguienteDisparoMs.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        runCatching {
            if (puedeProgramarAlarmasExactas()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    private fun cancelarAlarma(id: Int) {
        val intent = Intent(appContext, MedicationAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER
            putExtra(EXTRA_REMINDER_ID, id)
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    private fun calcularProximoDisparo(hora: Int, minuto: Int, cadaHoras: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hora)
            set(Calendar.MINUTE, minuto)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ahora = System.currentTimeMillis()
        if (cal.timeInMillis <= ahora + 5_000L) {
            if (cadaHoras == 24 || cadaHoras == 0) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            } else {
                while (cal.timeInMillis <= ahora + 5_000L) {
                    cal.add(Calendar.HOUR_OF_DAY, cadaHoras)
                }
            }
        }
        return cal.timeInMillis
    }

    private fun calcularSiguienteDesde(ahoraMs: Long, cadaHoras: Int, horaBase: Int, minBase: Int): Long {
        return if (cadaHoras == 24) {
            calcularProximoDisparo(horaBase, minBase, 24)
        } else {
            ahoraMs + cadaHoras.toLong() * 3600_000L
        }
    }

    fun formatearProximoDisparo(timestampMs: Long, strings: AppStrings = stringsProvider()): String {
        val calHoy = Calendar.getInstance()
        val calTarget = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val esHoy = calHoy.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR) &&
                calHoy.get(Calendar.DAY_OF_YEAR) == calTarget.get(Calendar.DAY_OF_YEAR)
        val horaFmt = SimpleDateFormat("HH:mm", strings.locale).format(Date(timestampMs))
        return if (esHoy) {
            strings.fmt("hoy_hora", horaFmt)
        } else {
            SimpleDateFormat("EEE dd/MM HH:mm", strings.locale).format(Date(timestampMs))
        }
    }

    private fun persistirYActualizar(lista: List<RecordatorioMedicamento>) {
        val arr = JSONArray()
        lista.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("nombre", r.nombre)
                    put("dosis", r.dosis)
                    put("notas", r.notas)
                    put("tipo", r.tipo.name)
                    put("cadaHoras", r.cadaHoras)
                    put("hora", r.hora)
                    put("minuto", r.minuto)
                    put("siguienteDisparoMs", r.siguienteDisparoMs)
                    put("ultimaTomaMs", r.ultimaTomaMs ?: JSONObject.NULL)
                    put("activo", r.activo)
                    put("perfilPersona", r.perfilPersona)
                    put("pastillasRestantes", r.pastillasRestantes ?: JSONObject.NULL)
                    put("avisoResurtidoUmbral", r.avisoResurtidoUmbral)
                }
            )
        }
        prefs.edit().putString(KEY_LISTA, arr.toString()).apply()
        _recordatorios.value = lista
        SaludWidgetProvider.actualizarTodos(appContext)
    }

    private fun persistirHistorial(lista: List<RegistroToma>) {
        val arr = JSONArray()
        lista.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("recordatorioId", h.recordatorioId)
                    put("nombre", h.nombre)
                    put("dosis", h.dosis)
                    put("tipo", h.tipo.name)
                    put("perfilPersona", h.perfilPersona)
                    put("timestampMs", h.timestampMs)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORIAL, arr.toString()).apply()
        _historialTomas.value = lista
    }

    private fun cargarHistorialTomas(): List<RegistroToma> {
        val raw = prefs.getString(KEY_HISTORIAL, null) ?: return emptyList()
        val limite30Dias = System.currentTimeMillis() - 30L * 24L * 3600_000L
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ts = o.optLong("timestampMs", 0L)
                    if (ts < limite30Dias) continue
                    val tipoStr = o.optString("tipo", TipoRecordatorio.MEDICAMENTO.name)
                    val tipo = TipoRecordatorio.values().find { it.name == tipoStr }
                        ?: TipoRecordatorio.MEDICAMENTO
                    add(
                        RegistroToma(
                            id = o.optLong("id", ts),
                            recordatorioId = o.optInt("recordatorioId", -1),
                            nombre = o.optString("nombre", "Medicamento"),
                            dosis = o.optString("dosis", "1 dosis"),
                            tipo = tipo,
                            perfilPersona = o.optString("perfilPersona", "Personal"),
                            timestampMs = ts
                        )
                    )
                }
            }.sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    fun exportarAlarmasJson(): JSONObject = JSONObject().apply {
        put("recordatorios", prefs.getString(KEY_LISTA, "[]"))
        put("historial", prefs.getString(KEY_HISTORIAL, "[]"))
    }

    fun importarAlarmasJson(obj: JSONObject) {
        val editor = prefs.edit()
        obj.optString("recordatorios", "").takeIf { it.startsWith("[") }?.let { editor.putString(KEY_LISTA, it) }
        obj.optString("historial", "").takeIf { it.startsWith("[") }?.let { editor.putString(KEY_HISTORIAL, it) }
        editor.apply()

        _recordatorios.value = cargarRecordatorios()
        _historialTomas.value = cargarHistorialTomas()
        reprogramarTodosActivos()
        runCatching { SaludWidgetProvider.actualizarTodos(appContext) }
    }

    private fun cargarRecordatorios(): List<RecordatorioMedicamento> {
        val raw = prefs.getString(KEY_LISTA, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val tipoStr = o.optString("tipo", TipoRecordatorio.MEDICAMENTO.name)
                    val tipo = TipoRecordatorio.values().find { it.name == tipoStr }
                        ?: TipoRecordatorio.MEDICAMENTO
                    val ultima = if (o.isNull("ultimaTomaMs")) null else o.optLong("ultimaTomaMs")
                    val stock = if (o.isNull("pastillasRestantes")) null else o.optInt("pastillasRestantes")
                    add(
                        RecordatorioMedicamento(
                            id = o.optInt("id"),
                            nombre = o.optString("nombre"),
                            dosis = o.optString("dosis"),
                            notas = o.optString("notas"),
                            tipo = tipo,
                            cadaHoras = o.optInt("cadaHoras", 8),
                            hora = o.optInt("hora", 8),
                            minuto = o.optInt("minuto", 0),
                            siguienteDisparoMs = o.optLong("siguienteDisparoMs", System.currentTimeMillis()),
                            ultimaTomaMs = ultima,
                            activo = o.optBoolean("activo", true),
                            perfilPersona = o.optString("perfilPersona", "Personal"),
                            pastillasRestantes = stock,
                            avisoResurtidoUmbral = o.optInt("avisoResurtidoUmbral", 3)
                        )
                    )
                }
            }.sortedBy { it.siguienteDisparoMs }
        }.getOrDefault(emptyList())
    }
}
