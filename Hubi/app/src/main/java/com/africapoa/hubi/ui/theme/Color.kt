package com.africapoa.hubi.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary Brand Colors
val Blue500 = Color(0xFF2196F3)
val Blue600 = Color(0xFF1976D2)
val Blue400 = Color(0xFF42A5F5)
val Blue300 = Color(0xFF64B5F6)
val Blue200 = Color(0xFF90CAF9)

val LightBlue400 = Color(0xFF4FC3F7)
val Cyan400 = Color(0xFF4DD0E1)
val Cyan500 = Color(0xFF00BCD4)

val Purple700 = Color(0xFF7B1FA2)
val Purple600 = Color(0xFF8E24AA)
val Indigo500 = Color(0xFF5E35B1)
val Indigo600 = Color(0xFF3F51B5)

val Orange500 = Color(0xFFFF9800)
val Yellow500 = Color(0xFFFFC107)

val Green500 = Color(0xFF7CB342)
val Green400 = Color(0xFF9CCC65)

// Neutral Colors
val Gray50 = Color(0xFFF5F7FA)
val Gray100 = Color(0xFFF5F5F5)
val Gray200 = Color(0xFFEEEEEE)
val Gray300 = Color(0xFFE0E0E0)
val Gray400 = Color(0xFFBDBDBD)
val Gray500 = Color(0xFF9E9E9E)
val Gray600 = Color(0xFF757575)
val Gray700 = Color(0xFF616161)
val Gray800 = Color(0xFF424242)
val Gray900 = Color(0xFF212121)

// Semantic Colors
val Success = Green500
val Warning = Orange500
val Error = Color(0xFFD32F2F)
val Info = Blue500

// Gradient Definitions - Light Mode
val DiscoverGradient = Brush.verticalGradient(
    colors = listOf(
        Blue500,      // #2196F3
        Blue300       // #64B5F6
    )
)

val DiscoverGradientDark = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1565C0),  // Darker blue
        Color(0xFF1976D2)   // Medium dark blue
    )
)

val MapGradient = Brush.verticalGradient(
    colors = listOf(
        LightBlue400, // #4FC3F7
        Cyan400       // #4DD0E1
    )
)

val MapGradientDark = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0277BD),  // Dark cyan
        Color(0xFF00838F)   // Dark teal
    )
)

val BookingGradient = Brush.verticalGradient(
    colors = listOf(
        Blue600,      // #1976D2
        Blue500       // #2196F3
    )
)

val BookingGradientDark = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0D47A1),  // Very dark blue
        Color(0xFF1565C0)   // Dark blue
    )
)

val ProfileGradient = Brush.verticalGradient(
    colors = listOf(
        Purple700,    // #7B1FA2
        Indigo500,    // #5E35B1
        Indigo600     // #3F51B5
    )
)

val ProfileGradientDark = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF4A148C),  // Very dark purple
        Color(0xFF311B92),  // Dark indigo
        Color(0xFF283593)   // Dark blue-indigo
    )
)

// Clean elegant gradient inspired by modern design - soft blue tones
val AuthGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFE8EAF6),  // Very light blue-gray
        Color(0xFFC5CAE9),  // Light indigo
        Color(0xFFB8C6DB)   // Soft blue
    )
)

val SettingsGradient = Brush.verticalGradient(
    colors = listOf(
        Orange500,    // #FF9800
        Yellow500     // #FFC107
    )
)

val StatusGradient = Brush.verticalGradient(
    colors = listOf(
        Blue500,      // #2196F3
        Blue400       // #42A5F5
    )
)

// Legacy Material 3 colors (kept for compatibility)
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Theme-aware gradient helpers
fun discoverGradient(isDark: Boolean) = if (isDark) DiscoverGradientDark else DiscoverGradient
fun mapGradient(isDark: Boolean) = if (isDark) MapGradientDark else MapGradient
fun bookingGradient(isDark: Boolean) = if (isDark) BookingGradientDark else BookingGradient
fun profileGradient(isDark: Boolean) = if (isDark) ProfileGradientDark else ProfileGradient
