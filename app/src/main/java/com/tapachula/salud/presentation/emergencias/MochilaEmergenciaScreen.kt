package com.tapachula.salud.presentation.emergencias

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.alarms.TipoRecordatorio
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper

private data class ItemMochila(val id: String, val emoji: String, val labelKey: String)

private val ITEMS_MOCHILA = listOf(
    ItemMochila("agua", "💧", "mochila_item_1"),
    ItemMochila("alimentos", "🥫", "mochila_item_2"),
    ItemMochila("botiquin", "🩹", "mochila_item_3"),
    ItemMochila("linterna", "🔦", "mochila_item_4"),
    ItemMochila("radio", "📻", "mochila_item_5"),
    ItemMochila("silbato", "📣", "mochila_item_6"),
    ItemMochila("documentos", "📄", "mochila_item_7"),
    ItemMochila("bateria", "🔋", "mochila_item_8"),
    ItemMochila("efectivo", "💵", "mochila_item_9"),
    ItemMochila("ropa", "🧥", "mochila_item_10"),
    ItemMochila("higiene", "🧼", "mochila_item_11"),
    ItemMochila("llaves", "🔑", "mochila_item_12")
)

@Composable
fun MochilaEmergenciaScreen(
    userHealthPrefsManager: UserHealthPrefsManager,
    alarmManager: MedicationAlarmManager,
    onOpenCartilla: () -> Unit,
    onOpenIceQr: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val marcados by userHealthPrefsManager.mochilaItemsMarcados.collectAsState()
    val recordatorios by alarmManager.recordatorios.collectAsState()
    val medicinasActivas = remember(recordatorios) {
        recordatorios.filter { it.activo && it.tipo == TipoRecordatorio.MEDICAMENTO }
    }

    val completados = ITEMS_MOCHILA.count { it.id in marcados }
    val progreso = completados.toFloat() / ITEMS_MOCHILA.size.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings["cd_back"])
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings["mochila_screen_title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings["mochila_screen_sub"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    val txt = buildString {
                        appendLine("🎒 *${strings["mochila_screen_title"]}*")
                        ITEMS_MOCHILA.forEach { it ->
                            val mark = if (it.id in marcados) "✅" else "⬜"
                            appendLine("$mark ${strings[it.labelKey]}")
                        }
                        if (medicinasActivas.isNotEmpty()) {
                            appendLine()
                            appendLine("💊 *${strings["mochila_meds_title"]}:*")
                            medicinasActivas.forEach { m ->
                                appendLine("• ${m.nombre} (${m.dosis}) — ${strings.perfilNombre(m.perfilPersona)}")
                            }
                        }
                    }.trim()
                    CentroActionsHelper.compartirTexto(context, txt, strings["btn_compartir"])
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = strings["btn_compartir"])
                }
            }
        }

        // Progreso
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.fmt("mochila_progress", completados, ITEMS_MOCHILA.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (completados == ITEMS_MOCHILA.size) Color(0xFF15803D) else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${(progreso * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progreso },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (completados == ITEMS_MOCHILA.size) Color(0xFF15803D) else MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = onOpenCartilla,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Badge, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings["tile_cartilla"], style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenIceQr,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings["tile_ice_qr"], style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Medicamentos activos de la familia
        if (medicinasActivas.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0284C7).copy(alpha = 0.08f),
                    border = BorderStroke(0.75.dp, Color(0xFF0284C7).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Medication, null, tint = Color(0xFF0284C7), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings["mochila_meds_title"],
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0284C7)
                            )
                        }
                        Text(
                            text = strings["mochila_meds_sub"],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        medicinasActivas.forEach { m ->
                            Text(
                                text = "• ${m.nombre} (${m.dosis}) — ${strings.perfilNombre(m.perfilPersona)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Checklist interactiva
        items(ITEMS_MOCHILA, key = { it.id }) { item ->
            val checked = item.id in marcados
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else extraColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { userHealthPrefsManager.toggleMochilaItem(item.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { userHealthPrefsManager.toggleMochilaItem(item.id) }
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(item.emoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings[item.labelKey],
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
