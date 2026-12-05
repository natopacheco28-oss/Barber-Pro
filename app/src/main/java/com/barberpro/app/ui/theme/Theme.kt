package com.barberpro.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BpPrimary,
    onPrimary = BpOnPrimary,
    primaryContainer = BpPrimaryContainer,
    onPrimaryContainer = BpOnPrimaryContainer,
    secondary = BpSecondary,
    onSecondary = BpOnSecondary,
    secondaryContainer = BpSecondaryContainer,
    onSecondaryContainer = BpOnSecondaryContainer,
    tertiary = BpTertiary,
    onTertiary = BpOnTertiary,
    tertiaryContainer = BpTertiaryContainer,
    onTertiaryContainer = BpOnTertiaryContainer,
    background = BpBackground,
    onBackground = BpOnBackground,
    surface = BpSurface,
    onSurface = BpOnSurface,
    surfaceVariant = BpSurfaceVariant,
    onSurfaceVariant = BpOnSurfaceVariant,
    error = BpError,
    onError = BpOnError,
    outline = BpOutline,
    outlineVariant = BpOutlineVariant
)

private val BpShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BarberProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = BarberProTypography,
        shapes = BpShapes,
        content = content
    )
}
