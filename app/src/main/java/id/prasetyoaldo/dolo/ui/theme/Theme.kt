package id.prasetyoaldo.dolo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = DoloTeal,
    onPrimary = Color.White,
    primaryContainer = DoloTealContainer,
    onPrimaryContainer = DoloTealOnContainer,
    secondary = DoloSlate,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCE8E7),
    onSecondaryContainer = Color(0xFF051F1F),
    tertiary = DoloBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3E4FF),
    onTertiaryContainer = Color(0xFF041C35),
    background = DoloSurfaceLight,
    onBackground = DoloTextLight,
    surface = DoloSurfaceLight,
    onSurface = DoloTextLight,
    surfaceVariant = Color(0xFFDAE5E4),
    onSurfaceVariant = Color(0xFF3F4949),
    outline = Color(0xFF6F7979),
)

private val DarkColorScheme = darkColorScheme(
    primary = DoloTealLight,
    onPrimary = Color(0xFF003738),
    primaryContainer = DoloTealContainerDark,
    onPrimaryContainer = DoloTealContainer,
    secondary = Color(0xFFB0CCCB),
    onSecondary = Color(0xFF1B3534),
    secondaryContainer = Color(0xFF324B4B),
    onSecondaryContainer = Color(0xFFCCE8E7),
    tertiary = Color(0xFFB3C8E8),
    onTertiary = Color(0xFF1C314B),
    tertiaryContainer = Color(0xFF334863),
    onTertiaryContainer = Color(0xFFD3E4FF),
    background = DoloSurfaceDark,
    onBackground = DoloTextDark,
    surface = DoloSurfaceDark,
    onSurface = DoloTextDark,
    surfaceVariant = Color(0xFF3F4949),
    onSurfaceVariant = Color(0xFFBEC9C8),
    outline = Color(0xFF889392),
)

@Composable
fun DoloTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = DoloTypography,
        content = content,
    )
}
