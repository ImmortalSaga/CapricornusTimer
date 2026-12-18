package com.benben.capricornustimer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF16695B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEFE7),
    onPrimaryContainer = Color(0xFF05372F),
    inversePrimary = Color(0xFF78D5C2),
    secondary = Color(0xFFC75B3A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE0D5),
    onSecondaryContainer = Color(0xFF3F1406),
    tertiary = Color(0xFF946D10),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE7B2),
    onTertiaryContainer = Color(0xFF302100),
    background = Paper,
    onBackground = Ink,
    surface = Color(0xFFFBF8F2),
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7E2D8),
    onSurfaceVariant = Color(0xFF4F5A56),
    surfaceTint = Color(0xFF16695B),
    inverseSurface = Color(0xFF2E3533),
    inverseOnSurface = Color(0xFFEFF1EE),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF7A857F),
    outlineVariant = Color(0xFFD0C9BD),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFCF9F3),
    surfaceDim = Color(0xFFDAD6CD),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F4ED),
    surfaceContainer = Color(0xFFF1EDE5),
    surfaceContainerHigh = Color(0xFFEAE5DC),
    surfaceContainerHighest = Color(0xFFE3DED4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7BD5C3),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF145247),
    onPrimaryContainer = Color(0xFFB8F0E4),
    inversePrimary = Color(0xFF16695B),
    secondary = Color(0xFFFFB59E),
    onSecondary = Color(0xFF5B1B06),
    secondaryContainer = Color(0xFF7A2F1B),
    onSecondaryContainer = Color(0xFFFFDAD0),
    tertiary = Color(0xFFF0C36A),
    onTertiary = Color(0xFF483200),
    tertiaryContainer = Color(0xFF654700),
    onTertiaryContainer = Color(0xFFFFDEA3),
    background = Color(0xFF0D1413),
    onBackground = Color(0xFFE2E9E6),
    surface = Color(0xFF101817),
    onSurface = Color(0xFFE2E9E6),
    surfaceVariant = Color(0xFF283330),
    onSurfaceVariant = Color(0xFFB9C5C0),
    surfaceTint = Color(0xFF7BD5C3),
    inverseSurface = Color(0xFFE2E9E6),
    inverseOnSurface = Color(0xFF283330),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF85918C),
    outlineVariant = Color(0xFF3B4844),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A3532),
    surfaceDim = Color(0xFF0D1413),
    surfaceContainerLowest = Color(0xFF09100F),
    surfaceContainerLow = Color(0xFF131C1A),
    surfaceContainer = Color(0xFF171F1E),
    surfaceContainerHigh = Color(0xFF1E2725),
    surfaceContainerHighest = Color(0xFF26312E),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CapricornusTimerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
