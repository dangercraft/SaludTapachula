package com.tapachula.salud.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.BloodGlucose
import androidx.health.connect.client.units.Pressure
import androidx.health.connect.client.units.Temperature
import com.tapachula.salud.data.local.LecturaVital
import com.tapachula.salud.data.local.TipoSignoVital
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    NOT_SUPPORTED
}

data class SmartwatchHealthSnapshot(
    val heartRateBpm: Long? = null,
    val oxygenSaturationPct: Double? = null,
    val systolicMmHg: Int? = null,
    val diastolicMmHg: Int? = null,
    val glucoseMgDl: Int? = null,
    val temperatureC: Double? = null,
    val stepsToday: Long? = null,
    val weightKg: Double? = null,
    val heightCm: Int? = null,
    val sourceAppName: String = "",
    val lastSyncMs: Long = 0L
) {
    fun hasAnyData(): Boolean =
        heartRateBpm != null || oxygenSaturationPct != null ||
            (systolicMmHg != null && diastolicMmHg != null) ||
            glucoseMgDl != null || temperatureC != null ||
            stepsToday != null || weightKg != null || heightCm != null
}

class HealthConnectManager(context: Context) {

    companion object {
        private const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        private const val PREFS_NAME = "salud_tapachula_hc_prefs"
        private const val KEY_SNAPSHOT_JSON = "hc_snapshot_json"

        val READ_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(OxygenSaturationRecord::class),
            HealthPermission.getReadPermission(BloodPressureRecord::class),
            HealthPermission.getReadPermission(BloodGlucoseRecord::class),
            HealthPermission.getReadPermission(BodyTemperatureRecord::class),
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getReadPermission(HeightRecord::class)
        )

        val WRITE_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getWritePermission(BloodPressureRecord::class),
            HealthPermission.getWritePermission(BloodGlucoseRecord::class),
            HealthPermission.getWritePermission(BodyTemperatureRecord::class)
        )

        val ALL_PERMISSIONS: Set<String> = READ_PERMISSIONS + WRITE_PERMISSIONS

        fun friendlySourceName(pkg: String): String = when {
            pkg.contains("shealth", ignoreCase = true) || pkg.contains("samsung", ignoreCase = true) -> "Samsung Health"
            pkg.contains("fitbit", ignoreCase = true) -> "Fitbit"
            pkg.contains("garmin", ignoreCase = true) -> "Garmin Connect"
            pkg.contains("xiaomi", ignoreCase = true) || pkg.contains("mi.health", ignoreCase = true) -> "Mi Fitness"
            pkg.contains("huami", ignoreCase = true) || pkg.contains("zepp", ignoreCase = true) -> "Zepp / Amazfit"
            pkg.contains("huawei", ignoreCase = true) -> "Huawei Health"
            pkg.contains("google.android.apps.fitness", ignoreCase = true) -> "Google Fit"
            pkg.contains("wearable", ignoreCase = true) || pkg.contains("wear", ignoreCase = true) -> "Wear OS"
            pkg.contains("tapachula", ignoreCase = true) -> "Salud Tapachula"
            pkg.isBlank() -> "Health Connect"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _availability = MutableStateFlow(resolveAvailability())
    val availability: StateFlow<HealthConnectAvailability> = _availability.asStateFlow()

    private val _grantedPermissions = MutableStateFlow<Set<String>>(emptySet())
    val grantedPermissions: StateFlow<Set<String>> = _grantedPermissions.asStateFlow()

    private val _snapshot = MutableStateFlow(loadSnapshot())
    val snapshot: StateFlow<SmartwatchHealthSnapshot> = _snapshot.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private fun resolveAvailability(): HealthConnectAvailability {
        val status = runCatching {
            HealthConnectClient.getSdkStatus(appContext, PROVIDER_PACKAGE)
        }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)

        return when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }
    }

    fun checkAvailability(): HealthConnectAvailability {
        val mapped = resolveAvailability()
        _availability.value = mapped
        return mapped
    }

    private fun getClientOrNull(): HealthConnectClient? {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return runCatching { HealthConnectClient.getOrCreate(appContext) }.getOrNull()
    }

    suspend fun refreshPermissions(): Set<String> = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext emptySet()
        val granted = runCatching {
            client.permissionController.getGrantedPermissions()
        }.getOrDefault(emptySet())
        _grantedPermissions.value = granted
        granted
    }

    fun hasAnyReadPermission(): Boolean =
        _grantedPermissions.value.any { it in READ_PERMISSIONS }

    fun hasAllPermissions(): Boolean =
        ALL_PERMISSIONS.all { it in _grantedPermissions.value }

    suspend fun syncFromHealthConnect(): Result<SmartwatchHealthSnapshot> = withContext(Dispatchers.IO) {
        _isSyncing.value = true
        try {
            val client = getClientOrNull()
                ?: return@withContext Result.failure(IllegalStateException("Health Connect no disponible"))
            val granted = refreshPermissions()
            if (granted.none { it in READ_PERMISSIONS }) {
                return@withContext Result.failure(IllegalStateException("Permisos no concedidos"))
            }

            val now = Instant.now()
            val sevenDaysAgo = now.minus(7, ChronoUnit.DAYS)
            val yearAgo = now.minus(365, ChronoUnit.DAYS)
            val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()

            var hr: Long? = null
            var spo2: Double? = null
            var sys: Int? = null
            var dia: Int? = null
            var glu: Int? = null
            var temp: Double? = null
            var steps: Long? = null
            var weight: Double? = null
            var heightCm: Int? = null
            val detectedSources = linkedSetOf<String>()

            if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(sevenDaysAgo, now))
                    )
                    val lastRecord = resp.records.maxByOrNull { it.endTime }
                    val lastSample = lastRecord?.samples?.maxByOrNull { it.time }
                    if (lastSample != null) {
                        hr = lastSample.beatsPerMinute
                        detectedSources.add(friendlySourceName(lastRecord.metadata.dataOrigin.packageName))
                    }
                }
            }

            if (HealthPermission.getReadPermission(OxygenSaturationRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(OxygenSaturationRecord::class, TimeRangeFilter.between(sevenDaysAgo, now))
                    )
                    val last = resp.records.maxByOrNull { it.time }
                    if (last != null) {
                        spo2 = last.percentage.value
                        detectedSources.add(friendlySourceName(last.metadata.dataOrigin.packageName))
                    }
                }
            }

            if (HealthPermission.getReadPermission(BloodPressureRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(BloodPressureRecord::class, TimeRangeFilter.between(sevenDaysAgo, now))
                    )
                    val last = resp.records.maxByOrNull { it.time }
                    if (last != null) {
                        sys = last.systolic.inMillimetersOfMercury.toInt()
                        dia = last.diastolic.inMillimetersOfMercury.toInt()
                        detectedSources.add(friendlySourceName(last.metadata.dataOrigin.packageName))
                    }
                }
            }

            if (HealthPermission.getReadPermission(BloodGlucoseRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(BloodGlucoseRecord::class, TimeRangeFilter.between(sevenDaysAgo, now))
                    )
                    val last = resp.records.maxByOrNull { it.time }
                    if (last != null) {
                        glu = last.level.inMilligramsPerDeciliter.toInt()
                        detectedSources.add(friendlySourceName(last.metadata.dataOrigin.packageName))
                    }
                }
            }

            if (HealthPermission.getReadPermission(BodyTemperatureRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(BodyTemperatureRecord::class, TimeRangeFilter.between(sevenDaysAgo, now))
                    )
                    val last = resp.records.maxByOrNull { it.time }
                    if (last != null) {
                        temp = last.temperature.inCelsius
                        detectedSources.add(friendlySourceName(last.metadata.dataOrigin.packageName))
                    }
                }
            }

            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(startOfToday, now))
                    )
                    if (resp.records.isNotEmpty()) {
                        steps = resp.records.sumOf { it.count }
                        resp.records.lastOrNull()?.let {
                            detectedSources.add(friendlySourceName(it.metadata.dataOrigin.packageName))
                        }
                    }
                }
            }

            if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.between(yearAgo, now))
                    )
                    val last = resp.records.maxByOrNull { it.time }
                    if (last != null) {
                        weight = last.weight.inKilograms
                        detectedSources.add(friendlySourceName(last.metadata.dataOrigin.packageName))
                    }
                }
            }

            if (HealthPermission.getReadPermission(HeightRecord::class) in granted) {
                runCatching {
                    val resp = client.readRecords(
                        ReadRecordsRequest(HeightRecord::class, TimeRangeFilter.between(yearAgo, now))
                    )
                    val last = resp.records.maxByOrNull { it.time }
                    if (last != null) {
                        heightCm = (last.height.inMeters * 100.0).toInt()
                    }
                }
            }

            val updated = SmartwatchHealthSnapshot(
                heartRateBpm = hr,
                oxygenSaturationPct = spo2,
                systolicMmHg = sys,
                diastolicMmHg = dia,
                glucoseMgDl = glu,
                temperatureC = temp,
                stepsToday = steps,
                weightKg = weight,
                heightCm = heightCm,
                sourceAppName = detectedSources.joinToString(" · ").ifBlank { "Health Connect" },
                lastSyncMs = System.currentTimeMillis()
            )
            saveSnapshot(updated)
            _snapshot.value = updated
            Result.success(updated)
        } catch (e: Throwable) {
            Result.failure(e)
        } finally {
            _isSyncing.value = false
        }
    }

    /** Importa presión, glucosa y temperatura del smartwatch hacia la bitácora local de Signos Vitales. */
    fun importSnapshotToVitals(prefsManager: UserHealthPrefsManager): Int {
        val snap = _snapshot.value
        val sourceLabel = snap.sourceAppName.ifBlank { "Health Connect" }
        var imported = 0
        if (snap.systolicMmHg != null && snap.diastolicMmHg != null) {
            prefsManager.agregarLecturaVital(
                tipo = TipoSignoVital.PRESION,
                valorPrincipal = snap.systolicMmHg.toDouble(),
                valorSecundario = snap.diastolicMmHg.toDouble(),
                contexto = "⌚ $sourceLabel"
            )
            imported++
        }
        if (snap.glucoseMgDl != null) {
            prefsManager.agregarLecturaVital(
                tipo = TipoSignoVital.GLUCOSA,
                valorPrincipal = snap.glucoseMgDl.toDouble(),
                valorSecundario = null,
                contexto = "⌚ $sourceLabel"
            )
            imported++
        }
        if (snap.temperatureC != null) {
            prefsManager.agregarLecturaVital(
                tipo = TipoSignoVital.TEMPERATURA,
                valorPrincipal = snap.temperatureC,
                valorSecundario = null,
                contexto = "⌚ $sourceLabel"
            )
            imported++
        }
        return imported
    }

    /** Exporta las últimas lecturas locales de Salud Tapachula hacia Google Health Connect. */
    suspend fun exportVitalsToHealthConnect(lecturas: List<LecturaVital>): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val client = getClientOrNull()
                ?: return@withContext Result.failure(IllegalStateException("Health Connect no disponible"))
            val granted = refreshPermissions()
            val zoneOffset = ZoneOffset.systemDefault().rules.getOffset(Instant.now())
            val records = mutableListOf<androidx.health.connect.client.records.Record>()

            lecturas.take(15).forEach { l ->
                if (l.contexto.startsWith("⌚")) return@forEach
                val instant = Instant.ofEpochMilli(l.timestampMs)
                when (l.tipo) {
                    TipoSignoVital.PRESION -> {
                        if (HealthPermission.getWritePermission(BloodPressureRecord::class) in granted && l.valorSecundario != null) {
                            records.add(
                                BloodPressureRecord(
                                    time = instant,
                                    zoneOffset = zoneOffset,
                                    systolic = Pressure.millimetersOfMercury(l.valorPrincipal),
                                    diastolic = Pressure.millimetersOfMercury(l.valorSecundario)
                                )
                            )
                        }
                    }
                    TipoSignoVital.GLUCOSA -> {
                        if (HealthPermission.getWritePermission(BloodGlucoseRecord::class) in granted) {
                            records.add(
                                BloodGlucoseRecord(
                                    time = instant,
                                    zoneOffset = zoneOffset,
                                    level = BloodGlucose.milligramsPerDeciliter(l.valorPrincipal)
                                )
                            )
                        }
                    }
                    TipoSignoVital.TEMPERATURA -> {
                        if (HealthPermission.getWritePermission(BodyTemperatureRecord::class) in granted) {
                            records.add(
                                BodyTemperatureRecord(
                                    time = instant,
                                    zoneOffset = zoneOffset,
                                    temperature = Temperature.celsius(l.valorPrincipal)
                                )
                            )
                        }
                    }
                }
            }
            if (records.isNotEmpty()) {
                client.insertRecords(records)
            }
            Result.success(records.size)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    fun openHealthConnectSettings(context: Context) {
        val intent = runCatching {
            Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }.getOrElse {
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PROVIDER_PACKAGE")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun openHealthConnectPlayStore(context: Context) {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
        ).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching { context.startActivity(marketIntent); true }.getOrDefault(false)
        if (!started) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun formatCompactSummary(strings: AppStrings): String {
        val s = _snapshot.value
        if (!s.hasAnyData()) return ""
        val parts = mutableListOf<String>()
        s.heartRateBpm?.let { parts.add("${strings["hc_hr_short"]}: $it bpm") }
        s.oxygenSaturationPct?.let { parts.add("SpO2: ${String.format(strings.locale, "%.0f", it)}%") }
        if (s.systolicMmHg != null && s.diastolicMmHg != null) {
            parts.add("${strings["hc_bp_short"]}: ${s.systolicMmHg}/${s.diastolicMmHg} mmHg")
        }
        s.glucoseMgDl?.let { parts.add("${strings["vital_glucosa"]}: $it mg/dL") }
        s.weightKg?.let { parts.add("${strings["hc_weight"]}: ${String.format(strings.locale, "%.1f", it)} kg") }
        return parts.joinToString(" · ")
    }

    private fun saveSnapshot(s: SmartwatchHealthSnapshot) {
        val obj = JSONObject().apply {
            s.heartRateBpm?.let { put("hr", it) }
            s.oxygenSaturationPct?.let { put("spo2", it) }
            s.systolicMmHg?.let { put("sys", it) }
            s.diastolicMmHg?.let { put("dia", it) }
            s.glucoseMgDl?.let { put("glu", it) }
            s.temperatureC?.let { put("temp", it) }
            s.stepsToday?.let { put("steps", it) }
            s.weightKg?.let { put("weight", it) }
            s.heightCm?.let { put("height", it) }
            put("source", s.sourceAppName)
            put("syncMs", s.lastSyncMs)
        }
        prefs.edit().putString(KEY_SNAPSHOT_JSON, obj.toString()).apply()
    }

    private fun loadSnapshot(): SmartwatchHealthSnapshot {
        val raw = prefs.getString(KEY_SNAPSHOT_JSON, null) ?: return SmartwatchHealthSnapshot()
        return runCatching {
            val o = JSONObject(raw)
            SmartwatchHealthSnapshot(
                heartRateBpm = if (o.has("hr")) o.getLong("hr") else null,
                oxygenSaturationPct = if (o.has("spo2")) o.getDouble("spo2") else null,
                systolicMmHg = if (o.has("sys")) o.getInt("sys") else null,
                diastolicMmHg = if (o.has("dia")) o.getInt("dia") else null,
                glucoseMgDl = if (o.has("glu")) o.getInt("glu") else null,
                temperatureC = if (o.has("temp")) o.getDouble("temp") else null,
                stepsToday = if (o.has("steps")) o.getLong("steps") else null,
                weightKg = if (o.has("weight")) o.getDouble("weight") else null,
                heightCm = if (o.has("height")) o.getInt("height") else null,
                sourceAppName = o.optString("source", ""),
                lastSyncMs = o.optLong("syncMs", 0L)
            )
        }.getOrDefault(SmartwatchHealthSnapshot())
    }
}
