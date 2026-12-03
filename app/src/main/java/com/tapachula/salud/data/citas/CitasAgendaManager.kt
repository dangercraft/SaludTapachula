package com.tapachula.salud.data.citas

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tapachula.salud.MainActivity
import com.tapachula.salud.SaludTapachulaApp
import com.tapachula.salud.presentation.navigation.Screen
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CitaMedicaAgendada(
    val id: Int,
    val perfil: String,
    val institucion: String,
    val especialidad: String,
    val consultorio: String,
    val notas: String,
    val fechaHoraMs: Long,
    val recordatorio24h: Boolean = true,
    val recordatorio2h: Boolean = true
)

class CitasAgendaManager(
    context: Context,
    private val stringsProvider: () -> AppStrings = { StringsEs }
) {
    companion object {
        const val CHANNEL_ID = "citas_medicas_v1"
        const val ACTION_CITA_REMINDER = "com.tapachula.salud.ACTION_CITA_REMINDER"
        const val EXTRA_CITA_ID = "cita_id"
        const val EXTRA_ANTELACION_H = "antelacion_h"

        private const val PREFS_NAME = "salud_tapachula_citas_agenda_prefs"
        private const val KEY_CITAS_JSON = "citas_agendadas_json"
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val _citas = MutableStateFlow(cargarCitas())
    val citas: StateFlow<List<CitaMedicaAgendada>> = _citas.asStateFlow()

    init {
        asegurarCanalNotificacion()
    }

    fun asegurarCanalNotificacion() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val s = stringsProvider()
        val channel = NotificationChannel(
            CHANNEL_ID,
            s["citas_notif_channel_name"],
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = s["citas_notif_channel_desc"]
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    fun agregarCita(
        perfil: String,
        institucion: String,
        especialidad: String,
        consultorio: String,
        notas: String,
        fechaHoraMs: Long,
        recordatorio24h: Boolean = true,
        recordatorio2h: Boolean = true
    ): CitaMedicaAgendada {
        val id = ((System.currentTimeMillis() % 100_000_000L).toInt()).coerceAtLeast(100)
        val nueva = CitaMedicaAgendada(
            id = id,
            perfil = perfil,
            institucion = institucion.trim(),
            especialidad = especialidad.trim().ifBlank { "Consulta general" },
            consultorio = consultorio.trim(),
            notas = notas.trim(),
            fechaHoraMs = fechaHoraMs,
            recordatorio24h = recordatorio24h,
            recordatorio2h = recordatorio2h
        )
        val actualizada = (_citas.value + nueva).sortedBy { it.fechaHoraMs }
        persistir(actualizada)
        programarAlarmasCita(nueva)
        return nueva
    }

    fun eliminarCita(id: Int) {
        cancelarAlarmasCita(id)
        persistir(_citas.value.filterNot { it.id == id })
    }

    fun reprogramarTodas() {
        val now = System.currentTimeMillis()
        _citas.value.filter { it.fechaHoraMs > now }.forEach { programarAlarmasCita(it) }
    }

    private fun programarAlarmasCita(cita: CitaMedicaAgendada) {
        val now = System.currentTimeMillis()
        if (cita.recordatorio24h) {
            val t24 = cita.fechaHoraMs - 24L * 60L * 60L * 1000L
            if (t24 > now) programarAlarmaUnica(cita.id, 24, t24)
        }
        if (cita.recordatorio2h) {
            val t2 = cita.fechaHoraMs - 2L * 60L * 60L * 1000L
            if (t2 > now) programarAlarmaUnica(cita.id, 2, t2)
        }
    }

    private fun programarAlarmaUnica(citaId: Int, horasAntes: Int, triggerAtMs: Long) {
        val pi = crearPendingIntent(citaId, horasAntes)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }

    private fun cancelarAlarmasCita(citaId: Int) {
        alarmManager.cancel(crearPendingIntent(citaId, 24))
        alarmManager.cancel(crearPendingIntent(citaId, 2))
    }

    private fun crearPendingIntent(citaId: Int, horasAntes: Int): PendingIntent {
        val intent = Intent(appContext, CitaAlarmReceiver::class.java).apply {
            action = ACTION_CITA_REMINDER
            putExtra(EXTRA_CITA_ID, citaId)
            putExtra(EXTRA_ANTELACION_H, horasAntes)
        }
        return PendingIntent.getBroadcast(
            appContext,
            citaId * 10 + (if (horasAntes == 24) 1 else 2),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun mostrarNotificacionCita(citaId: Int, horasAntes: Int) {
        val cita = _citas.value.find { it.id == citaId } ?: return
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
            putExtra(MainActivity.EXTRA_START_ROUTE, Screen.Citas.route)
        }
        val pi = PendingIntent.getActivity(
            appContext,
            citaId + 5000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val titulo = s.fmt("citas_notif_title", horasAntes, cita.especialidad)
        val cuerpo = buildString {
            append("${cita.institucion} · ${fmt.format(Date(cita.fechaHoraMs))}")
            if (cita.consultorio.isNotBlank()) append(" · ${cita.consultorio}")
            if (cita.notas.isNotBlank()) append(" — ${cita.notas}")
        }

        val notif = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(citaId * 10 + horasAntes, notif)
        }
    }

    private fun persistir(lista: List<CitaMedicaAgendada>) {
        val arr = JSONArray()
        lista.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("perfil", c.perfil)
                put("inst", c.institucion)
                put("esp", c.especialidad)
                put("cons", c.consultorio)
                put("notas", c.notas)
                put("ts", c.fechaHoraMs)
                put("r24", c.recordatorio24h)
                put("r2", c.recordatorio2h)
            })
        }
        prefs.edit().putString(KEY_CITAS_JSON, arr.toString()).apply()
        _citas.value = lista
    }

    private fun cargarCitas(): List<CitaMedicaAgendada> {
        val raw = prefs.getString(KEY_CITAS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CitaMedicaAgendada(
                            id = o.optInt("id"),
                            perfil = o.optString("perfil", "Personal"),
                            institucion = o.optString("inst"),
                            especialidad = o.optString("esp"),
                            consultorio = o.optString("cons"),
                            notas = o.optString("notas"),
                            fechaHoraMs = o.optLong("ts"),
                            recordatorio24h = o.optBoolean("r24", true),
                            recordatorio2h = o.optBoolean("r2", true)
                        )
                    )
                }
            }.sortedBy { it.fechaHoraMs }
        }.getOrDefault(emptyList())
    }
}

class CitaAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != CitasAgendaManager.ACTION_CITA_REMINDER) return
        val id = intent.getIntExtra(CitasAgendaManager.EXTRA_CITA_ID, -1)
        val horas = intent.getIntExtra(CitasAgendaManager.EXTRA_ANTELACION_H, 2)
        if (id == -1) return
        val app = context.applicationContext as? SaludTapachulaApp
        val manager = app?.citasAgendaManager ?: CitasAgendaManager(context.applicationContext)
        manager.mostrarNotificacionCita(id, horas)
    }
}
