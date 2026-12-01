package com.tapachula.salud.presentation.idioma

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapachula.salud.data.i18n.LanguageCatalog
import com.tapachula.salud.data.i18n.LanguageDownloadState
import com.tapachula.salud.data.i18n.LanguagePackManager
import com.tapachula.salud.data.i18n.WorldLanguage
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings

/**
 * Pantalla de bienvenida de primer inicio: permite elegir cualquier idioma del mundo
 * y descargarlo bajo demanda (~35 KB) antes de entrar a la app.
 */
@Composable
fun LanguageOnboardingScreen(
    languagePackManager: LanguagePackManager,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val downloadedCodes by languagePackManager.downloadedPackCodes.collectAsState()
    val downloadState by languagePackManager.downloadState.collectAsState()
    val activeCode by languagePackManager.activeLanguageCode.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var pendingLanguage by remember { mutableStateOf<WorldLanguage?>(null) }

    val filtered = remember(searchQuery) { LanguageCatalog.search(searchQuery) }
    val featured = remember { LanguageCatalog.featuredLanguages }
    val detectedPhoneLang = remember {
        val sys = java.util.Locale.getDefault()
        val tag = if (sys.language.equals("zh", true)) {
            if (sys.country.equals("TW", true) || sys.country.equals("HK", true)) "zh-TW" else "zh-CN"
        } else {
            sys.language.lowercase()
        }
        LanguageCatalog.allLanguages.firstOrNull { it.code.equals(tag, ignoreCase = true) }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Cabecera bienvenida multilingüe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(extraColors.heroStart, extraColors.heroEnd))
                    )
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Elige tu idioma · Choose language",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = strings["lang_welcome_sub"],
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Buscador global de idiomas
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Buscar idioma / Search language (${LanguageCatalog.allLanguages.size}+)...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = strings["cd_clear"])
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extraColors.hairlineBorder
                )
            )

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                if (searchQuery.isBlank()) {
                    if (detectedPhoneLang != null) {
                        item(key = "hdr_detected") {
                            Text(
                                text = "✨ ${strings["lang_detected_phone"]} · Suggested",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = extraColors.tealAccent,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                        item(key = "detected_lang") {
                            LanguageRowCard(
                                lang = detectedPhoneLang,
                                isActive = false,
                                isDownloaded = detectedPhoneLang.code == "es" || downloadedCodes.contains(detectedPhoneLang.code),
                                sizeKb = languagePackManager.getPackSizeKb(detectedPhoneLang.code),
                                onClick = {
                                    if (detectedPhoneLang.code == "es") {
                                        languagePackManager.activateLanguageIfAvailable("es", markOnboardingDone = true)
                                    } else {
                                        languagePackManager.clearDownloadError()
                                        pendingLanguage = detectedPhoneLang
                                    }
                                }
                            )
                        }
                    }
                    item(key = "hdr_pop") {
                        Text(
                            text = "${strings["lang_popular_section"]} · Popular",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                    items(featured, key = { "feat_${it.code}" }) { lang ->
                        LanguageRowCard(
                            lang = lang,
                            isActive = false,
                            isDownloaded = lang.code == "es" || downloadedCodes.contains(lang.code),
                            sizeKb = languagePackManager.getPackSizeKb(lang.code),
                            onClick = {
                                if (lang.code == "es") {
                                    languagePackManager.activateLanguageIfAvailable("es", markOnboardingDone = true)
                                } else {
                                    languagePackManager.clearDownloadError()
                                    pendingLanguage = lang
                                }
                            }
                        )
                    }
                    item(key = "hdr_all") {
                        Text(
                            text = strings.fmt("lang_all_section", LanguageCatalog.allLanguages.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(
                        LanguageCatalog.allLanguages.filterNot { it.isFeatured },
                        key = { "all_${it.code}" }
                    ) { lang ->
                        LanguageRowCard(
                            lang = lang,
                            isActive = false,
                            isDownloaded = downloadedCodes.contains(lang.code),
                            sizeKb = languagePackManager.getPackSizeKb(lang.code),
                            onClick = {
                                languagePackManager.clearDownloadError()
                                pendingLanguage = lang
                            }
                        )
                    }
                } else {
                    if (filtered.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings["lang_no_results"],
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { "q_${it.code}" }) { lang ->
                            LanguageRowCard(
                                lang = lang,
                                isActive = lang.code == activeCode && false,
                                isDownloaded = lang.code == "es" || downloadedCodes.contains(lang.code),
                                sizeKb = languagePackManager.getPackSizeKb(lang.code),
                                onClick = {
                                    if (lang.code == "es") {
                                        languagePackManager.activateLanguageIfAvailable("es", markOnboardingDone = true)
                                    } else {
                                        languagePackManager.clearDownloadError()
                                        pendingLanguage = lang
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    languagePackManager.activateLanguageIfAvailable("es", markOnboardingDone = true)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "🇲🇽 ${strings["lang_continue_es"]}",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    pendingLanguage?.let { target ->
        ConfirmLanguageDownloadDialog(
            target = target,
            isAlreadyDownloaded = target.code == "es" || downloadedCodes.contains(target.code),
            downloadState = downloadState,
            onConfirmDownloadOrApply = { forceRedownload ->
                languagePackManager.downloadAndActivateLanguage(
                    lang = target,
                    forceRedownload = forceRedownload,
                    markOnboardingDone = true,
                    onComplete = { pendingLanguage = null }
                )
            },
            onCancel = {
                languagePackManager.cancelDownload()
                pendingLanguage = null
            }
        )
    }
}

/**
 * Pantalla completa de selección y gestión de idiomas accesible desde Perfil.
 */
@Composable
fun LanguagePickerScreen(
    languagePackManager: LanguagePackManager,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val activeCode by languagePackManager.activeLanguageCode.collectAsState()
    val downloadedCodes by languagePackManager.downloadedPackCodes.collectAsState()
    val downloadState by languagePackManager.downloadState.collectAsState()

    val activeLang = remember(activeCode) { LanguageCatalog.findByCode(activeCode) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingLanguage by remember { mutableStateOf<WorldLanguage?>(null) }
    var forceRedownloadMode by remember { mutableStateOf(false) }

    val filtered = remember(searchQuery) { LanguageCatalog.search(searchQuery) }
    val downloadedLangs = remember(downloadedCodes) {
        LanguageCatalog.allLanguages.filter { downloadedCodes.contains(it.code) }
    }
    val totalKb = remember(downloadedCodes) { languagePackManager.getTotalDownloadedKb() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Barra superior contextual
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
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
                        contentDescription = strings["cd_back"],
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings["lang_welcome_title"],
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.fmt("lang_storage_used", totalKb),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Idioma activo actual
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(text = activeLang.flag, fontSize = 24.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${activeLang.nativeName} (${activeLang.code})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeLang.code == "es") {
                                strings["lang_included_offline"]
                            } else {
                                strings.fmt("lang_offline_kb", languagePackManager.getPackSizeKb(activeLang.code))
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (activeLang.code != "es") {
                    IconButton(
                        onClick = {
                            languagePackManager.clearDownloadError()
                            forceRedownloadMode = true
                            pendingLanguage = activeLang
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings["lang_redownload_pack"],
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Buscador de idiomas del mundo
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = strings["lang_search_placeholder"],
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = strings["cd_clear"])
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = extraColors.hairlineBorder
            )
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (searchQuery.isBlank()) {
                if (downloadedLangs.isNotEmpty()) {
                    item(key = "hdr_dl") {
                        Text(
                            text = strings["lang_downloaded_section"],
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = extraColors.success,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                    items(downloadedLangs, key = { "dl_${it.code}" }) { lang ->
                        LanguageRowCard(
                            lang = lang,
                            isActive = lang.code.equals(activeCode, ignoreCase = true),
                            isDownloaded = true,
                            sizeKb = languagePackManager.getPackSizeKb(lang.code),
                            onDelete = { languagePackManager.deleteDownloadedPack(lang.code) },
                            onClick = {
                                if (!lang.code.equals(activeCode, ignoreCase = true)) {
                                    languagePackManager.clearDownloadError()
                                    forceRedownloadMode = false
                                    pendingLanguage = lang
                                }
                            }
                        )
                    }
                }

                item(key = "hdr_pop_p") {
                    Text(
                        text = strings["lang_popular_section"],
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)
                    )
                }
                items(LanguageCatalog.featuredLanguages, key = { "pop_${it.code}" }) { lang ->
                    val isDl = lang.code == "es" || downloadedCodes.contains(lang.code)
                    LanguageRowCard(
                        lang = lang,
                        isActive = lang.code.equals(activeCode, ignoreCase = true),
                        isDownloaded = isDl,
                        sizeKb = languagePackManager.getPackSizeKb(lang.code),
                        onDelete = if (lang.code != "es" && isDl) {
                            { languagePackManager.deleteDownloadedPack(lang.code) }
                        } else null,
                        onClick = {
                            if (!lang.code.equals(activeCode, ignoreCase = true)) {
                                languagePackManager.clearDownloadError()
                                forceRedownloadMode = false
                                pendingLanguage = lang
                            }
                        }
                    )
                }

                item(key = "hdr_all_p") {
                    Text(
                        text = strings.fmt("lang_all_section", LanguageCatalog.allLanguages.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(
                    LanguageCatalog.allLanguages.filterNot { it.isFeatured },
                    key = { "world_${it.code}" }
                ) { lang ->
                    val isDl = downloadedCodes.contains(lang.code)
                    LanguageRowCard(
                        lang = lang,
                        isActive = lang.code.equals(activeCode, ignoreCase = true),
                        isDownloaded = isDl,
                        sizeKb = languagePackManager.getPackSizeKb(lang.code),
                        onDelete = if (isDl) {
                            { languagePackManager.deleteDownloadedPack(lang.code) }
                        } else null,
                        onClick = {
                            if (!lang.code.equals(activeCode, ignoreCase = true)) {
                                languagePackManager.clearDownloadError()
                                forceRedownloadMode = false
                                pendingLanguage = lang
                            }
                        }
                    )
                }
            } else {
                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings["lang_no_results"],
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filtered, key = { "srch_${it.code}" }) { lang ->
                        val isDl = lang.code == "es" || downloadedCodes.contains(lang.code)
                        LanguageRowCard(
                            lang = lang,
                            isActive = lang.code.equals(activeCode, ignoreCase = true),
                            isDownloaded = isDl,
                            sizeKb = languagePackManager.getPackSizeKb(lang.code),
                            onDelete = if (lang.code != "es" && isDl) {
                                { languagePackManager.deleteDownloadedPack(lang.code) }
                            } else null,
                            onClick = {
                                if (!lang.code.equals(activeCode, ignoreCase = true)) {
                                    languagePackManager.clearDownloadError()
                                    forceRedownloadMode = false
                                    pendingLanguage = lang
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    pendingLanguage?.let { target ->
        val alreadyDl = !forceRedownloadMode && (target.code == "es" || downloadedCodes.contains(target.code))
        ConfirmLanguageDownloadDialog(
            target = target,
            isAlreadyDownloaded = alreadyDl,
            downloadState = downloadState,
            onConfirmDownloadOrApply = { forceRedl ->
                languagePackManager.downloadAndActivateLanguage(
                    lang = target,
                    forceRedownload = forceRedl || forceRedownloadMode,
                    markOnboardingDone = true,
                    onComplete = {
                        pendingLanguage = null
                        forceRedownloadMode = false
                    }
                )
            },
            onCancel = {
                languagePackManager.cancelDownload()
                pendingLanguage = null
                forceRedownloadMode = false
            }
        )
    }
}

@Composable
private fun LanguageRowCard(
    lang: WorldLanguage,
    isActive: Boolean,
    isDownloaded: Boolean,
    sizeKb: Int,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isActive) 1.1.dp else 0.75.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else extraColors.hairlineBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(text = lang.flag, fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lang.nativeName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${lang.spanishName} · ${lang.englishName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    isActive -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings["lang_active_badge"],
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    lang.code == "es" -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extraColors.success.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = strings["lang_included_offline"],
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.success,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    isDownloaded -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extraColors.success.copy(alpha = 0.13f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    tint = extraColors.success,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.fmt("lang_offline_kb", sizeKb),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.success,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extraColors.tonalSurface
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings["lang_download_approx"],
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings["lang_delete_pack"],
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmLanguageDownloadDialog(
    target: WorldLanguage,
    isAlreadyDownloaded: Boolean,
    downloadState: LanguageDownloadState,
    onConfirmDownloadOrApply: (forceRedownload: Boolean) -> Unit,
    onCancel: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    val isDownloadingThis =
        downloadState.isDownloading && downloadState.targetLanguage?.code == target.code

    AlertDialog(
        onDismissRequest = {
            if (!isDownloadingThis) onCancel()
        },
        icon = {
            Icon(
                imageVector = if (isAlreadyDownloaded) Icons.Rounded.Language else Icons.Rounded.CloudDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = if (isAlreadyDownloaded) {
                    strings["lang_confirm_switch_title"]
                } else {
                    strings["lang_confirm_title"]
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extraColors.tonalSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(text = target.flag, fontSize = 26.sp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = target.nativeName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${target.spanishName} · ${target.englishName} (${target.code})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isDownloadingThis) {
                    Text(
                        text = strings.fmt("lang_downloading", target.nativeName),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { downloadState.progress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = strings.fmt("lang_downloading_step", downloadState.progress),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = if (isAlreadyDownloaded) {
                            strings.fmt("lang_confirm_switch_body", target.nativeName)
                        } else {
                            strings.fmt("lang_confirm_body", target.nativeName)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!downloadState.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extraColors.danger.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings["lang_error_no_net"]}\n(${downloadState.errorMessage})",
                            style = MaterialTheme.typography.labelSmall,
                            color = extraColors.danger,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isDownloadingThis) {
                Button(
                    onClick = { onConfirmDownloadOrApply(!isAlreadyDownloaded) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = when {
                            !downloadState.errorMessage.isNullOrBlank() -> strings["lang_retry_btn"]
                            isAlreadyDownloaded -> strings["lang_apply_btn"]
                            else -> strings["lang_confirm_btn"]
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(strings["lang_cancel_btn"])
            }
        }
    )
}
