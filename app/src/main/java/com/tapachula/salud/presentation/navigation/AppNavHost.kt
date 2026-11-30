package com.tapachula.salud.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.i18n.LanguagePackManager
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.data.update.AppUpdateManager
import com.tapachula.salud.presentation.centros.CentrosSaludScreen
import com.tapachula.salud.presentation.citas.CitasMedicasScreen
import com.tapachula.salud.presentation.emergencias.EmergenciasScreen
import com.tapachula.salud.presentation.idioma.LanguagePickerScreen
import com.tapachula.salud.presentation.inicio.InicioScreen
import com.tapachula.salud.presentation.mapa.MapaSaludScreen
import com.tapachula.salud.presentation.medicinas.MedicinasAlarmasScreen
import com.tapachula.salud.presentation.perfil.PerfilScreen
import com.tapachula.salud.presentation.prevencion.PrevencionScreen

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
        route == Screen.Mapa.route &&
        currentDestinationRoute?.startsWith("mapa") == true &&
        navController.currentBackStackEntry?.arguments?.getString("centroId") != null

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
                onNavigateTo = { route ->
                    navigateToTopLevelTab(navController, route)
                },
                onVerCentroEnMapa = { centroId ->
                    navController.navigate("mapa?centroId=$centroId") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Centros.route) {
            CentrosSaludScreen(
                repository = repository,
                userHealthPrefsManager = userHealthPrefsManager,
                onVerEnMapa = { centroId ->
                    navController.navigate("mapa?centroId=$centroId") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Emergencias.route) {
            EmergenciasScreen(
                repository = repository,
                userHealthPrefsManager = userHealthPrefsManager
            )
        }

        composable(
            route = "mapa?centroId={centroId}",
            arguments = listOf(
                navArgument("centroId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val centroId = backStackEntry.arguments?.getString("centroId")
            MapaSaludScreen(
                repository = repository,
                userHealthPrefsManager = userHealthPrefsManager,
                centroInicialId = centroId
            )
        }

        composable(Screen.Citas.route) {
            CitasMedicasScreen(
                repository = repository,
                onOpenRecordatorios = {
                    navController.navigate(Screen.Medicinas.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Prevencion.route) {
            PrevencionScreen(repository = repository)
        }

        composable(Screen.Medicinas.route) {
            MedicinasAlarmasScreen(
                alarmManager = medicationAlarmManager,
                userHealthPrefsManager = userHealthPrefsManager,
                onVolver = {
                    if (!navController.popBackStack()) {
                        navigateToTopLevelTab(navController, Screen.Inicio.route)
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
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                onOpenMedicinas = {
                    navController.navigate(Screen.Medicinas.route) {
                        launchSingleTop = true
                    }
                },
                onOpenIdiomas = {
                    navController.navigate(Screen.Idiomas.route) {
                        launchSingleTop = true
                    }
                },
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
    }
}
