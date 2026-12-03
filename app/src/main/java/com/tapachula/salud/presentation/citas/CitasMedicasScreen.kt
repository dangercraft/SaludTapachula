package com.tapachula.salud.presentation.citas

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.citas.CitaMedicaAgendada
import com.tapachula.salud.data.citas.CitasAgendaManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.domain.model.PortalCita
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CitasMedicasScreen(
    repository: SaludTapachulaRepository,
    citasAgendaManager: CitasAgendaManager? = null,
    userHealthPrefsManager: UserHealthPrefsManager? = null,
    onOpenRecordatorios: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val portales = remember { repository.obtenerPortalesCitas() }

    val citasAgendadas = citasAgendaManager?.citas?.collectAsState()?.value ?: emptyList()
    val perfilActivo = userHealthPrefsManager?.perfilActivo?.collectAsState()?.value ?: "Personal"
    var mostrarDialogoNuevaCita by remember { mutableStateOf(false) }

    val fmtFechaHora = remember { SimpleDateFormat("EEE dd/MM/yyyy · HH:mm", Locale.getDefault()) }

    fun abrirNavegador(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    fun llamar(telefono: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telefono"))
        runCatching { context.startActivity(intent) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. MI AGENDA DE CITAS CON RECORDATORIOS AUTOMÁTICOS 24H / 2H
        if (citasAgendaManager != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.EventAvailable,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = strings["citas_agenda_title"],
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings["citas_agenda_sub"],
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = { mostrarDialogoNuevaCita = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings["citas_agenda_btn_add"], style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (citasAgendadas.isEmpty()) {
                            Text(
                                text = strings["citas_agenda_empty"],
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            citasAgendadas.forEach { cita ->
                                TarjetaCitaAgendada(
                                    cita = cita,
                                    fechaTexto = fmtFechaHora.format(Date(cita.fechaHoraMs)),
                                    onCompartir = {
                                        val txt = buildString {
                                            appendLine("📅 *${strings["citas_agenda_title"]}*")
                                            appendLine("• ${strings.perfilNombre(cita.perfil)}: ${cita.especialidad}")
                                            appendLine("• ${cita.institucion}")
                                            appendLine("• ${fmtFechaHora.format(Date(cita.fechaHoraMs))}")
                                            if (cita.consultorio.isNotBlank()) appendLine("• ${cita.consultorio}")
                                            if (cita.notas.isNotBlank()) appendLine("• ${cita.notas}")
                                        }.trim()
                                        CentroActionsHelper.compartirTexto(context, txt, strings["btn_compartir"])
                                    },
                                    onEliminar = { citasAgendaManager.eliminarCita(cita.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. ENCABEZADO PORTALES OFICIALES
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings["citas_titulo"],
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        FilledTonalButton(
                            onClick = onOpenRecordatorios,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings["citas_btn_recordatorio"], style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings["citas_intro"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(portales, key = { it.id }) { portal ->
            TarjetaPortalCita(
                portal = portal,
                onAbrirWeb = { abrirNavegador(portal.urlWeb) },
                onAbrirRespaldo = { portal.urlRespaldo?.let { abrirNavegador(it) } },
                onLlamar = { portal.telefonoCitas?.let { llamar(it) } }
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = extraColors.tonalSurface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings["citas_info_titulo"],
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings["citas_info_body"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (mostrarDialogoNuevaCita && citasAgendaManager != null) {
        DialogoNuevaCita(
            perfilActivo = perfilActivo,
            onDismiss = { mostrarDialogoNuevaCita = false },
            onGuardar = { inst, esp, cons, notas, ts, r24, r2 ->
                citasAgendaManager.agregarCita(
                    perfil = perfilActivo,
                    institucion = inst,
                    especialidad = esp,
                    consultorio = cons,
                    notas = notas,
                    fechaHoraMs = ts,
                    recordatorio24h = r24,
                    recordatorio2h = r2
                )
                mostrarDialogoNuevaCita = false
            }
        )
    }
}

@Composable
private fun TarjetaCitaAgendada(
    cita: CitaMedicaAgendada,
    fechaTexto: String,
    onCompartir: () -> Unit,
    onEliminar: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${cita.especialidad} · ${strings.perfilNombre(cita.perfil)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = cita.institucion + if (cita.consultorio.isNotBlank()) " (${cita.consultorio})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "🕒 $fechaTexto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (cita.notas.isNotBlank()) {
                    Text(
                        text = cita.notas,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onCompartir, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Share, contentDescription = strings["btn_compartir"], modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onEliminar, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings["cd_delete"], modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun DialogoNuevaCita(
    perfilActivo: String,
    onDismiss: () -> Unit,
    onGuardar: (inst: String, esp: String, cons: String, notas: String, ts: Long, r24: Boolean, r2: Boolean) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val cal = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
    }
    var fechaHoraMs by remember { mutableStateOf(cal.timeInMillis) }
    var institucion by remember { mutableStateOf("IMSS HGZ 1 / UMF 11") }
    var especialidad by remember { mutableStateOf("") }
    var consultorio by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var r24 by remember { mutableStateOf(true) }
    var r2 by remember { mutableStateOf(true) }

    val fmtFecha = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val fmtHora = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val presets = listOf("IMSS HGZ 1 / UMF 11", "Hospital General", "ISSSTE", "ISSTECH", "Centro de Salud", "Clínica Privada")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["citas_dlg_title"], fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${strings["dlg_para_quien"]}: ${strings.perfilNombre(perfilActivo)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { p ->
                        FilterChip(
                            selected = institucion == p,
                            onClick = { institucion = p },
                            label = { Text(p, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = institucion,
                    onValueChange = { institucion = it },
                    label = { Text(strings["citas_dlg_clinic"]) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = especialidad,
                    onValueChange = { especialidad = it },
                    label = { Text(strings["citas_dlg_specialty"]) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val c = Calendar.getInstance().apply { timeInMillis = fechaHoraMs }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    c.set(Calendar.YEAR, y)
                                    c.set(Calendar.MONTH, m)
                                    c.set(Calendar.DAY_OF_MONTH, d)
                                    fechaHoraMs = c.timeInMillis
                                },
                                c.get(Calendar.YEAR),
                                c.get(Calendar.MONTH),
                                c.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(fmtFecha.format(Date(fechaHoraMs)), style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val c = Calendar.getInstance().apply { timeInMillis = fechaHoraMs }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    c.set(Calendar.HOUR_OF_DAY, h)
                                    c.set(Calendar.MINUTE, min)
                                    fechaHoraMs = c.timeInMillis
                                },
                                c.get(Calendar.HOUR_OF_DAY),
                                c.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.85f)
                    ) {
                        Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(fmtHora.format(Date(fechaHoraMs)), style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedTextField(
                    value = consultorio,
                    onValueChange = { consultorio = it },
                    label = { Text(strings["citas_dlg_room"]) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text(strings["citas_dlg_notes"]) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = r24, onCheckedChange = { r24 = it })
                    Text(strings["citas_dlg_rem_24h"], style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(8.dp))
                    Checkbox(checked = r2, onCheckedChange = { r2 = it })
                    Text(strings["citas_dlg_rem_2h"], style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGuardar(
                        institucion.ifBlank { "Consulta Tapachula" },
                        especialidad.ifBlank { "Consulta Médica" },
                        consultorio,
                        notas,
                        fechaHoraMs,
                        r24,
                        r2
                    )
                }
            ) {
                Text(strings["btn_guardar"], fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings["btn_cancelar"]) }
        }
    )
}

@Composable
private fun TarjetaPortalCita(
    portal: PortalCita,
    onAbrirWeb: () -> Unit,
    onAbrirRespaldo: () -> Unit,
    onLlamar: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = strings.tr(portal.institucion),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = strings.tr(portal.titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = strings.fmt("citas_dirigido_a", strings.tr(portal.tipoPoblacion)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = strings.tr(portal.instrucciones),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = strings["citas_requisitos"],
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            portal.requisitos.forEach { req ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = strings.tr(req),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAbrirWeb,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings["citas_abrir_portal"], fontWeight = FontWeight.Bold)
                }

                if (portal.urlRespaldo != null) {
                    FilledTonalButton(
                        onClick = onAbrirRespaldo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings["citas_portal_alt"], fontWeight = FontWeight.SemiBold)
                    }
                }

                if (portal.telefonoCitas != null) {
                    OutlinedButton(
                        onClick = onLlamar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.9.dp, extraColors.hairlineBorder)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.fmt("citas_agendar_tel", portal.telefonoCitas), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
