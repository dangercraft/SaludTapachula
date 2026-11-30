package com.tapachula.salud.data.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tapachula.salud.SaludTapachulaApp

class MedicationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(MedicationAlarmManager.EXTRA_REMINDER_ID, -1)
        if (id == -1) return

        val manager = (context.applicationContext as? SaludTapachulaApp)?.medicationAlarmManager
            ?: MedicationAlarmManager(context.applicationContext)

        when (intent.action) {
            MedicationAlarmManager.ACTION_TRIGGER -> manager.mostrarNotificacionAlarma(id)
            MedicationAlarmManager.ACTION_MARK_TAKEN -> manager.marcarComoTomado(id)
            MedicationAlarmManager.ACTION_SNOOZE -> manager.posponer10Min(id)
        }
    }
}
