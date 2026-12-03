package com.tapachula.salud

import android.content.Context
import android.os.Bundle
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tapachula.salud.presentation.idioma.LanguageOnboardingScreen
import com.tapachula.salud.presentation.navigation.AppNavHost
import com.tapachula.salud.presentation.navigation.Screen
import com.tapachula.salud.presentation.navigation.bottomNavScreens
import com.tapachula.salud.presentation.navigation.navigateToTopLevelTab
import com.tapachula.salud.presentation.theme.LocalAppExtraColors
import com.tapachula.salud.presentation.theme.LocalAppStrings
import com.tapachula.salud.presentation.theme.SaludTapachulaTheme

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_START_ROUTE = "start_route"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        super.onCreate(savedInstanceState)
        actionBar?.hide()
        enableEdgeToEdge()

        val app = application as SaludTapachulaApp
        val repository = app.repository
        val languagePackManager = app.languagePackManager
        val updateManager = app.updateManager
        val userHealthPrefsManager = app.userHealthPrefsManager
        val medicationAlarmManager = app.medicationAlarmManager
        val healthConnectManager = app.healthConnectManager
        val cartillaManager = app.cartillaManager
        val sismosManager = app.sismosManager
        val climaSaludManager = app.climaSaludManager
        val citasAgendaManager = app.citasAgendaManager
        val prefs = getSharedPreferences("salud_tapachula_prefs", Context.MODE_PRIVATE)

        setContent {
            val systemInDark = isSystemInDarkTheme()
            var isDarkMode by remember {
                mutableStateOf(
                    if (prefs.contains("dark_mode")) {
                        prefs.getBoolean("dark_mode", systemInDark)
                    } else {
                        systemInDark
                    }
                )
            }

            val largeTextMode by userHealthPrefsManager.largeTextMode.collectAsState()
            val appStrings by languagePackManager.activeStrings.collectAsState()
            val onboardingDone by languagePackManager.onboardingCompleted.collectAsState()
            val startRouteExtra = remember {
                val action = intent?.action
                if (action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
                    action == "android.intent.action.VIEW_PERMISSION_USAGE"
                ) {
                    Screen.SaludConectada.route
                } else {
                    intent?.getStringExtra(EXTRA_START_ROUTE)
                }
            }

            LaunchedEffect(onboardingDone) {
                if (onboardingDone) {
                    updateManager.verificarSiTocaAutoChequeo(intervaloHoras = 12L)
                }
            }

            SaludTapachulaTheme(
                darkTheme = isDarkMode,
                largeText = largeTextMode,
                appStrings = appStrings
            ) {
                if (!onboardingDone) {
                    LanguageOnboardingScreen(languagePackManager = languagePackManager)
                    return@SaludTapachulaTheme
                }

                val extraColors = LocalAppExtraColors.current
                val strings = LocalAppStrings.current
                val updateState by updateManager.uiState.collectAsState()
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                LaunchedEffect(startRouteExtra) {
                    if (!startRouteExtra.isNullOrBlank()) {
                        if (startRouteExtra in setOf(
                                Screen.SaludConectada.route,
                                Screen.Sismos.route,
                                Screen.Citas.route,
                                Screen.MochilaEmergencia.route
                            )
                        ) {
                            navController.navigate(startRouteExtra) { launchSingleTop = true }
                        } else {
                            navigateToTopLevelTab(navController, startRouteExtra)
                        }
                    }
                }

                val alternarTema = {
                    val next = !isDarkMode
                    isDarkMode = next
                    prefs.edit().putBoolean("dark_mode", next).apply()
                }

                val activeLangCode by languagePackManager.activeLanguageCode.collectAsState()
                val activeLang = remember(activeLangCode) {
                    com.tapachula.salud.data.i18n.LanguageCatalog.findByCode(activeLangCode)
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        MinimalSaludTopBar(
                            isDarkMode = isDarkMode,
                            isPerfilActive = currentRoute == Screen.Perfil.route,
                            isIdiomaActive = currentRoute == Screen.Idiomas.route,
                            activeLangFlag = activeLang.flag,
                            activeLangCode = activeLang.code.substringBefore('-').uppercase(),
                            hasUpdateAvailable = updateState.hasApkUpdate || updateState.hasCatalogUpdate,
                            onToggleTheme = alternarTema,
                            onOpenIdiomas = {
                                if (currentRoute == Screen.Idiomas.route) {
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(Screen.Idiomas.route) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onOpenPerfil = {
                                if (currentRoute == Screen.Perfil.route) {
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(Screen.Perfil.route) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = extraColors.hairlineBorder
                                )
                                NavigationBar(
                                    tonalElevation = 0.dp,
                                    containerColor = Color.Transparent,
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .defaultMinSize(minHeight = 68.dp)
                                ) {
                                    bottomNavScreens.forEach { screen ->
                                        val selected = when (screen) {
                                            Screen.Centros -> currentRoute?.startsWith("centros") == true
                                            Screen.Mapa -> currentRoute?.startsWith("mapa") == true
                                            Screen.MiSalud -> currentRoute in setOf(
                                                Screen.MiSalud.route,
                                                Screen.CartillaDigital.route,
                                                Screen.Medicinas.route,
                                                Screen.SaludConectada.route,
                                                Screen.EmergencyIceQr.route,
                                                Screen.Citas.route
                                            )
                                            Screen.Emergencias -> currentRoute in setOf(
                                                Screen.Emergencias.route,
                                                Screen.Triaje.route,
                                                Screen.Prevencion.route,
                                                Screen.Sismos.route,
                                                Screen.MochilaEmergencia.route
                                            )
                                            else -> currentRoute == screen.route
                                        }
                                        val tabLabel = when (screen) {
                                            Screen.Inicio -> strings["tab_inicio"]
                                            Screen.Centros -> strings["tab_centros"]
                                            Screen.Mapa -> strings["tab_mapa"]
                                            Screen.MiSalud -> strings["tab_mi_salud"]
                                            Screen.Emergencias -> strings["tab_auxilio"]
                                            else -> screen.title
                                        }

                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navigateToTopLevelTab(navController, screen.route)
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = screen.icon,
                                                    contentDescription = tabLabel,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tabLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            },
                                            alwaysShowLabel = true,
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    AppNavHost(
                        navController = navController,
                        repository = repository,
                        languagePackManager = languagePackManager,
                        updateManager = updateManager,
                        userHealthPrefsManager = userHealthPrefsManager,
                        medicationAlarmManager = medicationAlarmManager,
                        healthConnectManager = healthConnectManager,
                        cartillaManager = cartillaManager,
                        sismosManager = sismosManager,
                        climaSaludManager = climaSaludManager,
                        citasAgendaManager = citasAgendaManager,
                        isDarkMode = isDarkMode,
                        onToggleTheme = alternarTema,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinimalSaludTopBar(
    isDarkMode: Boolean,
    isPerfilActive: Boolean,
    isIdiomaActive: Boolean,
    activeLangFlag: String,
    activeLangCode: String,
    hasUpdateAvailable: Boolean,
    onToggleTheme: () -> Unit,
    onOpenIdiomas: () -> Unit,
    onOpenPerfil: () -> Unit
) {
    val extraColors = LocalAppExtraColors.current
    val strings = LocalAppStrings.current
    TopAppBar(
        title = {
            Column {
                Text(
                    text = strings["app_title"],
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = strings["app_subtitle"],
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        actions = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 10.dp)
            ) {
                // Acceso directo en 1 toque al selector mundial de idiomas
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isIdiomaActive) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        extraColors.tonalSurface
                    },
                    border = BorderStroke(
                        width = if (isIdiomaActive) 1.25.dp else 0.75.dp,
                        color = if (isIdiomaActive) MaterialTheme.colorScheme.primary else extraColors.hairlineBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenIdiomas)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(text = activeLangFlag, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = activeLangCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isIdiomaActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Box {
                    Surface(
                        shape = CircleShape,
                        color = if (isPerfilActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            extraColors.tonalSurface
                        },
                        border = BorderStroke(
                            width = if (isPerfilActive) 1.25.dp else 0.75.dp,
                            color = if (isPerfilActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                extraColors.hairlineBorder
                            }
                        ),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenPerfil)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings["cd_perfil"],
                                tint = if (isPerfilActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (hasUpdateAvailable) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-2).dp, y = 2.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = extraColors.tonalSurface,
                    border = BorderStroke(0.75.dp, extraColors.hairlineBorder),
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleTheme)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDarkMode) strings["cd_theme_light"] else strings["cd_theme_dark"],
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}
