package com.pass.hype.presentation.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.pass.hype.R
import com.pass.hype.components.kit.HypeConnectedButtons
import com.pass.hype.components.pin.PinPadAction
import com.pass.hype.components.pin.PinPage
import com.pass.hype.data.local.PreferencesManager
import com.pass.hype.presentation.biometric.BiometricAuthenticator

/** Asks for the app PIN, or a fingerprint if that's turned on, before a protected page. */
@Composable
fun ConfirmPinScreen(reason: String, onConfirmed: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val storedPin = remember { prefs.storedPin }
    var pin by remember { mutableStateOf("") }
    var wrongAttempts by remember { mutableIntStateOf(0) }
    val fingerprint = rememberFingerprintAction(prefs.isFingerprintEnabled, reason, onConfirmed)

    PinPage(
        title = "Enter your PIN",
        hint = if (wrongAttempts > 0) "That PIN isn't right. Try again." else reason,
        isError = wrongAttempts > 0,
        length = storedPin.length,
        filled = pin.length,
        wrongAttempts = wrongAttempts,
        onBack = onBack,
        onDigit = { d ->
            if (pin.length < storedPin.length) {
                pin += d
                if (pin.length == storedPin.length) {
                    if (pin == storedPin) onConfirmed() else {
                        wrongAttempts++
                        pin = ""
                    }
                }
            }
        },
        onBackspace = { pin = pin.dropLast(1) },
        leftAction = fingerprint,
    )
}

private enum class ChangeStep { Current, New, Repeat }

/**
 * Current PIN (or fingerprint), then the new one twice. [askCurrent] is false when the user
 * has already proved who they are another way, having forgotten it.
 */
@Composable
fun ChangePinScreen(onDone: () -> Unit, onBack: () -> Unit, askCurrent: Boolean = true) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val storedPin = remember { prefs.storedPin }

    var step by remember { mutableStateOf(if (storedPin.isEmpty() || !askCurrent) ChangeStep.New else ChangeStep.Current) }
    var pin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var newLength by remember { mutableIntStateOf(storedPin.length.coerceIn(4, 6)) }
    var wrongAttempts by remember { mutableIntStateOf(0) }
    var isError by remember { mutableStateOf(false) }

    fun goTo(next: ChangeStep) {
        step = next
        pin = ""
        isError = false
    }

    fun reject() {
        wrongAttempts++
        isError = true
        pin = ""
    }

    val length = if (step == ChangeStep.Current) storedPin.length else newLength
    val fingerprint = rememberFingerprintAction(
        enabled = prefs.isFingerprintEnabled && step == ChangeStep.Current,
        reason = "Confirm it's you to change your PIN",
        onSuccess = { goTo(ChangeStep.New) },
    )

    // From the repeat step, Back returns to choosing the new PIN.
    BackHandler(enabled = step == ChangeStep.Repeat) { goTo(ChangeStep.New) }

    PinPage(
        title = when (step) {
            ChangeStep.Current -> "Current PIN"
            ChangeStep.New -> "New PIN"
            ChangeStep.Repeat -> "Confirm new PIN"
        },
        hint = when {
            isError && step == ChangeStep.Current -> "That PIN isn't right. Try again."
            isError -> "PINs didn't match. Try again."
            step == ChangeStep.Current -> "Enter the PIN you use now"
            step == ChangeStep.New -> "Choose a new PIN, then tap next"
            else -> "Enter the new PIN once more"
        },
        isError = isError,
        length = length,
        filled = pin.length,
        wrongAttempts = wrongAttempts,
        onBack = { if (step == ChangeStep.Repeat) goTo(ChangeStep.New) else onBack() },
        onDigit = { d ->
            if (pin.length < length) {
                pin += d
                isError = false
                if (pin.length == length) {
                    when (step) {
                        ChangeStep.Current -> if (pin == storedPin) goTo(ChangeStep.New) else reject()
                        ChangeStep.New -> Unit // waits for the next key
                        ChangeStep.Repeat -> if (pin == newPin) {
                            prefs.updatePin(pin)
                            Toast.makeText(context, "PIN changed successfully", Toast.LENGTH_SHORT).show()
                            onDone()
                        } else reject()
                    }
                }
            }
        },
        onBackspace = { pin = pin.dropLast(1) },
        leftAction = if (step == ChangeStep.New) {
            PinPadAction(R.drawable.next, "Next", enabled = pin.length == newLength) {
                newPin = pin
                goTo(ChangeStep.Repeat)
            }
        } else fingerprint,
        options = {
            AnimatedVisibility(visible = step == ChangeStep.New) {
                HypeConnectedButtons(
                    options = listOf(4, 5, 6),
                    selected = newLength,
                    onSelect = {
                        newLength = it
                        pin = pin.take(it)
                    },
                    label = { "$it digit" },
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        },
    )
}

/**
 * The keypad's fingerprint key, or null when [enabled] is false. The prompt also opens by
 * itself when the page first shows.
 */
@Composable
private fun rememberFingerprintAction(enabled: Boolean, reason: String, onSuccess: () -> Unit): PinPadAction? {
    val context = LocalContext.current
    val activity = LocalActivity.current as FragmentActivity
    val authenticator = remember { BiometricAuthenticator(context) }

    val prompt = {
        authenticator.promptBiometricAuth(
            title = "Confirm it's you",
            subTitle = reason,
            negativeButtonText = "Use PIN",
            fragmentActivity = activity,
            onSuccess = { onSuccess() },
            onFailed = { },
            onError = { _, _ -> },
        )
    }

    LaunchedEffect(Unit) {
        if (enabled) prompt()
    }

    return if (enabled) PinPadAction(R.drawable.fingerprint, "Use fingerprint") { prompt() } else null
}
