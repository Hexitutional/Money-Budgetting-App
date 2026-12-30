package com.example.budget.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Brush for accent-filled surfaces (raised +, confirm keys, progress bars, primary buttons). */
@Composable
fun accentGradientBrush(): Brush {
    val gradient = LocalAccentGradient.current
    return Brush.linearGradient(colors = listOf(gradient.start, gradient.end))
}

/** Brush for category-coloured circles and chart slices, shaded slightly darker bottom-right. */
fun categoryGradientBrush(color: Color): Brush =
    Brush.linearGradient(colors = listOf(color, lerp(color, Color.Black, 0.22f)))
