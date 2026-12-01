package com.tapachula.salud.presentation.emergencias

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import com.tapachula.salud.data.health.HealthConnectManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings

@Composable
fun EmergencyIceQrScreen(
    userHealthPrefsManager: UserHealthPrefsManager,
    healthConnectManager: HealthConnectManager,
    cartillaManager: CartillaDigitalManager,
    onEditIceInProfile: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val perfiles by userHealthPrefsManager.perfilesFamiliares.collectAsState()
    val perfilActivo by userHealthPrefsManager.perfilActivo.collectAsState()
    val ficha by userHealthPrefsManager.fichaIce.collectAsState()
    val hcSnapshot by healthConnectManager.snapshot.collectAsState()
    val cartillas by cartillaManager.cartillas.collectAsState()
    val cartilla = cartillas[perfilActivo]

    val hcSummary = remember(hcSnapshot, strings.languageCode) {
        healthConnectManager.formatCompactSummary(strings)
    }

    val qrPayload = remember(perfilActivo, ficha, hcSummary, cartilla, strings.languageCode) {
        buildString {
            appendLine("ICE MEDICAL ID — Salud Tapachula")
            appendLine("Profile: ${strings.perfilNombre(perfilActivo)}")
            if (ficha.nombreCompleto.isNotBlank()) appendLine("Name: ${ficha.nombreCompleto}")
            if (ficha.tipoSangre.isNotBlank()) appendLine("Blood: ${ficha.tipoSangre}")
            if (ficha.alergias.isNotBlank()) appendLine("Allergies: ${ficha.alergias}")
            if (ficha.padecimientos.isNotBlank()) appendLine("Conditions/Meds: ${ficha.padecimientos}")
            if (ficha.nssOCurp.isNotBlank()) appendLine("NSS/CURP: ${ficha.nssOCurp}")
            if (cartilla != null && cartilla.unidadMedica.isNotBlank()) {
                appendLine("Clinic: ${cartilla.unidadMedica}")
            }
            if (hcSummary.isNotBlank()) {
                appendLine("Smartwatch: $hcSummary")
            }
            if (ficha.contactoNombre.isNotBlank() || ficha.contactoTelefono.isNotBlank()) {
                appendLine("Emergency Contact: ${ficha.contactoNombre} ${ficha.contactoTelefono}".trim())
            }
        }.trim()
    }

    val qrBitmap = remember(qrPayload) {
        generateQrBitmap(qrPayload, 512)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                        text = strings["ice_qr_screen_title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings["ice_qr_screen_sub"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    val shareText = userHealthPrefsManager.generarTextoCompartibleIce(strings)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, strings["share_ice_chooser"])) }
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = strings["cd_share"])
                }
            }
        }

        // Selector de integrante familiar
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(perfiles) { p ->
                    FilterChip(
                        selected = p == perfilActivo,
                        onClick = { userHealthPrefsManager.seleccionarPerfil(p) },
                        label = { Text(strings.perfilNombre(p)) }
                    )
                }
            }
        }

        // Tarjeta Roja de Emergencia de Alto Contraste
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFB91C1C), Color(0xFFDC2626))))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.MedicalInformation, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings["ice_qr_emergency_banner"],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                                Text(
                                    text = ficha.nombreCompleto.ifBlank { strings.perfilNombre(perfilActivo) },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }

                        if (ficha.tipoSangre.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White
                            ) {
                                Text(
                                    text = ficha.tipoSangre,
                                    color = Color(0xFFB91C1C),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Alergias destacadas
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "⚠️ ${strings["ice_qr_allergies_label"]}: ${ficha.alergias.ifBlank { strings["ice_sin_definir"] }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${strings["ice_qr_conditions_label"]}: ${ficha.padecimientos.ifBlank { strings["ice_sin_definir"] }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.95f)
                            )
                            if (ficha.nssOCurp.isNotBlank()) {
                                Text(
                                    text = "NSS / CURP: ${ficha.nssOCurp}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                            if (cartilla != null && cartilla.unidadMedica.isNotBlank()) {
                                Text(
                                    text = "${strings["cartilla_unidad_label"]}: ${cartilla.unidadMedica}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }

                    // Botones rápidos: Llamar Contacto ICE y 911
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (ficha.contactoTelefono.isNotBlank()) {
                            Button(
                                onClick = {
                                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${ficha.contactoTelefono}"))
                                    runCatching { context.startActivity(dial) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFB91C1C)),
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Icon(Icons.Rounded.Call, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = ficha.contactoNombre.ifBlank { strings["ice_qr_call_contact"] },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911"))
                                runCatching { context.startActivity(dial) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D), contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocalHospital, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("911", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Resumen del Smartwatch / Health Connect (si existe)
        if (hcSummary.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extraColors.tealSoft,
                    border = BorderStroke(1.dp, extraColors.tealAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.Watch, null, tint = extraColors.tealAccent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings["ice_qr_watch_header"],
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = extraColors.tealAccent
                            )
                            Text(
                                text = hcSummary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Código QR escaneable para paramédicos
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = strings["ice_qr_scan_title"],
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings["ice_qr_scan_sub"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = strings["ice_qr_scan_title"],
                                modifier = Modifier
                                    .size(230.dp)
                                    .padding(12.dp)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onEditIceInProfile,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings["ice_qr_edit_btn"])
                    }
                }
            }
        }
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? {
    return runCatching {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bmp
    }.getOrNull()
}
