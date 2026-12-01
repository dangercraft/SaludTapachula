package com.tapachula.salud.presentation.saludconectada

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.tapachula.salud.data.health.HealthConnectAvailability
import com.tapachula.salud.data.health.HealthConnectManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthConnectScreen(
    healthConnectManager: HealthConnectManager,
    userHealthPrefsManager: UserHealthPrefsManager,
    onOpenEmergencyIce: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val availability by healthConnectManager.availability.collectAsState()
    val granted by healthConnectManager.grantedPermissions.collectAsState()
    val snapshot by healthConnectManager.snapshot.collectAsState()
    val isSyncing by healthConnectManager.isSyncing.collectAsState()
    val lecturasVitales by userHealthPrefsManager.lecturasVitales.collectAsState()

    var statusFeedback by remember { mutableStateOf<String?>(null) }

    val permissionContract = remember { PermissionController.createRequestPermissionResultContract() }
    val permissionLauncher = rememberLauncherForActivityResult(permissionContract) { newlyGranted ->
        scope.launch {
            healthConnectManager.refreshPermissions()
            if (newlyGranted.any { it in HealthConnectManager.READ_PERMISSIONS }) {
                val res = healthConnectManager.syncFromHealthConnect()
                statusFeedback = if (res.isSuccess) {
                    strings["hc_sync_ok"]
                } else {
                    strings["hc_sync_empty"]
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        healthConnectManager.checkAvailability()
        healthConnectManager.refreshPermissions()
    }

    val hasRead = granted.any { it in HealthConnectManager.READ_PERMISSIONS }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onVolver) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings["cd_back"]
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings["hc_screen_title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings["hc_screen_sub"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero Banner: Google Health Connect + Smartwatches
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(extraColors.heroStart, extraColors.heroEnd)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Watch,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings["hc_hero_title"],
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = strings["hc_hero_sub"],
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                    }

                    // Status pill + primary action
                    when (availability) {
                        HealthConnectAvailability.AVAILABLE -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (!hasRead) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                permissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                                            }.onFailure {
                                                healthConnectManager.openHealthConnectSettings(context)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = extraColors.heroStart
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Watch, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings["hc_btn_connect"], fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val res = healthConnectManager.syncFromHealthConnect()
                                                statusFeedback = if (res.isSuccess) {
                                                    if (res.getOrNull()?.hasAnyData() == true) {
                                                        strings["hc_sync_ok"]
                                                    } else {
                                                        strings["hc_sync_empty"]
                                                    }
                                                } else {
                                                    strings["hc_sync_err"]
                                                }
                                            }
                                        },
                                        enabled = !isSyncing,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = extraColors.heroStart
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = extraColors.heroStart
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings["hc_btn_sync_now"], fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { healthConnectManager.openHealthConnectSettings(context) },
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        HealthConnectAvailability.UPDATE_REQUIRED -> {
                            Button(
                                onClick = { healthConnectManager.openHealthConnectPlayStore(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = extraColors.heroStart
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings["hc_btn_install"], fontWeight = FontWeight.Bold)
                            }
                        }

                        HealthConnectAvailability.NOT_SUPPORTED -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings["hc_not_supported"],
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (statusFeedback != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extraColors.tealSoft,
                    border = BorderStroke(1.dp, extraColors.tealAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = extraColors.tealAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = statusFeedback!!,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Latest synced metrics grid
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings["hc_metrics_title"],
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val syncText = if (snapshot.lastSyncMs > 0L) {
                                val fmt = SimpleDateFormat("dd/MM HH:mm", strings.locale)
                                strings.fmt("hc_last_sync", snapshot.sourceAppName.ifBlank { "Health Connect" }, fmt.format(Date(snapshot.lastSyncMs)))
                            } else {
                                strings["hc_no_sync_yet"]
                            }
                            Text(
                                text = syncText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HealthMetricTile(
                            icon = Icons.Rounded.Favorite,
                            tint = Color(0xFFDC2626),
                            label = strings["hc_hr_label"],
                            value = snapshot.heartRateBpm?.let { "$it bpm" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricTile(
                            icon = Icons.Rounded.Air,
                            tint = Color(0xFF0284C7),
                            label = strings["hc_spo2_label"],
                            value = snapshot.oxygenSaturationPct?.let { "${String.format(strings.locale, "%.0f", it)}%" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HealthMetricTile(
                            icon = Icons.Rounded.MonitorHeart,
                            tint = Color(0xFF7C3AED),
                            label = strings["vital_presion"],
                            value = if (snapshot.systolicMmHg != null && snapshot.diastolicMmHg != null) {
                                "${snapshot.systolicMmHg}/${snapshot.diastolicMmHg}"
                            } else "—",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricTile(
                            icon = Icons.Rounded.WaterDrop,
                            tint = Color(0xFFD97706),
                            label = strings["vital_glucosa"],
                            value = snapshot.glucoseMgDl?.let { "$it mg/dL" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HealthMetricTile(
                            icon = Icons.Rounded.Thermostat,
                            tint = Color(0xFFEA580C),
                            label = strings["vital_temperatura"],
                            value = snapshot.temperatureC?.let { "${String.format(strings.locale, "%.1f", it)} °C" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricTile(
                            icon = Icons.Rounded.DirectionsWalk,
                            tint = extraColors.tealAccent,
                            label = strings["hc_steps_today"],
                            value = snapshot.stepsToday?.let { "$it" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HealthMetricTile(
                            icon = Icons.Rounded.MonitorWeight,
                            tint = Color(0xFF0F766E),
                            label = strings["hc_weight"],
                            value = snapshot.weightKg?.let { "${String.format(strings.locale, "%.1f", it)} kg" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricTile(
                            icon = Icons.Rounded.Watch,
                            tint = MaterialTheme.colorScheme.primary,
                            label = strings["hc_height"],
                            value = snapshot.heightCm?.let { "$it cm" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Actions: Import to Vitals + Export to Health Connect + View on ICE Card
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                val count = healthConnectManager.importSnapshotToVitals(userHealthPrefsManager)
                                statusFeedback = if (count > 0) {
                                    strings.fmt("hc_imported_ok", count)
                                } else {
                                    strings["hc_import_none"]
                                }
                            },
                            enabled = snapshot.hasAnyData(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings["hc_btn_import"], maxLines = 1, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val res = healthConnectManager.exportVitalsToHealthConnect(lecturasVitales)
                                    statusFeedback = res.fold(
                                        onSuccess = { c ->
                                            if (c > 0) strings.fmt("hc_exported_ok", c) else strings["hc_export_none"]
                                        },
                                        onFailure = { strings["hc_sync_err"] }
                                    )
                                }
                            },
                            enabled = hasRead && lecturasVitales.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings["hc_btn_export"], maxLines = 1, fontSize = 12.sp)
                        }
                    }

                    Button(
                        onClick = onOpenEmergencyIce,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings["hc_btn_view_ice_qr"], fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Compatible Smartwatches & Setup Guide
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings["hc_compat_title"],
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Samsung Health / Galaxy Watch",
                            "Google Fit / Wear OS",
                            "Fitbit / Pixel Watch",
                            "Xiaomi Mi Fitness",
                            "Zepp / Amazfit",
                            "Garmin Connect",
                            "Huawei Health"
                        ).forEach { brand ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "⌚ $brand",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = strings["hc_compat_steps"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings["hc_privacy_note"],
                        style = MaterialTheme.typography.labelSmall,
                        color = extraColors.tealAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthMetricTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
