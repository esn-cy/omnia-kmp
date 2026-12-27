package org.esncy.omnia.library.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import org.esncy.omnia.library.ui.testing.OmniaPreview
import org.esncy.omnia.library.ui.testing.PreviewContainer

/**
 * Read-only Material 3 exposed dropdown menu for picking a single value from [options].
 *
 * Uses a top-to-bottom vertical reveal animation instead of the default Material zoom-in.
 *
 * @param label Floating field label displayed on the outlined text field.
 * @param options Available choices displayed in the dropdown menu.
 * @param selectedOption Currently selected item, or `null` if nothing is selected yet.
 * @param onOptionSelected Invoked when the user selects an option from the menu.
 * @param modifier Modifier applied to the [ExposedDropdownMenuBox].
 * @param optionLabel Converts an option to its display string. Defaults to [Any.toString].
 */
@Composable
fun <T> DropdownSelector(
    label: String,
    options: List<T>,
    selectedOption: T?,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionLabel: (T) -> String = { it.toString() },
) {
    var expanded by remember { mutableStateOf(false) }
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded

    var anchorSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    val bottomRadius by animateDpAsState(
        targetValue = if (expanded) 0.dp else 8.dp
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedOption?.let(optionLabel).orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            shape = RoundedCornerShape(
                topStart = 8.dp,
                topEnd = 8.dp,
                bottomStart = bottomRadius,
                bottomEnd = bottomRadius
            ),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .onGloballyPositioned { anchorSize = it.size },
        )

        if (expandedState.currentState || expandedState.targetState) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, anchorSize.height),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                AnimatedVisibility(
                    visibleState = expandedState,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = tween(durationMillis = 200),
                    ) + fadeIn(tween(durationMillis = 150)),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = tween(durationMillis = 180),
                    ) + fadeOut(tween(durationMillis = 150)),
                ) {
                    Surface(
                        modifier = Modifier
                            .width(with(density) { anchorSize.width.toDp() }),
                        shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp),
                        color = MenuDefaults.containerColor,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp),
                        ) {
                            options.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(optionLabel(option)) },
                                    onClick = {
                                        onOptionSelected(option)
                                        expanded = false
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OmniaPreview
@Composable
internal fun DropdownSelectorPreview() {
    var selected by remember { mutableStateOf<String?>(null) }

    PreviewContainer {
        DropdownSelector(
            label = "Preview",
            options = listOf("Preview Option 1", "Preview Option 2", "Preview Option 3"),
            selectedOption = selected,
            onOptionSelected = { selected = it },
        )
    }
}
