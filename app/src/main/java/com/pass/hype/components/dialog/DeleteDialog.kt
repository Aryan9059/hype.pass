package com.pass.hype.components.dialog

import androidx.compose.runtime.Composable
import com.pass.hype.components.kit.HypeAlertDialog

@Composable
fun DeleteDialog(
    isOpen: Boolean,
    item: String,
    onDelete: () -> Unit,
    onDismissRequest: () -> Unit
) {
    if (isOpen) {
        HypeAlertDialog(
            onDismissRequest = onDismissRequest,
            title = "Delete $item?",
            text = "This ${item.lowercase()} will be removed for good. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = onDelete,
            destructive = true,
        )
    }
}
