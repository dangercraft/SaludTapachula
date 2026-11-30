package com.tapachula.salud.presentation.inicio

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.data.update.AppUpdateManager
import com.tapachula.salud.presentation.navigation.Screen
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.util.CentroActionsHelper

@Composable
fun InicioScreen(
    repository: SaludTapachulaRepository,
    updateManager: AppUpdateManager,
    userHealthPrefsManager: UserHealthPrefsManager,
    alarmManager: MedicationAlarmManager,
    onNavigateTo: (String) -> Unit,
    onVerCentroEnMapa: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val scrollState = rememberScrollState()

    val centros by repository.centrosFlow.collectAsState()
    val favoritosIds by userHealthPrefsManager.favoritosIds.collectAsState()
    val fichaIce by userHealthPrefsManager.fichaIce.collectAsState()
    val tieneMascotas by userHealthPrefsManager.tieneMascotas.collectAsState()
    val mascotas by userHealthPrefsManager.mascotas.collectAsState()
    val recordatorios by alarmManager.recordatorios.collectAsState()
    val updateState by updateManager.uiState.collectAsState()

    val sosLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val ubicacion = CentroActionsHelper.obtenerUltimaUbicacion(context)
        CentroActionsHelper.enviarAlertaSos(context, fichaIce, ubicacion)
    }

    fun enviarSos() {
        if (CentroActionsHelper.tienePermisoUbicacion(context)) {
            val ubicacion = CentroActionsHelper.obtenerUltimaUbicacion(context)
            CentroActionsHelper.enviarAlertaSos(context, fichaIce, ubicacion)
        } else {
            sosLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val totalCentros = centros.size
    val totalPortales = remember { repository.obtenerPortalesCitas().size }
    val totalGuias = remember { repository.obtenerConsejosSalud().size }
    val centrosFavoritos = remember(centros, favoritosIds) {
        centros.filter { favoritosIds.contains(it.id) }
    }
    val alarmasActivas = remember(recordatorios) {
        recordatorios.filter { it.activo }.sortedBy { it.siguienteDisparoMs }
    }

    fun llamar(numero: String) = CentroActionsHelper.llamar(context, numero)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // HERO CARD ESTILO APPLE HEALTH
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(extraColors.heroStart, extraColors.heroEnd)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(extraColors.success)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Tapachula · Región Soconusco",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = "Tu red de salud en un toque",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )

                Text(
                    text = "Hospitales 24h, clínicas públicas y privadas, farmacias con consultorio, salud animal, citas médicas y mapa GPS de Tapachula.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        }

        // TARJETA COMPACTA DE AUXILIO RÁPIDO (911 · CRUZ ROJA · PROTECCIÓN CIVIL)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = extraColors.danger.copy(alpha = 0.09f),
            border = BorderStroke(0.75.dp, extraColors.danger.copy(alpha = 0.28f)),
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extraColors.danger.copy(alpha = 0.16f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = extraColors.danger,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Auxilio Rápido 24h",
                                style = MaterialTheme.typography.titleMedium,
                                color = extraColors.danger,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Marcación inmediata sin permisos extra",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { llamar("911") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extraColors.danger,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("911", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = { llamar("9626261949") },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.9.dp, extraColors.danger.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalHospital,
                            contentDescription = null,
                            tint = extraColors.danger,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Cruz Roja",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { llamar("9626261085") },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Prot. Civil",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = { enviarSos() },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.9.dp, extraColors.danger.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = extraColors.danger
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Enviar alerta SOS (GPS + Ficha ICE)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // CUADRÍCULA 2x2 CON MICRO-MÉTRICAS REALES
        Text(
            text = "Servicios Principales",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardQuickTile(
                titulo = "Centros",
                metrica = "$totalCentros unidades",
                icono = Icons.Rounded.LocalHospital,
                acento = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTo(Screen.Centros.route) }
            )
            DashboardQuickTile(
                titulo = "Citas Médicas",
                metrica = "$totalPortales portales",
                icono = Icons.Rounded.CalendarMonth,
                acento = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTo(Screen.Citas.route) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardQuickTile(
                titulo = "Mapa",
                metrica = "GPS en vivo",
                icono = Icons.Rounded.Map,
                acento = Color(0xFF0D9488L),
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTo(Screen.Mapa.route) }
            )
            DashboardQuickTile(
                titulo = "Prevención",
                metrica = "$totalGuias guías",
                icono = Icons.Rounded.Healing,
                acento = extraColors.warning,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTo(Screen.Prevencion.route) }
            )
        }

        // TARJETA INTERACTIVA DE RECORDATORIOS Y MEDICINAS
        val proximaAlarma = alarmasActivas.firstOrNull()
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { onNavigateTo(Screen.Medicinas.route) }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Medicinas y Alarmas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (proximaAlarma != null) {
                                "Próxima: ${proximaAlarma.nombre} · ${alarmManager.formatearProximoDisparo(proximaAlarma.siguienteDisparoMs)}"
                            } else {
                                "Programa tomas cada 6, 8, 12 o 24 h"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = if (alarmasActivas.isNotEmpty()) "${alarmasActivas.size} activas" else "Configurar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // AVISOS Y CAMPAÑAS ACTIVAS EN TAPACHULA (VÍA OTA)
        if (updateState.activeAvisos.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.09f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Avisos y Campañas en Tapachula",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    updateState.activeAvisos.forEach { aviso ->
                        Column {
                            Text(
                                text = "• ${aviso.titulo} (${aviso.vigencia})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = aviso.detalle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // MIS UNIDADES FAVORITAS
        if (centrosFavoritos.isNotEmpty()) {
            Text(
                text = "Mis Unidades Favoritas",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            centrosFavoritos.take(4).forEach { fav ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0BL),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = fav.nombre,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = fav.tipo.etiqueta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (fav.telefono.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { llamar(fav.telefono) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Llamar", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = { onVerCentroEnMapa(fav.id) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Mapa", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // ACCESO RÁPIDO A FICHA MÉDICA ICE
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = extraColors.tonalSurface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { onNavigateTo(Screen.Perfil.route) }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Ficha Médica de Emergencia (ICE)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (fichaIce.estaCompleta()) {
                                listOfNotNull(
                                    fichaIce.tipoSangre.takeIf { it.isNotBlank() }?.let { "Sangre: $it" },
                                    fichaIce.contactoTelefono.takeIf { it.isNotBlank() }?.let { "Tel ICE: $it" }
                                ).joinToString(" · ").ifBlank { "Ficha lista en tu Perfil" }
                            } else {
                                "Guarda tu tipo de sangre, alergias y contacto de emergencia"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "Abrir",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // SALUD ANIMAL Y CARTILLA DE MASCOTAS (solo si el usuario activó que tiene animales en Perfil)
        if (tieneMascotas) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onNavigateTo(Screen.Perfil.route) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = Color(0xFF0D9488L)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Salud Animal · Mis Mascotas",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (mascotas.isEmpty()) {
                                    "Registra vacunas y desparasitación en tu Perfil"
                                } else {
                                    mascotas.joinToString(", ") { "${it.nombre} (${it.especie})" }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "Ver",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF0D9488L),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // RED HOSPITALARIA DE TAPACHULA (2º NIVEL Y 3ER NIVEL)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MedicalServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Red Hospitalaria de Tapachula",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "• Hospital General de Tapachula (2º Nivel · 24h): Urgencias abiertas, cirugía, obstetricia y hospitalización en Carr. Antiguo Aeropuerto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "• HRAE \"Ciudad Salud\" (3er Nivel · Alta Especialidad): Atención de alta complejidad (oncología, cardiología, neurocirugía) en Carr. Puerto Madero Km 15+200 mediante hoja de referencia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DashboardQuickTile(
    titulo: String,
    metrica: String,
    icono: ImageVector,
    acento: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = acento.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icono,
                            contentDescription = null,
                            tint = acento,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extraColors.tonalSurface
                ) {
                    Text(
                        text = metrica,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1
                    )
                }
            }

            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
