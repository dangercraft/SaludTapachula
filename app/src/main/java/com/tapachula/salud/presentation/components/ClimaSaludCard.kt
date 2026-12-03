package com.tapachula.salud.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.clima.ClimaSaludManager
import com.tapachula.salud.data.clima.NivelAlertaClima
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import kotlin.math.roundToInt

@Composable
fun ClimaSaludCard(
    climaSaludManager: ClimaSaludManager,
    onOpenPrevencion: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clima by climaSaludManager.clima.collectAsState()
    val strings = LocalAppStrings.current
    val extraColors = LocalAppExtraColors.current

    LaunchedEffect(Unit) {
        climaSaludManager.actualizarSiNecesario(forzar = false)
    }

    val c = clima ?: return
    val accent = when (c.nivelAlerta) {
        NivelAlertaClima.ALTA -> Color(0xFFDC2626)
        NivelAlertaClima.PRECAUCION -> Color(0xFFD97706)
        NivelAlertaClima.NORMAL -> extraColors.tealAccent
    }

    val aviso = when {
        c.alertaCalor -> strings["clima_aviso_calor"]
        c.alertaUv -> strings["clima_aviso_uv"]
        c.alertaLluviaDengue -> strings["clima_aviso_lluvia"]
        else -> strings["clima_aviso_normal"]
    }

    val emoji = when {
        c.alertaLluviaDengue -> "🌧️"
        c.alertaCalor -> "🌡️"
        c.alertaUv -> "☀️"
        else -> "🌤️"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .let { if (onOpenPrevencion != null) it.clickable { onOpenPrevencion() } else it }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(emoji, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.fmt(
                        "clima_strip_title",
                        "${c.temperaturaC.roundToInt()}°C",
                        "${c.sensacionTermicaC.roundToInt()}°C",
                        c.indiceUv.roundToInt(),
                        c.humedadPct
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = aviso,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onOpenPrevencion != null) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
