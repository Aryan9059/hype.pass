package com.pass.hype.components.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/** A dialog container: an extra-large rounded card, for custom dialog content. */
@Composable
fun HypeDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest, modifier = modifier, properties = properties) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}

/**
 * The app's alert dialog: centred title, muted body, then the actions at the end
 * (dismiss, confirm; they stack when they don't fit). [startButton] sits at the start.
 */
@Composable
fun HypeAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    startButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    HypeDialog(onDismissRequest, modifier, properties) {
        val colors = MaterialTheme.colorScheme
        val type = MaterialTheme.typography
        if (title != null) {
            CompositionLocalProvider(
                LocalContentColor provides colors.onSurface,
                LocalTextStyle provides type.headlineSmall.copy(textAlign = TextAlign.Center),
            ) {
                Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) { title() }
            }
        }
        if (text != null) {
            CompositionLocalProvider(
                LocalContentColor provides colors.onSurfaceVariant,
                LocalTextStyle provides type.bodyMedium,
            ) {
                Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 4.dp).padding(bottom = 16.dp)) { text() }
            }
        }
        if (startButton != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                startButton()
                Spacer(Modifier.weight(1f))
                DialogButtons(confirmButton, dismissButton)
            }
        } else {
            Box(Modifier.align(Alignment.End)) { DialogButtons(confirmButton, dismissButton) }
        }
    }
}

/** A confirm dialog with plain text. [destructive] colours the confirm action red. */
@Composable
fun HypeAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    text: String? = null,
    dismissLabel: String? = "Cancel",
    destructive: Boolean = false,
    properties: DialogProperties = DialogProperties(),
) {
    HypeAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
        title = { Text(title) },
        text = text?.let { { Text(it) } },
        dismissButton = dismissLabel?.let { { HypeDismissButton(it, onDismissRequest) } },
        confirmButton = { HypeConfirmButton(confirmLabel, onConfirm, destructive = destructive) },
    )
}

@Composable
fun HypeDismissButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled, shapes = ButtonDefaults.shapes()) { Text(label, maxLines = 1) }
}

@Composable
fun HypeConfirmButton(label: String, onClick: () -> Unit, enabled: Boolean = true, destructive: Boolean = false) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        colors = if (destructive) ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
        else ButtonDefaults.textButtonColors(),
    ) { Text(label, maxLines = 1) }
}

/** Confirm last when side by side, first when stacked (M3 order). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogButtons(confirm: @Composable () -> Unit, dismiss: @Composable (() -> Unit)?) {
    val direction = LocalLayoutDirection.current
    val flipped = if (direction == LayoutDirection.Ltr) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides flipped) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                confirm()
                dismiss?.invoke()
            }
        }
    }
}
