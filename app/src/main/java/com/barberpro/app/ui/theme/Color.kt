package com.barberpro.app.ui.theme

import androidx.compose.ui.graphics.Color

// ── Paleta premium BARBER PRO ─────────────────────────────────────
val BpGraphite = Color(0xFF20232B)        // grafito oscuro
val BpDeepBlue = Color(0xFF263A5B)        // azul profundo
val BpElectricBlue = Color(0xFF4778E8)    // azul eléctrico / acento
val BpTurquoise = Color(0xFF24B8A6)       // turquesa
val BpGold = Color(0xFFD6A84B)            // dorado elegante
val BpLightBg = Color(0xFFF4F6FA)         // fondo claro
val BpWhite = Color(0xFFFFFFFF)           // superficies
val BpSuccess = Color(0xFF20A675)         // verde de éxito
val BpWarning = Color(0xFFF0A33B)         // naranja de advertencia
val BpErrorRed = Color(0xFFDF5B63)        // rojo de error
val BpTextPrimary = Color(0xFF202534)     // texto principal
val BpTextSecondary = Color(0xFF788195)   // texto secundario

// ── Mapeo Material 3 ──────────────────────────────────────────────
val BpBackground = BpLightBg
val BpSurface = BpWhite
val BpSurfaceVariant = Color(0xFFEDF1F8)
val BpOnBackground = BpTextPrimary
val BpOnSurface = BpTextPrimary
val BpOnSurfaceVariant = BpTextSecondary
val BpPrimary = BpElectricBlue
val BpOnPrimary = BpWhite
val BpPrimaryContainer = Color(0xFFDCE7FC)
val BpOnPrimaryContainer = BpDeepBlue
val BpSecondary = BpTurquoise
val BpOnSecondary = BpWhite
val BpSecondaryContainer = Color(0xFFD3F4EF)
val BpOnSecondaryContainer = Color(0xFF0E5B52)
val BpTertiary = BpGold
val BpOnTertiary = BpGraphite
val BpTertiaryContainer = Color(0xFFF8ECD3)
val BpOnTertiaryContainer = Color(0xFF5B4315)
val BpError = BpErrorRed
val BpOnError = BpWhite
val BpOutline = Color(0xFFD5DBE6)
val BpOutlineVariant = Color(0xFFE8ECF3)

// ── Estados de cita ───────────────────────────────────────────────
val StatusConfirmed = BpSuccess
val StatusPending = BpWarning
val StatusInProgress = BpElectricBlue
val StatusFinished = BpTextSecondary
val StatusCanceled = BpErrorRed
val StatusNoShow = Color(0xFF8B5CF6)

// ── Acentos de gráficas ───────────────────────────────────────────
val ChartColors = listOf(
    BpElectricBlue, BpTurquoise, BpGold, BpSuccess,
    BpWarning, BpDeepBlue, StatusNoShow, BpErrorRed
)
