package com.pass.hype.presentation.settings.backup

import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pass.hype.components.kit.HypeAlertDialog
import com.pass.hype.components.kit.HypeBottomSheet
import com.pass.hype.components.kit.HypeCheckboxRow
import com.pass.hype.components.kit.HypeChoiceRow
import com.pass.hype.components.kit.HypeCollapsingPage
import com.pass.hype.components.kit.HypeListItem
import com.pass.hype.components.kit.HypeOpenRow
import com.pass.hype.components.kit.HypePrimaryButton
import com.pass.hype.components.kit.HypeSectionDivider
import com.pass.hype.components.kit.HypeSwitchItem
import com.pass.hype.components.kit.HypeTonalButton
import com.pass.hype.data.backup.BackupFile
import com.pass.hype.data.backup.BackupOptions
import com.pass.hype.ui.theme.GroupPosition
import java.text.DateFormat
import java.util.Date

/** What a restore is about to read. [label] names it in the confirmation. */
private data class RestoreSource(val uri: android.net.Uri, val label: String)

/**
 * Backup & restore: what to include, whether to encrypt it with the app PIN, and the backups
 * already on the device. Back up and Restore from file are pinned at the bottom.
 */
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: BackupViewModel = viewModel(factory = BackupViewModel.provideFactory(context))
    val state by viewModel.uiState.collectAsState()
    val appPin = remember {
        context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE).getString("stored_value", "").orEmpty()
    }

    var includePasswords by rememberSaveable { mutableStateOf(true) }
    var includeCards by rememberSaveable { mutableStateOf(true) }
    var encrypt by rememberSaveable { mutableStateOf(true) }
    var confirmPlainBackup by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<BackupFile?>(null) }
    var restoring by remember { mutableStateOf<RestoreSource?>(null) }
    var deleting by remember { mutableStateOf<BackupFile?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) restoring = RestoreSource(uri, "the selected file")
    }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearMessage()
        }
    }

    fun backUp() = viewModel.createBackup(BackupOptions(includePasswords, includeCards, encrypt), appPin)

    HypeCollapsingPage(
        title = "Backup & restore",
        onNavigate = onBack,
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SplitButton(
                    text = "Restore file",
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                    primary = false,
                    enabled = !state.isWorking,
                    loading = state.isRestoring,
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                )
                SplitButton(
                    text = "Back up",
                    shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 24.dp, bottomEnd = 24.dp),
                    primary = true,
                    enabled = !state.isWorking && (includePasswords || includeCards),
                    loading = state.isBackingUp,
                    onClick = { if (encrypt) backUp() else confirmPlainBackup = true },
                )
            }
        },
    ) {
        HypeCheckboxRow(
            title = "Passwords",
            summary = countLabel(state.passwordCount, "password"),
            checked = includePasswords,
            onCheckedChange = { includePasswords = it },
        )
        HypeCheckboxRow(
            title = "Cards",
            summary = countLabel(state.cardCount, "card") + " · photos not included",
            checked = includeCards,
            onCheckedChange = { includeCards = it },
        )
        HypeSwitchItem(
            headline = "Encrypt with app PIN",
            supporting = if (encrypt) "The PIN is needed to restore this backup"
            else "Anyone who has the file can read it",
            checked = encrypt,
            onCheckedChange = { encrypt = it },
            position = GroupPosition.Single,
        )

        HypeSectionDivider()
        if (state.backups.isEmpty()) {
            Text(
                if (state.isLoadingBackups) "Looking for backups…" else "No previous backups",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            state.backups.forEach { file ->
                HypeOpenRow(
                    title = formatDate(file.modifiedAt),
                    summary = describe(context, file),
                    onClick = { selected = file },
                )
            }
        }
    }

    // ---- One backup: restore, share, delete ----
    selected?.let { file ->
        HypeBottomSheet(onDismissRequest = { selected = null }, title = formatDate(file.modifiedAt)) {
            InfoChips(details(context, file))
            // A plain file path (Android 9 and older) can't be handed to other apps.
            if (file.uri.scheme == "content") {
                HypeListItem(
                    headline = "Share",
                    supporting = "Send a copy somewhere safe",
                    position = GroupPosition.Single,
                    onClick = {
                        selected = null
                        share(context, file)
                    },
                )
            }
            HypeListItem(
                headline = "Delete",
                supporting = "Remove this file from your device",
                position = GroupPosition.Single,
                onClick = {
                    selected = null
                    deleting = file
                },
            )
            HypePrimaryButton(
                text = "Restore",
                enabled = !state.isWorking,
                onClick = {
                    selected = null
                    restoring = RestoreSource(file.uri, "the backup from ${formatDate(file.modifiedAt)}")
                },
            )
        }
    }

    // ---- How to restore ----
    restoring?.let { source ->
        var replace by remember(source) { mutableStateOf(false) }
        HypeBottomSheet(onDismissRequest = { restoring = null }, title = "Restore") {
            Text(
                "Restoring ${source.label}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            androidx.compose.foundation.layout.Column(Modifier.selectableGroup()) {
                HypeChoiceRow(
                    label = "Merge",
                    summary = "Add to what's already here",
                    selected = !replace,
                    onClick = { replace = false },
                )
                HypeChoiceRow(
                    label = "Replace",
                    summary = "Delete current items of the kinds in this backup first",
                    selected = replace,
                    onClick = { replace = true },
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HypeTonalButton("Cancel", onClick = { restoring = null }, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        restoring = null
                        viewModel.restore(source.uri, appPin, replace)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Restore") }
            }
        }
    }

    // ---- The file was encrypted with another PIN ----
    state.pinRequest?.let { request ->
        var pin by remember(request) { mutableStateOf("") }
        HypeBottomSheet(onDismissRequest = viewModel::dismissPinRequest, title = "Enter backup PIN") {
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it },
                label = { Text("PIN used for this backup") },
                isError = request.wrongAttempt,
                supportingText = {
                    Text(
                        if (request.wrongAttempt) "That PIN doesn't open this file"
                        else "Your current PIN doesn't open this file"
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            HypePrimaryButton(
                text = "Restore",
                enabled = pin.isNotEmpty(),
                onClick = { viewModel.restore(request.uri, pin, request.replaceExisting, pinWasTyped = true) },
            )
        }
    }

    deleting?.let { file ->
        HypeAlertDialog(
            onDismissRequest = { deleting = null },
            title = "Delete backup?",
            text = "The backup from ${formatDate(file.modifiedAt)} will be removed for good.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                viewModel.delete(file)
                deleting = null
            },
        )
    }

    if (confirmPlainBackup) {
        HypeAlertDialog(
            onDismissRequest = { confirmPlainBackup = false },
            title = "Back up without encryption?",
            text = "The file will hold your data as readable text. Anyone, or any app, that can open it can see it.",
            confirmLabel = "Back up anyway",
            destructive = true,
            onConfirm = {
                confirmPlainBackup = false
                backUp()
            },
        )
    }
}

/** Facts as rounded chips, wrapping onto as many lines as they need. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoChips(items: List<String>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

/** Half of the pinned split button. */
@Composable
private fun RowScope.SplitButton(
    text: String,
    shape: Shape,
    primary: Boolean,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = if (primary) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
        modifier = Modifier.weight(1f).height(56.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) LoadingIndicator(Modifier.size(32.dp))
            else Text(text, style = MaterialTheme.typography.titleSmall)
        }
    }
}

private fun countLabel(count: Int, noun: String) = if (count == 1) "1 $noun" else "$count ${noun}s"

private fun formatDate(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))

private fun describe(context: Context, file: BackupFile): String = details(context, file).joinToString(" · ")

/** What's known about a backup, one fact each. */
private fun details(context: Context, file: BackupFile): List<String> = listOfNotNull(
    file.passwordCount?.let { countLabel(it, "password") },
    file.cardCount?.let { countLabel(it, "card") },
    Formatter.formatShortFileSize(context, file.sizeBytes),
    if (file.isEncrypted) "Encrypted" else "Not encrypted",
)

private fun share(context: Context, file: BackupFile) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_STREAM, file.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Share backup"))
}
