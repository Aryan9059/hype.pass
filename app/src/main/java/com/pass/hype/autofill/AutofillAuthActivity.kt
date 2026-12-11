package com.pass.hype.autofill

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.pass.hype.R
import com.pass.hype.autofill.model.AutofillTarget
import com.pass.hype.components.pin.PinPadAction
import com.pass.hype.components.pin.PinPage
import com.pass.hype.ui.theme.HypepassTheme
import com.pass.hype.presentation.settings.ForgotPinFlow

/**
 * PIN / biometric unlock, opened from the "Unlock HypePass" autofill entry.
 * On success it hands over to [AutofillSelectionActivity], which returns the result.
 */
@RequiresApi(Build.VERSION_CODES.O)
class AutofillAuthActivity : FragmentActivity() {

    private lateinit var prefs: SharedPreferences
    private var biometricPrompt: BiometricPrompt? = null
    private var handedOff = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)

        val storedPin = prefs.getString("stored_value", "") ?: ""
        val pinLength = prefs.getInt("pinLength", 4)
        val isFingerprintEnabled = prefs.getBoolean("isFingerprintEnabled", false)
        val biometricAvailable = isBiometricAvailable()

        setContent {
            HypepassTheme {
                AuthScreen(
                    storedPin = storedPin,
                    pinLength = pinLength,
                    showBiometric = isFingerprintEnabled && biometricAvailable,
                    onPinSuccess = { onAuthenticationSuccess() },
                    onBiometricClick = { showBiometricPrompt() },
                    onCancel = { onAuthenticationFailed() }
                )
            }
        }

        if (isFingerprintEnabled && biometricAvailable) {
            showBiometricPrompt()
        }
    }

    private fun isBiometricAvailable(): Boolean {
        return BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometricPrompt() {
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock hype.pass")
            .setSubtitle("Authenticate to autofill credentials")
            .setNegativeButtonText("Use PIN")
            .build()

        biometricPrompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onAuthenticationSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    // Falls back to PIN entry silently
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                }
            }
        )
        biometricPrompt?.authenticate(promptInfo)
    }

    /**
     * Hands the autofill request to the picker. FLAG_ACTIVITY_FORWARD_RESULT makes the
     * picker's result go straight back to the autofill framework, so this activity can
     * finish now instead of waiting on the deprecated startActivityForResult().
     */
    private fun onAuthenticationSuccess() {
        if (handedOff) return // PIN and biometric can both succeed; hand off once
        handedOff = true

        HypeAutofillService.setAuthenticated(this)
        // Only our own extras: the framework's (screen structure etc.) aren't needed there.
        val selectionIntent = Intent(this, AutofillSelectionActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_FORWARD_RESULT)
        AutofillTarget.from(intent).putInto(selectionIntent)
        startActivity(selectionIntent)
        finish()
    }

    private fun onAuthenticationFailed() {
        setResult(Activity.RESULT_CANCELED)
        finish()
    }
}

/** The app's lock screen, with Back to give up on filling. */
@Composable
private fun AuthScreen(
    storedPin: String,
    pinLength: Int,
    showBiometric: Boolean,
    onPinSuccess: () -> Unit,
    onBiometricClick: () -> Unit,
    onCancel: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var wrongAttempts by remember { mutableIntStateOf(0) }
    var showForgotPin by remember { mutableStateOf(false) }

    if (showForgotPin) {
        ForgotPinFlow(
            onDismiss = { showForgotPin = false },
            onReset = {
                showForgotPin = false
                onPinSuccess()
            },
        )
    }

    PinPage(
        title = "Unlock hype.pass",
        hint = when {
            wrongAttempts > 0 -> "That PIN isn't right. Try again."
            showBiometric -> "Enter your PIN or use your fingerprint"
            else -> "Enter your PIN"
        },
        isError = wrongAttempts > 0,
        length = pinLength,
        filled = enteredPin.length,
        wrongAttempts = wrongAttempts,
        onDigit = { d ->
            if (enteredPin.length < pinLength) {
                enteredPin += d
                if (enteredPin.length == pinLength) {
                    if (enteredPin == storedPin) onPinSuccess() else {
                        wrongAttempts++
                        enteredPin = ""
                    }
                }
            }
        },
        onBackspace = { enteredPin = enteredPin.dropLast(1) },
        leftAction = if (showBiometric) {
            PinPadAction(R.drawable.fingerprint, "Use fingerprint", onClick = onBiometricClick)
        } else null,
        onBack = onCancel,
        footer = {
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { showForgotPin = true }, shapes = ButtonDefaults.shapes()) {
                Text("Forgot PIN?")
            }
        },
    )
}
