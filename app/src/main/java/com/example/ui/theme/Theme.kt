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

private val DarkCrimsonScheme = darkColorScheme(
    primary = RubySignal,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = RubyContainerDark,
    onPrimaryContainer = OnRubyContainerDark,
    secondary = CoralAccent,
    onSecondary = Color(0xFF3E1004),
    secondaryContainer = CoralContainerDark,
    onSecondaryContainer = OnCoralContainerDark,
    tertiary = AmberWarm,
    onTertiary = Color(0xFF3A2200),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberOnContainerDark,
    error = RoseError,
    onError = Color(0xFF42000E),
    errorContainer = RoseErrorContainer,
    onErrorContainer = Color(0xFFFFDCE2),
    background = ObsidianBg,
    onBackground = Color(0xFFFBF2F3),
    surface = ObsidianSurface,
    onSurface = Color(0xFFFBF2F3),
    surfaceVariant = CardCrimsonSlate,
    onSurfaceVariant = Color(0xFFCFAFB5),
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CardCrimsonSlate,
    surfaceContainerHigh = ElevatedCrimsonSlate,
    surfaceContainerHighest = Color(0xFF3F262C),
    outline = OutlineCrimsonSlate,
    outlineVariant = Color(0xFF331E23)
)

private val LightCrimsonScheme = lightColorScheme(
    primary = RubySignalDark,
    onPrimary = Color.White,
    primaryContainer = RubyContainerLight,
    onPrimaryContainer = OnRubyContainerLight,
    secondary = Color(0xFFD9532F),
    onSecondary = Color.White,
    secondaryContainer = CoralContainerLight,
    onSecondaryContainer = OnCoralContainerLight,
    tertiary = Color(0xFFB86B00),
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    error = Color(0xFFBA1A2D),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410008),
    background = PorcelainBg,
    onBackground = EspressoInk,
    surface = PorcelainSurface,
    onSurface = EspressoInk,
    surfaceVariant = PorcelainVariant,
    onSurfaceVariant = MutedWineInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCF7F8),
    surfaceContainer = PorcelainSurface,
    surfaceContainerHigh = Color(0xFFF6ECEE),
    surfaceContainerHighest = Color(0xFFEEE0E3),
    outline = PorcelainOutline,
    outlineVariant = Color(0xFFE9D8DC)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ST901TrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkCrimsonScheme else LightCrimsonScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
