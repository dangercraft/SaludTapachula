package com.tapachula.salud

import android.app.Application
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.data.update.AppUpdateManager
import org.osmdroid.config.Configuration
import java.io.File

class SaludTapachulaApp : Application() {

    lateinit var repository: SaludTapachulaRepository
        private set

    lateinit var updateManager: AppUpdateManager
        private set

    lateinit var userHealthPrefsManager: UserHealthPrefsManager
        private set

    lateinit var medicationAlarmManager: MedicationAlarmManager
        private set

    override fun onCreate() {
        super.onCreate()

        // Configuración segura de OpenStreetMap / OSMDroid usando almacenamiento interno persistente para caché offline
        val osmBase = File(filesDir, "osmdroid").apply { mkdirs() }
        val osmTiles = File(osmBase, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = osmBase
            osmdroidTileCache = osmTiles
        }

        repository = SaludTapachulaRepository()
        updateManager = AppUpdateManager(this, repository)
        userHealthPrefsManager = UserHealthPrefsManager(this)
        medicationAlarmManager = MedicationAlarmManager(this).apply {
            reprogramarTodosActivos()
        }
    }
}
