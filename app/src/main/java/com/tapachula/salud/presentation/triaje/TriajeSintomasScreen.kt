package com.tapachula.salud.presentation.triaje

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings

private enum class NivelTriaje(val color: Color, val badgeKey: String) {
    ROJO(Color(0xFFDC2626), "triaje_lvl_red"),
    NARANJA(Color(0xFFD97706), "triaje_lvl_amber"),
    VERDE(Color(0xFF0D9488), "triaje_lvl_green")
}

private data class EscenarioTriaje(
    val id: String,
    val emoji: String,
    val nivel: NivelTriaje,
    val titleKey: String,
    val symptomsKey: String,
    val actionKey: String,
    val redFlagKey: String,
    val showCall911: Boolean
)

private val ESCENARIOS_TRIAJE = listOf(
    EscenarioTriaje(
        id = "pecho_respiracion",
        emoji = "🫀",
        nivel = NivelTriaje.ROJO,
        titleKey = "triaje_c1_title",
        symptomsKey = "triaje_c1_sym",
        actionKey = "triaje_c1_act",
        redFlagKey = "triaje_c1_flag",
        showCall911 = true
    ),
    EscenarioTriaje(
        id = "dengue_fiebre",
        emoji = "🦟",
        nivel = NivelTriaje.NARANJA,
        titleKey = "triaje_c2_title",
        symptomsKey = "triaje_c2_sym",
        actionKey = "triaje_c2_act",
        redFlagKey = "triaje_c2_flag",
        showCall911 = true
    ),
    EscenarioTriaje(
        id = "embarazo_alarma",
        emoji = "🤰",
        nivel = NivelTriaje.ROJO,
        titleKey = "triaje_c3_title",
        symptomsKey = "triaje_c3_sym",
        actionKey = "triaje_c3_act",
        redFlagKey = "triaje_c3_flag",
        showCall911 = true
    ),
    EscenarioTriaje(
        id = "alacran_herida",
        emoji = "🦂",
        nivel = NivelTriaje.NARANJA,
        titleKey = "triaje_c4_title",
        symptomsKey = "triaje_c4_sym",
        actionKey = "triaje_c4_act",
        redFlagKey = "triaje_c4_flag",
        showCall911 = true
    ),
    EscenarioTriaje(
        id = "calor_deshidratacion",
        emoji = "☀️",
        nivel = NivelTriaje.NARANJA,
        titleKey = "triaje_c5_title",
        symptomsKey = "triaje_c5_sym",
        actionKey = "triaje_c5_act",
        redFlagKey = "triaje_c5_flag",
        showCall911 = false
    ),
    EscenarioTriaje(
        id = "presion_glucosa",
        emoji = "🩺",
        nivel = NivelTriaje.NARANJA,
        titleKey = "triaje_c6_title",
        symptomsKey = "triaje_c6_sym",
        actionKey = "triaje_c6_act",
        redFlagKey = "triaje_c6_flag",
        showCall911 = true
    ),
    EscenarioTriaje(
        id = "consulta_leve",
        emoji = "💊",
        nivel = NivelTriaje.VERDE,
        titleKey = "triaje_c7_title",
        symptomsKey = "triaje_c7_sym",
        actionKey = "triaje_c7_act",
        redFlagKey = "triaje_c7_flag",
        showCall911 = false
    )
)

@Composable
fun TriajeSintomasScreen(
    onOpenCentros: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    var expandedId by remember { mutableStateOf<String?>("dengue_fiebre") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings["cd_back"])
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings["triaje_screen_title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings["triaje_screen_sub"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(extraColors.heroStart, extraColors.heroEnd)))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MedicalServices, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings["triaje_hero_title"],
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings["triaje_disclaimer"],
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            }
        }

        items(ESCENARIOS_TRIAJE, key = { it.id }) { esc ->
            val isExpanded = expandedId == esc.id
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isExpanded) 1.5.dp else 1.dp,
                    color = if (isExpanded) esc.nivel.color else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedId = if (isExpanded) null else esc.id }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(esc.emoji, fontSize = 26.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = esc.nivel.color.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = strings[esc.nivel.badgeKey],
                                    color = esc.nivel.color,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = strings[esc.titleKey],
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings[esc.symptomsKey],
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extraColors.tealSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✅ ${strings[esc.actionKey]}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFDC2626).copy(alpha = 0.10f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Warning, null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings[esc.redFlagKey],
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (esc.showCall911) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")))
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("911", fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenCentros,
                                    modifier = Modifier.weight(1.4f)
                                ) {
                                    Icon(Icons.Rounded.LocalHospital, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings["triaje_btn_centers"], maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
