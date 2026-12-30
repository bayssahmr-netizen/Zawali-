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

private val ZawaliDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainerDark,
    onPrimaryContainer = CrimsonOnContainerDark,
    secondary = Color(0xFFB8C0CC),
    onSecondary = Color(0xFF12151B),
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = SilverTextDark,
    tertiary = Color(0xFFEF4444),
    onTertiary = Color.White,
    background = ObsidianBg,
    onBackground = SilverTextDark,
    surface = ObsidianSurface,
    onSurface = SilverTextDark,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = SilverMutedDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2D3342),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF222733)
)

private val ZawaliLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainerLight,
    onPrimaryContainer = CrimsonOnContainerLight,
    secondary = Color(0xFF181B22),
    onSecondary = Color.White,
    secondaryContainer = ShowroomSurfaceVariantLight,
    onSecondaryContainer = ShowroomInkLight,
    tertiary = CrimsonDeep,
    onTertiary = Color.White,
    background = ShowroomBgLight,
    onBackground = ShowroomInkLight,
    surface = ShowroomSurfaceLight,
    onSurface = ShowroomInkLight,
    surfaceVariant = ShowroomSurfaceVariantLight,
    onSurfaceVariant = ShowroomMutedLight,
    surfaceContainerLowest = ShowroomSurfaceLight,
    surfaceContainerLow = Color(0xFFF9FAFB),
    surfaceContainer = ShowroomSurfaceVariantLight,
    surfaceContainerHigh = Color(0xFFE3E6EC),
    surfaceContainerHighest = Color(0xFFD8DCE4),
    outline = ShowroomOutlineLight,
    outlineVariant = Color(0xFFE4E7EE)
)

val ZawaliShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ZawaliAutoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Use ZAWALI AUTO's signature high-contrast Crimson/Obsidian/White brand identity
    val colorScheme = if (darkTheme) ZawaliDarkColorScheme else ZawaliLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ZawaliShapes,
        content = content
    )
}
