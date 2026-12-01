package com.tapachula.salud.presentation.cartilla

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import com.tapachula.salud.data.cartilla.CartillaOcrParser
import com.tapachula.salud.data.cartilla.CartillaTipo
import com.tapachula.salud.data.cartilla.VacunaRegistro
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun CartillaDigitalScreen(
    cartillaManager: CartillaDigitalManager,
    userHealthPrefsManager: UserHealthPrefsManager,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current

    val perfiles by userHealthPrefsManager.perfilesFamiliares.collectAsState()
    val perfilActivo by userHealthPrefsManager.perfilActivo.collectAsState()
    val cartillasMap by cartillaManager.cartillas.collectAsState()
    val cartilla = cartillasMap[perfilActivo] ?: cartillaManager.obtenerCartilla(perfilActivo)

    var subTab by remember { mutableIntStateOf(0) } // 0 = Primera Hoja, 1 = Vacunas

    // Campos editables de Primera Hoja
    var tipoCartilla by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.tipoCartilla) }
    var nombre by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.nombreCompleto) }
    var curp by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.curp) }
    var nss by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.nssAfiliacion) }
    var unidad by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.unidadMedica) }
    var consultorio by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.consultorio) }
    var fechaNac by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.fechaNacimiento) }
    var sangre by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.tipoSangre) }
    var domicilio by remember(perfilActivo, cartilla.updatedAtMs) { mutableStateOf(cartilla.domicilio) }

    var isScanningOcr by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }
    var showVacunaDialog by remember { mutableStateOf(false) }
    var editingVacuna by remember { mutableStateOf<VacunaRegistro?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var pendingCaptureMode by remember { mutableStateOf("portada") } // "portada" o "vacunas"

    LaunchedEffect(perfilActivo) {
        feedbackBanner = null
    }

    fun processCoverFile(file: File) {
        scope.launch {
            isScanningOcr = true
            feedbackBanner = null
            val res = runCatching {
                withContext(Dispatchers.IO) {
                    val text = CartillaOcrParser.extractTextFromFile(context, file)
                    CartillaOcrParser.parsearPrimeraHoja(text)
                }
            }
            isScanningOcr = false
            res.onSuccess { ocr ->
                if (ocr.tipoCartilla != null) tipoCartilla = ocr.tipoCartilla
                if (ocr.nombreCompleto.isNotBlank()) nombre = ocr.nombreCompleto
                if (ocr.curp.isNotBlank()) curp = ocr.curp
                if (ocr.nssAfiliacion.isNotBlank()) nss = ocr.nssAfiliacion
                if (ocr.unidadMedica.isNotBlank()) unidad = ocr.unidadMedica
                if (ocr.consultorio.isNotBlank()) consultorio = ocr.consultorio
                if (ocr.fechaNacimiento.isNotBlank()) fechaNac = ocr.fechaNacimiento
                if (ocr.tipoSangre.isNotBlank()) sangre = ocr.tipoSangre
                if (ocr.domicilio.isNotBlank()) domicilio = ocr.domicilio

                cartillaManager.guardarCartilla(
                    cartilla.copy(
                        perfil = perfilActivo,
                        tipoCartilla = tipoCartilla,
                        nombreCompleto = nombre,
                        curp = curp,
                        nssAfiliacion = nss,
                        unidadMedica = unidad,
                        consultorio = consultorio,
                        fechaNacimiento = fechaNac,
                        tipoSangre = sangre,
                        domicilio = domicilio,
                        fotoPortadaPath = file.absolutePath
                    )
                )
                feedbackBanner = if (ocr.camposDetectados > 0) {
                    strings.fmt("cartilla_ocr_cover_ok", ocr.camposDetectados)
                } else {
                    strings["cartilla_ocr_cover_saved_only"]
                }
            }.onFailure {
                cartillaManager.guardarCartilla(cartilla.copy(perfil = perfilActivo, fotoPortadaPath = file.absolutePath))
                feedbackBanner = strings["cartilla_ocr_cover_saved_only"]
            }
        }
    }

    fun processVacunasFile(file: File) {
        scope.launch {
            isScanningOcr = true
            feedbackBanner = null
            val res = runCatching {
                withContext(Dispatchers.IO) {
                    val text = CartillaOcrParser.extractTextFromFile(context, file)
                    CartillaOcrParser.parsearVacunas(text)
                }
            }
            isScanningOcr = false
            res.onSuccess { ocr ->
                val added = cartillaManager.agregarVacunasOcr(perfilActivo, ocr.vacunasDetectadas, file.absolutePath)
                feedbackBanner = if (added > 0) {
                    strings.fmt("cartilla_ocr_vac_ok", added)
                } else {
                    strings["cartilla_ocr_vac_saved_only"]
                }
            }.onFailure {
                cartillaManager.agregarVacunasOcr(perfilActivo, emptyList(), file.absolutePath)
                feedbackBanner = strings["cartilla_ocr_vac_saved_only"]
            }
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = pendingCaptureFile
        if (ok && file != null && file.exists() && file.length() > 0) {
            if (pendingCaptureMode == "portada") processCoverFile(file) else processVacunasFile(file)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    cartillaManager.importarImagenDesdeUri(uri, pendingCaptureMode)
                }
                if (imported != null) {
                    if (pendingCaptureMode == "portada") processCoverFile(imported) else processVacunasFile(imported)
                }
            }
        }
    }

    fun launchCamera(mode: String) {
        pendingCaptureMode = mode
        val file = cartillaManager.crearArchivoTemporalFoto(mode)
        pendingCaptureFile = file
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        runCatching { takePhotoLauncher.launch(uri) }
    }

    fun launchGallery(mode: String) {
        pendingCaptureMode = mode
        runCatching { galleryLauncher.launch("image/*") }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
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
                        text = strings["cartilla_screen_title"],
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings["cartilla_screen_sub"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    val text = cartillaManager.generarTextoCompartible(perfilActivo, strings)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, strings["cartilla_share_chooser"]))
                    }
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = strings["cd_share"])
                }
            }
        }

        // Selector de perfil familiar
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

        // Sub-tabs: Primera Hoja vs Vacunas
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = { subTab = 0 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (subTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Badge,
                            null,
                            tint = if (subTab == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings["cartilla_tab_portada"],
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (subTab == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = { subTab = 1 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (subTab == 1) extraColors.tealAccent else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Vaccines,
                            null,
                            tint = if (subTab == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.fmt("cartilla_tab_vacunas", cartilla.vacunas.size),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (subTab == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Indicador OCR en progreso
        if (isScanningOcr) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = strings["cartilla_ocr_scanning"],
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (feedbackBanner != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extraColors.tealSoft,
                    border = BorderStroke(1.dp, extraColors.tealAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = extraColors.tealAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = feedbackBanner!!,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (subTab == 0) {
            // ================= TAB 0: PRIMERA HOJA (PORTADA + OCR) =================
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(extraColors.heroStart, extraColors.heroEnd)))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DocumentScanner, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings["cartilla_scan_cover_title"],
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = strings["cartilla_scan_cover_sub"],
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { launchCamera("portada") },
                                enabled = !isScanningOcr,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = extraColors.heroStart
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings["cartilla_btn_camera"], fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { launchGallery("portada") },
                                enabled = !isScanningOcr,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings["cartilla_btn_gallery"], maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Miniatura de foto de portada escaneada
            if (cartilla.fotoPortadaPath.isNotBlank() && File(cartilla.fotoPortadaPath).exists()) {
                item {
                    val bmp = remember(cartilla.fotoPortadaPath) {
                        runCatching { BitmapFactory.decodeFile(cartilla.fotoPortadaPath) }.getOrNull()
                    }
                    if (bmp != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { previewPhotoPath = cartilla.fotoPortadaPath }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = strings["cartilla_tab_portada"],
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings["cartilla_cover_photo_ready"],
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings["cartilla_tap_zoom"],
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Formulario digitalizado de Primera Hoja
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings["cartilla_tipo_label"],
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CartillaTipo.entries) { t ->
                                FilterChip(
                                    selected = tipoCartilla == t,
                                    onClick = { tipoCartilla = t },
                                    label = { Text(strings[t.labelKey], fontSize = 12.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            label = { Text(strings["ice_nombre"]) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = curp,
                            onValueChange = { curp = it.uppercase() },
                            label = { Text("CURP") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nss,
                                onValueChange = { nss = it },
                                label = { Text(strings["cartilla_nss_label"]) },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = sangre,
                                onValueChange = { sangre = it.uppercase() },
                                label = { Text(strings["ice_tipo_sangre"]) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = unidad,
                                onValueChange = { unidad = it },
                                label = { Text(strings["cartilla_unidad_label"]) },
                                singleLine = true,
                                modifier = Modifier.weight(1.5f)
                            )
                            OutlinedTextField(
                                value = consultorio,
                                onValueChange = { consultorio = it },
                                label = { Text(strings["cartilla_consultorio_label"]) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = fechaNac,
                            onValueChange = { fechaNac = it },
                            label = { Text(strings["cartilla_dob_label"]) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = domicilio,
                            onValueChange = { domicilio = it },
                            label = { Text(strings["cartilla_address_label"]) },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                cartillaManager.guardarCartilla(
                                    cartilla.copy(
                                        perfil = perfilActivo,
                                        tipoCartilla = tipoCartilla,
                                        nombreCompleto = nombre,
                                        curp = curp,
                                        nssAfiliacion = nss,
                                        unidadMedica = unidad,
                                        consultorio = consultorio,
                                        fechaNacimiento = fechaNac,
                                        tipoSangre = sangre,
                                        domicilio = domicilio
                                    )
                                )
                                feedbackBanner = strings["cartilla_saved_ok"]
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings["cartilla_btn_save"], fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                cartillaManager.guardarCartilla(
                                    cartilla.copy(
                                        perfil = perfilActivo,
                                        tipoCartilla = tipoCartilla,
                                        nombreCompleto = nombre,
                                        curp = curp,
                                        nssAfiliacion = nss,
                                        unidadMedica = unidad,
                                        consultorio = consultorio,
                                        fechaNacimiento = fechaNac,
                                        tipoSangre = sangre,
                                        domicilio = domicilio
                                    )
                                )
                                cartillaManager.sincronizarConFichaIce(perfilActivo, userHealthPrefsManager)
                                feedbackBanner = strings["cartilla_synced_ice_ok"]
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.SyncAlt, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings["cartilla_btn_sync_ice"])
                        }
                    }
                }
            }
        } else {
            // ================= TAB 1: ESQUEMA DE VACUNACIÓN (OCR + FOTOS + LISTA) =================
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(extraColors.tealAccent, extraColors.heroEnd)))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Vaccines, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings["cartilla_scan_vac_title"],
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = strings["cartilla_scan_vac_sub"],
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { launchCamera("vacunas") },
                                enabled = !isScanningOcr,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = extraColors.tealAccent
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings["cartilla_btn_camera"], fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { launchGallery("vacunas") },
                                enabled = !isScanningOcr,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings["cartilla_btn_gallery"], maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Fotos adjuntas de hojas de vacunas
            if (cartilla.fotosVacunasPaths.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.fmt("cartilla_vac_photos_title", cartilla.fotosVacunasPaths.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(cartilla.fotosVacunasPaths, key = { it }) { path ->
                                val bmp = remember(path) {
                                    runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
                                }
                                if (bmp != null) {
                                    Box(modifier = Modifier.size(86.dp)) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { previewPhotoPath = path }
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clickable { cartillaManager.eliminarFotoVacuna(perfilActivo, path) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Botón agregar vacuna manual
            item {
                OutlinedButton(
                    onClick = {
                        editingVacuna = null
                        showVacunaDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings["cartilla_btn_add_vac"])
                }
            }

            if (cartilla.vacunas.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings["cartilla_vac_empty"],
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(cartilla.vacunas, key = { it.id }) { vac ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extraColors.tealSoft,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Vaccines, null, tint = extraColors.tealAccent, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = vac.nombre,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (vac.extraidaPorOcr) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.width(2.dp))
                                                Text("OCR", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                                val meta = listOf(
                                    vac.dosis.takeIf { it.isNotBlank() },
                                    vac.fecha.takeIf { it.isNotBlank() },
                                    vac.lote.takeIf { it.isNotBlank() }?.let { "${strings["cartilla_vac_lot"]}: $it" }
                                ).filterNotNull().joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = {
                                editingVacuna = vac
                                showVacunaDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { cartillaManager.eliminarVacuna(perfilActivo, vac.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings["cd_delete"], tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Visor de foto a pantalla completa
    if (previewPhotoPath != null) {
        val bmp = remember(previewPhotoPath) {
            runCatching { BitmapFactory.decodeFile(previewPhotoPath) }.getOrNull()
        }
        Dialog(onDismissRequest = { previewPhotoPath = null }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(onClick = { previewPhotoPath = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings["cd_close"])
                        }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }

    // Diálogo agregar / editar vacuna
    if (showVacunaDialog) {
        var vNombre by remember(editingVacuna) { mutableStateOf(editingVacuna?.nombre.orEmpty()) }
        var vDosis by remember(editingVacuna) { mutableStateOf(editingVacuna?.dosis.orEmpty()) }
        var vFecha by remember(editingVacuna) { mutableStateOf(editingVacuna?.fecha.orEmpty()) }
        var vLote by remember(editingVacuna) { mutableStateOf(editingVacuna?.lote.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showVacunaDialog = false },
            title = { Text(if (editingVacuna == null) strings["cartilla_btn_add_vac"] else strings["cartilla_edit_vac_title"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Influenza", "Td (Tétanos)", "COVID-19", "Hepatitis B", "SRP", "Neumocócica", "BCG", "VPH")) { preset ->
                            FilterChip(
                                selected = vNombre.equals(preset, ignoreCase = true),
                                onClick = { vNombre = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = vNombre,
                        onValueChange = { vNombre = it },
                        label = { Text(strings["cartilla_vac_name"]) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vDosis,
                        onValueChange = { vDosis = it },
                        label = { Text(strings["cartilla_vac_dose"]) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vFecha,
                        onValueChange = { vFecha = it },
                        label = { Text(strings["cartilla_vac_date"]) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vLote,
                        onValueChange = { vLote = it },
                        label = { Text(strings["cartilla_vac_lot"]) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (vNombre.isNotBlank()) {
                            cartillaManager.agregarVacuna(
                                perfilActivo,
                                VacunaRegistro(
                                    id = editingVacuna?.id ?: UUID.randomUUID().toString(),
                                    nombre = vNombre.trim(),
                                    dosis = vDosis.trim(),
                                    fecha = vFecha.trim(),
                                    lote = vLote.trim(),
                                    extraidaPorOcr = editingVacuna?.extraidaPorOcr ?: false
                                )
                            )
                            showVacunaDialog = false
                        }
                    }
                ) {
                    Text(strings["btn_guardar"])
                }
            },
            dismissButton = {
                TextButton(onClick = { showVacunaDialog = false }) {
                    Text(strings["lang_cancel_btn"])
                }
            }
        )
    }
}
