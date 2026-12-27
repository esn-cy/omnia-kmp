package org.esncy.omnia.library.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

private enum class DestinationState {
    Active,
    Completed,
    Upcoming
}

/**
 * Horizontal step-by-step progress bar backed by a list of [Destination]s.
 *
 * Renders an animated connecting progress track with circular step badges that transition between
 * outlined (upcoming), active (scaled up with filled icon), and completed states.
 *
 * @param destinations Ordered steps from start to finish. Renders nothing if empty.
 * @param currentDestination The currently active step.
 * @param modifier Modifier applied to the outer container.
 * @param isFinalSuccess When `true` and [currentDestination] is the last step, renders the final
 *   step in the completed state instead of active.
 * @param circleSize Step badge diameter as a fraction of the available width (clamped so badges
 *   never overlap).
 * @param containerColors Pair of `(activeOrCompletedColor, upcomingColor)` for the track and badge
 *   backgrounds.
 * @param iconColors Pair of `(activeOrCompletedTint, upcomingTint)` for the step icons.
 */
@Composable
fun <T : Destination> StepProgressIndicator(
    destinations: List<T>,
    currentDestination: T,
    modifier: Modifier = Modifier,
    isFinalSuccess: Boolean = false,
    circleSize: Float = 0.1f,
    containerColors: Pair<Color, Color> = Pair(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondaryContainer
    ),
    iconColors: Pair<Color, Color> = Pair(
        MaterialTheme.colorScheme.onPrimary,
        MaterialTheme.colorScheme.onSecondaryContainer
    )
) {
    if (destinations.isEmpty()) return

    val destinationCount = destinations.size
    val currentPosition = destinations.indexOf(currentDestination).coerceAtLeast(0)
    val currentProgress = currentPosition.toFloat() / (destinationCount - 1).coerceAtLeast(1)

    val animatedProgress by animateFloatAsState(
        targetValue = currentProgress,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val maxCircleSize = maxWidth / destinationCount
        val circleSize = (maxWidth * circleSize.coerceAtLeast(0f))
            .coerceAtMost(maxCircleSize)

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = circleSize / 2),
            gapSize = 0.dp,
            color = containerColors.first,
            trackColor = containerColors.second,
            drawStopIndicator = {},
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for ([index, destination] in destinations.withIndex()) {
                val state = when {
                    index < currentPosition -> DestinationState.Completed
                    index == currentPosition -> if (index == destinationCount - 1 && isFinalSuccess) DestinationState.Completed else DestinationState.Active
                    else -> DestinationState.Upcoming
                }

                val fillColor by animateColorAsState(
                    targetValue = when (state) {
                        DestinationState.Active, DestinationState.Completed -> containerColors.first
                        DestinationState.Upcoming -> containerColors.second
                    },
                    animationSpec = tween(durationMillis = 500, easing = LinearEasing)
                )

                val iconTint by animateColorAsState(
                    targetValue = when (state) {
                        DestinationState.Active, DestinationState.Completed -> iconColors.first
                        DestinationState.Upcoming -> iconColors.second
                    },
                    animationSpec = tween(durationMillis = 500, easing = LinearEasing)
                )

                Box(
                    modifier = Modifier
                        .size(circleSize)
                        .background(fillColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    StepIcon(
                        state = state,
                        icons = destination.icons,
                        tint = iconTint,
                        contentDescription = destination.contentDescription,
                        modifier = Modifier.size(circleSize * 0.58f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepIcon(
    state: DestinationState,
    icons: Pair<DrawableResource, DrawableResource>,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val fillAlpha by animateFloatAsState(
        targetValue = when (state) {
            DestinationState.Active, DestinationState.Completed -> 1f
            DestinationState.Upcoming -> 0f
        },
        animationSpec = tween(durationMillis = 250)
    )
    val scale by animateFloatAsState(
        targetValue = when (state) {
            DestinationState.Active -> 1.125f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    Box(
        modifier = modifier
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vectorResource(icons.first),
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (1f - (fillAlpha - 0.5f).coerceAtLeast(0f) * 2f) }
        )
        if (fillAlpha > 0f) {
            Icon(
                imageVector = vectorResource(icons.second),
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fillAlpha }
            )
        }
    }
}

@OmniaPreview
@Composable
internal fun StepProgressIndicatorPreview() {
    var currentDestination by remember { mutableStateOf(PreviewDestinations.Home) }

    PreviewContainer {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (destination in PreviewDestinations.entries) {
                    Button(onClick = { currentDestination = destination }) {
                        Text(destination.label)
                    }
                }
            }

            StepProgressIndicator(
                destinations = PreviewDestinations.entries,
                currentDestination = currentDestination,
                isFinalSuccess = false
            )
        }
    }
}