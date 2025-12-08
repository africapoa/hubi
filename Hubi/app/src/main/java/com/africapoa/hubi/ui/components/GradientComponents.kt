package com.africapoa.hubi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Wave shape with smooth bezier curve for elegant transition.
 * Used by auth screens (Login, OTP) for the header area.
 */
val WaveShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height

    moveTo(0f, 0f)
    lineTo(width, 0f)
    lineTo(width, height)

    // Create smooth bezier curve wave
    cubicTo(
        width * 0.75f, height - 60f,  // Control point 1
        width * 0.25f, height + 60f,  // Control point 2
        0f, height                     // End point
    )

    close()
}

/**
 * Wave-shaped gradient header for auth screens.
 * Provides consistent styling across Login and OTP verification screens.
 *
 * @param heightFraction Fraction of screen height (default 0.48f)
 * @param colors Gradient colors (default Blue500 → Blue600)
 * @param modifier Additional modifiers
 * @param content Content to display inside the header (centered)
 */
@Composable
fun WaveGradientHeader(
    heightFraction: Float = 0.48f,
    colors: List<Color> = listOf(
        Color(0xFF2196F3), // Blue500
        Color(0xFF1976D2)  // Blue600
    ),
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .padding(bottom = 20.dp)
            .graphicsLayer {
                shadowElevation = 8.dp.toPx()
                shape = WaveShape
                clip = true
            }
            .clip(WaveShape)
            .background(Brush.verticalGradient(colors = colors)),
        contentAlignment = Alignment.Center,
        content = content
    )
}
