package org.esncy.omnia.library.ui.color

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Blends this colour toward [Color.Black] by [factor] (clamped to `0f..1f`).
 */
fun Color.darken(factor: Float = 0.3f): Color =
    lerp(this, Color.Black, factor.coerceIn(0f, 1f))

/**
 * Blends this colour toward [Color.White] by [factor] (clamped to `0f..1f`).
 */
fun Color.brighten(factor: Float = 0.3f): Color =
    lerp(this, Color.White, factor.coerceIn(0f, 1f))