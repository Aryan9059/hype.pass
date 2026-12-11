package com.pass.hype.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pass.hype.R
import com.pass.hype.components.kit.connectedShapes

/**
 * A saved entry in a list: a card with a title, a summary and, at the end, a copy button when
 * [onCopy] is given, or else [trailing]. Tapped, it opens to show [content].
 */
@Composable
fun VaultEntry(
    expanded: Boolean,
    onToggle: () -> Unit,
    title: String,
    summary: String,
    copyLabel: String = "",
    onCopy: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer),
    ) {
        val toggle = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onToggle()
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = toggle)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            if (onCopy != null) InsetButton(R.drawable.copy, copyLabel, onCopy) else trailing?.invoke()
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), content = content)
        }
    }
}

/** A detail of an open entry: its name over its value, with reveal and copy buttons if given. */
@Composable
fun VaultField(
    label: String,
    value: String,
    revealed: Boolean = false,
    onReveal: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
    horizontalPadding: Dp = 16.dp,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        if (onReveal != null) {
            InsetButton(
                if (revealed) R.drawable.eye_close else R.drawable.eye_open,
                if (revealed) "Hide $label" else "Show $label",
                onReveal,
            )
        }
        if (onCopy != null) InsetButton(R.drawable.copy, "Copy $label", onCopy)
    }
}

/** The small rounded button at the end of a row, as on Phi's rows. */
@Composable
private fun InsetButton(icon: Int, label: String, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(8.dp),
    ) {
        Icon(painterResource(icon), label, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The last row of an open entry: Edit | Share | Delete. */
@Composable
fun VaultEntryActions(
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    EntryButtons(listOf("Edit" to onEdit, "Share" to onShare, "Delete" to onDelete), horizontalPadding)
}

/** The last row of an open entry in Trash: Restore | Delete. */
@Composable
fun TrashEntryActions(onRestore: () -> Unit, onDelete: () -> Unit) {
    EntryButtons(listOf("Restore" to onRestore, "Delete" to onDelete))
}

/** Connected buttons across an open entry; the last one is the delete, in red. */
@Composable
private fun EntryButtons(actions: List<Pair<String, () -> Unit>>, horizontalPadding: Dp = 16.dp) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = horizontalPadding, end = horizontalPadding, top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        actions.forEachIndexed { index, (label, onClick) ->
            val shapes = connectedShapes(index, actions.size)
            val isDelete = index == actions.lastIndex
            FilledTonalButton(
                onClick = onClick,
                modifier = Modifier.weight(1f),
                shapes = ButtonDefaults.shapes(shapes.shape, shapes.pressedShape),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = if (isDelete) colors.error else colors.onSurface,
                ),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = Color.Unspecified)
            }
        }
    }
}
