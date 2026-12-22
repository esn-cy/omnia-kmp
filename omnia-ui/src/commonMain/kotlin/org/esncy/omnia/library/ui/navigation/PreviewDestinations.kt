package org.esncy.omnia.library.ui.navigation

import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.account_filled
import org.esncy.omnia.library.ui.resources.common.account_outlined
import org.esncy.omnia.library.ui.resources.common.home_filled
import org.esncy.omnia.library.ui.resources.common.home_outlined
import org.esncy.omnia.library.ui.resources.common.settings_filled
import org.esncy.omnia.library.ui.resources.common.settings_outlined
import org.jetbrains.compose.resources.DrawableResource

internal enum class PreviewDestinations(
    override val route: String,
    override val label: String,
    override val icons: Pair<DrawableResource, DrawableResource>,
    override val contentDescription: String = label,
    override val position: NavigationRailPosition = NavigationRailPosition.Top,
) : Destination {
    Home(
        route = "home",
        label = "Home",
        icons = Pair(Res.drawable.home_outlined, Res.drawable.home_filled),
        contentDescription = "Navigate to the Home Screen"
    ),
    Account(
        route = "account",
        label = "Account",
        icons = Pair(Res.drawable.account_outlined, Res.drawable.account_filled),
        contentDescription = "Navigate to the Account Screen",
        position = NavigationRailPosition.Bottom,
    ),
    Settings(
        route = "settings",
        label = "Settings",
        icons = Pair(Res.drawable.settings_outlined, Res.drawable.settings_filled),
        contentDescription = "Navigate to the Settings Screen",
        position = NavigationRailPosition.Bottom
    )
}