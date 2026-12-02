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

private val HookCraftDarkColorScheme = darkColorScheme(
    primary = CoralFlame,
    onPrimary = Color.White,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = CoralSoft,
    secondary = AmberGold,
    onSecondary = Color(0xFF281900),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = Color(0xFFFFDDA0),
    tertiary = MintPulse,
    onTertiary = Color(0xFF002418),
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = Color(0xFF8FF5CD),
    background = ObsidianNight,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    outline = ObsidianOutline,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF330000)
)

private val HookCraftLightColorScheme = lightColorScheme(
    primary = CoralPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CoralContainerLight,
    onPrimaryContainer = Color(0xFF40000F),
    secondary = AmberSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = Color(0xFF362100),
    tertiary = MintTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = MintContainerLight,
    onTertiaryContainer = Color(0xFF002114),
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextMuted,
    surfaceContainerLow = Color(0xFFF3F1F8),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

val HookCraftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HookCraftTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme || isSystemInDarkTheme()) {
        HookCraftDarkColorScheme
    } else {
        HookCraftLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HookCraftTypography,
        shapes = HookCraftShapes,
        content = content
    )
}
