package com.tapachula.salud.presentation.triaje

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.util.OrientadorSintomasEngine

@Composable
fun TriajeSintomasScreen(
    onOpenCentros: () -> Unit,
    onVolver: () -> Unit,
    userHealthPrefsManager: UserHealthPrefsManager? = null,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }

    val guiasCoincidentes = remember(searchQuery) {
        if (searchQuery.trim().length < 2) {
            emptyList()
        } else {
            OrientadorSintomasEngine.buscarGuiasPorTexto(searchQuery)
        }
    }
    val guiasVisibles = remember(searchQuery, guiasCoincidentes) {
        if (searchQuery.trim().length < 2) {
            OrientadorSintomasEngine.todasLasGuias
        } else {
            guiasCoincidentes.ifEmpty { OrientadorSintomasEngine.todasLasGuias }
        }
    }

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

        // Buscador rápido de síntomas dentro de Triaje
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = strings["orient_search_hint"],
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = strings["cd_clear"])
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extraColors.hairlineBorder
                )
            )
        }

        if (searchQuery.trim().length >= 3) {
            item(key = "online_triaje_lookup") {
                OnlineSymptomLookupBlock(
                    query = searchQuery.trim(),
                    tieneGuiaOffline = guiasCoincidentes.isNotEmpty(),
                    onSecondaryAction = onOpenCentros,
                    secondaryActionLabel = strings["triaje_btn_centers"],
                    userHealthPrefsManager = userHealthPrefsManager
                )
            }
        }

        items(guiasVisibles, key = { it.id }) { guia ->
            val autoExpand = searchQuery.trim().length >= 2 && guia.id == guiasVisibles.firstOrNull()?.id
            OrientacionSintomaCard(
                guia = guia,
                initiallyExpanded = autoExpand,
                onSecondaryAction = onOpenCentros,
                secondaryActionLabel = strings["triaje_btn_centers"],
                userHealthPrefsManager = userHealthPrefsManager
            )
        }
    }
}
