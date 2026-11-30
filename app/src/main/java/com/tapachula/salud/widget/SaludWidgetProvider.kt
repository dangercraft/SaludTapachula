package com.tapachula.salud.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.tapachula.salud.MainActivity
import com.tapachula.salud.R
import com.tapachula.salud.SaludTapachulaApp
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.presentation.theme.StringsEs

class SaludWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_MARK_TAKEN = "com.tapachula.salud.ACTION_WIDGET_MARK_TAKEN"
        const val EXTRA_ALARM_ID = "widget_alarm_id"

        fun actualizarTodos(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, SaludWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                ids.forEach { actualizarWidget(appContext, manager, it) }
            }
        }

        private fun actualizarWidget(context: Context, appWidgetManager: AppWidgetManager, widgetId: Int) {
            val app = context.applicationContext as? SaludTapachulaApp
            val strings = app?.languagePackManager?.currentStrings ?: StringsEs
            val alarmManager = app?.medicationAlarmManager
                ?: MedicationAlarmManager(context.applicationContext) { strings }

            val proxima = alarmManager.recordatorios.value
                .filter { it.activo }
                .minByOrNull { it.siguienteDisparoMs }

            val views = RemoteViews(context.packageName, R.layout.widget_salud_tapachula)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                widgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            val sosIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911"))
            val sosPi = PendingIntent.getActivity(
                context,
                911,
                sosIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_911, sosPi)
            views.setTextViewText(R.id.widget_btn_taken, strings["widget_btn_taken"])

            if (proxima != null) {
                views.setTextViewText(R.id.widget_next_title, strings.fmt("widget_next", proxima.nombre))
                views.setTextViewText(
                    R.id.widget_next_sub,
                    "${proxima.dosis} · ${alarmManager.formatearProximoDisparo(proxima.siguienteDisparoMs, strings)}"
                )
                views.setViewVisibility(R.id.widget_btn_taken, View.VISIBLE)

                val takenIntent = Intent(context, SaludWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_MARK_TAKEN
                    putExtra(EXTRA_ALARM_ID, proxima.id)
                }
                val takenPi = PendingIntent.getBroadcast(
                    context,
                    proxima.id + 30_000,
                    takenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_taken, takenPi)
            } else {
                views.setTextViewText(R.id.widget_next_title, strings["widget_no_alarms"])
                views.setTextViewText(R.id.widget_next_sub, strings["widget_tap_config"])
                views.setViewVisibility(R.id.widget_btn_taken, View.GONE)
            }

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { actualizarWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_MARK_TAKEN) {
            val id = intent.getIntExtra(EXTRA_ALARM_ID, -1)
            if (id != -1) {
                val alarmManager = (context.applicationContext as? SaludTapachulaApp)?.medicationAlarmManager
                    ?: MedicationAlarmManager(context.applicationContext)
                alarmManager.marcarComoTomado(id)
            }
            actualizarTodos(context)
        }
    }
}
