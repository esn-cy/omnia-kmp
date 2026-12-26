package org.esncy.omnia.library.ui.status

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.DrawableResource

/**
 * Describes a single status item that can be rendered as a compact badge in [StatusIcons] or as a
 * detailed row (e.g. `StatusRow`).
 *
 * Inside [StatusIcons], badges are arranged in a 2-row bento grid where each item occupies
 * [width] × [height] unit cells and is ordered left-to-right by [priority] descending (tie-breaking
 * by [width] descending, then [height] descending).
 */
interface Status {
    /**
     * Human-readable name of this status (e.g. `"Service Status"`).
     */
    val label: String

    /**
     * Optional current state or value text associated with [label] (e.g. `"Online"`, `"Offline"`).
     * Defaults to `null`.
     *
     * **Recommendation:** Always provide a non-null [value] for statuses rendered in [StatusRow] /
     * [StatusRows] so each row displays a meaningful state alongside its [label].
     */
    val value: String?
        get() = null

    /**
     * Accessibility description for this status. Defaults to `"$label: $value"` when [value] is
     * non-blank, or [label] otherwise.
     */
    val contentDescription: String
        get() = if (value.isNullOrBlank()) label else "$label: $value"

    /**
     * Primary vector icon displayed inside the badge.
     */
    val icon: DrawableResource

    /**
     * Vertical span in grid cells (`1` or `2`). Defaults to `1`.
     */
    val height: Int
        get() = 1

    /**
     * Horizontal span in grid cells (`>= 1`). Defaults to `1`.
     */
    val width: Int
        get() = 1

    /**
     * Sorting weight for left-to-right placement in [StatusIcons] (higher values appear further left).
     * Defaults to the badge's cell area (`width * height`).
     */
    val priority: Int
        get() = width * height

    /**
     * Background colour of the badge container. Defaults to [MaterialTheme.colorScheme]'s
     * `secondaryContainer`.
     */
    @get:Composable
    val containerColor: Color
        get() = MaterialTheme.colorScheme.secondaryContainer

    /**
     * Tint applied to the badge's icon(s) and clickable border. Defaults to
     * [MaterialTheme.colorScheme]'s `onSecondaryContainer`.
     */
    @get:Composable
    val iconColor: Color
        get() = MaterialTheme.colorScheme.onSecondaryContainer

    /**
     * Optional secondary icon that alternates with [icon] on the [StatusIcons] pulse tick
     * (e.g. a warning or error glyph). When `null` and [isClickable] is `false`, the badge remains static.
     */
    val flashingIcon: DrawableResource?
        get() = null

    /**
     * Whether this badge represents an interactive action. Clickable badges receive elevation,
     * a subtle border, and cycle a touch indicator icon alongside [icon] (and [flashingIcon]).
     * Defaults to `false`.
     */
    val isClickable: Boolean
        get() = false
}
