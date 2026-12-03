package com.tapachula.salud

import android.app.Application
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import com.tapachula.salud.data.citas.CitasAgendaManager
import com.tapachula.salud.data.clima.ClimaSaludManager
import com.tapachula.salud.data.health.HealthConnectManager
import com.tapachula.salud.data.i18n.LanguagePackManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.data.sismos.SismosManager
import com.tapachula.salud.data.update.AppUpdateManager
import org.osmdroid.config.Configuration
import java.io.File

class SaludTapachulaApp : Application() {

    lateinit var repository: SaludTapachulaRepository
        private set

    lateinit var languagePackManager: LanguagePackManager
        private set

    lateinit var updateManager: AppUpdateManager
        private set

    lateinit var userHealthPrefsManager: UserHealthPrefsManager
        private set

    lateinit var medicationAlarmManager: MedicationAlarmManager
        private set

    lateinit var healthConnectManager: HealthConnectManager
        private set

    lateinit var cartillaManager: CartillaDigitalManager
        private set

    lateinit var sismosManager: SismosManager
        private set

    lateinit var climaSaludManager: ClimaSaludManager
        private set

    lateinit var citasAgendaManager: CitasAgendaManager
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
        languagePackManager = LanguagePackManager(this, repository)
        updateManager = AppUpdateManager(this, repository) { languagePackManager.currentStrings }
        userHealthPrefsManager = UserHealthPrefsManager(this)
        medicationAlarmManager = MedicationAlarmManager(this) { languagePackManager.currentStrings }.apply {
            reprogramarTodosActivos()
        }
        healthConnectManager = HealthConnectManager(this)
        cartillaManager = CartillaDigitalManager(this)
        sismosManager = SismosManager(this) { languagePackManager.currentStrings }
        climaSaludManager = ClimaSaludManager(this)
        citasAgendaManager = CitasAgendaManager(this) { languagePackManager.currentStrings }.apply {
            reprogramarTodas()
        }
    }
}
