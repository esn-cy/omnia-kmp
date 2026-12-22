package org.esncy.omnia.library.ui.navigation

import org.jetbrains.compose.resources.DrawableResource

/**
 * Describes a navigable destination used by [OmniaNavigationRail] and [StepProgressIndicator].
 */
interface Destination {
    /** Unique navigation route identifier. */
    val route: String

    /** Human-readable display label shown in navigation UI. */
    val label: String

    /** Pair of `(unselectedIcon, selectedIcon)` vector drawables. */
    val icons: Pair<DrawableResource, DrawableResource>

    /** Accessibility description for the destination icon. Defaults to [label]. */
    val contentDescription: String
        get() = label

    /** Vertical placement group within [OmniaNavigationRail]. Defaults to [NavigationRailPosition.Top]. */
    val position: NavigationRailPosition
        get() = NavigationRailPosition.Top
}