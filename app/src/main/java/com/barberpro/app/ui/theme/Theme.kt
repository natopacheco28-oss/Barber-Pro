package com.barberpro.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = BpPrimary,
    onPrimary = BpOnPrimary,
    primaryContainer = BpPrimaryContainer,
    onPrimaryContainer = BpOnPrimaryContainer,
    secondary = BpSecondary,
    onSecondary = BpOnSecondary,
    secondaryContainer = BpSecondaryContainer,
    onSecondaryContainer = BpOnSecondaryContainer,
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

@Composable
fun BarberProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = BarberProTypography,
        content = content
    )
}