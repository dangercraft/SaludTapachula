package com.tapachula.salud.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Inicio : Screen("inicio", "Inicio", Icons.Rounded.Home)
    object Centros : Screen("centros", "Centros", Icons.Rounded.LocalHospital)
    object Mapa : Screen("mapa", "Mapa", Icons.Rounded.Map)
    object MiSalud : Screen("mi_salud", "Mi Salud", Icons.Rounded.Favorite)
    object Emergencias : Screen("emergencias", "Auxilio", Icons.Rounded.HealthAndSafety)

    // Sub-pantallas organizadas bajo Mi Salud, Auxilio y Ajustes
    object Citas : Screen("citas", "Citas", Icons.Rounded.CalendarMonth)
    object Prevencion : Screen("prevencion", "Prevención", Icons.Rounded.Healing)
    object Perfil : Screen("perfil", "Perfil", Icons.Rounded.AccountCircle)
    object Medicinas : Screen("medicinas", "Alarmas", Icons.Rounded.Alarm)
    object Idiomas : Screen("idiomas", "Idiomas", Icons.Rounded.Language)
    object SaludConectada : Screen("salud_conectada", "Smartwatch", Icons.Rounded.Watch)
    object CartillaDigital : Screen("cartilla_digital", "Cartilla Digital", Icons.Rounded.Badge)
    object EmergencyIceQr : Screen("ice_qr", "ICE QR", Icons.Rounded.QrCode2)
    object Triaje : Screen("triaje", "Triaje", Icons.Rounded.MedicalServices)
    object Sismos : Screen("sismos", "Sismos", Icons.Rounded.Warning)
    object MochilaEmergencia : Screen("mochila_emergencia", "Mochila", Icons.Rounded.Shield)
}

/** 5 pestañas limpias con etiquetas siempre visibles (estándar Material 3). */
val bottomNavScreens = listOf(
    Screen.Inicio,
    Screen.Centros,
    Screen.Mapa,
    Screen.MiSalud,
    Screen.Emergencias
)
