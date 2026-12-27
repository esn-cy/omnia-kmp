package org.esncy.omnia.library.ui.navigation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer
import org.jetbrains.compose.resources.vectorResource

/**
 * Rounded Material 3 navigation rail that groups [destinations] by [Destination.position]
 * (`Top` and `Bottom`, separated by a flexible spacer) and respects safe-drawing window insets.
 *
 * @param destinations Ordered list of candidate destinations to display.
 * @param selectedDestination The currently active destination.
 * @param onDestinationSelected Invoked when an enabled destination is tapped.
 * @param modifier Modifier applied to the rail container.
 * @param containerColor Container background colour for the rail.
 * @param isVisible Predicate controlling whether a destination is included in the rail
 *   (e.g. for permission-gated routes).
 * @param isEnabled Predicate controlling whether a visible destination is interactive.
 * @param footer Optional bottom-anchored slot rendered below bottom destinations (e.g. [AccountRailItem]).
 */
@Composable
fun <T : Destination> OmniaNavigationRail(
    destinations: List<T>,
    selectedDestination: T,
    onDestinationSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    isVisible: (T) -> Boolean = { true },
    isEnabled: (T) -> Boolean = { true },
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val grouped = destinations.filter(isVisible).groupBy { it.position }
    val topDestinations = grouped[NavigationRailPosition.Top].orEmpty()
    val bottomDestinations = grouped[NavigationRailPosition.Bottom].orEmpty()

    NavigationRail(
        contentColor = Color.Transparent,
        containerColor = containerColor,
        windowInsets = WindowInsets.safeDrawing,
        modifier = modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        Spacer(Modifier.height(8.dp))

        topDestinations.forEach { destination ->
            RailItem(
                destination,
                selectedDestination == destination,
                isEnabled(destination)
            ) { onDestinationSelected(destination) }
        }

        if (bottomDestinations.isNotEmpty() || footer != null) {
            Spacer(Modifier.weight(1f))

            bottomDestinations.forEach { destination ->
                RailItem(
                    destination,
                    selectedDestination == destination,
                    isEnabled(destination)
                ) { onDestinationSelected(destination) }
            }

            if (footer != null) {
                if (bottomDestinations.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                }
                footer()
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun <T : Destination> RailItem(
    destination: T,
    isSelected: Boolean,
    isEnabled: Boolean,
    onSelected: () -> Unit,
) {
    NavigationRailItem(
        selected = isSelected,
        enabled = isEnabled,
        onClick = {
            if (isEnabled) {
                onSelected()
            }
        },
        icon = {
            Icon(
                if (isSelected) vectorResource(destination.icons.second) else vectorResource(
                    destination.icons.first
                ),
                contentDescription = destination.contentDescription
            )
        },
        label = { Text(destination.label) },
        colors =
            if (isEnabled) {
                NavigationRailItemDefaults.colors()
            } else {
                NavigationRailItemDefaults.colors(
                    disabledIconColor = MaterialTheme.colorScheme.error.copy(
                        alpha = 0.38f
                    ),
                    disabledTextColor = MaterialTheme.colorScheme.error.copy(
                        alpha = 0.38f
                    )
                )
            }
    )
}

@OmniaPreview
@Composable
internal fun OmniaNavigationRailPreview() {
    var selectedDestination by remember { mutableStateOf(PreviewDestinations.Home) }

    PreviewContainer {
        OmniaNavigationRail(
            destinations = PreviewDestinations.entries,
            selectedDestination = selectedDestination,
            onDestinationSelected = { destination -> selectedDestination = destination },
            isEnabled = { destination -> destination != PreviewDestinations.Account },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}