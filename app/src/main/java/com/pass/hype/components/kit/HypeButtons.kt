package com.pass.hype.components.kit

import com.pass.hype.ui.icons.HypeIcons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Main action: full width, 56dp, shape morphs on press. */
@Composable
fun HypePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    loading: Boolean = false,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
) {
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        colors = colors,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        when {
            loading -> LoadingIndicator(modifier = Modifier.size(28.dp), color = LocalContentColor.current)
            icon != null -> { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        }
        if (!loading) Text(text, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
    }
}

/** Secondary action. */
@Composable
fun HypeTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    FilledTonalButton(onClick = onClick, shapes = ButtonDefaults.shapes(), enabled = enabled, modifier = modifier.heightIn(min = 48.dp)) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, maxLines = 1)
    }
}

/** Connected-group shapes for item [index] of [count]. */
@Composable
fun connectedShapes(index: Int, count: Int): ToggleButtonShapes = when {
    count == 1 -> ButtonGroupDefaults.connectedMiddleButtonShapes().let {
        ToggleButtonShapes(ButtonDefaults.shape, it.pressedShape, it.checkedShape)
    }
    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
    index == count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
}

/** Single choice from a few options: a connected row of toggle buttons. */
@Composable
fun <T> HypeConnectedButtons(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    icon: ((T) -> ImageVector?)? = null,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, option ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = { onSelect(option) },
                shapes = connectedShapes(i, options.size),
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) {
                icon?.invoke(option)?.let { Icon(it, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
                Text(label(option), maxLines = 1)
            }
        }
    }
}

/** One action of a [HypeActionGroup]. */
class HypeAction(val label: String, val icon: ImageVector? = null, val onClick: () -> Unit)

/** Several related actions joined into one connected row (e.g. Camera | Gallery). */
@Composable
fun HypeActionGroup(actions: List<HypeAction>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        actions.forEachIndexed { i, action ->
            val shapes = connectedShapes(i, actions.size)
            FilledTonalButton(
                onClick = action.onClick,
                shapes = ButtonDefaults.shapes(shape = shapes.shape, pressedShape = shapes.pressedShape),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                action.icon?.let { Icon(it, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
                Text(action.label, maxLines = 1)
            }
        }
    }
}

/** Switch with a check / cross in the thumb. */
@Composable
fun HypeSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = {
            Icon(
                if (checked) HypeIcons.Check else HypeIcons.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
            )
        },
    )
}
