package com.tapachula.salud.data.sismos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tapachula.salud.SaludTapachulaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SismoCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SismosManager.ACTION_CHECK_SISMOS) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? SaludTapachulaApp
        val manager = app?.sismosManager ?: SismosManager(context.applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                manager.verificarYNotificarEnSegundoPlano()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
