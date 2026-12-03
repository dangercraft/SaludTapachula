package com.tapachula.salud.presentation.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import com.tapachula.salud.data.citas.CitasAgendaManager
import com.tapachula.salud.data.clima.ClimaSaludManager
import com.tapachula.salud.data.health.HealthConnectManager
import com.tapachula.salud.data.i18n.LanguagePackManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.data.sismos.SismosManager
import com.tapachula.salud.data.update.AppUpdateManager
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.presentation.cartilla.CartillaDigitalScreen
import com.tapachula.salud.presentation.centros.CentrosSaludScreen
import com.tapachula.salud.presentation.citas.CitasMedicasScreen
import com.tapachula.salud.presentation.emergencias.EmergenciasScreen
import com.tapachula.salud.presentation.emergencias.EmergencyIceQrScreen
import com.tapachula.salud.presentation.emergencias.MochilaEmergenciaScreen
import com.tapachula.salud.presentation.idioma.LanguagePickerScreen
import com.tapachula.salud.presentation.inicio.InicioScreen
import com.tapachula.salud.presentation.mapa.MapaSaludScreen
import com.tapachula.salud.presentation.medicinas.MedicinasAlarmasScreen
import com.tapachula.salud.presentation.misalud.MiSaludHubScreen
import com.tapachula.salud.presentation.perfil.PerfilScreen
import com.tapachula.salud.presentation.prevencion.PrevencionScreen
import com.tapachula.salud.presentation.saludconectada.HealthConnectScreen
import com.tapachula.salud.presentation.sismos.SismosScreen
import com.tapachula.salud.presentation.triaje.TriajeSintomasScreen

/** Navega entre pestañas principales limpiando sub-rutas apiladas para que la barra inferior siempre responda. */
fun navigateToTopLevelTab(navController: NavHostController, route: String) {
    if (route == Screen.Inicio.route) {
        val popped = navController.popBackStack(Screen.Inicio.route, inclusive = false)
        if (!popped) {
            navController.navigate(Screen.Inicio.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
        return
    }

    val currentDestinationRoute = navController.currentBackStackEntry?.destination?.route
    val isSameTabWithQueryArgs =
        (route == Screen.Mapa.route &&
            currentDestinationRoute?.startsWith("mapa") == true &&
            (navController.currentBackStackEntry?.arguments?.getString("centroId") != null ||
                navController.currentBackStackEntry?.arguments?.getString("epLat") != null)) ||
        (route == Screen.Centros.route &&
            currentDestinationRoute?.startsWith("centros") == true &&
            (!navController.currentBackStackEntry?.arguments?.getString("q").isNullOrEmpty() ||
                navController.currentBackStackEntry?.arguments?.getBoolean("openNow") == true ||
                !navController.currentBackStackEntry?.arguments?.getString("tipo").isNullOrEmpty()))

    if (!isSameTabWithQueryArgs && navController.popBackStack(route, inclusive = false)) {
        return
    }

    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            inclusive = false
        }
        launchSingleTop = !isSameTabWithQueryArgs
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    repository: SaludTapachulaRepository,
    languagePackManager: LanguagePackManager,
    updateManager: AppUpdateManager,
    userHealthPrefsManager: UserHealthPrefsManager,
    medicationAlarmManager: MedicationAlarmManager,
    healthConnectManager: HealthConnectManager,
    cartillaManager: CartillaDigitalManager,
    sismosManager: SismosManager,
    climaSaludManager: ClimaSaludManager,
    citasAgendaManager: CitasAgendaManager,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Inicio.route,
        modifier = modifier
    ) {
        composable(Screen.Inicio.route) {
            InicioScreen(
                repository = repository,
                updateManager = updateManager,
                userHealthPrefsManager = userHealthPrefsManager,
                alarmManager = medicationAlarmManager,
                healthConnectManager = healthConnectManager,
                cartillaManager = cartillaManager,
                sismosManager = sismosManager,
                climaSaludManager = climaSaludManager,
                onNavigateTo = { route ->
                    val isTopTab = route in setOf(
                        Screen.Inicio.route,
                        Screen.Centros.route,
                        Screen.Mapa.route,
                        Screen.MiSalud.route,
                        Screen.Emergencias.route
                    )
                    if (isTopTab) {
                        navigateToTopLevelTab(navController, route)
                    } else {
                        navController.navigate(route) { launchSingleTop = true }
                    }
                },
                onBuscarCentros = { query, openNow, tipo ->
                    val encoded = Uri.encode(query)
                    val tipoStr = tipo?.name ?: ""
                    navController.navigate("centros?q=$encoded&openNow=$openNow&tipo=$tipoStr") {
                        launchSingleTop = true
                    }
                },
                onVerCentroEnMapa = { centroId ->
                    navController.navigate("mapa?centroId=$centroId") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = "centros?q={q}&openNow={openNow}&tipo={tipo}",
            arguments = listOf(
                navArgument("q") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("openNow") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("tipo") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val q = backStackEntry.arguments?.getString("q").orEmpty()
            val openNow = backStackEntry.arguments?.getBoolean("openNow") ?: false
            val tipoArg = backStackEntry.arguments?.getString("tipo").orEmpty()
            val tipoInicial = TipoCentro.values().find { it.name == tipoArg }
            CentrosSaludScreen(
                repository = repository,
                userHealthPrefsManager = userHealthPrefsManager,
                consultaInicial = q,
                soloAbiertosInicial = openNow,
                categoriaInicial = tipoInicial,
                onOpenTriaje = {
                    navController.navigate(Screen.Triaje.route) { launchSingleTop = true }
                },
                onVerEnMapa = { centroId ->
                    navController.navigate("mapa?centroId=$centroId") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.MiSalud.route) {
            MiSaludHubScreen(
                repository = repository,
                userHealthPrefsManager = userHealthPrefsManager,
                alarmManager = medicationAlarmManager,
                healthConnectManager = healthConnectManager,
                cartillaManager = cartillaManager,
                citasAgendaManager = citasAgendaManager,
                onOpenCartilla = { navController.navigate(Screen.CartillaDigital.route) { launchSingleTop = true } },
                onOpenMedicinas = { navController.navigate(Screen.Medicinas.route) { launchSingleTop = true } },
                onOpenSmartwatch = { navController.navigate(Screen.SaludConectada.route) { launchSingleTop = true } },
                onOpenIceQr = { navController.navigate(Screen.EmergencyIceQr.route) { launchSingleTop = true } },
                onOpenCitas = { navController.navigate(Screen.Citas.route) { launchSingleTop = true } },
                onOpenPerfil = { navController.navigate(Screen.Perfil.route) { launchSingleTop = true } }
            )
        }

        composable(Screen.Emergencias.route) {
            EmergenciasScreen(
                repository = repository,
                userHealthPrefsManager = userHealthPrefsManager,
                onOpenTriaje = { navController.navigate(Screen.Triaje.route) { launchSingleTop = true } },
                onOpenIceQr = { navController.navigate(Screen.EmergencyIceQr.route) { launchSingleTop = true } },
                onOpenPrevencion = { navController.navigate(Screen.Prevencion.route) { launchSingleTop = true } },
                onOpenSismos = { navController.navigate(Screen.Sismos.route) { launchSingleTop = true } },
                onOpenMochila = { navController.navigate(Screen.MochilaEmergencia.route) { launchSingleTop = true } }
            )
        }

        composable(
            route = "mapa?centroId={centroId}&epLat={epLat}&epLon={epLon}&epTitle={epTitle}",
            arguments = listOf(
                navArgument("centroId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("epLat") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("epLon") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("epTitle") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val centroId = backStackEntry.arguments?.getString("centroId")
            val epLat = backStackEntry.arguments?.getString("epLat")?.toDoubleOrNull()
            val epLon = backStackEntry.arguments?.getString("epLon")?.toDoubleOrNull()
            val epTitle = backStackEntry.arguments?.getString("epTitle")
            MapaSaludScreen(
                repository = repository,
                userHealthPrefsManager = userHealthPrefsManager,
                centroInicialId = centroId,
                epicentroLat = epLat,
                epicentroLon = epLon,
                epicentroTitulo = epTitle
            )
        }

        composable(Screen.Citas.route) {
            CitasMedicasScreen(
                repository = repository,
                citasAgendaManager = citasAgendaManager,
                userHealthPrefsManager = userHealthPrefsManager,
                onOpenRecordatorios = {
                    navController.navigate(Screen.Medicinas.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Prevencion.route) {
            PrevencionScreen(
                repository = repository,
                climaSaludManager = climaSaludManager
            )
        }

        composable(Screen.Sismos.route) {
            SismosScreen(
                sismosManager = sismosManager,
                onVerEpicentroEnMapa = { lat, lon, titulo ->
                    val encTitle = Uri.encode(titulo)
                    navController.navigate("mapa?epLat=$lat&epLon=$lon&epTitle=$encTitle") {
                        launchSingleTop = true
                    }
                },
                onOpenMochila = {
                    navController.navigate(Screen.MochilaEmergencia.route) { launchSingleTop = true }
                },
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.Emergencias.route)
                    }
                }
            )
        }

        composable(Screen.MochilaEmergencia.route) {
            MochilaEmergenciaScreen(
                userHealthPrefsManager = userHealthPrefsManager,
                alarmManager = medicationAlarmManager,
                onOpenCartilla = { navController.navigate(Screen.CartillaDigital.route) { launchSingleTop = true } },
                onOpenIceQr = { navController.navigate(Screen.EmergencyIceQr.route) { launchSingleTop = true } },
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.Emergencias.route)
                    }
                }
            )
        }

        composable(Screen.Medicinas.route) {
            MedicinasAlarmasScreen(
                alarmManager = medicationAlarmManager,
                userHealthPrefsManager = userHealthPrefsManager,
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.MiSalud.route)
                    }
                }
            )
        }

        composable(Screen.Perfil.route) {
            PerfilScreen(
                repository = repository,
                languagePackManager = languagePackManager,
                updateManager = updateManager,
                userHealthPrefsManager = userHealthPrefsManager,
                alarmManager = medicationAlarmManager,
                healthConnectManager = healthConnectManager,
                cartillaManager = cartillaManager,
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                onOpenMedicinas = { navController.navigate(Screen.Medicinas.route) { launchSingleTop = true } },
                onOpenIdiomas = { navController.navigate(Screen.Idiomas.route) { launchSingleTop = true } },
                onOpenSaludConectada = { navController.navigate(Screen.SaludConectada.route) { launchSingleTop = true } },
                onOpenCartillaDigital = { navController.navigate(Screen.CartillaDigital.route) { launchSingleTop = true } },
                onOpenEmergencyIceQr = { navController.navigate(Screen.EmergencyIceQr.route) { launchSingleTop = true } },
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.Inicio.route)
                    }
                }
            )
        }

        composable(Screen.Idiomas.route) {
            LanguagePickerScreen(
                languagePackManager = languagePackManager,
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.Perfil.route)
                    }
                }
            )
        }

        composable(Screen.SaludConectada.route) {
            HealthConnectScreen(
                healthConnectManager = healthConnectManager,
                userHealthPrefsManager = userHealthPrefsManager,
                onOpenEmergencyIce = {
                    navController.navigate(Screen.EmergencyIceQr.route) { launchSingleTop = true }
                },
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.MiSalud.route)
                    }
                }
            )
        }

        composable(Screen.CartillaDigital.route) {
            CartillaDigitalScreen(
                cartillaManager = cartillaManager,
                userHealthPrefsManager = userHealthPrefsManager,
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.MiSalud.route)
                    }
                }
            )
        }

        composable(Screen.EmergencyIceQr.route) {
            EmergencyIceQrScreen(
                userHealthPrefsManager = userHealthPrefsManager,
                healthConnectManager = healthConnectManager,
                cartillaManager = cartillaManager,
                onEditIceInProfile = {
                    navController.navigate(Screen.Perfil.route) { launchSingleTop = true }
                },
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.MiSalud.route)
                    }
                }
            )
        }

        composable(Screen.Triaje.route) {
            TriajeSintomasScreen(
                userHealthPrefsManager = userHealthPrefsManager,
                onOpenCentros = {
                    navigateToTopLevelTab(navController, Screen.Centros.route)
                },
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.Inicio.route)
                    }
                }
            )
        }
    }
}
