package com.tapachula.salud.presentation.inicio

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import com.tapachula.salud.data.clima.ClimaSaludManager
import com.tapachula.salud.data.health.HealthConnectManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.data.sismos.SismosManager
import com.tapachula.salud.data.update.AppUpdateManager
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.presentation.components.ClimaSaludCard
import com.tapachula.salud.presentation.components.UrgenciaCercanaCard
import com.tapachula.salud.presentation.navigation.Screen
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.presentation.triaje.OnlineSymptomLookupBlock
import com.tapachula.salud.presentation.triaje.OrientacionSintomaCard
import com.tapachula.salud.util.CentroActionsHelper
import com.tapachula.salud.util.OrientadorSintomasEngine

/**
 * Pantalla de Inicio intuitiva y guiada:
 * 1) Saludo contextual + buscador instantáneo + chips de necesidad real.
 * 2) Barra compacta de emergencia (911 · SOS · ICE QR).
 * 3) Guía rápida de 3 pasos (descartable en 1 toque para usuarios nuevos).
 * 4) Bloques claros: "¿Necesitas atención hoy?" y "Tu expediente personal" con estado en vivo.
 */
@Composable
fun InicioScreen(
    repository: SaludTapachulaRepository,
    updateManager: AppUpdateManager,
    userHealthPrefsManager: UserHealthPrefsManager,
    alarmManager: MedicationAlarmManager,
    healthConnectManager: HealthConnectManager,
    cartillaManager: CartillaDigitalManager,
    sismosManager: SismosManager,
    climaSaludManager: ClimaSaludManager,
    onNavigateTo: (String) -> Unit,
    onBuscarCentros: (query: String, openNow: Boolean, tipo: TipoCentro?) -> Unit,
    onVerCentroEnMapa: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()

    val centros by repository.centrosFlow.collectAsState()
    val favoritosIds by userHealthPrefsManager.favoritosIds.collectAsState()
    val fichaIce by userHealthPrefsManager.fichaIce.collectAsState()
    val perfilActivo by userHealthPrefsManager.perfilActivo.collectAsState()
    val tieneMascotas by userHealthPrefsManager.tieneMascotas.collectAsState()
    val mascotas by userHealthPrefsManager.mascotas.collectAsState()
    val recordatorios by alarmManager.recordatorios.collectAsState()
    val updateState by updateManager.uiState.collectAsState()
    val cartillas by cartillaManager.cartillas.collectAsState()
    val hcSnapshot by healthConnectManager.snapshot.collectAsState()
    val historialBusquedas by userHealthPrefsManager.historialBusquedas.collectAsState()
    val sismosState by sismosManager.uiState.collectAsState()

    LaunchedEffect(Unit) {
        sismosManager.actualizarSismos(forzar = false)
    }

    val uxPrefs = remember { context.getSharedPreferences("salud_tapachula_ux_prefs", Context.MODE_PRIVATE) }
    var showQuickGuide by remember { mutableStateOf(!uxPrefs.getBoolean("quick_guide_dismissed_v18", false)) }
    var quickQuery by remember { mutableStateOf("") }

    val sosShareLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        CentroActionsHelper.llamarEmergenciaDirecta(context)
    }

    val sosLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val ubicacion = CentroActionsHelper.obtenerUltimaUbicacion(context)
        sosShareLauncher.launch(CentroActionsHelper.crearIntentAlertaSos(fichaIce, ubicacion, strings))
    }

    fun enviarSos() {
        if (CentroActionsHelper.tienePermisoUbicacion(context)) {
            val ubicacion = CentroActionsHelper.obtenerUltimaUbicacion(context)
            sosShareLauncher.launch(CentroActionsHelper.crearIntentAlertaSos(fichaIce, ubicacion, strings))
        } else {
            sosLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.CALL_PHONE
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
    val cartillaActual = cartillas[perfilActivo]

    fun llamar(numero: String) = CentroActionsHelper.llamar(context, numero)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. SALUDO + BUSCADOR RÁPIDO "¿QUÉ NECESITAS HOY?"
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings["home_greeting_question"],
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onNavigateTo(Screen.MiSalud.route) }
                ) {
                    Text(
                        text = strings.perfilNombre(perfilActivo),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            OutlinedTextField(
                value = quickQuery,
                onValueChange = { quickQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = strings["home_quick_search_hint"],
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (quickQuery.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                userHealthPrefsManager.registrarBusquedaReciente(quickQuery.trim())
                                onBuscarCentros(quickQuery.trim(), false, null)
                                quickQuery = ""
                            }) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = strings["search_btn_go"],
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { quickQuery = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = strings["cd_clear"])
                            }
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        userHealthPrefsManager.registrarBusquedaReciente(quickQuery.trim())
                        onBuscarCentros(quickQuery.trim(), false, null)
                        quickQuery = ""
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extraColors.hairlineBorder
                )
            )

            // Búsquedas recientes (hasta 5) en 1 toque cuando el buscador está vacío
            if (quickQuery.isBlank() && historialBusquedas.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings["search_recent_title"],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = strings["search_recent_clear"],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { userHealthPrefsManager.limpiarHistorialBusquedas() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(historialBusquedas) { item ->
                        HomeQuickChip(
                            label = "🕒 $item",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { quickQuery = item }
                        )
                    }
                }
            }

            // RESULTADOS INSTANTÁNEOS EN VIVO AL ESCRIBIR SÍNTOMAS O SERVICIOS EN INICIO
            val queryTrim = quickQuery.trim()
            if (queryTrim.length >= 2) {
                val queryNorm = CentroActionsHelper.normalizarTexto(queryTrim)
                val matchesEnVivo = remember(centros, queryNorm, strings) {
                    centros
                        .map { it to CentroActionsHelper.puntajeCoincidenciaCentro(it, queryNorm, strings) }
                        .filter { it.second > 0 }
                        .sortedByDescending { it.second }
                        .map { it.first }
                }
                val guiasSintoma = remember(queryNorm) {
                    OrientadorSintomasEngine.buscarGuiasPorTexto(queryNorm)
                }

                // 1) ORIENTACIÓN MÉDICA INMEDIATA: QUÉ PODRÍA SER + QUÉ HACER ANTES DE IR A LA CLÍNICA
                if (guiasSintoma.isNotEmpty()) {
                    OrientacionSintomaCard(
                        guia = guiasSintoma.first(),
                        initiallyExpanded = true,
                        onSecondaryAction = { onNavigateTo(Screen.Triaje.route) },
                        secondaryActionLabel = strings["orient_see_more_guides"],
                        userHealthPrefsManager = userHealthPrefsManager,
                        onFilterLaboratorios = { onBuscarCentros("", false, TipoCentro.LABORATORIO) }
                    )
                }

                // 1b) ORIENTACIÓN MÉDICA EN LÍNEA (cuando hay Wi-Fi o datos móviles)
                OnlineSymptomLookupBlock(
                    query = queryTrim,
                    tieneGuiaOffline = guiasSintoma.isNotEmpty(),
                    onSecondaryAction = { onNavigateTo(Screen.Triaje.route) },
                    secondaryActionLabel = strings["orient_see_more_guides"],
                    userHealthPrefsManager = userHealthPrefsManager,
                    onFilterLaboratorios = { onBuscarCentros("", false, TipoCentro.LABORATORIO) }
                )

                // 2) CENTROS MÉDICOS RECOMENDADOS EN TAPACHULA JUSTO DEBAJO
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (matchesEnVivo.isEmpty()) {
                            Text(
                                text = strings["search_live_empty"],
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        } else {
                            Text(
                                text = strings.fmt("search_live_found_count", matchesEnVivo.size),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            matchesEnVivo.take(4).forEach { centro ->
                                Surface(
                                    onClick = {
                                        userHealthPrefsManager.registrarBusquedaReciente(queryTrim)
                                        onVerCentroEnMapa(centro.id)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalHospital,
                                            null,
                                            tint = Color(centro.tipo.colorHex),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = centro.nombre,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${strings.estadoHorario(CentroActionsHelper.evaluarEstadoHorario(centro))} · ${strings.tr(centro.localidad)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    userHealthPrefsManager.registrarBusquedaReciente(queryTrim)
                                    onBuscarCentros(queryTrim, false, null)
                                    quickQuery = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.fmt("search_live_see_all", matchesEnVivo.size),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Chips de acción inmediata en 1 toque
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    HomeQuickChip(
                        label = "🟢 ${strings["home_chip_open_now"]}",
                        tint = extraColors.tealAccent,
                        onClick = { onBuscarCentros("", true, null) }
                    )
                }
                item {
                    HomeQuickChip(
                        label = "🔬 ${strings["home_chip_studies"]}",
                        tint = Color(0xFF0284C7),
                        onClick = { onBuscarCentros("", false, TipoCentro.LABORATORIO) }
                    )
                }
                item {
                    HomeQuickChip(
                        label = "💊 ${strings["home_chip_pharmacies"]}",
                        tint = Color(0xFF2E7D32),
                        onClick = { onBuscarCentros("", false, TipoCentro.FARMACIA_CLINICA) }
                    )
                }
                item {
                    HomeQuickChip(
                        label = "🩺 ${strings["home_chip_feel_sick"]}",
                        tint = Color(0xFFD97706),
                        onClick = { onNavigateTo(Screen.Triaje.route) }
                    )
                }
                item {
                    HomeQuickChip(
                        label = "💉 ${strings["home_chip_vaccines"]}",
                        tint = Color(0xFF0891B2),
                        onClick = { onNavigateTo(Screen.CartillaDigital.route) }
                    )
                }
                item {
                    HomeQuickChip(
                        label = "📅 ${strings["tab_citas"]}",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigateTo(Screen.Citas.route) }
                    )
                }
                item {
                    HomeQuickChip(
                        label = "🌎 ${strings["sismos_tile_short"]}",
                        tint = Color(0xFFEA580C),
                        onClick = { onNavigateTo(Screen.Sismos.route) }
                    )
                }
            }
        }

        // 1b. CLIMA DE SALUD TAPACHULA + MONITOR DE SISMOS RECIENTES
        ClimaSaludCard(
            climaSaludManager = climaSaludManager,
            onOpenPrevencion = { onNavigateTo(Screen.Prevencion.route) }
        )

        val ultimoSismo = remember(sismosState.eventos) {
            sismosState.eventos.firstOrNull { it.distanciaTapachulaKm <= 300.0 }
                ?: sismosState.eventos.firstOrNull()
        }
        Surface(
            onClick = { onNavigateTo(Screen.Sismos.route) },
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFEA580C).copy(alpha = 0.08f),
            border = BorderStroke(0.75.dp, Color(0xFFEA580C).copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text("🌎", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings["sismos_home_banner_title"],
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEA580C)
                    )
                    Text(
                        text = if (ultimoSismo != null) {
                            val mag = String.format(java.util.Locale.US, "%.1f", ultimoSismo.magnitud)
                            "M $mag · ${ultimoSismo.lugar} (${ultimoSismo.distanciaTapachulaKm.toInt()} km · ${ultimoSismo.fuente})"
                        } else {
                            strings["sismos_home_banner_sub"]
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFFEA580C),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 2. BARRA COMPACTA DE EMERGENCIA (911 · SOS · ICE QR)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = extraColors.danger.copy(alpha = 0.09f),
            border = BorderStroke(0.75.dp, extraColors.danger.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { llamar("911") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extraColors.danger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(0.95f)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("911", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = { enviarSos() },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, extraColors.danger.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = extraColors.danger
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1.1f)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings["home_btn_sos_short"],
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { onNavigateTo(Screen.EmergencyIceQr.route) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, extraColors.danger.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1.05f)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = extraColors.danger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ICE QR",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
        }

        // 2b. HOSPITAL 24H Y FARMACIA MÁS CERCANOS EN 1 TOQUE
        UrgenciaCercanaCard(centros = centros)

        // 3. GUÍA RÁPIDA DE BIENVENIDA (DESCARTABLE EN 1 TOQUE)
        if (showQuickGuide) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = extraColors.tealSoft,
                border = BorderStroke(1.dp, extraColors.tealAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.TipsAndUpdates, null, tint = extraColors.tealAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings["home_guide_title"],
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = extraColors.tealAccent
                            )
                        }
                        TextButton(
                            onClick = {
                                showQuickGuide = false
                                uxPrefs.edit().putBoolean("quick_guide_dismissed_v18", true).apply()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(strings["home_guide_dismiss"], fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = strings["home_guide_body"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // 4. SECCIÓN: ¿NECESITAS ATENCIÓN HOY?
        Text(
            text = strings["home_sec_care"],
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        HomeFeatureRowCard(
            icon = Icons.Rounded.MedicalServices,
            accent = Color(0xFFD97706),
            title = strings["home_card_triage_title"],
            subtitle = strings["home_card_triage_sub"],
            badge = "Offline",
            onClick = { onNavigateTo(Screen.Triaje.route) }
        )

        HomeFeatureRowCard(
            icon = Icons.Rounded.LocalHospital,
            accent = MaterialTheme.colorScheme.primary,
            title = strings["home_card_centers_title"],
            subtitle = strings.fmt("home_card_centers_sub", totalCentros),
            badge = strings.fmt("metric_unidades", totalCentros),
            onClick = { onNavigateTo(Screen.Centros.route) }
        )

        HomeFeatureRowCard(
            icon = Icons.Rounded.CalendarMonth,
            accent = MaterialTheme.colorScheme.secondary,
            title = strings["tile_citas"],
            subtitle = strings["misalud_citas_sub"],
            badge = strings.fmt("metric_portales", totalPortales),
            onClick = { onNavigateTo(Screen.Citas.route) }
        )

        // 5. SECCIÓN: TU EXPEDIENTE PERSONAL (CON ESTADO EN VIVO)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = strings["home_sec_personal"],
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(onClick = { onNavigateTo(Screen.MiSalud.route) }) {
                Text(strings["home_see_all"], fontWeight = FontWeight.SemiBold)
            }
        }

        val vacCount = cartillaActual?.vacunas?.size ?: 0
        HomeFeatureRowCard(
            icon = Icons.Rounded.Badge,
            accent = Color(0xFF0284C7),
            title = strings["cartilla_screen_title"],
            subtitle = if (vacCount > 0) {
                strings.fmt("home_cartilla_saved_sub", vacCount)
            } else {
                strings["cartilla_screen_sub"]
            },
            badge = if (vacCount > 0) "$vacCount 💉" else "OCR",
            onClick = { onNavigateTo(Screen.CartillaDigital.route) }
        )

        val proximaAlarma = alarmasActivas.firstOrNull()
        HomeFeatureRowCard(
            icon = Icons.Rounded.Alarm,
            accent = MaterialTheme.colorScheme.primary,
            title = strings["medicinas_y_alarmas"],
            subtitle = if (proximaAlarma != null) {
                strings.fmt(
                    "proxima_alarma",
                    proximaAlarma.nombre,
                    alarmManager.formatearProximoDisparo(proximaAlarma.siguienteDisparoMs, strings)
                )
            } else {
                strings["programar_tomas_hint"]
            },
            badge = if (alarmasActivas.isNotEmpty()) {
                strings.fmt("alarmas_activas_count", alarmasActivas.size)
            } else {
                strings["btn_configurar"]
            },
            onClick = { onNavigateTo(Screen.Medicinas.route) }
        )

        HomeFeatureRowCard(
            icon = Icons.Rounded.Watch,
            accent = Color(0xFF7C3AED),
            title = strings["hc_screen_title"],
            subtitle = if (hcSnapshot.hasAnyData()) {
                healthConnectManager.formatCompactSummary(strings).ifBlank { strings["hc_screen_sub"] }
            } else {
                strings["hc_screen_sub"]
            },
            badge = hcSnapshot.heartRateBpm?.let { "$it bpm" } ?: "Health",
            onClick = { onNavigateTo(Screen.SaludConectada.route) }
        )

        // 6. AVISOS OTA Y GUÍAS DE PREVENCIÓN EN TAPACHULA
        if (updateState.activeAvisos.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.09f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings["avisos_campanas_titulo"],
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    updateState.activeAvisos.take(3).forEach { aviso ->
                        Text(
                            text = "• ${strings.tr(aviso.titulo)} (${strings.tr(aviso.vigencia)})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.tr(aviso.detalle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HomeFeatureRowCard(
            icon = Icons.Rounded.Healing,
            accent = extraColors.warning,
            title = strings["tile_prevencion"],
            subtitle = strings.fmt("metric_guias", totalGuias),
            badge = "$totalGuias",
            onClick = { onNavigateTo(Screen.Prevencion.route) }
        )

        // FAVORITOS GUARDADOS
        if (centrosFavoritos.isNotEmpty()) {
            Text(
                text = strings["mis_favoritas"],
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            centrosFavoritos.take(4).forEach { centro ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onVerCentroEnMapa(centro.id) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = extraColors.warning, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = centro.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.tr(centro.horario),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // MASCOTAS (solo si el usuario activó que tiene mascotas)
        if (tieneMascotas) {
            HomeFeatureRowCard(
                icon = Icons.Rounded.Pets,
                accent = Color(0xFF0F766E),
                title = strings.fmt("cartilla_mascotas", mascotas.size),
                subtitle = strings["mascotas_si_sub"],
                badge = "${mascotas.size}",
                onClick = { onNavigateTo(Screen.Perfil.route) }
            )
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun HomeQuickChip(
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.30f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun HomeFeatureRowCard(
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
                shape = RoundedCornerShape(13.dp),
                color = accent.copy(alpha = 0.13f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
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
