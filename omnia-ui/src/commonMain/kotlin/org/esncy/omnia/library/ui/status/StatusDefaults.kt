package org.esncy.omnia.library.ui.status

import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.milliseconds

/**
 * Shared visual and timing constants used across [StatusIcons] and [StatusRows].
 */
object StatusDefaults {
    /** Border thickness applied to clickable status badges and rows. */
    val ClickableBorderWidth
        get() = 1.5.dp

    /** Drop shadow elevation applied to clickable status badges and rows. */
    val ClickableShadowElevation
        get() = 3.dp

    /** Duration of a single half-beat (`4` beats = `3.0s` full cycle) for synchronized icon pulsing. */
    val FlashHalfBeat
        get() = 750.milliseconds

    /** Crossfade duration in milliseconds when transitioning between pulsing status icons. */
    val IconCrossfadeMs
        get() = 300
}