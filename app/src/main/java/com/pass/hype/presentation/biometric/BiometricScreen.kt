package com.pass.hype.presentation.biometric

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavController
import com.pass.hype.R
import com.pass.hype.components.pin.PinPadAction
import com.pass.hype.components.pin.PinPage
import com.pass.hype.navigation.Screen
import com.pass.hype.presentation.settings.ForgotPinFlow

@Composable
fun BiometricScreen(
    correctPin: String,
    length: Int,
    isFingerprintEnabled: Boolean,
    navController: NavController
) {
    var enteredPin by remember { mutableStateOf("") }
    var wrongAttempts by remember { mutableIntStateOf(0) }
    var showForgotPin by rememberSaveable { mutableStateOf(false) }

    val context = LocalActivity.current as ComponentActivity
    val activity = LocalActivity.current as FragmentActivity
    val biometricAuthenticator = remember { BiometricAuthenticator(context) }

    val unlock = {
        navController.popBackStack()
        navController.navigate(Screen.MainScreen.route)
    }

    val promptFingerprint = {
        biometricAuthenticator.promptBiometricAuth(
            title = "Unlock App",
            subTitle = "Unlock to access Passwords & Cards",
            negativeButtonText = "Use PIN",
            fragmentActivity = activity,
            onSuccess = { unlock() },
            onError = { _, _ -> },
            onFailed = { }
        )
    }

    // Offered once, when the lock screen opens.
    LaunchedEffect(Unit) {
        if (isFingerprintEnabled) promptFingerprint()
    }

    if (showForgotPin) {
        ForgotPinFlow(
            onDismiss = { showForgotPin = false },
            // They've just proved it's them, so go straight in.
            onReset = {
                showForgotPin = false
                unlock()
            },
        )
    }

    PinPage(
        title = "Unlock hype.pass",
        hint = if (wrongAttempts > 0) "That PIN isn't right. Try again." else "Enter your PIN or use your fingerprint",
        isError = wrongAttempts > 0,
        length = length,
        filled = enteredPin.length,
        wrongAttempts = wrongAttempts,
        onDigit = { d ->
            if (enteredPin.length < length) {
                enteredPin += d
                if (enteredPin.length == length) {
                    if (enteredPin == correctPin) unlock() else {
                        wrongAttempts++
                        enteredPin = ""
                    }
                }
            }
        },
        onBackspace = { enteredPin = enteredPin.dropLast(1) },
        leftAction = if (isFingerprintEnabled) {
            PinPadAction(R.drawable.fingerprint, "Use fingerprint") { promptFingerprint() }
        } else null,
        footer = {
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { showForgotPin = true }, shapes = ButtonDefaults.shapes()) {
                Text("Forgot PIN?")
            }
        },
    )
}
