package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EternalDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = CosmicVoid,
    primaryContainer = CyanMuted,
    onPrimaryContainer = StarlightWhite,
    secondary = AstralViolet,
    onSecondary = CosmicVoid,
    secondaryContainer = VioletMuted,
    onSecondaryContainer = StarlightWhite,
    tertiary = PrismMagenta,
    onTertiary = CosmicVoid,
    background = CosmicVoid,
    onBackground = StarlightWhite,
    surface = ObsidianGlass,
    onSurface = StarlightWhite,
    surfaceVariant = NebulaSurface,
    onSurfaceVariant = SilverMist,
    surfaceContainerLowest = CosmicVoid,
    surfaceContainerLow = CosmicDeep,
    surfaceContainer = ObsidianGlass,
    surfaceContainerHigh = NebulaSurface,
    surfaceContainerHighest = NebulaElevated,
    outline = GlassBorder,
    outlineVariant = GlassHighlight.copy(alpha = 0.45f),
    error = RoseRevoke,
    onError = CosmicVoid
)

val EternalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun EternalAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EternalDarkColorScheme,
        typography = EternalTypography,
        shapes = EternalShapes,
        content = content
    )
}
