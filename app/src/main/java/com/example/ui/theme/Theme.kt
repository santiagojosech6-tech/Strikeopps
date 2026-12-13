package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StrikeOpsColorScheme = darkColorScheme(
    primary = StrikeOrange,
    onPrimary = TextPrimary,
    primaryContainer = StrikeOrangeContainer,
    onPrimaryContainer = StrikeOrange,
    secondary = SpecOpsCyan,
    onSecondary = ObsidianNight,
    secondaryContainer = SpecOpsCyanContainer,
    onSecondaryContainer = SpecOpsCyan,
    tertiary = TacticalAmber,
    onTertiary = ObsidianNight,
    background = ObsidianNight,
    onBackground = TextPrimary,
    surface = GunmetalSurface,
    onSurface = TextPrimary,
    surfaceVariant = GunmetalElevated,
    onSurfaceVariant = TextSecondary,
    outline = GunmetalBorder,
    error = EnemyCrimson,
    onError = TextPrimary
)

private val StrikeOpsShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun StrikeOpsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StrikeOpsColorScheme,
        typography = StrikeOpsTypography,
        shapes = StrikeOpsShapes,
        content = content
    )
}
