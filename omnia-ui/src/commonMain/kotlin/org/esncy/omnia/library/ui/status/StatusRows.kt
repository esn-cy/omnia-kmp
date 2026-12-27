package org.esncy.omnia.library.ui.status

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.visible
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.chevron_right
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer
import org.jetbrains.compose.resources.vectorResource

/**
 * Vertical stack of [StatusRow] cards ordered by [Status.priority] descending.
 *
 * Coordinates a single synchronised flash pulse across all rows (unless [disableFlashing] is
 * `true`) and reserves trailing chevron alignment space across non-clickable rows whenever at least
 * one row is clickable.
 *
 * **Recommendation:** Statuses displayed in [StatusRows] should provide a non-null [Status.value]
 * so each row communicates a clear state alongside its [Status.label].
 *
 * @param statuses List of statuses to render.
 * @param modifier Modifier applied to the outer [Column].
 * @param spacing Vertical gap between rows.
 * @param rowShape Corner shape applied to each [StatusRow].
 * @param backgroundColor Optional card background override for all rows. When provided, each row
 *   uses [backgroundColor] as its surface colour and uses [Status.containerColor] for the trailing
 *   [Status.value] text instead. When `null`, each row uses [Status.containerColor] as its surface.
 * @param onStatusClick Optional click handler invoked when a row with [Status.isClickable] set to
 *   `true` is tapped.
 * @param showIcons Whether to display each status's leading icon.
 * @param disableFlashing When `true`, keeps leading icons static instead of pulsing.
 */
@Composable
fun <T : Status> StatusRows(
    statuses: List<T>,
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    rowShape: Shape = RoundedCornerShape(12.dp),
    backgroundColor: Color? = null,
    onStatusClick: ((T) -> Unit)? = null,
    showIcons: Boolean = false,
    disableFlashing: Boolean = false,
) {
    val sortedStatuses = remember(statuses) {
        statuses.sortedWith(
            compareByDescending<T> { it.priority }
                .thenByDescending { it.width }
                .thenByDescending { it.height }
        )
    }

    val hasFlashingStatuses = showIcons && sortedStatuses.any { status ->
        status.flashingIcon != null || (onStatusClick != null && status.isClickable)
    }
    val flashPulse = if (disableFlashing) null else rememberStatusFlashPulse(hasFlashingStatuses)

    val hasClickable = onStatusClick != null && sortedStatuses.any { it.isClickable }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        sortedStatuses.forEach { status ->
            val clickable = hasClickable && status.isClickable

            StatusRow(
                status = status,
                flashPulse = flashPulse,
                shape = rowShape,
                backgroundColor = backgroundColor,
                showIcon = showIcons,
                hasClickable = hasClickable,
                onClick = if (clickable) {
                    { onStatusClick(status) }
                } else {
                    null
                },
            )
        }
    }
}

/**
 * Full-width status card displaying [Status.label], optional leading [Status.icon], trailing
 * [Status.value], and a trailing chevron when interactive.
 *
 * **Recommendation:** Statuses displayed in [StatusRow] should provide a non-null [Status.value]
 * so the row communicates a clear state alongside its [Status.label].
 *
 * @param status The status specification describing label, value, icon, colours, and clickability.
 * @param modifier Modifier applied to the card [Surface].
 * @param flashPulse Optional synchronised half-beat counter from [rememberStatusFlashPulse]. When
 *   `null`, the leading icon remains static.
 * @param shape Clip, border, and elevation shape for the card.
 * @param backgroundColor Optional card background override. When non-null, the surface uses
 *   [backgroundColor], the label/icons use a contrasting surface content colour, and the trailing
 *   [Status.value] text is coloured with [Status.containerColor]. When `null`, the surface uses
 *   [Status.containerColor] and all foreground elements use [Status.iconColor].
 * @param showIcon Whether to show the leading status icon.
 * @param onClick Click callback, only wired when [Status.isClickable] is `true`.
 * @param hasClickable When `true` in a list of rows, reserves hidden chevron space on non-clickable
 *   rows so trailing values stay vertically aligned.
 */
@Composable
fun StatusRow(
    status: Status,
    modifier: Modifier = Modifier,
    flashPulse: Int? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    backgroundColor: Color? = null,
    showIcon: Boolean = false,
    onClick: (() -> Unit)? = null,
    hasClickable: Boolean = false,
) {
    val clickable = status.isClickable && onClick != null

    val activeIcon = if (showIcon && flashPulse != null) {
        status.rememberActiveIcon(flashPulse, false)
    } else {
        status.icon
    }

    val surfaceColor = backgroundColor ?: status.containerColor
    val foregroundColor = if (backgroundColor != null) {
        val resolved = contentColorFor(backgroundColor)
        if (resolved != Color.Unspecified) resolved else MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        status.iconColor
    }
    val valueColor = if (backgroundColor != null) status.containerColor else status.iconColor

    val border = if (clickable) {
        BorderStroke(
            width = StatusDefaults.ClickableBorderWidth,
            color = valueColor.copy(alpha = 0.5f),
        )
    } else {
        null
    }
    val shadowElevation = if (clickable) StatusDefaults.ClickableShadowElevation else 0.dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = surfaceColor,
        contentColor = foregroundColor,
        border = border,
        shadowElevation = shadowElevation,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (clickable) Modifier.clickable(onClick = onClick) else Modifier
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showIcon) {
                    if (flashPulse != null) {
                        AnimatedContent(
                            targetState = activeIcon,
                            transitionSpec = {
                                fadeIn(tween(StatusDefaults.IconCrossfadeMs)) togetherWith
                                        fadeOut(tween(StatusDefaults.IconCrossfadeMs))
                            },
                        ) { drawable ->
                            Icon(
                                modifier = Modifier.size(20.dp),
                                imageVector = vectorResource(drawable),
                                contentDescription = null,
                                tint = foregroundColor,
                            )
                        }
                    } else {
                        Icon(
                            modifier = Modifier.size(20.dp),
                            imageVector = vectorResource(activeIcon),
                            contentDescription = null,
                            tint = foregroundColor,
                        )
                    }
                }
                Text(
                    text = status.label,
                    color = foregroundColor,
                    fontSize = 14.sp,
                )
            }

            if (status.value != null || hasClickable || clickable) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    status.value?.let { value ->
                        Text(
                            text = value,
                            color = valueColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                    }
                    if (hasClickable || clickable) {
                        Icon(
                            modifier = Modifier
                                .size(18.dp)
                                .visible(clickable),
                            imageVector = vectorResource(Res.drawable.chevron_right),
                            contentDescription = if (clickable) "Open ${status.label}" else null,
                            tint = foregroundColor,
                        )
                    }
                }
            }
        }
    }
}

@OmniaPreview
@Composable
internal fun StatusRowsPreview() {
    var lastClicked by remember { mutableStateOf<String?>(null) }

    PreviewContainer {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusRows(
                statuses = listOf(
                    PreviewStatuses.LargeFlashing,
                    PreviewStatuses.WideFlashingClickable,
                    PreviewStatuses.SmallClickable,
                    PreviewStatuses.SmallStatic,
                ),
                showIcons = true,
                onStatusClick = { lastClicked = it.label },
            )

            Spacer(Modifier.height(16.dp))

            StatusRows(
                statuses = listOf(
                    PreviewStatuses.LargeFlashing,
                    PreviewStatuses.WideFlashingClickable,
                    PreviewStatuses.SmallClickable,
                    PreviewStatuses.SmallStatic,
                ),
                showIcons = false,
                onStatusClick = { lastClicked = it.label },
            )

            Spacer(Modifier.height(16.dp))

            StatusRows(
                statuses = listOf(
                    PreviewStatuses.LargeFlashing,
                    PreviewStatuses.WideFlashing,
                    PreviewStatuses.SmallFlashing,
                    PreviewStatuses.SmallStatic,
                ),
                disableFlashing = true,
                showIcons = true,
                backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                onStatusClick = { lastClicked = it.label },
            )

            lastClicked?.let {
                Text("Clicked: $it", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
