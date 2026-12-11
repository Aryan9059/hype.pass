package com.pass.hype.presentation.settings

import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import com.pass.hype.components.kit.HypeAlertDialog
import com.pass.hype.components.kit.HypeConfirmButton
import com.pass.hype.components.kit.HypeDismissButton
import com.pass.hype.presentation.biometric.BiometricAuthenticator

/** Whether the phone itself is locked with a PIN, pattern, password or biometrics. */
fun Context.hasScreenLock(): Boolean = getSystemService(KeyguardManager::class.java).isDeviceSecure

/**
 * Forgot PIN: the user proves it's them with the phone's screen lock, then chooses a new PIN.
 * A phone without a screen lock falls back to the recovery key made during setup.
 *
 * @param onDismiss the user gave up; the PIN is unchanged.
 * @param onReset a new PIN has been saved.
 */
@Composable
fun ForgotPinFlow(onDismiss: () -> Unit, onReset: () -> Unit = onDismiss) {
    val context = LocalContext.current
    val activity = LocalActivity.current as FragmentActivity
    var verified by rememberSaveable { mutableStateOf(false) }
    val hasScreenLock = remember { context.hasScreenLock() }
    val recoveryKey = remember {
        context.getSharedPreferences("onBoarding", Context.MODE_PRIVATE).getString("RecoveryKey", "").orEmpty()
    }

    when {
        verified -> Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                ChangePinScreen(onDone = onReset, onBack = onDismiss, askCurrent = false)
            }
        }

        hasScreenLock -> LaunchedEffect(Unit) {
            BiometricAuthenticator(context).promptScreenLock(
                title = "Reset your PIN",
                subTitle = "Use your screen lock to confirm it's you",
                fragmentActivity = activity,
                onSuccess = { verified = true },
                onError = { code, message ->
                    // Backing out needs no explanation; anything else does.
                    if (code != BiometricPrompt.ERROR_USER_CANCELED && code != BiometricPrompt.ERROR_CANCELED) {
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                    onDismiss()
                },
            )
        }

        recoveryKey.isNotEmpty() -> RecoveryKeyDialog(recoveryKey, onMatch = { verified = true }, onDismiss)

        else -> HypeAlertDialog(
            onDismissRequest = onDismiss,
            title = "Set up a screen lock",
            text = "Add a screen lock in your phone's settings, then come back to reset your PIN.",
            confirmLabel = "OK",
            onConfirm = onDismiss,
            dismissLabel = null,
        )
    }
}

@Composable
private fun RecoveryKeyDialog(recoveryKey: String, onMatch: () -> Unit, onDismiss: () -> Unit) {
    var entered by remember { mutableStateOf("") }
    val matches = entered == recoveryKey

    HypeAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset your PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Enter the recovery key you saved when setting up the app.")
                OutlinedTextField(
                    value = entered,
                    onValueChange = { entered = it },
                    label = { Text("Recovery key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { HypeConfirmButton("Continue", onMatch, enabled = matches) },
        dismissButton = { HypeDismissButton("Cancel", onDismiss) },
    )
}
