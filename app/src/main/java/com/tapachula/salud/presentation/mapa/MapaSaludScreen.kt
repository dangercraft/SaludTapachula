package com.tapachula.salud.presentation.mapa

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.domain.model.CentroSalud
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.presentation.centros.PillFilterItem
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper
import com.tapachula.salud.util.EstadoHorario
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@Composable
fun MapaSaludScreen(
    repository: SaludTapachulaRepository,
    userHealthPrefsManager: UserHealthPrefsManager,
    centroInicialId: String? = null,
    epicentroLat: Double? = null,
    epicentroLon: Double? = null,
    epicentroTitulo: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val todosLosCentros by repository.centrosFlow.collectAsState()
    val favoritosIds by userHealthPrefsManager.favoritosIds.collectAsState()
    var categoriaFiltro by remember { mutableStateOf<TipoCentro?>(null) }
    var soloAbiertosAhora by remember { mutableStateOf(false) }
    var solo24h by remember { mutableStateOf(false) }
    var soloFavoritos by remember { mutableStateOf(false) }
    var userLocation by remember { mutableStateOf(CentroActionsHelper.obtenerUltimaUbicacion(context)) }
    val modoSoloOffline by userHealthPrefsManager.mapaSoloOffline.collectAsState()

    var centroSeleccionado by remember(centroInicialId, todosLosCentros) {
        mutableStateOf<CentroSalud?>(
            if (centroInicialId != null) todosLosCentros.find { it.id == centroInicialId } else null
        )
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var locationOverlayRef by remember { mutableStateOf<MyLocationNewOverlay?>(null) }

    val tapachulaCentro = remember { GeoPoint(14.9056, -92.2636) }

    val centrosMostrados = remember(todosLosCentros, categoriaFiltro, soloAbiertosAhora, solo24h, soloFavoritos, favoritosIds) {
        todosLosCentros.filter { centro ->
            val matchCat = categoriaFiltro == null || centro.tipo == categoriaFiltro
            val estado = CentroActionsHelper.evaluarEstadoHorario(centro)
            val matchAbierto = !soloAbiertosAhora ||
                    estado == com.tapachula.salud.util.EstadoHorario.ABIERTO_24H ||
                    estado == com.tapachula.salud.util.EstadoHorario.ABIERTO
            val match24h = !solo24h || centro.esUrgencias24h ||
                    CentroActionsHelper.normalizarTexto(centro.horario).contains("24 horas")
            val matchFav = !soloFavoritos || favoritosIds.contains(centro.id)
            matchCat && matchAbierto && match24h && matchFav
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            userLocation = CentroActionsHelper.obtenerUltimaUbicacion(context)
            locationOverlayRef?.enableMyLocation()
            locationOverlayRef?.enableFollowLocation()
        }
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            userLocation = CentroActionsHelper.obtenerUltimaUbicacion(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(centroInicialId, mapViewRef) {
        if (centroInicialId != null && mapViewRef != null) {
            val centro = todosLosCentros.find { it.id == centroInicialId }
            if (centro != null) {
                mapViewRef?.controller?.animateTo(GeoPoint(centro.latitud, centro.longitud))
                mapViewRef?.controller?.setZoom(16.0)
                centroSeleccionado = centro
            }
        }
    }

    LaunchedEffect(epicentroLat, epicentroLon, mapViewRef) {
        if (epicentroLat != null && epicentroLon != null && mapViewRef != null) {
            mapViewRef?.controller?.animateTo(GeoPoint(epicentroLat, epicentroLon))
            mapViewRef?.controller?.setZoom(9.2)
            centroSeleccionado = null
        }
    }

    LaunchedEffect(modoSoloOffline, mapViewRef) {
        mapViewRef?.setUseDataConnection(!modoSoloOffline)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setDestroyMode(false)
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    controller.setZoom(13.2)
                    controller.setCenter(tapachulaCentro)

                    val locOverlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), this).apply {
                        val hasLoc = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (hasLoc) {
                            enableMyLocation()
                        }
                    }
                    overlays.add(locOverlay)
                    locationOverlayRef = locOverlay
                    mapViewRef = this
                }
            },
            onRelease = { mapView ->
                locationOverlayRef?.disableMyLocation()
                if (locationOverlayRef != null) {
                    locationOverlayRef = null
                }
                if (mapViewRef === mapView) {
                    mapViewRef = null
                }
                mapView.onPause()
                mapView.onDetach()
            },
            update = { mapView ->
                val tagKey = Triple(strings.languageCode, centrosMostrados.map { it.id }, "${epicentroLat}_${epicentroLon}_${epicentroTitulo}")
                if (mapView.tag == tagKey) return@AndroidView

                val marcadoresAntiguos = mapView.overlays.filterIsInstance<Marker>()
                mapView.overlays.removeAll(marcadoresAntiguos.toSet())

                centrosMostrados.forEach { centro ->
                    val marker = Marker(mapView).apply {
                        setInfoWindow(null)
                        position = GeoPoint(centro.latitud, centro.longitud)
                        title = centro.nombre
                        subDescription = "${strings.tipoCentro(centro.tipo)} · ${strings.tr(centro.localidad)}"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                        val colorInt = (centro.tipo.colorHex and 0xFFFFFFFFL).toInt()

                        icon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(colorInt)
                            setStroke(5, AndroidColor.WHITE)
                            setSize(50, 50)
                        }

                        setOnMarkerClickListener { _, _ ->
                            centroSeleccionado = centro
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }

                // Marcador destacado de epicentro sísmico cuando se abre desde Monitor de Sismos
                if (epicentroLat != null && epicentroLon != null) {
                    val eqMarker = Marker(mapView).apply {
                        position = GeoPoint(epicentroLat, epicentroLon)
                        title = epicentroTitulo ?: "Epicentro"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(AndroidColor.parseColor("#DC2626"))
                            setStroke(8, AndroidColor.parseColor("#FEF08A"))
                            setSize(74, 74)
                        }
                    }
                    mapView.overlays.add(eqMarker)
                }
                mapView.tag = tagKey
                mapView.invalidate()
            }
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    PillFilterItem(
                        label = strings.fmt("filter_todos_count", todosLosCentros.size),
                        selected = categoriaFiltro == null && !soloAbiertosAhora && !solo24h && !soloFavoritos,
                        onClick = {
                            categoriaFiltro = null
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
                        label = strings["filter_solo_24h"],
                        selected = solo24h,
                        onClick = { solo24h = !solo24h }
                    )
                }
                item {
                    PillFilterItem(
                        label = strings["filter_favoritos"],
                        selected = soloFavoritos,
                        onClick = { soloFavoritos = !soloFavoritos }
                    )
                }
                items(TipoCentro.values()) { tipo ->
                    PillFilterItem(
                        label = strings.tipoCentro(tipo),
                        selected = categoriaFiltro == tipo,
                        onClick = {
                            categoriaFiltro = if (categoriaFiltro == tipo) null else tipo
                        }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 64.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End
        ) {
            SmallFloatingActionButton(
                onClick = {
                    val loc = locationOverlayRef?.myLocation
                    if (loc != null) {
                        mapViewRef?.controller?.animateTo(loc)
                        mapViewRef?.controller?.setZoom(16.0)
                    } else {
                        val hasLoc = CentroActionsHelper.tienePermisoUbicacion(context)
                        if (!hasLoc) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            locationOverlayRef?.enableMyLocation()
                            mapViewRef?.controller?.animateTo(tapachulaCentro)
                            mapViewRef?.controller?.setZoom(13.5)
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = strings["cd_mi_ubicacion"])
            }

            SmallFloatingActionButton(
                onClick = {
                    mapViewRef?.controller?.animateTo(tapachulaCentro)
                    mapViewRef?.controller?.setZoom(13.2)
                },
                shape = RoundedCornerShape(14.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Rounded.Place, contentDescription = strings["cd_centrar_tapachula"])
            }
        }

        if (centroSeleccionado != null) {
            val centro = centroSeleccionado!!
            val tipoColor = Color(centro.tipo.colorHex)
            val esFavorito = favoritosIds.contains(centro.id)
            val distanciaKm = userLocation?.let { (lat, lon) ->
                CentroActionsHelper.calcularDistanciaKm(lat, lon, centro.latitud, centro.longitud)
            }
            val estadoHorario = remember(centro.horario, centro.esUrgencias24h) {
                CentroActionsHelper.evaluarEstadoHorario(centro)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(14.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                shadowElevation = 6.dp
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
                            if (estadoHorario != EstadoHorario.CONSULTAR) {
                                Surface(
                                    color = extraColors.tonalSurface,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = strings.estadoHorario(estadoHorario),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (estadoHorario == EstadoHorario.CERRADO) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            extraColors.success
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (distanciaKm != null) {
                                Text(
                                    text = CentroActionsHelper.formatearDistancia(distanciaKm, strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { userHealthPrefsManager.toggleFavorito(centro.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (esFavorito) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = strings["cd_favorite"],
                                    tint = if (esFavorito) Color(0xFFF59E0BL) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = { centroSeleccionado = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = strings["cd_close"],
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = centro.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = "${strings.tr(centro.localidad)} · ${centro.direccion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = strings.tr(centro.horario),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (centro.telefono.isNotBlank()) {
                            Button(
                                onClick = { CentroActionsHelper.llamar(context, centro.telefono) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings["btn_llamar"], fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { CentroActionsHelper.comoLlegar(context, centro) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.9.dp, extraColors.hairlineBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings["btn_como_llegar"], fontWeight = FontWeight.SemiBold)
                        }

                        IconButton(
                            onClick = { CentroActionsHelper.compartirCentro(context, centro, strings) },
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = strings["cd_compartir_unidad"],
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
