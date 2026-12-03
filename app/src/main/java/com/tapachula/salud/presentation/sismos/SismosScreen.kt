package com.tapachula.salud.presentation.sismos

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.sismos.SismoConfig
import com.tapachula.salud.data.sismos.SismoEvento
import com.tapachula.salud.data.sismos.SismosManager
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private enum class FiltroSismo { TODOS, CERCA_250, FUERTES_4, GUATEMALA }

@Composable
fun SismosScreen(
    sismosManager: SismosManager,
    onVerEpicentroEnMapa: (lat: Double, lon: Double, titulo: String) -> Unit,
    onOpenMochila: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val state by sismosManager.uiState.collectAsState()

    var filtro by remember { mutableStateOf(FiltroSismo.TODOS) }
    var mostrarConfig by remember { mutableStateOf(false) }
    var mostrarGuia by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        sismosManager.actualizarSismos(forzar = false)
    }

    val filtrados = remember(state.eventos, filtro) {
        when (filtro) {
            FiltroSismo.TODOS -> state.eventos
            FiltroSismo.CERCA_250 -> state.eventos.filter { it.distanciaTapachulaKm <= 250.0 }
            FiltroSismo.FUERTES_4 -> state.eventos.filter { it.magnitud >= 4.0 }
            FiltroSismo.GUATEMALA -> state.eventos.filter { it.pais == "GT" || it.lugar.contains("guatemala", ignoreCase = true) }
        }
    }

    fun compartirEstoyBien() {
        val ultimo = state.eventos.firstOrNull { it.distanciaTapachulaKm <= 350.0 } ?: state.eventos.firstOrNull()
        val ubi = CentroActionsHelper.obtenerUltimaUbicacion(context)
        val msg = buildString {
            appendLine(strings["sismos_im_ok_header"])
            appendLine(strings["sismos_im_ok_body"])
            if (ultimo != null) {
                val magStr = String.format(Locale.US, "%.1f", ultimo.magnitud)
                appendLine("• M$magStr — ${ultimo.lugar} (${ultimo.distanciaTapachulaKm.roundToInt()} km de Tapachula)")
            }
            if (ubi != null) {
                appendLine("📍 https://maps.google.com/?q=${ubi.first},${ubi.second}")
            }
        }.trim()
        CentroActionsHelper.compartirTexto(context, msg, strings["sismos_btn_im_ok"])
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Cabecera con volver y refrescar
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings["cd_back"])
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings["sismos_screen_title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings["sismos_screen_sub"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { scope.launch { sismosManager.actualizarSismos(forzar = true) } },
                    enabled = !state.cargando
                ) {
                    if (state.cargando) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings["sismos_btn_refresh"])
                    }
                }
            }
        }

        // Acciones rápidas: Estoy bien · INSIVUMEH GT · Protección Civil
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { compartirEstoyBien() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF15803D),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.1f)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                strings["sismos_btn_im_ok"],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { CentroActionsHelper.llamar(context, "9626261085") },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Icon(Icons.Rounded.Call, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                strings["btn_prot_civil"],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = { CentroActionsHelper.abrirEnlace(context, SismosManager.INSIVUMEH_PORTAL_URL) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Public, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                strings["sismos_btn_insivumeh"],
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenMochila,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                strings["mochila_title_short"],
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (state.fuenteActiva.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🌐 ${state.fuenteActiva}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.ultimaActualizacionMs > 0L) {
                                Text(
                                    text = sismosManager.formatearHoraLocal(state.ultimaActualizacionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        text = strings["sismos_disclaimer_post"],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Configuración de notificaciones sísmicas (plegable)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mostrarConfig = !mostrarConfig }
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings["sismos_cfg_title"],
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (state.config.notificacionesActivas) {
                                    val rad = if (state.config.radioKm == 0) strings["sismos_cfg_all_mx"] else "${state.config.radioKm} km"
                                    strings.fmt("sismos_cfg_summary_on", String.format(Locale.US, "%.1f", state.config.magnitudMinima), rad)
                                } else {
                                    strings["sismos_cfg_summary_off"]
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (mostrarConfig) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = mostrarConfig) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings["sismos_cfg_enable"], style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Switch(
                                    checked = state.config.notificacionesActivas,
                                    onCheckedChange = {
                                        sismosManager.actualizarConfig(state.config.copy(notificacionesActivas = it))
                                    }
                                )
                            }

                            Text(strings["sismos_cfg_min_mag"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(3.5, 4.0, 4.5, 5.0)) { m ->
                                    FilterChip(
                                        selected = state.config.magnitudMinima == m,
                                        onClick = { sismosManager.actualizarConfig(state.config.copy(magnitudMinima = m)) },
                                        label = { Text("M ≥ ${String.format(Locale.US, "%.1f", m)}") }
                                    )
                                }
                            }

                            Text(strings["sismos_cfg_radius"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(150, 300, 500, 0)) { r ->
                                    FilterChip(
                                        selected = state.config.radioKm == r,
                                        onClick = { sismosManager.actualizarConfig(state.config.copy(radioKm = r)) },
                                        label = { Text(if (r == 0) strings["sismos_cfg_all_mx"] else "$r km") }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings["sismos_cfg_quiet"], style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        strings["sismos_cfg_quiet_sub"],
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.config.silencioNocturno,
                                    onCheckedChange = {
                                        sismosManager.actualizarConfig(state.config.copy(silencioNocturno = it))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chips de filtro
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filtro == FiltroSismo.TODOS,
                        onClick = { filtro = FiltroSismo.TODOS },
                        label = { Text("${strings["filter_todos"]} (${state.eventos.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = filtro == FiltroSismo.CERCA_250,
                        onClick = { filtro = FiltroSismo.CERCA_250 },
                        label = { Text(strings["sismos_filter_near"]) }
                    )
                }
                item {
                    FilterChip(
                        selected = filtro == FiltroSismo.FUERTES_4,
                        onClick = { filtro = FiltroSismo.FUERTES_4 },
                        label = { Text("M ≥ 4.0") }
                    )
                }
                item {
                    FilterChip(
                        selected = filtro == FiltroSismo.GUATEMALA,
                        onClick = { filtro = FiltroSismo.GUATEMALA },
                        label = { Text(strings["sismos_filter_gt"]) }
                    )
                }
            }
        }

        // Error si no hay conexión ni caché
        if (state.error != null && filtrados.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extraColors.danger.copy(alpha = 0.08f),
                    border = BorderStroke(0.75.dp, extraColors.danger.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.error ?: "", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { scope.launch { sismosManager.actualizarSismos(forzar = true) } }) {
                            Text(strings["lang_retry_btn"])
                        }
                    }
                }
            }
        }

        // Lista de sismos
        if (filtrados.isEmpty() && !state.cargando) {
            item {
                Text(
                    text = strings["sismos_empty"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(filtrados, key = { it.id }) { sismo ->
                TarjetaSismo(
                    sismo = sismo,
                    horaFormateada = sismosManager.formatearHoraLocal(sismo.timestampMs),
                    onVerMapa = {
                        val mag = String.format(Locale.US, "%.1f", sismo.magnitud)
                        onVerEpicentroEnMapa(sismo.latitud, sismo.longitud, "M$mag · ${sismo.lugar}")
                    },
                    onAbrirFuente = { CentroActionsHelper.abrirEnlace(context, sismo.urlOficial) },
                    onCompartir = {
                        val mag = String.format(Locale.US, "%.1f", sismo.magnitud)
                        val txt = buildString {
                            appendLine("🌎 *${strings["sismos_share_header"]}*")
                            appendLine("• Magnitud: M $mag")
                            appendLine("• Epicentro: ${sismo.lugar}")
                            appendLine("• Distancia a Tapachula: ${sismo.distanciaTapachulaKm.roundToInt()} km")
                            appendLine("• Profundidad: ${sismo.profundidadKm.roundToInt()} km")
                            appendLine("• Fecha/Hora: ${sismosManager.formatearHoraLocal(sismo.timestampMs)}")
                            appendLine("• Fuente oficial: ${sismo.fuente}")
                            append("📍 https://maps.google.com/?q=${sismo.latitud},${sismo.longitud}")
                        }
                        CentroActionsHelper.compartirTexto(context, txt, strings["btn_compartir"])
                    }
                )
            }
        }

        // Guía Sísmica Offline (Antes / Durante / Después)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mostrarGuia = !mostrarGuia }
                    ) {
                        Icon(Icons.Rounded.Warning, null, tint = Color(0xFFD97706), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings["sismos_guide_title"],
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(if (mostrarGuia) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                    }
                    AnimatedVisibility(visible = mostrarGuia) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(strings["sismos_guide_during"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                            Text(strings["sismos_guide_during_body"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(strings["sismos_guide_after"], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(strings["sismos_guide_after_body"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaSismo(
    sismo: SismoEvento,
    horaFormateada: String,
    onVerMapa: () -> Unit,
    onAbrirFuente: () -> Unit,
    onCompartir: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val magColor = when {
        sismo.magnitud >= 6.0 -> Color(0xFFDC2626)
        sismo.magnitud >= 5.0 -> Color(0xFFEA580C)
        sismo.magnitud >= 4.0 -> Color(0xFFD97706)
        else -> Color(0xFF0D9488)
    }
    val bandera = when (sismo.pais) {
        "GT" -> "🇬🇹"
        "SV" -> "🇸🇻"
        else -> "🇲🇽"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (sismo.distanciaTapachulaKm <= 150.0 && sismo.magnitud >= 4.0) 1.25.dp else 0.75.dp,
            color = if (sismo.distanciaTapachulaKm <= 150.0 && sismo.magnitud >= 4.0) magColor.copy(alpha = 0.55f) else extraColors.hairlineBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(magColor.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f", sismo.magnitud),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = magColor
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$bandera ${sismo.lugar}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.fmt(
                            "sismos_card_meta",
                            "${sismo.distanciaTapachulaKm.roundToInt()} km",
                            "${sismo.profundidadKm.roundToInt()} km",
                            horaFormateada
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                ) {
                    Text(
                        text = sismo.fuente,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (sismo.verificadoPor.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF15803D).copy(alpha = 0.12f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, null, tint = Color(0xFF15803D), modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = sismo.verificadoPor.joinToString(" + "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF15803D),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onVerMapa,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Map, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings["sismos_btn_map"], style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAbrirFuente,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings["sismos_btn_official"], style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                IconButton(onClick = onCompartir, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = strings["btn_compartir"], modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
