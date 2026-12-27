package org.esncy.omnia.library.ui.status

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private enum class ArrivalStage {
    /** Appears on the far right at 1x1 size. */
    Appearing,

    /** Still on the far right, expanding from 1x1 to its target severity span. */
    Expanding,

    /** In its severity-sorted position. */
    Settled,

    /** Per-item timer expired; fading out before removal and repack. */
    Dismissing,
}

internal data class GridSlot(
    val column: Int,
    val row: Int,
    val widthSpan: Int,
    val heightSpan: Int,
)

internal fun <T : Status> packGrid(
    settled: List<T>,
    arriving: List<T>,
): List<Pair<T, GridSlot>> {
    val occupied = Array(2) { mutableListOf<Boolean>() }

    fun isOccupied(column: Int, row: Int): Boolean =
        column < occupied[row].size && occupied[row][column]

    fun fits(column: Int, row: Int, widthSpan: Int, heightSpan: Int): Boolean {
        if (row + heightSpan > 2) return false
        for (c in column until column + widthSpan) {
            for (r in row until row + heightSpan) {
                if (isOccupied(c, r)) return false
            }
        }
        return true
    }

    fun occupy(column: Int, row: Int, widthSpan: Int, heightSpan: Int) {
        for (r in row until row + heightSpan) {
            while (occupied[r].size < column + widthSpan) {
                occupied[r].add(false)
            }
            for (c in column until column + widthSpan) {
                occupied[r][c] = true
            }
        }
    }

    fun place(item: T, startColumn: Int): Pair<T, GridSlot> {
        var placedSlot: GridSlot? = null
        var column = startColumn
        while (placedSlot == null) {
            for (row in 0..(2 - item.height)) {
                if (fits(column, row, item.width, item.height)) {
                    occupy(column, row, item.width, item.height)
                    placedSlot = GridSlot(column, row, item.width, item.height)
                    break
                }
            }
            column++
        }
        return item to placedSlot
    }

    val settledSlots = settled.map { place(it, startColumn = 0) }
    val arrivingStartColumn =
        settledSlots.maxOfOrNull { it.second.column + it.second.widthSpan } ?: 0
    val arrivingSlots = arriving.map { item ->
        val startColumn = if (item.width == 1 && item.height == 1) 0 else arrivingStartColumn
        place(item, startColumn = startColumn)
    }

    return settledSlots + arrivingSlots
}

/**
 * Animated 2-row bento grid of [Status] badges.
 *
 * Settled badges are ordered left-to-right by [Status.priority] descending (tie-breaking by
 * [Status.width] then [Status.height] descending). Newly introduced badges appear at `1×1` size,
 * smoothly morph to their target `[width] × [height]` span, and glide into their sorted slot.
 * Badges with a [Status.flashingIcon] or clickable touch indicator pulse in lockstep on a 3-second
 * cycle (`1.5s` primary icon, `1.5s` secondary/touch split).
 *
 * @param statuses Current list of active statuses to display.
 * @param modifier Modifier applied to the grid container. Bounding its height determines the unit
 *   cell size (`(height - spacing) / 2`); defaults to `64.dp` if unbounded.
 * @param spacing Gap between adjacent grid cells.
 * @param hideAfter Per-item auto-dismiss timeout after a badge settles, or `null` to keep it
 *   visible until removed from [statuses].
 * @param onStatusClick Optional click handler invoked when a badge with [Status.isClickable] set
 *   to `true` is tapped.
 * @param onStatusHidden Optional callback invoked when a badge finishes dismissing after its
 *   [hideAfter] timeout elapses.
 */
@Composable
fun <T : Status> StatusIcons(
    statuses: List<T>,
    modifier: Modifier = Modifier,
    spacing: Dp = 6.dp,
    hideAfter: (T) -> Duration? = { 30.seconds },
    onStatusClick: ((T) -> Unit)? = null,
    onStatusHidden: ((T) -> Unit)? = null,
) {
    // Initial statuses start already settled in their sorted positions.
    val stages = remember {
        mutableStateMapOf<T, ArrivalStage>().apply {
            statuses.forEach { put(it, ArrivalStage.Settled) }
        }
    }
    var expiredStatuses by remember { mutableStateOf(emptySet<T>()) }

    val offsetAnimatables = remember {
        mutableStateMapOf<T, Animatable<IntOffset, AnimationVector2D>>()
    }
    val sizeAnimatables = remember {
        mutableStateMapOf<T, Animatable<IntSize, AnimationVector2D>>()
    }
    val scope = rememberCoroutineScope()

    // Register newly introduced statuses as Appearing and prune removed ones
    LaunchedEffect(statuses) {
        val activeSet = statuses.toSet()
        expiredStatuses = expiredStatuses.intersect(activeSet)
        stages.keys.retainAll(activeSet)
        offsetAnimatables.keys.retainAll(activeSet)
        sizeAnimatables.keys.retainAll(activeSet)
        for (status in statuses) {
            if (status !in stages && status !in expiredStatuses) {
                stages[status] = ArrivalStage.Appearing
            }
        }
    }

    val visibleStatuses = statuses.filter { it !in expiredStatuses }
    if (visibleStatuses.isEmpty()) return

    // Synchronized 750ms half-beat (4 beats = 3.0s cycle) so 2-frame and 3-frame badges stay in lockstep:
    // beats 0..1 = primary icon (1.5s), beat 2 = secondary (0.75s), beat 3 = secondary or touch (0.75s).
    val hasFlashingStatuses = visibleStatuses.any { status ->
        status.flashingIcon != null || (onStatusClick != null && status.isClickable)
    }
    val flashPulse = rememberStatusFlashPulse(hasFlashingStatuses)

    // Settled (and Dismissing) items stay in their severity-sorted positions;
    // newly introduced items appear in a fresh far-right column while Appearing/Expanding.
    val settled = visibleStatuses
        .filter { stages[it] == ArrivalStage.Settled || stages[it] == ArrivalStage.Dismissing }
        .sortedWith(
            compareByDescending<T> { it.priority }
                .thenByDescending { it.width }
                .thenByDescending { it.height }
        )
    val arriving = visibleStatuses
        .filter { stages[it] != ArrivalStage.Settled && stages[it] != ArrivalStage.Dismissing }
    val orderedStatuses = settled + arriving

    BoxWithConstraints(modifier = modifier) {
        val totalHeightDp = if (constraints.hasBoundedHeight) maxHeight else 64.dp
        val cellSizeDp = ((totalHeightDp - spacing) / 2f).coerceAtLeast(1.dp)
        val badgeShape = RoundedCornerShape(cellSizeDp / 2f)

        Layout(
            content = {
                for (status in orderedStatuses) {
                    key(status) {
                        val stage = stages[status] ?: ArrivalStage.Appearing
                        val alpha = remember {
                            Animatable(if (stage == ArrivalStage.Settled) 1f else 0f)
                        }
                        val clickable = onStatusClick != null && status.isClickable

                        LaunchedEffect(status, stage) {
                            when (stage) {
                                ArrivalStage.Appearing -> {
                                    alpha.animateTo(1f, tween(durationMillis = 160))
                                    val needsExpand =
                                        status.width > 1 || status.height > 1
                                    stages[status] = if (needsExpand) {
                                        ArrivalStage.Expanding
                                    } else {
                                        ArrivalStage.Settled
                                    }
                                }

                                ArrivalStage.Expanding -> {
                                    delay(260.milliseconds)
                                    stages[status] = ArrivalStage.Settled
                                }

                                ArrivalStage.Settled -> {
                                    if (alpha.value < 1f) alpha.snapTo(1f)
                                    val timeout = hideAfter(status)
                                    if (timeout != null) {
                                        delay(timeout)
                                        stages[status] = ArrivalStage.Dismissing
                                    }
                                }

                                ArrivalStage.Dismissing -> {
                                    alpha.animateTo(0f, tween(durationMillis = 250))
                                    expiredStatuses += status
                                    stages.remove(status)
                                    offsetAnimatables.remove(status)
                                    sizeAnimatables.remove(status)
                                    onStatusHidden?.invoke(status)
                                }
                            }
                        }

                        StatusIcon(
                            status = status,
                            flashPulse = flashPulse,
                            shape = badgeShape,
                            onClick = if (clickable) {
                                { onStatusClick(status) }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .layoutId(status)
                                .graphicsLayer {
                                    this.alpha = alpha.value
                                }
                        )
                    }
                }
            },
        ) { measurables, constraints ->
            val spacingPx = spacing.roundToPx()
            val totalHeight = if (constraints.hasBoundedHeight) {
                constraints.maxHeight
            } else {
                64.dp.roundToPx()
            }
            val cellSize = ((totalHeight - spacingPx) / 2f).roundToInt().coerceAtLeast(1)

            // Pack settled items from col 0, and always place arriving items in a fresh
            // far-right column (starting at row 0) so 2x1 and 2x2 never tuck under a 1x1.
            val slots = packGrid(settled = settled, arriving = arriving)
            val slotByStatus = slots.toMap()

            val placeables = measurables.map { measurable ->
                @Suppress("UNCHECKED_CAST")
                val status = measurable.layoutId as T
                val slot = slotByStatus.getValue(status)
                val stage = stages[status] ?: ArrivalStage.Appearing
                val targetSize = if (stage == ArrivalStage.Appearing) {
                    IntSize(cellSize, cellSize)
                } else {
                    IntSize(
                        width = slot.widthSpan * cellSize + (slot.widthSpan - 1) * spacingPx,
                        height = slot.heightSpan * cellSize + (slot.heightSpan - 1) * spacingPx,
                    )
                }

                val sizeAnim = sizeAnimatables.getOrPut(status) {
                    val initialSize = if (stages[status] == ArrivalStage.Settled) {
                        targetSize
                    } else {
                        IntSize(cellSize, cellSize)
                    }
                    Animatable(initialSize, IntSize.VectorConverter)
                }
                if (sizeAnim.targetValue != targetSize) {
                    scope.launch {
                        sizeAnim.animateTo(
                            targetValue = targetSize,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                        )
                    }
                }

                val animatedSize = sizeAnim.value
                val placeable = measurable.measure(
                    Constraints.fixed(
                        width = animatedSize.width.coerceAtLeast(1),
                        height = animatedSize.height.coerceAtLeast(1),
                    )
                )
                Triple(status, slot, placeable)
            }

            val totalColumns = slots.maxOfOrNull { it.second.column + it.second.widthSpan } ?: 0
            val targetWidth = if (totalColumns == 0) {
                0
            } else {
                totalColumns * cellSize + (totalColumns - 1) * spacingPx
            }

            // Keep layout wide enough for items still sliding from the far right
            var layoutWidth = targetWidth
            for ([status, _, placeable] in placeables) {
                val animatable = offsetAnimatables[status]
                if (animatable != null) {
                    layoutWidth = maxOf(layoutWidth, animatable.value.x + placeable.width)
                }
            }

            layout(layoutWidth.coerceIn(constraints.minWidth, constraints.maxWidth), totalHeight) {
                for ([status, slot, placeable] in placeables) {
                    val targetOffset = IntOffset(
                        x = slot.column * (cellSize + spacingPx),
                        y = slot.row * (cellSize + spacingPx),
                    )
                    val anim = offsetAnimatables.getOrPut(status) {
                        Animatable(targetOffset, IntOffset.VectorConverter)
                    }
                    val stage = stages[status] ?: ArrivalStage.Appearing
                    if (stage == ArrivalStage.Settled && anim.targetValue != targetOffset) {
                        scope.launch {
                            anim.animateTo(
                                targetValue = targetOffset,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                            )
                        }
                    }

                    val isMoving = stage == ArrivalStage.Appearing ||
                            stage == ArrivalStage.Expanding ||
                            anim.isRunning
                    placeable.place(anim.value, zIndex = if (isMoving) 1f else 0f)
                }
            }
        }
    }
}

/**
 * Renders an individual [Status] badge with full-opacity themed colours, synchronised icon pulsing,
 * and optional interactive styling (elevation, border, and touch-indicator frame) when
 * [Status.isClickable] is `true` and [onClick] is provided.
 *
 * @param status The status specification describing icon, colours, span, and clickability.
 * @param flashPulse Synchronized half-beat counter (`750ms` per beat) driving icon crossfades.
 * @param modifier Modifier applied to the badge [Surface].
 * @param shape Clip and border shape for the badge. Defaults to a stadium/circle shape.
 * @param onClick Click callback, only wired when [Status.isClickable] is `true`.
 */
@Composable
fun StatusIcon(
    status: Status,
    flashPulse: Int,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(percent = 50),
    onClick: (() -> Unit)? = null,
) {
    val clickable = status.isClickable && onClick != null

    val activeIcon = status.rememberActiveIcon(flashPulse, clickable)

    val iconPadding = if (status.width * status.height == 1) 4.dp else 6.dp
    val border = if (clickable) {
        BorderStroke(
            width = StatusDefaults.ClickableBorderWidth,
            color = status.iconColor.copy(alpha = 0.5f)
        )
    } else {
        null
    }
    val shadowElevation = if (clickable) StatusDefaults.ClickableShadowElevation else 0.dp

    Surface(
        modifier = modifier,
        shape = shape,
        color = status.containerColor,
        contentColor = status.iconColor,
        border = border,
        shadowElevation = shadowElevation,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (clickable) Modifier.clickable(onClick = onClick) else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = activeIcon,
                transitionSpec = {
                    fadeIn(tween(StatusDefaults.IconCrossfadeMs)) togetherWith fadeOut(tween(300))
                },
            ) { drawable ->
                Icon(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(iconPadding),
                    imageVector = vectorResource(drawable),
                    contentDescription = status.contentDescription,
                    tint = status.iconColor,
                )
            }
        }
    }
}

@OmniaPreview
@Composable
internal fun StatusIconsPreview() {
    PreviewContainer {
        var activeStatuses by remember {
            mutableStateOf(listOf(PreviewStatuses.SmallClickable))
        }
        var lastClicked by remember { mutableStateOf<String?>(null) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (status in PreviewStatuses.entries) {
                    val isActive = status in activeStatuses
                    Button(
                        onClick = {
                            activeStatuses = if (isActive) {
                                activeStatuses - status
                            } else {
                                activeStatuses + status
                            }
                        }
                    ) {
                        Text(if (isActive) "- ${status.label}" else "+ ${status.label}")
                    }
                }
            }

            StatusIcons(
                statuses = activeStatuses,
                hideAfter = { status ->
                    if (status.isClickable) {
                        return@StatusIcons null
                    }

                    when (status.width * status.height) {
                        4 -> null
                        2 -> 15.seconds
                        else -> 10.seconds
                    }
                },
                onStatusClick = { lastClicked = it.label },
                onStatusHidden = { activeStatuses = activeStatuses - it },
                modifier = Modifier.height(64.dp),
            )

            lastClicked?.let {
                Text("Clicked: $it", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
