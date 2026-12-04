package id.prasetyoaldo.dolo.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import id.prasetyoaldo.dolo.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = DoloTeal,
    onPrimary = Color.White,
    primaryContainer = DoloTealContainerLight,
    onPrimaryContainer = DoloTealInk,
    secondary = DoloSlate,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8E8E7),
    onSecondaryContainer = Color(0xFF10201F),
    tertiary = DoloBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE6F5),
    onTertiaryContainer = Color(0xFF0B1D31),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = DoloSurfaceLight,
    onBackground = DoloInk,
    surface = DoloSurfaceLight,
    onSurface = DoloInk,
    surfaceVariant = Color(0xFFDDE8E7),
    onSurfaceVariant = DoloInkMuted,
    outline = Color(0xFF6F7979),
    outlineVariant = Color(0xFFC3CFCE),
    scrim = Color.Black,
    inverseSurface = Color(0xFF2B3231),
    inverseOnSurface = Color(0xFFECF2F1),
    inversePrimary = DoloTealBright,
    surfaceDim = Color(0xFFD6DEDD),
    surfaceBright = DoloSurfaceLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF0F5F4),
    surfaceContainerHigh = Color(0xFFEAF0EF),
    surfaceContainerHighest = Color(0xFFE4EBEA),
)

private val DarkColorScheme = darkColorScheme(
    primary = DoloTealBright,
    onPrimary = Color(0xFF003738),
    primaryContainer = DoloTealContainerDark,
    onPrimaryContainer = DoloTealContainerLight,
    secondary = Color(0xFFB0CCCB),
    onSecondary = Color(0xFF1B3534),
    secondaryContainer = Color(0xFF324B4B),
    onSecondaryContainer = Color(0xFFCCE8E7),
    tertiary = Color(0xFFB3C8E8),
    onTertiary = Color(0xFF1C314B),
    tertiaryContainer = Color(0xFF334863),
    onTertiaryContainer = Color(0xFFD3E4FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DoloSurfaceDark,
    onBackground = DoloTextDark,
    surface = DoloSurfaceDark,
    onSurface = DoloTextDark,
    surfaceVariant = Color(0xFF3F4949),
    onSurfaceVariant = DoloTextMutedDark,
    outline = Color(0xFF889392),
    outlineVariant = Color(0xFF3F4949),
    scrim = Color.Black,
    inverseSurface = DoloTextDark,
    inverseOnSurface = Color(0xFF2B3231),
    inversePrimary = DoloTeal,
    surfaceDim = DoloSurfaceDark,
    surfaceBright = Color(0xFF343D3C),
    surfaceContainerLowest = Color(0xFF090F0F),
    surfaceContainerLow = Color(0xFF141C1B),
    surfaceContainer = Color(0xFF182221),
    surfaceContainerHigh = Color(0xFF222C2B),
    surfaceContainerHighest = Color(0xFF2D3736),
)

@Composable
fun DoloTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            view.post {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = DoloTypography,
        shapes = DoloShapes,
        content = content,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
