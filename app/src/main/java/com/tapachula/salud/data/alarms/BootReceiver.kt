package com.tapachula.salud.data.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tapachula.salud.SaludTapachulaApp
import com.tapachula.salud.data.citas.CitasAgendaManager
import com.tapachula.salud.data.sismos.SismosManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val app = context.applicationContext as? SaludTapachulaApp
            val medManager = app?.medicationAlarmManager ?: MedicationAlarmManager(context.applicationContext)
            medManager.reprogramarTodosActivos()

            val citasManager = app?.citasAgendaManager ?: CitasAgendaManager(context.applicationContext)
            citasManager.reprogramarTodas()

            val sismosManager = app?.sismosManager ?: SismosManager(context.applicationContext)
            if (sismosManager.uiState.value.config.notificacionesActivas) {
                sismosManager.programarMonitoreoPeriodico()
            }
        }
    }
}
