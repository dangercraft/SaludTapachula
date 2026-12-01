package com.tapachula.salud.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat

@Immutable
data class AppExtraColors(
    val hairlineBorder: Color,
    val tonalSurface: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val tealAccent: Color = Color(0xFF0D9488),
    val tealSoft: Color = Color(0xFFE6F7F5)
)

val LocalAppExtraColors = staticCompositionLocalOf {
    AppExtraColors(
        hairlineBorder = HairlineBorderLight,
        tonalSurface = SurfaceTonalLight,
        heroStart = HeroStartLight,
        heroEnd = HeroEndLight,
        danger = RojoSOS,
        success = VerdeDisponible,
        warning = AmbarPreventivo,
        tealAccent = Color(0xFF0D9488),
        tealSoft = Color(0xFFE6F7F5)
    )
}

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EFEBL),
    onPrimaryContainer = Color(0xFF003B34L),
    secondary = SecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFEL),
    onSecondaryContainer = Color(0xFF0B3B6CL),
    tertiary = Color(0xFF0D9488L),
    onTertiary = Color.White,
    background = BgLight,
    onBackground = TextPrimaryLight,
    surface = CardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceTonalLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = HairlineBorderLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = Color(0xFF062522L),
    primaryContainer = Color(0xFF123834L),
    onPrimaryContainer = Color(0xFFCCFBF1L),
    secondary = SecondaryDark,
    onSecondary = Color(0xFF082538L),
    secondaryContainer = Color(0xFF132D3FL),
    onSecondaryContainer = Color(0xFFBAE6FDL),
    tertiary = PrimaryLight,
    onTertiary = Color.White,
    background = BgDark,
    onBackground = TextPrimaryDark,
    surface = CardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceTonalDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = HairlineBorderDark
)

@Composable
fun SaludTapachulaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    largeText: Boolean = false,
    appStrings: AppStrings = StringsEs,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) {
        AppExtraColors(
            hairlineBorder = HairlineBorderDark,
            tonalSurface = SurfaceTonalDark,
            heroStart = HeroStartDark,
            heroEnd = HeroEndDark,
            danger = RojoSOS,
            success = VerdeDisponible,
            warning = AmbarPreventivo,
            tealAccent = Color(0xFF2DD4BF),
            tealSoft = Color(0xFF103330)
        )
    } else {
        AppExtraColors(
            hairlineBorder = HairlineBorderLight,
            tonalSurface = SurfaceTonalLight,
            heroStart = HeroStartLight,
            heroEnd = HeroEndLight,
            danger = RojoSOS,
            success = VerdeDisponible,
            warning = AmbarPreventivo,
            tealAccent = Color(0xFF0D9488),
            tealSoft = Color(0xFFE6F7F5)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    val layoutDir = if (appStrings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalAppExtraColors provides extraColors,
        LocalAppStrings provides appStrings,
        LocalLayoutDirection provides layoutDir
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = crearTypography(largeText),
            content = content
        )
    }
}
