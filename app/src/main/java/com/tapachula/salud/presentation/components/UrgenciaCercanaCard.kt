package com.tapachula.salud.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.sismos.SismosManager
import com.tapachula.salud.domain.model.CentroSalud
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.CentroActionsHelper

@Composable
fun UrgenciaCercanaCard(
    centros: List<CentroSalud>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val ubicacion = remember { CentroActionsHelper.obtenerUltimaUbicacion(context) }
    val refLat = ubicacion?.first ?: SismosManager.TAPACHULA_LAT
    val refLon = ubicacion?.second ?: SismosManager.TAPACHULA_LON
    val usandoGpsReal = ubicacion != null

    val hospitalCercano = remember(centros, refLat, refLon) {
        centros
            .filter {
                it.esUrgencias24h && it.tipo in setOf(
                    TipoCentro.HOSPITAL_URGENCIAS,
                    TipoCentro.CLINICA_IMSS,
                    TipoCentro.CLINICA_ISSSTE,
                    TipoCentro.CRUZ_ROJA,
                    TipoCentro.CLINICA_PRIVADA
                )
            }
            .map { it to CentroActionsHelper.calcularDistanciaKm(refLat, refLon, it.latitud, it.longitud) }
            .minByOrNull { it.second }
    }

    val farmaciaCercana = remember(centros, refLat, refLon) {
        centros
            .filter { it.tipo == TipoCentro.FARMACIA_CLINICA }
            .map { it to CentroActionsHelper.calcularDistanciaKm(refLat, refLon, it.latitud, it.longitud) }
            .minByOrNull { it.second }
    }

    if (hospitalCercano == null) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.LocalHospital, null, tint = extraColors.danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings["nearest_er_title"],
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (usandoGpsReal) "GPS" else "Centro",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Hospital 24h más cercano
            val (hosp, distHosp) = hospitalCercano
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = hosp.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${CentroActionsHelper.formatearDistancia(distHosp, strings)} · ${strings.tr(hosp.horario)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { CentroActionsHelper.comoLlegar(context, hosp) },
                        colors = ButtonDefaults.buttonColors(containerColor = extraColors.danger, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Directions, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings["btn_como_llegar"], style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    if (hosp.telefono.isNotBlank()) {
                        OutlinedButton(
                            onClick = { CentroActionsHelper.llamar(context, hosp.telefono) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(0.85f)
                        ) {
                            Icon(Icons.Rounded.Call, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings["btn_llamar"], style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Farmacia más cercana en 1 línea
            if (farmaciaCercana != null) {
                val (farm, distFarm) = farmaciaCercana
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2E7D32).copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.LocalPharmacy, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings["nearest_pharmacy_label"]}: ${farm.nombre}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CentroActionsHelper.formatearDistancia(distFarm, strings),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { CentroActionsHelper.comoLlegar(context, farm) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Directions, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(strings["btn_como_llegar"], style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
