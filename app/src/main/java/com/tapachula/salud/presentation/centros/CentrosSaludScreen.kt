package com.tapachula.salud.presentation.centros

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.domain.model.CentroSalud
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.presentation.triaje.OnlineSymptomLookupBlock
import com.tapachula.salud.presentation.triaje.OrientacionSintomaCard
import com.tapachula.salud.util.CentroActionsHelper
import com.tapachula.salud.util.EstadoHorario
import com.tapachula.salud.util.OnlineSintomasSearcher
import com.tapachula.salud.util.OrientadorSintomasEngine
import kotlinx.coroutines.delay

@Composable
fun CentrosSaludScreen(
    repository: SaludTapachulaRepository,
    userHealthPrefsManager: UserHealthPrefsManager,
    onVerEnMapa: (String) -> Unit,
    onOpenTriaje: () -> Unit = {},
    consultaInicial: String = "",
    soloAbiertosInicial: Boolean = false,
    categoriaInicial: TipoCentro? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val centros by repository.centrosFlow.collectAsState()
    val favoritosIds by userHealthPrefsManager.favoritosIds.collectAsState()
    val historialBusquedas by userHealthPrefsManager.historialBusquedas.collectAsState()

    var categoriaSeleccionada by remember(categoriaInicial) { mutableStateOf(categoriaInicial) }
    var soloAbiertosAhora by remember(soloAbiertosInicial) { mutableStateOf(soloAbiertosInicial) }
    var solo24h by remember { mutableStateOf(false) }
    var soloFavoritos by remember { mutableStateOf(false) }
    var ordenarPorCercania by remember { mutableStateOf(false) }
    var textoBusqueda by remember(consultaInicial) { mutableStateOf(consultaInicial) }
    var userLocation by remember { mutableStateOf(CentroActionsHelper.obtenerUltimaUbicacion(context)) }
    var centroAReportar by remember { mutableStateOf<CentroSalud?>(null) }

    var isSearchingAnimation by remember { mutableStateOf(false) }
    var hasInteracted by remember { mutableStateOf(false) }
    var animationCycle by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            userLocation = CentroActionsHelper.obtenerUltimaUbicacion(context)
            ordenarPorCercania = true
        }
    }

    LaunchedEffect(categoriaSeleccionada, textoBusqueda, soloAbiertosAhora, solo24h, soloFavoritos, ordenarPorCercania) {
        if (!hasInteracted) {
            hasInteracted = true
            return@LaunchedEffect
        }
        isSearchingAnimation = true
        listState.scrollToItem(0)
        delay(220)
        isSearchingAnimation = false
        animationCycle++
        listState.scrollToItem(0)
    }

    val centrosConDistancia = remember(centros, userLocation) {
        centros.map { c ->
            val dist = userLocation?.let { (lat, lon) ->
                CentroActionsHelper.calcularDistanciaKm(lat, lon, c.latitud, c.longitud)
            }
            c to dist
        }
    }

    val centrosFiltrados = remember(
        centrosConDistancia,
        categoriaSeleccionada,
        textoBusqueda,
        soloAbiertosAhora,
        solo24h,
        soloFavoritos,
        favoritosIds,
        ordenarPorCercania,
        strings
    ) {
        val query = CentroActionsHelper.normalizarTexto(textoBusqueda.trim())
        val filtradosConScore = centrosConDistancia.mapNotNull { (centro, dist) ->
            val coincideCategoria = categoriaSeleccionada == null || centro.tipo == categoriaSeleccionada
            val estado = CentroActionsHelper.evaluarEstadoHorario(centro)
            val coincideAbierto = !soloAbiertosAhora ||
                    estado == EstadoHorario.ABIERTO_24H || estado == EstadoHorario.ABIERTO
            val coincide24h = !solo24h || centro.esUrgencias24h ||
                    CentroActionsHelper.normalizarTexto(centro.horario).contains("24 horas")
            val coincideFav = !soloFavoritos || favoritosIds.contains(centro.id)
            if (!coincideCategoria || !coincideAbierto || !coincide24h || !coincideFav) {
                return@mapNotNull null
            }
            val score = if (query.isBlank()) {
                1
            } else {
                CentroActionsHelper.puntajeCoincidenciaCentro(centro, query, strings)
            }
            if (score > 0) Triple(centro, dist, score) else null
        }

        val ordenados = when {
            ordenarPorCercania && userLocation != null ->
                filtradosConScore.sortedWith(
                    compareBy<Triple<CentroSalud, Double?, Int>> { it.second ?: Double.MAX_VALUE }
                        .thenByDescending { it.third }
                )
            query.isNotBlank() ->
                filtradosConScore.sortedByDescending { it.third }
            else ->
                filtradosConScore
        }
        ordenados.map { it.first to it.second }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        OutlinedTextField(
            value = textoBusqueda,
            onValueChange = { textoBusqueda = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    strings["search_centros_placeholder"],
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (textoBusqueda.isNotEmpty()) {
                    IconButton(onClick = { textoBusqueda = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = strings["cd_clear"])
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = extraColors.hairlineBorder
            )
        )

        if (textoBusqueda.isBlank() && historialBusquedas.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(top = 8.dp)
            ) {
                items(historialBusquedas) { hist ->
                    PillFilterItem(
                        label = "🕒 $hist",
                        selected = false,
                        onClick = { textoBusqueda = hist }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        val guiaSintoma = remember(textoBusqueda) {
            if (textoBusqueda.trim().length >= 2) {
                OrientadorSintomasEngine.buscarGuiasPorTexto(textoBusqueda).firstOrNull()
            } else {
                null
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item {
                PillFilterItem(
                    label = strings.fmt("filter_todos_count", centros.size),
                    selected = categoriaSeleccionada == null && !soloAbiertosAhora && !solo24h && !soloFavoritos,
                    onClick = {
                        categoriaSeleccionada = null
                        soloAbiertosAhora = false
                        solo24h = false
                        soloFavoritos = false
                    }
                )
            }
            item {
                PillFilterItem(
                    label = strings["filter_abierto_ahora"],
                    selected = soloAbiertosAhora,
                    onClick = { soloAbiertosAhora = !soloAbiertosAhora }
                )
            }
            item {
                PillFilterItem(
                    label = strings["filter_mas_cercanos"],
                    selected = ordenarPorCercania,
                    onClick = {
                        if (ordenarPorCercania) {
                            ordenarPorCercania = false
                        } else if (CentroActionsHelper.tienePermisoUbicacion(context)) {
                            userLocation = CentroActionsHelper.obtenerUltimaUbicacion(context)
                            ordenarPorCercania = true
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                )
            }
            item {
                PillFilterItem(
                    label = strings["filter_solo_24h"],
                    selected = solo24h,
                    onClick = { solo24h = !solo24h }
                )
            }
            item {
                PillFilterItem(
                    label = strings.fmt("filter_favoritos_count", favoritosIds.size),
                    selected = soloFavoritos,
                    onClick = { soloFavoritos = !soloFavoritos }
                )
            }
            items(TipoCentro.values()) { tipo ->
                PillFilterItem(
                    label = strings.tipoCentro(tipo),
                    selected = categoriaSeleccionada == tipo,
                    onClick = {
                        categoriaSeleccionada = if (categoriaSeleccionada == tipo) null else tipo
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = Pair(isSearchingAnimation, animationCycle),
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(260)) { -it / 8 })
                    .togetherWith(fadeOut(tween(130)))
            },
            label = "busqueda_centros_animacion",
            modifier = Modifier.weight(1f)
        ) { (cargando, _) ->
            if (cargando) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = extraColors.tonalSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings["searching_centros"],
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        userScrollEnabled = false
                    ) {
                        items(4) {
                            SkeletonCentroCard()
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (guiaSintoma != null) {
                        item(key = "orientacion_sintoma_${guiaSintoma.id}") {
                            OrientacionSintomaCard(
                                guia = guiaSintoma,
                                initiallyExpanded = true,
                                onSecondaryAction = onOpenTriaje,
                                secondaryActionLabel = strings["orient_see_more_guides"],
                                userHealthPrefsManager = userHealthPrefsManager,
                                onFilterLaboratorios = {
                                    categoriaSeleccionada = TipoCentro.LABORATORIO
                                    textoBusqueda = ""
                                }
                            )
                        }
                    }

                    if (textoBusqueda.trim().length >= 3) {
                        item(key = "orientacion_online_lookup") {
                            OnlineSymptomLookupBlock(
                                query = textoBusqueda.trim(),
                                tieneGuiaOffline = guiaSintoma != null,
                                onSecondaryAction = onOpenTriaje,
                                secondaryActionLabel = strings["orient_see_more_guides"],
                                userHealthPrefsManager = userHealthPrefsManager,
                                onFilterLaboratorios = {
                                    categoriaSeleccionada = TipoCentro.LABORATORIO
                                    textoBusqueda = ""
                                }
                            )
                        }
                    }

                    if (textoBusqueda.isNotBlank() || categoriaSeleccionada != null || solo24h || soloFavoritos || ordenarPorCercania) {
                        item(key = "header_resultados") {
                            Text(
                                text = strings.fmt("resultados_unidades", centrosFiltrados.size) +
                                        if (ordenarPorCercania) strings["resultados_cercania"] else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    items(centrosFiltrados, key = { it.first.id }) { (centro, distanciaKm) ->
                        val tieneWa = remember(centro.id) { CentroActionsHelper.numeroWhatsApp(centro) != null }
                        TarjetaCentroSalud(
                            centro = centro,
                            distanciaKm = distanciaKm,
                            esFavorito = favoritosIds.contains(centro.id),
                            tieneWhatsApp = tieneWa,
                            onToggleFavorito = { userHealthPrefsManager.toggleFavorito(centro.id) },
                            onLlamar = { CentroActionsHelper.llamar(context, centro.telefono) },
                            onLlamarAlt = { centro.telefonoAlternativo?.let { CentroActionsHelper.llamar(context, it) } },
                            onVerEnMapa = { onVerEnMapa(centro.id) },
                            onComoLlegar = { CentroActionsHelper.comoLlegar(context, centro) },
                            onCompartir = { CentroActionsHelper.compartirCentro(context, centro, strings) },
                            onWhatsApp = { CentroActionsHelper.abrirWhatsApp(context, centro, strings) },
                            onReportar = { centroAReportar = centro },
                            onAbrirWeb = { centro.enlaceCitasWeb?.let { CentroActionsHelper.abrirEnlace(context, it) } }
                        )
                    }

                    if (centrosFiltrados.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings["empty_centros"],
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (centroAReportar != null) {
        val tieneNet = OnlineSintomasSearcher.tieneConexionInternet(context)
        DialogoReportarCambioCentro(
            centro = centroAReportar!!,
            tieneInternet = tieneNet,
            onDismiss = { centroAReportar = null },
            onEnviarWeb = { motivo, detalle ->
                CentroActionsHelper.abrirReporteWebSevillaLabs(context, centroAReportar!!, motivo, detalle)
                centroAReportar = null
            },
            onEnviarCompartir = { motivo, detalle ->
                CentroActionsHelper.reportarCambioCentro(context, centroAReportar!!, motivo, detalle, strings)
                centroAReportar = null
            }
        )
    }
}

@Composable
private fun DialogoReportarCambioCentro(
    centro: CentroSalud,
    tieneInternet: Boolean,
    onDismiss: () -> Unit,
    onEnviarWeb: (String, String) -> Unit,
    onEnviarCompartir: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val motivos = listOf(
        strings["reportar_motivo_1"],
        strings["reportar_motivo_2"],
        strings["reportar_motivo_3"],
        strings["reportar_motivo_4"]
    )
    var motivoSeleccionado by remember(strings) { mutableStateOf(motivos.first()) }
    var detalle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["reportar_titulo"], fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = centro.nombre,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(motivos) { m ->
                        PillFilterItem(
                            label = m,
                            selected = motivoSeleccionado == m,
                            onClick = { motivoSeleccionado = m }
                        )
                    }
                }
                OutlinedTextField(
                    value = detalle,
                    onValueChange = { detalle = it },
                    label = { Text(strings["reportar_detalle_label"]) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (tieneInternet) {
                Button(onClick = { onEnviarWeb(motivoSeleccionado, detalle) }) {
                    Text(strings["reportar_web_btn"])
                }
            } else {
                Button(onClick = { onEnviarCompartir(motivoSeleccionado, detalle) }) {
                    Text(strings["reportar_enviar_btn"])
                }
            }
        },
        dismissButton = {
            Row {
                if (tieneInternet) {
                    TextButton(onClick = { onEnviarCompartir(motivoSeleccionado, detalle) }) {
                        Text(strings["reportar_share_btn"])
                    }
                }
                TextButton(onClick = onDismiss) { Text(strings["btn_cancelar"]) }
            }
        }
    )
}

@Composable
private fun SkeletonCentroCard() {
    val extraColors = LocalAppExtraColors.current
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f * alpha)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(placeholderColor)
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(20.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(placeholderColor)
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(placeholderColor)
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(placeholderColor)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(placeholderColor)
                )
            }
        }
    }
}

@Composable
fun PillFilterItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TarjetaCentroSalud(
    centro: CentroSalud,
    distanciaKm: Double?,
    esFavorito: Boolean,
    tieneWhatsApp: Boolean,
    onToggleFavorito: () -> Unit,
    onLlamar: () -> Unit,
    onLlamarAlt: () -> Unit,
    onVerEnMapa: () -> Unit,
    onComoLlegar: () -> Unit,
    onCompartir: () -> Unit,
    onWhatsApp: () -> Unit,
    onReportar: () -> Unit,
    onAbrirWeb: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val tipoColor = Color(centro.tipo.colorHex)
    val estadoHorario = remember(centro.horario, centro.esUrgencias24h) {
        CentroActionsHelper.evaluarEstadoHorario(centro)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = tipoColor.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = strings.tipoCentro(centro.tipo),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = tipoColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val badgeColor = when (estadoHorario) {
                        EstadoHorario.ABIERTO_24H -> extraColors.danger
                        EstadoHorario.ABIERTO -> extraColors.success
                        EstadoHorario.CERRADO -> MaterialTheme.colorScheme.onSurfaceVariant
                        EstadoHorario.CONSULTAR -> MaterialTheme.colorScheme.secondary
                    }
                    if (estadoHorario != EstadoHorario.CONSULTAR) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = strings.estadoHorario(estadoHorario),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (distanciaKm != null) {
                        Surface(
                            color = extraColors.tonalSurface,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = CentroActionsHelper.formatearDistancia(distanciaKm, strings),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorito,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (esFavorito) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (esFavorito) strings["cd_quitar_fav"] else strings["cd_guardar_fav"],
                            tint = if (esFavorito) Color(0xFFF59E0BL) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = centro.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = strings.tr(centro.localidad),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = centro.direccion,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.tr(centro.horario),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = strings["servicios_principales_card"],
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            centro.servicios.forEach { servicio ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "• ",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = strings.tr(servicio),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (centro.telefonoAlternativo != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extraColors.tonalSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onLlamarAlt)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.fmt("linea_alternativa", centro.telefonoAlternativo),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (centro.telefono.isNotBlank()) {
                    Button(
                        onClick = onLlamar,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings["btn_llamar"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onVerEnMapa,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.9.dp, extraColors.hairlineBorder)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings["btn_en_mapa"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }

                if (centro.enlaceCitasWeb != null) {
                    FilledTonalButton(
                        onClick = onAbrirWeb,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = strings["cd_abrir_web"],
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onComoLlegar,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings["btn_como_llegar"], style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    onClick = onCompartir,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings["btn_compartir"], style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                if (tieneWhatsApp) {
                    FilledTonalButton(
                        onClick = onWhatsApp,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings["btn_whatsapp"], style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                IconButton(
                    onClick = onReportar,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.Flag,
                        contentDescription = strings["cd_reportar_cambio"],
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
