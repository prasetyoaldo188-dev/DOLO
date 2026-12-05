package id.my.mediaro.ui.theme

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
import id.my.mediaro.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = MediaRoTeal,
    onPrimary = Color.White,
    primaryContainer = MediaRoTealContainerLight,
    onPrimaryContainer = MediaRoTealInk,
    secondary = MediaRoSlate,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8E8E7),
    onSecondaryContainer = Color(0xFF10201F),
    tertiary = MediaRoBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE6F5),
    onTertiaryContainer = Color(0xFF0B1D31),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = MediaRoSurfaceLight,
    onBackground = MediaRoInk,
    surface = MediaRoSurfaceLight,
    onSurface = MediaRoInk,
    surfaceVariant = Color(0xFFDDE8E7),
    onSurfaceVariant = MediaRoInkMuted,
    outline = Color(0xFF6F7979),
    outlineVariant = Color(0xFFC3CFCE),
    scrim = Color.Black,
    inverseSurface = Color(0xFF2B3231),
    inverseOnSurface = Color(0xFFECF2F1),
    inversePrimary = MediaRoTealBright,
    surfaceDim = Color(0xFFD6DEDD),
    surfaceBright = MediaRoSurfaceLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF0F5F4),
    surfaceContainerHigh = Color(0xFFEAF0EF),
    surfaceContainerHighest = Color(0xFFE4EBEA),
)

private val DarkColorScheme = darkColorScheme(
    primary = MediaRoTealBright,
    onPrimary = Color(0xFF003738),
    primaryContainer = MediaRoTealContainerDark,
    onPrimaryContainer = MediaRoTealContainerLight,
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
    background = MediaRoSurfaceDark,
    onBackground = MediaRoTextDark,
    surface = MediaRoSurfaceDark,
    onSurface = MediaRoTextDark,
    surfaceVariant = Color(0xFF3F4949),
    onSurfaceVariant = MediaRoTextMutedDark,
    outline = Color(0xFF889392),
    outlineVariant = Color(0xFF3F4949),
    scrim = Color.Black,
    inverseSurface = MediaRoTextDark,
    inverseOnSurface = Color(0xFF2B3231),
    inversePrimary = MediaRoTeal,
    surfaceDim = MediaRoSurfaceDark,
    surfaceBright = Color(0xFF343D3C),
    surfaceContainerLowest = Color(0xFF090F0F),
    surfaceContainerLow = Color(0xFF141C1B),
    surfaceContainer = Color(0xFF182221),
    surfaceContainerHigh = Color(0xFF222C2B),
    surfaceContainerHighest = Color(0xFF2D3736),
)

@Composable
fun MediaRoTheme(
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
        typography = MediaRoTypography,
        shapes = MediaRoShapes,
        content = content,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
