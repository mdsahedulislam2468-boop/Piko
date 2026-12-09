package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

private val PikoDarkColorScheme = darkColorScheme(
    primary = PikoIndigoLight,
    onPrimary = Color(0xFF0A0E29),
    primaryContainer = PikoIndigoContainerDark,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = PikoCoralLight,
    onSecondary = Color(0xFF2E0D00),
    secondaryContainer = PikoCoralContainerDark,
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = PikoMintLight,
    onTertiary = Color(0xFF00291B),
    tertiaryContainer = PikoMintContainerDark,
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = StatusError,
    onError = Color.White
)

private val PikoLightColorScheme = lightColorScheme(
    primary = PikoIndigo,
    onPrimary = Color.White,
    primaryContainer = PikoIndigoContainerLight,
    onPrimaryContainer = PikoIndigoDark,
    secondary = PikoCoral,
    onSecondary = Color.White,
    secondaryContainer = PikoCoralContainerLight,
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = PikoMint,
    onTertiary = Color.White,
    tertiaryContainer = PikoMintContainerLight,
    onTertiaryContainer = Color(0xFF065F46),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = StatusError,
    onError = Color.White
)

val PikoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PikoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) PikoDarkColorScheme else PikoLightColorScheme,
        typography = PikoTypography,
        shapes = PikoShapes,
        content = content
    )
}
