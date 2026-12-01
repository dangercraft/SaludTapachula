package com.tapachula.salud.presentation.triaje

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.centros.PillFilterItem
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper
import com.tapachula.salud.util.EstadoBusquedaOnline
import com.tapachula.salud.util.GuiaSintomaOrientacion
import com.tapachula.salud.util.OnlineSintomasSearcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tarjeta rica de Orientación Médica Previa: muestra inmediatamente
 * qué podría ser, qué hacer ANTES de ir a la clínica/hospital, qué evitar y señales de alarma.
 */
@Composable
fun OrientacionSintomaCard(
    guia: GuiaSintomaOrientacion,
    initiallyExpanded: Boolean = true,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    fuenteOnlineNombre: String? = null,
    fuenteOnlineUrl: String? = null,
    userHealthPrefsManager: UserHealthPrefsManager? = null,
    onFilterLaboratorios: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    var expanded by remember(guia.id, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    var showDoctorNoteDialog by remember { mutableStateOf(false) }
    val trText: (String) -> String = { raw ->
        if (fuenteOnlineNombre != null) raw else strings.tr(raw)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) guia.urgencia.color else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera con semáforo de urgencia + título del síntoma
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(guia.emoji, fontSize = 26.sp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = guia.urgencia.color.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = strings[guia.urgencia.badgeKey],
                                color = guia.urgencia.color,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (fuenteOnlineNombre != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = strings.fmt("orient_online_badge", fuenteOnlineNombre),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = trText(guia.titulo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    // 1. QUÉ PODRÍA SER
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.HelpOutline, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings["orient_possible_causes"],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = trText(guia.quePuedeSer),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // 2. QUÉ HACER ANTES DE IR A LA CLÍNICA U HOSPITAL
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extraColors.tealSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = extraColors.tealAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings["orient_what_to_do"],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = extraColors.tealAccent
                                )
                            }
                            guia.queHacerAntes.forEachIndexed { idx, paso ->
                                Text(
                                    text = "${idx + 1}. ${trText(paso)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 3. QUÉ EVITAR / NO HACER
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFD97706).copy(alpha = 0.11f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Block, null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings["orient_avoid"],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB45309)
                                )
                            }
                            Text(
                                text = trText(guia.queEvitar),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // 4. SEÑALES DE ALARMA (URGENCIAS / 911)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Warning, null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings["orient_red_flags"],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                            Text(
                                text = trText(guia.senalesAlarma),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Botones de acción rápida
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (guia.llamar911Recomendado) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.95f)
                            ) {
                                Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("911", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (onSecondaryAction != null && secondaryActionLabel != null) {
                            OutlinedButton(
                                onClick = onSecondaryAction,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.45f)
                            ) {
                                Icon(Icons.Rounded.LocalHospital, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(secondaryActionLabel, maxLines = 1)
                            }
                        }
                    }

                    if (guia.id == "estudios_rayos_x" && onFilterLaboratorios != null) {
                        Button(
                            onClick = onFilterLaboratorios,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Science, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings["orient_btn_view_labs"], fontWeight = FontWeight.Bold)
                        }
                    }

                    if (userHealthPrefsManager != null) {
                        FilledTonalButton(
                            onClick = { showDoctorNoteDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings["orient_btn_doctor_note"], fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (!fuenteOnlineUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fuenteOnlineUrl)))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.fmt("orient_read_full_article", fuenteOnlineNombre ?: "Web"))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(14.dp))
                        }
                    }

                    Text(
                        text = strings["orient_disclaimer"],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showDoctorNoteDialog && userHealthPrefsManager != null) {
        val fichaIce by userHealthPrefsManager.fichaIce.collectAsState()
        val vitales by userHealthPrefsManager.lecturasVitales.collectAsState()
        val duraciones = listOf(
            strings["doctor_note_dur_today"],
            strings["doctor_note_dur_2d"],
            strings["doctor_note_dur_3d"],
            strings["doctor_note_dur_week"]
        )
        val intensidades = listOf(
            strings["doctor_note_int_mild"],
            strings["doctor_note_int_mod"],
            strings["doctor_note_int_high"]
        )
        var duracionSel by remember { mutableStateOf(duraciones.first()) }
        var intensidadSel by remember { mutableStateOf(intensidades[1]) }
        var notasExtra by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDoctorNoteDialog = false },
            title = { Text(strings["doctor_note_title"], fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = trText(guia.titulo),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(strings["doctor_note_duration"], style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(duraciones) { d ->
                            PillFilterItem(label = d, selected = duracionSel == d, onClick = { duracionSel = d })
                        }
                    }
                    Text(strings["doctor_note_intensity"], style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(intensidades) { i ->
                            PillFilterItem(label = i, selected = intensidadSel == i, onClick = { intensidadSel = i })
                        }
                    }
                    OutlinedTextField(
                        value = notasExtra,
                        onValueChange = { notasExtra = it },
                        label = { Text(strings["doctor_note_extra"]) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    CentroActionsHelper.compartirNotaMedicaRapida(
                        context = context,
                        sintoma = trText(guia.titulo),
                        duracion = duracionSel,
                        intensidad = intensidadSel,
                        notasExtra = notasExtra,
                        fichaIce = fichaIce,
                        lecturasVitales = vitales,
                        strings = strings
                    )
                    showDoctorNoteDialog = false
                }) {
                    Text(strings["doctor_note_send"])
                }
            },
            dismissButton = {
                TextButton(onClick = { showDoctorNoteDialog = false }) {
                    Text(strings["btn_cancelar"])
                }
            }
        )
    }
}

/**
 * Bloque reutilizable de orientación médica en línea (Wi-Fi / Datos móviles).
 * Cuando no hay coincidencia offline y el dispositivo tiene conexión, consulta automáticamente
 * MedlinePlus / Wikipedia y muestra consejos estructurados en el mismo formato que el orientador offline.
 */
@Composable
fun OnlineSymptomLookupBlock(
    query: String,
    tieneGuiaOffline: Boolean,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    userHealthPrefsManager: UserHealthPrefsManager? = null,
    onFilterLaboratorios: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val cleanQuery = query.trim()
    var estado by remember(cleanQuery, strings.languageCode) {
        mutableStateOf<EstadoBusquedaOnline>(EstadoBusquedaOnline.Idle)
    }

    LaunchedEffect(cleanQuery, tieneGuiaOffline, strings.languageCode) {
        if (cleanQuery.length < 3) {
            estado = EstadoBusquedaOnline.Idle
            return@LaunchedEffect
        }
        if (tieneGuiaOffline) {
            estado = EstadoBusquedaOnline.Idle
            return@LaunchedEffect
        }
        delay(550)
        if (!OnlineSintomasSearcher.tieneConexionInternet(context)) {
            estado = EstadoBusquedaOnline.Offline
            return@LaunchedEffect
        }
        estado = EstadoBusquedaOnline.Cargando
        estado = OnlineSintomasSearcher.buscarOrientacionEnLinea(
            context = context,
            query = cleanQuery,
            languageCode = strings.languageCode
        )
    }

    if (cleanQuery.length < 3) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (val st = estado) {
            EstadoBusquedaOnline.Idle -> {
                if (tieneGuiaOffline && OnlineSintomasSearcher.tieneConexionInternet(context)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                estado = EstadoBusquedaOnline.Cargando
                                estado = OnlineSintomasSearcher.buscarOrientacionEnLinea(
                                    context = context,
                                    query = cleanQuery,
                                    languageCode = strings.languageCode
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Public, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings["orient_online_btn"], style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            EstadoBusquedaOnline.Cargando -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings["orient_online_searching"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            is EstadoBusquedaOnline.Exito -> {
                OrientacionSintomaCard(
                    guia = st.resultado.guia,
                    initiallyExpanded = true,
                    onSecondaryAction = onSecondaryAction,
                    secondaryActionLabel = secondaryActionLabel,
                    fuenteOnlineNombre = st.resultado.fuenteNombre,
                    fuenteOnlineUrl = st.resultado.fuenteUrl,
                    userHealthPrefsManager = userHealthPrefsManager,
                    onFilterLaboratorios = onFilterLaboratorios
                )
            }

            EstadoBusquedaOnline.Offline -> {
                if (!tieneGuiaOffline) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings["orient_online_offline"],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            EstadoBusquedaOnline.SinResultados -> {
                if (!tieneGuiaOffline) {
                    Text(
                        text = strings["orient_online_not_found"],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            is EstadoBusquedaOnline.Error -> {
                if (!tieneGuiaOffline) {
                    Text(
                        text = st.mensaje,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
