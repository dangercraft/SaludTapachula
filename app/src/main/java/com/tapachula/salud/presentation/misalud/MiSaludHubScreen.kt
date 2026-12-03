package com.tapachula.salud.presentation.misalud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import com.tapachula.salud.data.citas.CitasAgendaManager
import com.tapachula.salud.data.health.HealthConnectManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.ResumenClinicoPdfGenerator

/**
 * Centro unificado "Mi Salud": agrupa de forma clara e intuitiva todo el expediente personal
 * y familiar (Ficha ICE + QR, Cartilla Digital OCR, Medicinas/Alarmas/Vitales, Smartwatch y Citas).
 */
@Composable
fun MiSaludHubScreen(
    repository: SaludTapachulaRepository,
    userHealthPrefsManager: UserHealthPrefsManager,
    alarmManager: MedicationAlarmManager,
    healthConnectManager: HealthConnectManager,
    cartillaManager: CartillaDigitalManager,
    citasAgendaManager: CitasAgendaManager,
    onOpenCartilla: () -> Unit,
    onOpenMedicinas: () -> Unit,
    onOpenSmartwatch: () -> Unit,
    onOpenIceQr: () -> Unit,
    onOpenCitas: () -> Unit,
    onOpenPerfil: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val perfiles by userHealthPrefsManager.perfilesFamiliares.collectAsState()
    val perfilActivo by userHealthPrefsManager.perfilActivo.collectAsState()
    val fichaIce by userHealthPrefsManager.fichaIce.collectAsState()
    val recordatorios by alarmManager.recordatorios.collectAsState()
    val vitales by userHealthPrefsManager.lecturasVitales.collectAsState()
    val cartillas by cartillaManager.cartillas.collectAsState()
    val hcSnapshot by healthConnectManager.snapshot.collectAsState()
    val citasAgendadas by citasAgendaManager.citas.collectAsState()

    val cartillaActual = cartillas[perfilActivo]
    val alarmasActivas = remember(recordatorios) { recordatorios.filter { it.activo } }
    val totalPortales = remember { repository.obtenerPortalesCitas().size }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera + selector familiar claro
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings["misalud_title"],
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings["misalud_sub"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(perfiles) { p ->
                        FilterChip(
                            selected = p == perfilActivo,
                            onClick = { userHealthPrefsManager.seleccionarPerfil(p) },
                            label = { Text(strings.perfilNombre(p)) }
                        )
                    }
                }
            }
        }

        // Tarjeta Hero: Ficha Médica de Emergencia (ICE + QR)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(extraColors.heroStart, extraColors.heroEnd)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.MedicalInformation, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.fmt("misalud_ice_card_title", strings.perfilNombre(perfilActivo)),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (fichaIce.estaCompleta()) {
                                        val name = fichaIce.nombreCompleto.ifBlank { strings.perfilNombre(perfilActivo) }
                                        val alerg = fichaIce.alergias.ifBlank { strings["ice_sin_definir"] }
                                        "$name · ${strings["ice_qr_allergies_label"]}: $alerg"
                                    } else {
                                        strings["misalud_ice_incomplete"]
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (fichaIce.tipoSangre.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                                Text(
                                    text = fichaIce.tipoSangre,
                                    color = extraColors.danger,
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOpenIceQr,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = extraColors.heroStart
                            ),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings["misalud_btn_show_qr"], fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenPerfil,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings["misalud_btn_edit"], maxLines = 1)
                        }
                    }
                }
            }
        }

        // Tarjetas claras de funciones personales con estado real en vivo
        item {
            val vacCount = cartillaActual?.vacunas?.size ?: 0
            val cartillaBadge = if (vacCount > 0) {
                strings.fmt("cartilla_tab_vacunas", vacCount)
            } else {
                "OCR"
            }
            val cartillaSub = if (cartillaActual?.tieneDatosPortada() == true) {
                listOf(cartillaActual.curp, cartillaActual.unidadMedica)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { strings["cartilla_screen_sub"] }
            } else {
                strings["cartilla_screen_sub"]
            }

            MiSaludActionCard(
                icon = Icons.Rounded.Badge,
                accent = Color(0xFF0284C7),
                title = strings["cartilla_screen_title"],
                subtitle = cartillaSub,
                badge = cartillaBadge,
                onClick = onOpenCartilla
            )
        }

        item {
            val medBadge = if (alarmasActivas.isNotEmpty()) {
                strings.fmt("alarmas_activas_count", alarmasActivas.size)
            } else {
                strings["btn_configurar"]
            }
            val medSub = if (vitales.isNotEmpty()) {
                strings.fmt("misalud_med_vitals_summary", alarmasActivas.size, vitales.size)
            } else {
                strings["programar_tomas_hint"]
            }

            MiSaludActionCard(
                icon = Icons.Rounded.Alarm,
                accent = MaterialTheme.colorScheme.primary,
                title = strings["medicinas_y_alarmas"],
                subtitle = medSub,
                badge = medBadge,
                onClick = onOpenMedicinas
            )
        }

        item {
            val watchSub = if (hcSnapshot.hasAnyData()) {
                healthConnectManager.formatCompactSummary(strings).ifBlank { strings["hc_screen_sub"] }
            } else {
                strings["hc_screen_sub"]
            }
            val watchBadge = hcSnapshot.heartRateBpm?.let { "$it bpm" }
                ?: hcSnapshot.stepsToday?.let { "$it" }
                ?: "Health"

            MiSaludActionCard(
                icon = Icons.Rounded.Watch,
                accent = Color(0xFF7C3AED),
                title = strings["hc_screen_title"],
                subtitle = watchSub,
                badge = watchBadge,
                onClick = onOpenSmartwatch
            )
        }

        item {
            val citasBadge = if (citasAgendadas.isNotEmpty()) {
                strings.fmt("citas_agenda_badge", citasAgendadas.size)
            } else {
                strings.fmt("metric_portales", totalPortales)
            }
            MiSaludActionCard(
                icon = Icons.Rounded.CalendarMonth,
                accent = MaterialTheme.colorScheme.secondary,
                title = strings["tile_citas"],
                subtitle = strings["misalud_citas_sub"],
                badge = citasBadge,
                onClick = onOpenCitas
            )
        }

        item {
            MiSaludActionCard(
                icon = Icons.Rounded.PictureAsPdf,
                accent = Color(0xFFDC2626),
                title = strings["pdf_card_title"],
                subtitle = strings["pdf_card_sub"],
                badge = "PDF",
                onClick = {
                    ResumenClinicoPdfGenerator.generarYCompartir(
                        context = context,
                        userHealthPrefsManager = userHealthPrefsManager,
                        alarmManager = alarmManager,
                        cartillaManager = cartillaManager,
                        citasManager = citasAgendaManager,
                        strings = strings
                    )
                }
            )
        }

        item {
            MiSaludActionCard(
                icon = Icons.Rounded.Settings,
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                title = strings["misalud_settings_title"],
                subtitle = strings["misalud_settings_sub"],
                badge = null,
                onClick = onOpenPerfil
            )
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun MiSaludActionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badge: String?,
    onClick: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.13f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!badge.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
