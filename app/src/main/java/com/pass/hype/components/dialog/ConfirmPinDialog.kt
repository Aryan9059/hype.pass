package com.pass.hype.components.dialog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.pass.hype.components.kit.HypeAlertDialog
import com.pass.hype.components.kit.HypeConfirmButton
import com.pass.hype.components.kit.HypeDismissButton

/** Asks for the app PIN before a sensitive action. Calls [onConfirmed] as soon as it matches. */
@Composable
fun ConfirmPinDialog(
    storedPin: String,
    reason: String,
    onConfirmed: () -> Unit,
    onDismissRequest: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val wrong = pin.length >= storedPin.length && pin != storedPin

    LaunchedEffect(Unit) { focus.requestFocus() }

    HypeAlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Enter your PIN") },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { value ->
                    pin = value.filter { it.isDigit() }.take(storedPin.length)
                    if (pin == storedPin) onConfirmed()
                },
                label = { Text("PIN") },
                supportingText = { Text(if (wrong) "That PIN isn't right" else reason) },
                isError = wrong,
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (pin == storedPin) onConfirmed() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        dismissButton = { HypeDismissButton("Cancel", onDismissRequest) },
        confirmButton = { HypeConfirmButton("Confirm", onConfirmed, enabled = pin == storedPin) },
    )
}
