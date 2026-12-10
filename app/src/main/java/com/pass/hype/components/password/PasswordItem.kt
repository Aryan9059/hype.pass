package com.pass.hype.components.password

import android.content.ClipData
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pass.hype.components.AppIcon
import com.pass.hype.components.VaultEntry
import com.pass.hype.components.VaultEntryActions
import com.pass.hype.components.VaultField
import com.pass.hype.data.room.model.Passwords
import com.pass.hype.data.room.model.linkedPackage
import com.pass.hype.utils.getPasswordStrength

@Composable
fun PasswordItem(
    modifier: Modifier = Modifier,
    item: Passwords,
    onEdit: (Passwords) -> Unit,
    onDelete: (Int) -> Unit,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboard.current.nativeClipboard

    var expanded by rememberSaveable { mutableStateOf(false) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    fun copy(label: String, value: String) =
        clipboardManager.setPrimaryClip(ClipData.newPlainText(label, value))

    VaultEntry(
        modifier = modifier,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        title = item.appName,
        summary = item.email,
        leading = { AppIcon(appName = item.appName, size = 40.dp, packageName = item.linkedPackage) },
        copyLabel = "Copy password",
        onCopy = { copy("Password", item.password) },
    ) {
        VaultField(
            label = "Email or user ID",
            value = item.email,
            onCopy = { copy("Email", item.email) },
        )
        VaultField(
            label = "Password · ${item.password.getPasswordStrength()}",
            value = if (passwordVisible) item.password else "••••••••",
            revealed = passwordVisible,
            onReveal = { passwordVisible = !passwordVisible },
            onCopy = { copy("Password", item.password) },
        )
        if (item.notes.isNotEmpty()) {
            VaultField(label = "Notes", value = item.notes)
        }
        VaultEntryActions(
            onEdit = { onEdit(item) },
            onShare = {
                val shareText = buildString {
                    appendLine("App: ${item.appName}")
                    appendLine("Email: ${item.email}")
                    appendLine("Password: ${item.password}")
                    if (item.notes.isNotEmpty()) appendLine("Notes: ${item.notes}")
                }
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Password"))
            },
            onDelete = { onDelete(item.passwordId) },
        )
    }
}
