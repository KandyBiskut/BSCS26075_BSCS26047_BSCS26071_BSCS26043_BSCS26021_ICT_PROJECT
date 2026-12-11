package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HalalScanDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF021F14),
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = GoldSeal,
    onSecondary = Color(0xFF1F1602),
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldSealSoft,
    tertiary = EmeraldBright,
    onTertiary = Color(0xFF032116),
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = EmeraldBorder,
    outlineVariant = EmeraldBorderSubtle,
    error = HaramCrimson,
    onError = Color.White,
    errorContainer = HaramContainer,
    onErrorContainer = HaramCrimsonBright
)

val HalalScanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HalalScanTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HalalScanDarkColorScheme,
        typography = HalalScanTypography,
        shapes = HalalScanShapes,
        content = content
    )
}
