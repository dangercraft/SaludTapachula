package com.tapachula.salud.presentation.perfil

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.local.FichaMedicaIce
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.data.update.AppUpdateManager
import com.tapachula.salud.presentation.centros.PillFilterItem
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerfilScreen(
    repository: SaludTapachulaRepository,
    updateManager: AppUpdateManager,
    userHealthPrefsManager: UserHealthPrefsManager,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onOpenMedicinas: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val updateState by updateManager.uiState.collectAsState()
    val centros by repository.centrosFlow.collectAsState()
    val fichaIce by userHealthPrefsManager.fichaIce.collectAsState()
    val perfilesFamiliares by userHealthPrefsManager.perfilesFamiliares.collectAsState()
    val perfilActivo by userHealthPrefsManager.perfilActivo.collectAsState()
    val mapaSoloOffline by userHealthPrefsManager.mapaSoloOffline.collectAsState()
    val largeTextMode by userHealthPrefsManager.largeTextMode.collectAsState()
    val idiomaCodigo by userHealthPrefsManager.idiomaCodigo.collectAsState()
    val tieneMascotas by userHealthPrefsManager.tieneMascotas.collectAsState()
    val mascotas by userHealthPrefsManager.mascotas.collectAsState()
    val cacheMapaMb = remember { userHealthPrefsManager.calcularCacheMapaMb() }
    val scrollState = rememberScrollState()

    var nuevoFamiliar by remember { mutableStateOf("") }
    var nombreMascota by remember { mutableStateOf("") }
    var especieMascota by remember { mutableStateOf("Perro") }
    var vacunaMascota by remember { mutableStateOf("") }
    var desparasitacionMascota by remember { mutableStateOf("") }

    var mostrarConfigServidor by remember { mutableStateOf(false) }
    var mostrarFichaIce by remember { mutableStateOf(false) }
    var urlEditable by remember(updateState.manifestUrl) { mutableStateOf(updateState.manifestUrl) }
    var nombreIce by remember(fichaIce) { mutableStateOf(fichaIce.nombreCompleto) }
    var sangreIce by remember(fichaIce) { mutableStateOf(fichaIce.tipoSangre) }
    var alergiasIce by remember(fichaIce) { mutableStateOf(fichaIce.alergias) }
    var padecimientosIce by remember(fichaIce) { mutableStateOf(fichaIce.padecimientos) }
    var nssIce by remember(fichaIce) { mutableStateOf(fichaIce.nssOCurp) }
    var contactoNombreIce by remember(fichaIce) { mutableStateOf(fichaIce.contactoNombre) }
    var contactoTelIce by remember(fichaIce) { mutableStateOf(fichaIce.contactoTelefono) }
    var fichaGuardadaOk by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Barra superior contextual de retorno rápido
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = CircleShape,
                color = extraColors.tonalSurface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onVolver)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = strings.perfilTitulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.perfilSubtitulo,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Tarjeta de identidad / versión instalada
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(extraColors.heroStart, extraColors.heroEnd)
                    )
                )
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Salud Tapachula",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Versión instalada: v${updateState.currentVersionName} (build ${updateState.currentVersionCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Catálogo activo: Rev. ${updateState.appliedCatalogRevision} · ${centros.size} unidades médicas",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Tarjeta principal: Actualizaciones en línea
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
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
                        Icon(
                            imageVector = if (updateState.hasApkUpdate) Icons.Rounded.SystemUpdate else Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Centro de Actualizaciones",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    updateState.lastCheckAt?.let { fecha ->
                        Text(
                            text = fecha,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Caja de estado
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (updateState.errorMessage != null) {
                        extraColors.danger.copy(alpha = 0.12f)
                    } else {
                        extraColors.tonalSurface
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (updateState.errorMessage != null) {
                                    Icons.Rounded.Info
                                } else {
                                    Icons.Rounded.CheckCircle
                                },
                                contentDescription = null,
                                tint = if (updateState.errorMessage != null) {
                                    extraColors.danger
                                } else {
                                    extraColors.success
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = updateState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!updateState.errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Detalle: ${updateState.errorMessage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.danger
                            )
                        }
                    }
                }

                if (updateState.isDownloadingApk) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { updateState.downloadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = "Descargando paquete: ${updateState.downloadProgress}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Button(
                    onClick = { updateManager.buscarActualizaciones(autoAplicarCatalogo = true) },
                    enabled = !updateState.isChecking && !updateState.isDownloadingApk,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (updateState.isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Comprobando en línea...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Buscar actualizaciones en línea")
                    }
                }

                // Detalles del manifiesto remoto cuando ya se consultó
                val manifest = updateState.latestManifest
                if (manifest != null) {
                    HorizontalDivider(thickness = 0.75.dp, color = extraColors.hairlineBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Última versión publicada: v${manifest.latestVersionName} (build ${manifest.latestVersionCode}) · Catálogo Rev. ${manifest.catalogRevision}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (manifest.publishedAt.isNotBlank()) {
                            Text(
                                text = "Fecha: ${manifest.publishedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = manifest.changelog,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (updateState.hasApkUpdate) {
                        FilledTonalButton(
                            onClick = {
                                if (updateState.downloadedApkPath != null && !updateState.isDownloadingApk) {
                                    updateManager.reabrirInstaladorDescargado()
                                } else {
                                    updateManager.descargarEInstalarApk()
                                }
                            },
                            enabled = !updateState.isDownloadingApk,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (updateState.downloadedApkPath != null) {
                                    "Instalar v${manifest.latestVersionName} descargada"
                                } else {
                                    "Descargar e instalar v${manifest.latestVersionName}"
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "Nota: Las nuevas clínicas, farmacias y teléfonos se actualizan al instante en línea sin reinstalar la app. Si hay una nueva función de código, puedes descargar e instalar el paquete desde aquí.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Ficha Médica de Emergencia (ICE) 100% local
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mostrarFichaIce = !mostrarFichaIce }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = extraColors.danger
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Ficha Médica ICE ($perfilActivo)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (fichaIce.estaCompleta()) {
                                    "Guardada localmente · Tipo ${fichaIce.tipoSangre.ifBlank { "sin definir" }}"
                                } else {
                                    "Toca para guardar sangre, alergias y contacto ICE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (mostrarFichaIce) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = mostrarFichaIce) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Integrante de la familia",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            perfilesFamiliares.forEach { fam ->
                                PillFilterItem(
                                    label = fam,
                                    selected = perfilActivo == fam,
                                    onClick = {
                                        userHealthPrefsManager.seleccionarPerfil(fam)
                                        fichaGuardadaOk = false
                                    }
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nuevoFamiliar,
                                onValueChange = { nuevoFamiliar = it },
                                label = { Text("Agregar familiar (ej. Hijo)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    userHealthPrefsManager.agregarPerfilFamiliar(nuevoFamiliar)
                                    nuevoFamiliar = ""
                                    fichaGuardadaOk = false
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Agregar")
                            }
                        }
                        HorizontalDivider(thickness = 0.75.dp, color = extraColors.hairlineBorder)
                        OutlinedTextField(
                            value = nombreIce,
                            onValueChange = { nombreIce = it; fichaGuardadaOk = false },
                            label = { Text("Nombre completo") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Tipo de sangre",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-").forEach { tipo ->
                                PillFilterItem(
                                    label = tipo,
                                    selected = sangreIce == tipo,
                                    onClick = { sangreIce = tipo; fichaGuardadaOk = false }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = alergiasIce,
                            onValueChange = { alergiasIce = it; fichaGuardadaOk = false },
                            label = { Text("Alergias (ej. Penicilina, ninguna)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = padecimientosIce,
                            onValueChange = { padecimientosIce = it; fichaGuardadaOk = false },
                            label = { Text("Padecimientos / Medicación habitual") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nssIce,
                            onValueChange = { nssIce = it; fichaGuardadaOk = false },
                            label = { Text("NSS / CURP / Póliza") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contactoNombreIce,
                            onValueChange = { contactoNombreIce = it; fichaGuardadaOk = false },
                            label = { Text("Nombre de contacto de emergencia") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contactoTelIce,
                            onValueChange = { contactoTelIce = it; fichaGuardadaOk = false },
                            label = { Text("Teléfono de emergencia") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    userHealthPrefsManager.guardarFichaIce(
                                        FichaMedicaIce(
                                            nombreCompleto = nombreIce,
                                            tipoSangre = sangreIce,
                                            alergias = alergiasIce,
                                            padecimientos = padecimientosIce,
                                            nssOCurp = nssIce,
                                            contactoNombre = contactoNombreIce,
                                            contactoTelefono = contactoTelIce
                                        )
                                    )
                                    fichaGuardadaOk = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Guardar ficha")
                            }
                            if (fichaIce.estaCompleta()) {
                                OutlinedButton(
                                    onClick = {
                                        CentroActionsHelper.compartirTexto(
                                            context,
                                            userHealthPrefsManager.generarTextoCompartibleIce(),
                                            "Compartir Ficha Médica ICE"
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Enviar")
                                }
                            }
                        }
                        if (fichaGuardadaOk) {
                            Text(
                                text = "✓ Ficha guardada en tu dispositivo sin conexión",
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.success,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Acceso rápido a Alarmas de Medicamentos
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenMedicinas)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Medicinas y Alarmas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Gestiona horarios y recordatorios de tus medicinas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // Mapa sin conexión (icono de nube solo en Perfil)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { userHealthPrefsManager.toggleMapaSoloOffline() }
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (mapaSoloOffline) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (mapaSoloOffline) extraColors.warning else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (mapaSoloOffline) "Mapa en modo sin conexión" else "Mapa en línea con caché local",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val mbTxt = String.format("%.1f MB", cacheMapaMb)
                        Text(
                            text = "Calles guardadas en memoria: $mbTxt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = mapaSoloOffline,
                    onCheckedChange = { userHealthPrefsManager.toggleMapaSoloOffline() }
                )
            }
        }

        // ¿Tienes animales o mascotas? + Cartilla rápida veterinaria
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { userHealthPrefsManager.setTieneMascotas(!tieneMascotas) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = Color(0xFF0D9488L)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "¿Tienes animales o mascotas?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (tieneMascotas) {
                                    "Sí · Cartilla y recordatorios veterinarios activos"
                                } else {
                                    "No · Ocultar tarjetas de mascotas en Inicio"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = tieneMascotas,
                        onCheckedChange = { userHealthPrefsManager.setTieneMascotas(it) }
                    )
                }

                AnimatedVisibility(visible = tieneMascotas) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(thickness = 0.75.dp, color = extraColors.hairlineBorder)
                        Text(
                            text = "Cartilla rápida de mascotas (${mascotas.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        mascotas.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extraColors.tonalSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${m.nombre} (${m.especie})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val info = listOfNotNull(
                                            m.ultimaVacuna.takeIf { it.isNotBlank() }?.let { "Antirrábica: $it" },
                                            m.ultimaDesparasitacion.takeIf { it.isNotBlank() }?.let { "Desparasit.: $it" }
                                        ).joinToString(" · ").ifBlank { "Sin fechas registradas aún" }
                                        Text(
                                            text = info,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = onOpenMedicinas) {
                                        Text("Alarma Vet", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar mascota",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { userHealthPrefsManager.eliminarMascota(m.id) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = nombreMascota,
                            onValueChange = { nombreMascota = it },
                            label = { Text("Nombre de tu mascota (ej. Max)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Perro", "Gato", "Otro").forEach { esp ->
                                PillFilterItem(
                                    label = esp,
                                    selected = especieMascota == esp,
                                    onClick = { especieMascota = esp }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = vacunaMascota,
                                onValueChange = { vacunaMascota = it },
                                label = { Text("Última antirrábica") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = desparasitacionMascota,
                                onValueChange = { desparasitacionMascota = it },
                                label = { Text("Desparasitación") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                userHealthPrefsManager.guardarMascota(
                                    nombreMascota,
                                    especieMascota,
                                    vacunaMascota,
                                    desparasitacionMascota
                                )
                                nombreMascota = ""
                                vacunaMascota = ""
                                desparasitacionMascota = ""
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Agregar mascota a cartilla")
                        }
                    }
                }
            }
        }

        // Modo lectura fácil (Letra grande)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { userHealthPrefsManager.toggleLargeTextMode() }
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.FormatSize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Modo lectura fácil (Letra grande)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (largeTextMode) "Activado · Textos ampliados en toda la app" else "Aumenta el tamaño de letra para mejor lectura",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = largeTextMode,
                    onCheckedChange = { userHealthPrefsManager.toggleLargeTextMode() }
                )
            }
        }

        // Modo bilingüe (Español / English)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { userHealthPrefsManager.toggleIdioma() }
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.idiomaLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.idiomaSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = idiomaCodigo == "en",
                    onCheckedChange = { userHealthPrefsManager.toggleIdioma() }
                )
            }
        }

        // Apariencia y tema
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleTheme)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isDarkMode) "Modo oscuro activado" else "Modo claro activado",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Cambia la apariencia visual de toda la app",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = isDarkMode,
                    onCheckedChange = { onToggleTheme() }
                )
            }
        }

        // Configuración avanzada del endpoint en línea
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mostrarConfigServidor = !mostrarConfigServidor }
                ) {
                    Text(
                        text = "Fuente de actualizaciones en línea",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (mostrarConfigServidor) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = mostrarConfigServidor) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = urlEditable,
                            onValueChange = { urlEditable = it },
                            label = { Text("URL JSON de actualizaciones") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    updateManager.restaurarUrlOficial()
                                    urlEditable = AppUpdateManager.DEFAULT_MANIFEST_URL
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("URL oficial")
                            }
                            TextButton(
                                onClick = { updateManager.actualizarManifestUrl(urlEditable) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Guardar URL")
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
