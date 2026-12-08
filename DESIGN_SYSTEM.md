# Barber Pro — Sistema de Diseño (para IAs)

Motor gráfico y diseño visual que deben respetar TODAS las pantallas de esta app (y de las demás apps de la marca Barber Pro).

## MOTOR GRÁFICO Y STACK (obligatorio)
- UI declarativa con **Jetpack Compose** (BOM 2024.12.01 o superior). Nada de XML para pantallas.
- **Material Design 3** (`androidx.compose.material3` + `material-icons-extended`).
- Navegación con `navigation-compose` (NavHost + rutas en un archivo `Routes.kt`).
- Arquitectura **MVVM**: cada pantalla = `<Pantalla>Screen.kt` + `<Pantalla>ViewModel.kt` en su paquete bajo `ui/screens/<feature>/`.
- Estado en el ViewModel expuesto con StateFlow/mutableStateOf; la UI observa y reacciona.
- Tema único `BarberProTheme` que envuelve toda la app (MaterialTheme con colorScheme, typography y shapes propios).
- Estructura de carpetas:
  - `ui/theme/` → Color.kt, Theme.kt, Type.kt
  - `ui/navigation/` → NavGraph.kt, Routes.kt
  - `ui/components/` → componentes compartidos (TopBar, gráficas, cards)
  - `ui/screens/<feature>/` → Screen + ViewModel
  - `ui/util/` → utilidades

## PALETA DE MARCA (copiar exacta en Color.kt)
```kotlin
// Base de marca
val BpGraphite       = Color(0xFF20232B)  // grafito oscuro
val BpDeepBlue       = Color(0xFF263A5B)  // azul profundo
val BpElectricBlue   = Color(0xFF4778E8)  // azul eléctrico / acento primario
val BpTurquoise      = Color(0xFF24B8A6)  // turquesa
val BpGold           = Color(0xFFD6A84B)  // dorado elegante
val BpLightBg        = Color(0xFFF4F6FA)  // fondo claro
val BpWhite          = Color(0xFFFFFFFF)  // superficies
val BpSuccess        = Color(0xFF20A675)  // verde éxito
val BpWarning        = Color(0xFFF0A33B)  // naranja advertencia
val BpErrorRed       = Color(0xFFDF5B63)  // rojo error
val BpTextPrimary    = Color(0xFF202534)  // texto principal
val BpTextSecondary  = Color(0xFF788195)  // texto secundario

// Mapeo a Material 3 (lightColorScheme)
// primary = BpElectricBlue, onPrimary = White
// primaryContainer = #DCE7FC, onPrimaryContainer = BpDeepBlue
// secondary = BpTurquoise, onSecondary = White
// secondaryContainer = #D3F4EF, onSecondaryContainer = #0E5B52
// tertiary = BpGold, onTertiary = BpGraphite
// tertiaryContainer = #F8ECD3, onTertiaryContainer = #5B4315
// background = BpLightBg, surface = White, surfaceVariant = #EDF1F8
// onSurfaceVariant = BpTextSecondary, onBackground/onSurface = BpTextPrimary
// error = BpErrorRed, onError = White, outline = #D5DBE6, outlineVariant = #E8ECF3

// Estados (badges/chips/gráficas)
// Confirmado/éxito = #20A675 · Pendiente/aviso = #F0A33B · En curso/info = #4778E8
// Finalizado/neutro = #788195 · Cancelado/error = #DF5B63 · No-show = #8B5CF6

// Serie de colores para gráficas (en orden):
// #4778E8, #24B8A6, #D6A84B, #20A675, #F0A33B, #263A5B, #8B5CF6, #DF5B63
```

## FORMAS (Shapes)
```kotlin
Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(24.dp)
)
```
Esquinas siempre generosas; nada de bordes vivos. Cards y botones grandes con 16–24 dp.

## TIPOGRAFÍA
Fuente del sistema (FontFamily.Default). Escala Material 3 personalizada (Type.kt):
- displayLarge 40/48 Bold · displayMedium 32/40 Bold · displaySmall 28/36 SemiBold
- headlineLarge 24/32 SemiBold · headlineMedium 20/28 SemiBold · headlineSmall 18/24 SemiBold
- titleLarge 18/24 SemiBold · titleMedium 16/22 Medium · titleSmall 14/20 Medium
- bodyLarge 16/24 Normal · bodyMedium 14/20 Normal · bodySmall 12/16 Normal
- labelLarge 14/20 Medium · labelMedium 12/16 Medium · labelSmall 11/16 Medium

Títulos de sección con FontWeight.Bold/SemiBold; cuerpo con Normal.

## ESTILO VISUAL / PATRONES
- Tema claro únicamente; tarjetas blancas sobre fondo #F4F6FA.
- Botones primarios: rellenos azul eléctrico con texto blanco, altura ~48–52 dp, esquinas redondeadas.
- Acciones secundarias: OutlinedButton / TextButton; destructivas con color error.
- TopBar propia (componente TopBar reutilizable) con título y botón atrás.
- Scaffold + snackbarHost para feedback (nada de Toast crudos).
- Iconografía: material-icons-extended, tamaño contenido (24 dp), acento azul eléctrico.
- Formularios: OutlinedTextField con labels flotantes, supportingText para ayudas/errores, visualTransformation de contraseña donde aplique.
- Diálogos: AlertDialog de Material 3 para confirmaciones y acciones sensibles.
- Espaciado en múltiplos de 4/8 dp; padding de pantalla 16 dp; verticalArrangement spacedBy(12.dp) en columnas de formularios.
- Logo/branding circular (clip CircleShape) en pantallas de ajustes/encabezado.
- Snackbars breves y en español.
- Textos de UI en español, tono profesional y cercano.

## EJEMPLO MÍNIMO de Theme.kt
```kotlin
@Composable
fun BarberProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(/* mapeo completo de arriba */),
        typography = BarberProTypography,   // escala de arriba
        shapes = BarberProShapes,           // shapes de arriba
        content = content
    )
}
```

## REGLAS
1. No inventar colores fuera de la paleta; todo pasa por MaterialTheme.colorScheme / BpXxx.
2. No usar XML de vistas ni ConstraintLayout; todo Compose.
3. Cada pantalla nueva sigue el patrón Screen + ViewModel + paquete propio.
4. Mantener consistencia: mismos radios de esquina, misma escala tipográfica, mismos acentos.
5. Firma visual: sensación "premium" sobria — mucho blanco, azul eléctrico como único acento fuerte, dorado solo como acento terciario (insignias, detalles).
