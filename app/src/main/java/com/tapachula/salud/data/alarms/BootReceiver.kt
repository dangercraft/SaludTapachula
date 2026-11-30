package com.tapachula.salud.data.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tapachula.salud.SaludTapachulaApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val manager = (context.applicationContext as? SaludTapachulaApp)?.medicationAlarmManager
                ?: MedicationAlarmManager(context.applicationContext)
            manager.reprogramarTodosActivos()
        }
    }
}
