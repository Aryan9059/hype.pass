package com.pass.hype.components.dialog

import androidx.compose.runtime.Composable
import com.pass.hype.components.kit.HypeAlertDialog
import com.pass.hype.data.trash.TRASH_DAYS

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
            text = "This ${item.lowercase()} will be moved to Trash and deleted for good after $TRASH_DAYS days.",
            confirmLabel = "Delete",
            onConfirm = onDelete,
            destructive = true,
        )
    }
}
