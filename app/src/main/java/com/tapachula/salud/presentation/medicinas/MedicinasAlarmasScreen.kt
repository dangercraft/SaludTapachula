package com.tapachula.salud.presentation.medicinas

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.alarms.RecordatorioMedicamento
import com.tapachula.salud.data.alarms.RegistroToma
import com.tapachula.salud.data.alarms.TipoRecordatorio
import com.tapachula.salud.data.local.LecturaVital
import com.tapachula.salud.data.local.RecetaGuardada
import com.tapachula.salud.data.local.SemaforoVital
import com.tapachula.salud.data.local.TipoSignoVital
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.centros.PillFilterItem
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class SubTabSalud(val etiqueta: String) {
    ALARMAS("Alarmas"),
    BITACORA("Bitácora"),
    VITALES("Signos"),
    RECETAS("Recetas")
}

@Composable
fun MedicinasAlarmasScreen(
    alarmManager: MedicationAlarmManager,
    userHealthPrefsManager: UserHealthPrefsManager,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val recordatorios by alarmManager.recordatorios.collectAsState()
    val historialTomas by alarmManager.historialTomas.collectAsState()
    val tieneMascotas by userHealthPrefsManager.tieneMascotas.collectAsState()
    val perfiles by userHealthPrefsManager.perfilesFamiliares.collectAsState()
    val lecturasVitales by userHealthPrefsManager.lecturasVitales.collectAsState()
    val recetas by userHealthPrefsManager.recetasGuardadas.collectAsState()

    var tabActiva by remember { mutableStateOf(SubTabSalud.ALARMAS) }
    var perfilFiltro by remember { mutableStateOf<String?>(null) }

    var mostrarDialogoNuevo by remember { mutableStateOf(false) }
    var recordatorioAEditar by remember { mutableStateOf<RecordatorioMedicamento?>(null) }
    var mostrarDialogoVital by remember { mutableStateOf(false) }
    var mostrarDialogoReceta by remember { mutableStateOf(false) }
    var recetaPreview by remember { mutableStateOf<RecetaGuardada?>(null) }

    var tienePermisoNotif by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        tienePermisoNotif = granted
    }

    fun asegurarPermisoYAbrir(editar: RecordatorioMedicamento? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !tienePermisoNotif) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        recordatorioAEditar = editar
        mostrarDialogoNuevo = true
    }

    val recordatoriosFiltrados = remember(recordatorios, perfilFiltro) {
        if (perfilFiltro == null) recordatorios else recordatorios.filter { it.perfilPersona == perfilFiltro }
    }
    val activos = remember(recordatoriosFiltrados) { recordatoriosFiltrados.filter { it.activo } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Barra superior contextual
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
                        text = strings.medicinasYAlarmas,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Control familiar diario y resurtido",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    when (tabActiva) {
                        SubTabSalud.VITALES -> mostrarDialogoVital = true
                        SubTabSalud.RECETAS -> mostrarDialogoReceta = true
                        else -> asegurarPermisoYAbrir()
                    }
                },
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when (tabActiva) {
                        SubTabSalud.VITALES -> "Registrar"
                        SubTabSalud.RECETAS -> "Guardar"
                        else -> "Alarma"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Pestañas superiores
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                PillFilterItem(
                    label = "Alarmas (${recordatorios.size})",
                    selected = tabActiva == SubTabSalud.ALARMAS,
                    onClick = { tabActiva = SubTabSalud.ALARMAS }
                )
            }
            item {
                PillFilterItem(
                    label = "Bitácora (${historialTomas.size})",
                    selected = tabActiva == SubTabSalud.BITACORA,
                    onClick = { tabActiva = SubTabSalud.BITACORA }
                )
            }
            item {
                PillFilterItem(
                    label = "Signos (${lecturasVitales.size})",
                    selected = tabActiva == SubTabSalud.VITALES,
                    onClick = { tabActiva = SubTabSalud.VITALES }
                )
            }
            item {
                PillFilterItem(
                    label = "Recetas (${recetas.size})",
                    selected = tabActiva == SubTabSalud.RECETAS,
                    onClick = { tabActiva = SubTabSalud.RECETAS }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when (tabActiva) {
            SubTabSalud.ALARMAS -> {
                // Filtro por integrante familiar
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        PillFilterItem(
                            label = "Todos",
                            selected = perfilFiltro == null,
                            onClick = { perfilFiltro = null }
                        )
                    }
                    items(perfiles) { p ->
                        PillFilterItem(
                            label = p,
                            selected = perfilFiltro == p,
                            onClick = { perfilFiltro = if (perfilFiltro == p) null else p }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        val siguiente = activos.minByOrNull { it.siguienteDisparoMs }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(listOf(extraColors.heroStart, extraColors.heroEnd))
                                )
                                .padding(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.18f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Alarm,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (siguiente != null) {
                                            "Próxima (${siguiente.perfilPersona}): ${siguiente.nombre}"
                                        } else {
                                            "Sin alarmas activas"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (siguiente != null) {
                                            "${siguiente.dosis} · ${alarmManager.formatearProximoDisparo(siguiente.siguienteDisparoMs)}"
                                        } else {
                                            "Programa medicinas, contador de pastillas, citas o vacunas."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }

                    if (!tienePermisoNotif || !alarmManager.puedeProgramarAlarmasExactas()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = extraColors.warning.copy(alpha = 0.12f),
                                border = BorderStroke(0.75.dp, extraColors.warning.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Activa avisos exactos para que tus alarmas suenen a tiempo",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!tienePermisoNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            OutlinedButton(
                                                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Permitir notificaciones", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (!alarmManager.puedeProgramarAlarmasExactas() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(
                                                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                                Uri.parse("package:${context.packageName}")
                                                            )
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Alarmas exactas", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (recordatoriosFiltrados.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "Programa tu primer recordatorio",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Elige integrante familiar, medicina, dosis, existencias en caja y horario en segundos.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { asegurarPermisoYAbrir() },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Crear alarma de medicina")
                                    }
                                }
                            }
                        }
                    } else {
                        items(recordatoriosFiltrados, key = { it.id }) { item ->
                            TarjetaAlarmaMedicamento(
                                recordatorio = item,
                                textoProximo = alarmManager.formatearProximoDisparo(item.siguienteDisparoMs),
                                onToggleActivo = { alarmManager.alternarActivo(item.id) },
                                onMarcarTomado = { alarmManager.marcarComoTomado(item.id) },
                                onEditar = { asegurarPermisoYAbrir(item) },
                                onEliminar = { alarmManager.eliminarRecordatorio(item.id) }
                            )
                        }
                    }
                }
            }

            SubTabSalud.BITACORA -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Bitácora de tomas (últimos 30 días)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Cada vez que marcas \"Ya la tomé\" desde la app, notificación o widget, se guarda aquí la fecha y hora exacta para tu médico.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (historialTomas.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                CentroActionsHelper.compartirTexto(
                                                    context,
                                                    alarmManager.generarTextoBitacora(),
                                                    "Compartir bitácora médica"
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Enviar al médico", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { alarmManager.limpiarBitacora() },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Limpiar", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (historialTomas.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Aún no hay tomas registradas en la bitácora.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(historialTomas, key = { it.id }) { reg ->
                            TarjetaRegistroBitacora(reg)
                        }
                    }
                }
            }

            SubTabSalud.VITALES -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = extraColors.danger)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.signosVitalesTitulo,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Lleva un control diario con semáforo visual (Normal, Precaución o Urgencias) para compartir con tu médico.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { mostrarDialogoVital = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Nueva lectura", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (lecturasVitales.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                CentroActionsHelper.compartirTexto(
                                                    context,
                                                    userHealthPrefsManager.generarTextoVitales(),
                                                    "Compartir signos vitales"
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Enviar", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(lecturasVitales, key = { it.id }) { lectura ->
                        val sem = userHealthPrefsManager.evaluarSemaforo(lectura)
                        TarjetaSignoVital(
                            lectura = lectura,
                            semaforo = sem,
                            onEliminar = { userHealthPrefsManager.eliminarLecturaVital(lectura.id) }
                        )
                    }
                }
            }

            SubTabSalud.RECETAS -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Recetas Médicas y Carnet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Guarda fotos de tus recetas o carnet de citas de forma privada dentro del teléfono para mostrarlas en la farmacia o clínica sin internet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { mostrarDialogoReceta = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Agregar foto de receta o carnet")
                                }
                            }
                        }
                    }

                    items(recetas, key = { it.id }) { rec ->
                        TarjetaRecetaGuardada(
                            receta = rec,
                            onVer = { recetaPreview = rec },
                            onEliminar = { userHealthPrefsManager.eliminarReceta(rec.id) }
                        )
                    }
                }
            }
        }
    }

    if (mostrarDialogoNuevo) {
        DialogoProgramarMedicamento(
            inicial = recordatorioAEditar,
            tieneMascotas = tieneMascotas,
            perfiles = perfiles,
            perfilPorDefecto = perfilFiltro ?: userHealthPrefsManager.perfilActivo.value,
            onDismiss = { mostrarDialogoNuevo = false },
            onGuardar = { nombre, dosis, notas, tipo, cadaHoras, hora, minuto, perfil, stock ->
                alarmManager.guardarRecordatorio(
                    idExistente = recordatorioAEditar?.id,
                    nombre = nombre,
                    dosis = dosis,
                    notas = notas,
                    tipo = tipo,
                    cadaHoras = cadaHoras,
                    hora = hora,
                    minuto = minuto,
                    perfilPersona = perfil,
                    pastillasRestantes = stock
                )
                mostrarDialogoNuevo = false
            }
        )
    }

    if (mostrarDialogoVital) {
        DialogoRegistrarSignoVital(
            onDismiss = { mostrarDialogoVital = false },
            onGuardar = { tipo, p1, p2, ctx ->
                userHealthPrefsManager.agregarLecturaVital(tipo, p1, p2, ctx)
                mostrarDialogoVital = false
            }
        )
    }

    if (mostrarDialogoReceta) {
        DialogoAgregarReceta(
            userHealthPrefsManager = userHealthPrefsManager,
            onDismiss = { mostrarDialogoReceta = false }
        )
    }

    if (recetaPreview != null) {
        val r = recetaPreview!!
        val bmp = remember(r.rutaArchivo) {
            runCatching { BitmapFactory.decodeFile(r.rutaArchivo)?.asImageBitmap() }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { recetaPreview = null },
            title = { Text(r.titulo, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = r.titulo,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    if (r.notas.isNotBlank()) {
                        Text(r.notas, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { recetaPreview = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun TarjetaSignoVital(
    lectura: LecturaVital,
    semaforo: SemaforoVital,
    onEliminar: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val colorSem = when (semaforo) {
        SemaforoVital.NORMAL -> extraColors.success
        SemaforoVital.PRECAUCION -> extraColors.warning
        SemaforoVital.URGENCIA -> extraColors.danger
    }
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault()) }
    val valorTxt = if (lectura.tipo == TipoSignoVital.PRESION && lectura.valorSecundario != null) {
        "${lectura.valorPrincipal.toInt()}/${lectura.valorSecundario.toInt()} ${lectura.tipo.unidad}"
    } else {
        "${lectura.valorPrincipal} ${lectura.tipo.unidad}"
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${lectura.tipo.etiqueta}: $valorTxt",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colorSem.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = semaforo.etiqueta,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorSem,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "${fmt.format(Date(lectura.timestampMs))} · ${lectura.perfil}" +
                            if (lectura.contexto.isNotBlank()) " · ${lectura.contexto}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar lectura")
            }
        }
    }
}

@Composable
private fun TarjetaRecetaGuardada(
    receta: RecetaGuardada,
    onVer: () -> Unit,
    onEliminar: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val bmp = remember(receta.rutaArchivo) {
        runCatching { BitmapFactory.decodeFile(receta.rutaArchivo)?.asImageBitmap() }.getOrNull()
    }
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onVer)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = receta.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extraColors.tonalSurface,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(receta.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = fmt.format(Date(receta.fechaMs)) +
                                if (receta.notas.isNotBlank()) " · ${receta.notas}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar receta")
            }
        }
    }
}

@Composable
private fun TarjetaRegistroBitacora(registro: RegistroToma) {
    val extraColors = LocalAppExtraColors.current
    val fechaFmt = remember(registro.timestampMs) {
        SimpleDateFormat("EEE dd/MM/yyyy · HH:mm", Locale("es", "MX")).format(Date(registro.timestampMs))
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = extraColors.success.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = extraColors.success,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "${registro.nombre} (${registro.dosis})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$fechaFmt · ${registro.perfilPersona} · ${registro.tipo.etiqueta}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TarjetaAlarmaMedicamento(
    recordatorio: RecordatorioMedicamento,
    textoProximo: String,
    onToggleActivo: () -> Unit,
    onMarcarTomado: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val esCita = recordatorio.tipo == TipoRecordatorio.CITA
    val esMascota = recordatorio.tipo == TipoRecordatorio.MASCOTA
    val colorTipo = when (recordatorio.tipo) {
        TipoRecordatorio.CITA -> MaterialTheme.colorScheme.secondary
        TipoRecordatorio.MASCOTA -> Color(0xFF0D9488L)
        TipoRecordatorio.MEDICAMENTO -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditar)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorTipo.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    esCita -> Icons.Rounded.EventAvailable
                                    esMascota -> Icons.Rounded.Pets
                                    else -> Icons.Rounded.Medication
                                },
                                contentDescription = null,
                                tint = colorTipo,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${recordatorio.nombre} · ${recordatorio.perfilPersona}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val freqTexto = when (recordatorio.cadaHoras) {
                            0 -> "Recordatorio único"
                            720 -> "Cada 30 días"
                            4320 -> "Cada 6 meses"
                            else -> "Cada ${recordatorio.cadaHoras} h"
                        }
                        Text(
                            text = "${recordatorio.dosis} · $freqTexto",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(checked = recordatorio.activo, onCheckedChange = { onToggleActivo() })
            }

            if (recordatorio.notas.isNotBlank()) {
                Text(
                    text = recordatorio.notas,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Contador de existencias / aviso de resurtido
            recordatorio.pastillasRestantes?.let { stock ->
                val esBajo = stock <= recordatorio.avisoResurtidoUmbral
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (esBajo) extraColors.warning.copy(alpha = 0.14f) else extraColors.tonalSurface
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (esBajo) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = extraColors.warning,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = if (esBajo) {
                                "¡Resurtir pronto! Quedan $stock dosis en caja"
                            } else {
                                "Quedan $stock dosis en caja"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (esBajo) extraColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extraColors.tonalSurface
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = colorTipo
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (recordatorio.activo) "Próxima: $textoProximo" else "Pausada",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (recordatorio.activo) {
                        FilledTonalButton(
                            onClick = onMarcarTomado,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = extraColors.success.copy(alpha = 0.16f),
                                contentColor = extraColors.success
                            )
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (esCita) "Asistí" else "Ya la tomé",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(onClick = onEliminar) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoProgramarMedicamento(
    inicial: RecordatorioMedicamento?,
    tieneMascotas: Boolean,
    perfiles: List<String>,
    perfilPorDefecto: String,
    onDismiss: () -> Unit,
    onGuardar: (String, String, String, TipoRecordatorio, Int, Int, Int, String, Int?) -> Unit
) {
    val ahora = remember { Calendar.getInstance() }
    var tipo by remember { mutableStateOf(inicial?.tipo ?: TipoRecordatorio.MEDICAMENTO) }
    var perfilPersona by remember { mutableStateOf(inicial?.perfilPersona ?: perfilPorDefecto) }
    var nombre by remember { mutableStateOf(inicial?.nombre ?: "") }
    var dosis by remember { mutableStateOf(inicial?.dosis ?: "1 tableta") }
    var notas by remember { mutableStateOf(inicial?.notas ?: "") }
    var stockTexto by remember { mutableStateOf(inicial?.pastillasRestantes?.toString() ?: "") }
    var cadaHoras by remember { mutableIntStateOf(inicial?.cadaHoras ?: 8) }
    var hora by remember { mutableIntStateOf(inicial?.hora ?: ahora.get(Calendar.HOUR_OF_DAY)) }
    var minuto by remember { mutableIntStateOf(inicial?.minuto ?: ((ahora.get(Calendar.MINUTE) / 5) * 5)) }

    val medicinasComunes = listOf("Paracetamol", "Losartán", "Metformina", "Omeprazol", "Ibuprofeno", "Antibiótico", "Insulina")
    val mascotaComunes = listOf("Antirrábica", "Desparasitación", "Quíntuple", "Revisión Vet")
    val dosisComunes = listOf("1 tableta", "½ tableta", "1 cápsula", "5 ml", "10 ml", "10 UI")
    val frecuencias = if (tipo == TipoRecordatorio.MASCOTA) {
        listOf(720 to "Cada 30 días", 4320 to "Cada 6 meses", 0 to "Una sola vez")
    } else {
        listOf(6 to "Cada 6 h", 8 to "Cada 8 h", 12 to "Cada 12 h", 24 to "Diario (24 h)", 0 to "Una sola vez")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (inicial == null) "Programar recordatorio" else "Editar recordatorio",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("¿Para quién es?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    perfiles.forEach { p ->
                        PillFilterItem(
                            label = p,
                            selected = perfilPersona == p,
                            onClick = { perfilPersona = p }
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillFilterItem(
                        label = "Medicamento",
                        selected = tipo == TipoRecordatorio.MEDICAMENTO,
                        onClick = { tipo = TipoRecordatorio.MEDICAMENTO }
                    )
                    PillFilterItem(
                        label = "Cita médica",
                        selected = tipo == TipoRecordatorio.CITA,
                        onClick = {
                            tipo = TipoRecordatorio.CITA
                            cadaHoras = 0
                            if (dosis == "1 tableta") dosis = "Consulta médica"
                        }
                    )
                    if (tieneMascotas || inicial?.tipo == TipoRecordatorio.MASCOTA) {
                        PillFilterItem(
                            label = "Mascota / Vet",
                            selected = tipo == TipoRecordatorio.MASCOTA,
                            onClick = {
                                tipo = TipoRecordatorio.MASCOTA
                                cadaHoras = 4320
                                if (dosis == "1 tableta") dosis = "Vacuna / Dosis"
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = {
                        Text(
                            when (tipo) {
                                TipoRecordatorio.CITA -> "Lugar o especialidad"
                                TipoRecordatorio.MASCOTA -> "Cuidado o vacuna de tu mascota"
                                TipoRecordatorio.MEDICAMENTO -> "Nombre del medicamento"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (tipo == TipoRecordatorio.MEDICAMENTO || tipo == TipoRecordatorio.MASCOTA) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val chips = if (tipo == TipoRecordatorio.MASCOTA) mascotaComunes else medicinasComunes
                        chips.forEach { med ->
                            PillFilterItem(
                                label = med,
                                selected = nombre.equals(med, ignoreCase = true),
                                onClick = { nombre = med }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = dosis,
                    onValueChange = { dosis = it },
                    label = { Text(if (tipo == TipoRecordatorio.CITA) "Detalle / Consultorio" else "Dosis") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (tipo == TipoRecordatorio.MEDICAMENTO) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dosisComunes.forEach { d ->
                            PillFilterItem(
                                label = d,
                                selected = dosis == d,
                                onClick = { dosis = d }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = stockTexto,
                        onValueChange = { stockTexto = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Pastillas/dosis en caja (aviso resurtido)") },
                        placeholder = { Text("Opcional, ej. 20") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Frecuencia", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    frecuencias.forEach { (h, etiqueta) ->
                        PillFilterItem(
                            label = etiqueta,
                            selected = cadaHoras == h,
                            onClick = { cadaHoras = h }
                        )
                    }
                }

                Text("Hora de inicio", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TextButton(onClick = { hora = (hora + 1) % 24 }) { Text("+ 1h") }
                            Text(
                                text = String.format("%02d", hora),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { hora = (hora + 23) % 24 }) { Text("- 1h") }
                        }
                        Text(":", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TextButton(onClick = { minuto = (minuto + 5) % 60 }) { Text("+ 5m") }
                            Text(
                                text = String.format("%02d", minuto),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { minuto = (minuto + 55) % 60 }) { Text("- 5m") }
                        }
                    }
                }

                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text("Nota opcional (ej. Después de comer)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = nombre.trim().ifBlank {
                        when (tipo) {
                            TipoRecordatorio.CITA -> "Cita médica"
                            TipoRecordatorio.MASCOTA -> "Cuidado mascota"
                            TipoRecordatorio.MEDICAMENTO -> "Medicamento"
                        }
                    }
                    onGuardar(
                        finalName,
                        dosis,
                        notas,
                        tipo,
                        cadaHoras,
                        hora,
                        minuto,
                        perfilPersona,
                        stockTexto.toIntOrNull()
                    )
                }
            ) {
                Text("Guardar alarma")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoRegistrarSignoVital(
    onDismiss: () -> Unit,
    onGuardar: (TipoSignoVital, Double, Double?, String) -> Unit
) {
    var tipo by remember { mutableStateOf(TipoSignoVital.PRESION) }
    var valor1 by remember { mutableStateOf("") }
    var valor2 by remember { mutableStateOf("") }
    var contexto by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar signo vital", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TipoSignoVital.values().forEach { t ->
                        PillFilterItem(
                            label = t.etiqueta,
                            selected = tipo == t,
                            onClick = {
                                tipo = t
                                valor1 = ""
                                valor2 = ""
                            }
                        )
                    }
                }

                when (tipo) {
                    TipoSignoVital.PRESION -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = valor1,
                                onValueChange = { valor1 = it.filter { c -> c.isDigit() } },
                                label = { Text("Sistólica (120)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = valor2,
                                onValueChange = { valor2 = it.filter { c -> c.isDigit() } },
                                label = { Text("Diastólica (80)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    TipoSignoVital.GLUCOSA -> {
                        OutlinedTextField(
                            value = valor1,
                            onValueChange = { valor1 = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Glucosa mg/dL (ej. 98)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    TipoSignoVital.TEMPERATURA -> {
                        OutlinedTextField(
                            value = valor1,
                            onValueChange = { valor1 = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Temperatura °C (ej. 36.6)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = contexto,
                    onValueChange = { contexto = it },
                    label = { Text("Momento (ej. En ayunas / Con malestar)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v1 = valor1.toDoubleOrNull() ?: return@Button
                    val v2 = if (tipo == TipoSignoVital.PRESION) (valor2.toDoubleOrNull() ?: 80.0) else null
                    onGuardar(tipo, v1, v2, contexto)
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun DialogoAgregarReceta(
    userHealthPrefsManager: UserHealthPrefsManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var titulo by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var fotoTemporal by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            userHealthPrefsManager.guardarRecetaDesdeUri(uri, titulo, notas)
            onDismiss()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val f = fotoTemporal
        if (ok && f != null && f.exists()) {
            userHealthPrefsManager.guardarRecetaDesdeArchivo(f, titulo, notas)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar receta o carnet", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("Título (ej. Receta IMSS Noviembre)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text("Notas opcionales (ej. Clínica UMF 11)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val dir = File(context.filesDir, "recetas").apply { mkdirs() }
                            val f = File(dir, "rec_${System.currentTimeMillis()}.jpg")
                            fotoTemporal = f
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                f
                            )
                            cameraLauncher.launch(uri)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cámara", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Galería", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
