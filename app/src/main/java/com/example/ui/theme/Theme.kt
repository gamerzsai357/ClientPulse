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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftContainer,
    onPrimaryContainer = EmeraldOnSoftContainer,
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = IndigoSoftContainer,
    onSecondaryContainer = IndigoOnSoftContainer,
    tertiary = AmberWarm,
    onTertiary = Color.White,
    tertiaryContainer = AmberSoftContainer,
    onTertiaryContainer = AmberOnSoftContainer,
    background = SlateCanvasLight,
    onBackground = SlateInk,
    surface = CardWhite,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder,
    outlineVariant = Color(0xFFF1F5F9),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseSoftContainer,
    onErrorContainer = RoseOnSoftContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = MintEmerald,
    onPrimary = MintOnDark,
    primaryContainer = MintContainerDark,
    onPrimaryContainer = EmeraldSoftContainer,
    secondary = IndigoLight,
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = IndigoContainerDark,
    onSecondaryContainer = IndigoSoftContainer,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = AmberSoftContainer,
    background = ObsidianBg,
    onBackground = TextLightPrimary,
    surface = ObsidianSurface,
    onSurface = TextLightPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextLightSecondary,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = RoseSoftContainer
)

val ClientPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClientPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ClientPulseTypography,
        shapes = ClientPulseShapes,
        content = content
    )
}
