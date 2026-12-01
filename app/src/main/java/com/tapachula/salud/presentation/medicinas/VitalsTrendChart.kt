package com.tapachula.salud.presentation.medicinas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapachula.salud.data.local.LecturaVital
import com.tapachula.salud.data.local.TipoSignoVital
import com.tapachula.salud.presentation.theme.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.max
import kotlin.math.min

/**
 * Gráfica ligera en Canvas nativo de Jetpack Compose para visualizar la tendencia
 * de las últimas lecturas de Presión Arterial, Glucosa o Temperatura.
 */
@Composable
fun VitalsTrendChartCard(
    lecturas: List<LecturaVital>,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedTipo by remember { mutableStateOf(TipoSignoVital.PRESION) }

    val puntos = remember(lecturas, selectedTipo) {
        lecturas
            .filter { it.tipo == selectedTipo }
            .sortedBy { it.timestampMs }
            .takeLast(14)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings["vitals_chart_title"],
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TipoSignoVital.entries.forEach { tipo ->
                    FilterChip(
                        selected = selectedTipo == tipo,
                        onClick = { selectedTipo = tipo },
                        label = { Text(strings.tipoSignoVital(tipo), fontSize = 11.sp, maxLines = 1) }
                    )
                }
            }

            if (puntos.size < 2) {
                Text(
                    text = strings["vitals_chart_need_more"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                val primaryVals = puntos.map { it.valorPrincipal.toFloat() }
                val secondaryVals = puntos.mapNotNull { it.valorSecundario?.toFloat() }
                val allVals = primaryVals + secondaryVals
                val rawMin = allVals.minOrNull() ?: 0f
                val rawMax = allVals.maxOrNull() ?: 100f
                val span = max(rawMax - rawMin, 10f)
                val minY = rawMin - span * 0.15f
                val maxY = rawMax + span * 0.15f

                val lineColor = when (selectedTipo) {
                    TipoSignoVital.PRESION -> Color(0xFF7C3AED)
                    TipoSignoVital.GLUCOSA -> Color(0xFFD97706)
                    TipoSignoVital.TEMPERATURA -> Color(0xFFDC2626)
                }
                val secondaryColor = Color(0xFF0D9488)
                val gridColor = MaterialTheme.colorScheme.outlineVariant

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val padX = 16.dp.toPx()
                    val padY = 12.dp.toPx()
                    val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                    val chartH = (size.height - padY * 2).coerceAtLeast(1f)

                    // Líneas guía horizontales
                    for (g in 0..3) {
                        val y = padY + (chartH * g / 3f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.55f),
                            start = Offset(padX, y),
                            end = Offset(size.width - padX, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    fun toPoint(index: Int, value: Float): Offset {
                        val x = padX + chartW * (index.toFloat() / (puntos.size - 1).coerceAtLeast(1))
                        val norm = ((value - minY) / (maxY - minY).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val y = padY + chartH * (1f - norm)
                        return Offset(x, y)
                    }

                    // Línea principal
                    val path = Path()
                    puntos.forEachIndexed { idx, lectura ->
                        val pt = toPoint(idx, lectura.valorPrincipal.toFloat())
                        if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    puntos.forEachIndexed { idx, lectura ->
                        val pt = toPoint(idx, lectura.valorPrincipal.toFloat())
                        drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
                    }

                    // Línea diastólica si es presión arterial
                    if (selectedTipo == TipoSignoVital.PRESION) {
                        val secPath = Path()
                        var started = false
                        puntos.forEachIndexed { idx, lectura ->
                            val dia = lectura.valorSecundario?.toFloat() ?: return@forEachIndexed
                            val pt = toPoint(idx, dia)
                            if (!started) {
                                secPath.moveTo(pt.x, pt.y)
                                started = true
                            } else {
                                secPath.lineTo(pt.x, pt.y)
                            }
                            drawCircle(color = secondaryColor, radius = 3.5.dp.toPx(), center = pt)
                        }
                        if (started) {
                            drawPath(
                                path = secPath,
                                color = secondaryColor,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                val fmt = SimpleDateFormat("dd/MM", strings.locale)
                val firstDate = fmt.format(Date(puntos.first().timestampMs))
                val lastDate = fmt.format(Date(puntos.last().timestampMs))
                val minVal = min(rawMin, rawMax)
                val maxVal = max(rawMin, rawMax)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$firstDate → $lastDate (${puntos.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Min: ${String.format(strings.locale, "%.0f", minVal)} · Max: ${String.format(strings.locale, "%.0f", maxVal)} ${selectedTipo.unidad}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = lineColor
                    )
                }
            }
        }
    }
}
