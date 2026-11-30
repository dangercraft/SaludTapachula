package com.tapachula.salud.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class AppStrings(
    val isEnglish: Boolean,
    val appTitle: String,
    val appSubtitle: String,
    val tabInicio: String,
    val tabCentros: String,
    val tabAuxilio: String,
    val tabMapa: String,
    val tabCitas: String,
    val tabPrevencion: String,
    val auxilioRapidoTitulo: String,
    val auxilioRapidoSub: String,
    val botonSosGpsIce: String,
    val serviciosPrincipales: String,
    val medicinasYAlarmas: String,
    val signosVitalesTitulo: String,
    val primerosAuxiliosTitulo: String,
    val fichaIceTitulo: String,
    val perfilTitulo: String,
    val perfilSubtitulo: String,
    val buscarActualizaciones: String,
    val idiomaLabel: String,
    val idiomaSub: String,
    val letraGrandeLabel: String,
    val modoOscuroLabel: String,
    val modoClaroLabel: String
)

val StringsEs = AppStrings(
    isEnglish = false,
    appTitle = "Salud Tapachula",
    appSubtitle = "Tapachula, Chiapas",
    tabInicio = "Inicio",
    tabCentros = "Centros",
    tabAuxilio = "Auxilio",
    tabMapa = "Mapa",
    tabCitas = "Citas",
    tabPrevencion = "Prevención",
    auxilioRapidoTitulo = "Auxilio Rápido 24h",
    auxilioRapidoSub = "Marcación inmediata y alerta SOS",
    botonSosGpsIce = "Enviar SOS (GPS + ICE) y llamar 911",
    serviciosPrincipales = "Servicios Principales",
    medicinasYAlarmas = "Medicinas, Signos y Recetas",
    signosVitalesTitulo = "Presión, Glucosa y Temp.",
    primerosAuxiliosTitulo = "Primeros Auxilios sin internet",
    fichaIceTitulo = "Ficha Médica de Emergencia (ICE)",
    perfilTitulo = "Perfil de la aplicación",
    perfilSubtitulo = "Familia, actualizaciones OTA y preferencias",
    buscarActualizaciones = "Buscar actualizaciones en línea",
    idiomaLabel = "Idioma / Language: Español",
    idiomaSub = "Cambia la app entre Español e Inglés",
    letraGrandeLabel = "Modo lectura fácil (Letra grande)",
    modoOscuroLabel = "Modo oscuro activado",
    modoClaroLabel = "Modo claro activado"
)

val StringsEn = AppStrings(
    isEnglish = true,
    appTitle = "Tapachula Health",
    appSubtitle = "Tapachula, Chiapas (EN)",
    tabInicio = "Home",
    tabCentros = "Centers",
    tabAuxilio = "SOS",
    tabMapa = "Map",
    tabCitas = "Appts",
    tabPrevencion = "Care",
    auxilioRapidoTitulo = "24/7 Emergency Aid",
    auxilioRapidoSub = "Instant call & GPS SOS alert",
    botonSosGpsIce = "Send SOS (GPS + ICE) & Call 911",
    serviciosPrincipales = "Main Services",
    medicinasYAlarmas = "Meds, Vitals & Prescriptions",
    signosVitalesTitulo = "Blood Pressure, Glucose & Temp.",
    primerosAuxiliosTitulo = "Offline First Aid Guides",
    fichaIceTitulo = "Emergency Medical Card (ICE)",
    perfilTitulo = "App Profile & Family",
    perfilSubtitulo = "Family ICE profiles, OTA updates & settings",
    buscarActualizaciones = "Check online updates",
    idiomaLabel = "Language / Idioma: English",
    idiomaSub = "Switch app between Spanish and English",
    letraGrandeLabel = "Easy Reading Mode (Large Text)",
    modoOscuroLabel = "Dark mode enabled",
    modoClaroLabel = "Light mode enabled"
)

val LocalAppStrings = staticCompositionLocalOf { StringsEs }
