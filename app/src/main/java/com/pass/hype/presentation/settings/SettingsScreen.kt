package com.pass.hype.presentation.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.pass.hype.R
import com.pass.hype.components.dialog.ConfirmPinDialog
import com.pass.hype.components.kit.HypeCollapsingPage
import com.pass.hype.components.kit.HypeLinkRow
import com.pass.hype.components.kit.HypeListItem
import com.pass.hype.components.kit.HypeOpenRow
import com.pass.hype.components.kit.HypeSectionDivider
import com.pass.hype.components.kit.HypeSwitchItem
import com.pass.hype.components.settings.AutofillSettingsTile
import com.pass.hype.data.local.PreferencesManager
import com.pass.hype.ui.theme.GroupPosition
import com.pass.hype.utils.RecoveryKeyAlertDialog

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenLookAndFeel: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenChangePin: () -> Unit,
) {
    val context = LocalContext.current
    val prefsManager = remember { PreferencesManager(context) }

    val sharedPreferences = remember { context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE) }
    val pinStored = sharedPreferences.getString("stored_value", "") ?: ""

    var fingerprintEnabled by remember { mutableStateOf(prefsManager.isFingerprintEnabled) }

    var showRecoveryDialog by rememberSaveable { mutableStateOf(false) }

    // Sensitive settings ask for the PIN first; this holds what to do once it's right.
    var afterPin by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinReason by remember { mutableStateOf("") }
    fun withPin(reason: String, action: () -> Unit) {
        if (pinStored.isEmpty()) {
            action()
        } else {
            pinReason = reason
            afterPin = action
        }
    }

    // ---- Dialogs ----
    afterPin?.let { action ->
        ConfirmPinDialog(
            storedPin = pinStored,
            reason = pinReason,
            onConfirmed = {
                afterPin = null
                action()
            },
            onDismissRequest = { afterPin = null },
        )
    }

    if (showRecoveryDialog) {
        RecoveryKeyAlertDialog(context) { showRecoveryDialog = false }
    }

    // ---- Page ----
    HypeCollapsingPage(title = "Settings", onNavigate = onBack) {
        HypeOpenRow(
            title = "Look & feel",
            summary = "Theme, colours, font",
            onClick = onOpenLookAndFeel,
        )
        AutofillSettingsTile()
        HypeOpenRow(
            title = "Backup & restore",
            summary = "Save your passwords and cards, or bring them back",
            onClick = onOpenBackup,
        )

        HypeSectionDivider()
        HypeListItem(
            headline = "Change PIN",
            supporting = "Change the app's security PIN",
            position = GroupPosition.Middle,
            onClick = onOpenChangePin,
        )
        HypeSwitchItem(
            headline = "Fingerprint unlock",
            supporting = "Unlock with biometrics",
            checked = fingerprintEnabled,
            onCheckedChange = { enabled ->
                withPin("Needed to change how the app unlocks") {
                    fingerprintEnabled = enabled
                    prefsManager.setFingerprintEnabled(enabled)
                }
            },
            position = GroupPosition.Middle,
        )
        HypeListItem(
            headline = "Forgot PIN",
            supporting = "Reset your PIN with the recovery key",
            position = GroupPosition.Last,
            onClick = { showRecoveryDialog = true },
        )
        HypeSectionDivider()
        HypeLinkRow(
            title = "Source code",
            summary = "View, improve & pull the source code",
            onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/Aryan9059/hype.pass".toUri()))
            },
        )
        HypeLinkRow(
            title = "Privacy policy",
            summary = "Read the app's privacy policy",
            onClick = {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        "https://github.com/Aryan9059/hype.pass/blob/master/sources/privacy_policy.md".toUri()
                    )
                )
            },
        )

        Column(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // The version in a small chip.
            Text(
                "v${context.packageManager.getPackageInfo(context.packageName, 0).versionName}",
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
