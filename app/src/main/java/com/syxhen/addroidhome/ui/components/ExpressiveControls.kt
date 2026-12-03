package com.syxhen.addroidhome.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Single-select Material 3 1.5.0 connected button group backed by [FilledTonalToggleButton]
 * and [ButtonGroupDefaults] asymmetric leading/middle/trailing shapes.
 */
@Composable
fun <T> ConnectedToggleButtonGroup(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    buttonSize: ToggleButtonSize = ToggleButtonSize.Small,
    fillWidth: Boolean = false,
    horizontalContentPadding: PaddingValues = PaddingValues(0.dp),
) {
    if (options.isEmpty()) return

    val rowModifier = if (fillWidth) {
        modifier.fillMaxWidth()
    } else {
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontalContentPadding)
    }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, option ->
            val shapes = when {
                options.size == 1 -> FilledTonalToggleButtonDefaults.shapesFor(buttonSize)
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val itemModifier = if (fillWidth) {
                Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton }
            } else {
                Modifier.semantics { role = Role.RadioButton }
            }

            FilledTonalToggleButton(
                checked = option == selectedOption,
                onCheckedChange = { onOptionSelected(option) },
                modifier = itemModifier,
                buttonSize = buttonSize,
                shapes = shapes,
            ) {
                Text(
                    text = label(option),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
