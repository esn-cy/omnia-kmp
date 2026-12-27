package org.esncy.omnia.library.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.esncy.omnia.library.ui.color.brighten
import org.esncy.omnia.library.ui.color.darken
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer
import org.esncy.omnia.library.ui.theme.statusColorScheme

private enum class SegmentPosition {
    Single,
    Left,
    Center,
    Right
}

/**
 * Represents a single selectable option inside [TextToggle].
 *
 * @param value Underlying typed value emitted when this option is selected.
 * @param label Display text rendered inside the segment.
 * @param labelColor Optional text colour override; defaults to [MaterialTheme.colorScheme]'s `onSurface`.
 */
data class TextToggleOption<T>(
    val value: T,
    val label: String,
    val labelColor: Color? = null
)

/**
 * Two-segment boolean wrapper around [TextToggle] (e.g. `"Yes"` / `"No"`).
 *
 * @param selected Currently selected boolean value, or `null` if unselected.
 * @param onValueChange Invoked when the user selects either segment.
 * @param modifier Modifier applied to the outer toggle container.
 * @param labels Pair of `(trueLabel, falseLabel)` strings. Defaults to `"Yes"` to `"No"`.
 * @param labelColors Pair of `(trueColor, falseColor)` text colours. Defaults to success and error colours.
 * @param containerColor Base surface colour of unselected segments.
 * @param borderColor Stroke colour for the outer border and internal divider.
 * @param shape Outer corner shape of the segmented control.
 */
@Composable
fun BooleanTextToggle(
    selected: Boolean?,
    onValueChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    labels: Pair<String, String> = Pair("Yes", "No"),
    labelColors: Pair<Color, Color> = Pair(
        MaterialTheme.statusColorScheme.success,
        MaterialTheme.colorScheme.error
    ),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    shape: CornerBasedShape = RoundedCornerShape(8.dp),
) {
    TextToggle(
        options = listOf(
            TextToggleOption(true, labels.first, labelColors.first),
            TextToggleOption(false, labels.second, labelColors.second)
        ),
        selectedOption = selected,
        onOptionSelected = onValueChange,
        modifier = modifier,
        containerColor = containerColor,
        borderColor = borderColor,
        shape = shape,
    )
}

/**
 * Segmented text toggle for picking a single value from [options].
 *
 * @param options Ordered list of selectable segments.
 * @param selectedOption Currently selected option value, or `null` if none is selected.
 * @param onOptionSelected Invoked with the selected option's [TextToggleOption.value] when tapped.
 * @param modifier Modifier applied to the outer toggle container.
 * @param containerColor Base surface colour of unselected segments.
 * @param borderColor Stroke colour for the outer border and segment dividers.
 * @param shape Outer corner shape of the segmented control.
 */
@Composable
fun <T> TextToggle(
    options: List<TextToggleOption<T>>,
    selectedOption: T?,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    shape: CornerBasedShape = RoundedCornerShape(8.dp),
) {
    Surface(
        shape = shape,
        border = BorderStroke(width = 2.dp, color = borderColor),
        color = Color.Transparent,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .width(IntrinsicSize.Min)
                .height(IntrinsicSize.Min)
        ) {
            options.forEachIndexed { index, option ->
                if (index > 0) {
                    VerticalDivider(
                        thickness = 2.dp,
                        color = borderColor,
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                val position = when {
                    options.size == 1 -> SegmentPosition.Single
                    index == 0 -> SegmentPosition.Left
                    index == options.lastIndex -> SegmentPosition.Right
                    else -> SegmentPosition.Center
                }

                ToggleSegment(
                    onClick = { onOptionSelected(option.value) },
                    isSelected = option.value == selectedOption,
                    position = position,
                    label = option.label,
                    labelColor = option.labelColor ?: MaterialTheme.colorScheme.onSurface,
                    containerColor = containerColor,
                    shape = shape,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun ToggleSegment(
    onClick: () -> Unit,
    isSelected: Boolean,
    position: SegmentPosition,
    label: String,
    labelColor: Color,
    containerColor: Color,
    shape: CornerBasedShape,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovering by interactionSource.collectIsHoveredAsState()

    val tintAlpha = when {
        isSelected && isHovering -> 0.30f
        isSelected -> 0.24f
        isHovering -> 0.06f
        else -> 0f
    }

    val tintColor = if (labelColor.luminance() > 0.5f) {
        labelColor.darken(0.3f)
    } else {
        labelColor.brighten(0.3f)
    }

    val animatedBackgroundColor by animateColorAsState(
        targetValue = lerp(containerColor, tintColor, tintAlpha),
        label = "toggleBackground"
    )

    val segmentShape = when (position) {
        SegmentPosition.Single -> shape
        SegmentPosition.Left -> shape.copy(topEnd = CornerSize(0), bottomEnd = CornerSize(0))
        SegmentPosition.Center -> RectangleShape
        SegmentPosition.Right -> shape.copy(topStart = CornerSize(0), bottomStart = CornerSize(0))
    }

    Surface(
        color = animatedBackgroundColor,
        shape = segmentShape,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = labelColor,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OmniaPreview
@Composable
internal fun TextTogglePreview() {
    var booleanSelected by remember { mutableStateOf<Boolean?>(true) }
    var textSelected by remember { mutableStateOf<String?>(null) }

    PreviewContainer {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BooleanTextToggle(
                selected = booleanSelected,
                onValueChange = { booleanSelected = it },
            )
            Spacer(Modifier.height(8.dp))
            TextToggle(
                options = listOf(
                    TextToggleOption("Option 1", "Option 1"),
                    TextToggleOption("Option 2", "Option 2"),
                    TextToggleOption("Option 3", "Option 3")
                ),
                selectedOption = textSelected,
                onOptionSelected = { textSelected = it },
            )
        }
    }
}
