@file:Suppress("DEPRECATION")

package com.pass.hype.presentation.boarding

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import com.pass.hype.components.pin.shake
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import androidx.navigation.NavController
import com.pass.hype.R
import com.pass.hype.utils.generateStrongRecoveryKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnBoardPinScreen(navController: NavController) {
    var enteredPin by remember { mutableStateOf("") }
    var maxPinLength by remember { mutableIntStateOf(4) }
    var confirmState by remember { mutableStateOf(false) }

    var selectedIndex by remember { mutableIntStateOf(0) }
    var storedPin by remember { mutableStateOf("") }
    val options = listOf("4 Digit", "5 Digit" ,"6 Digit")
    var notMatch by remember { mutableStateOf(false) }

    val vibrator = LocalContext.current.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    var isFingerprintEnabled by remember { mutableStateOf(true) }

    val pinSharedPrefs: SharedPreferences = LocalContext.current.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
    val onBoardSharedPrefs: SharedPreferences = LocalContext.current.getSharedPreferences("onBoarding", Context.MODE_PRIVATE)
    val recoveryKey = rememberSaveable { generateStrongRecoveryKey() }
    var enteredRecoveryKey by remember { mutableStateOf("") }

    var showRecoveryScreen by remember { mutableStateOf(false) }
    if (showRecoveryScreen) {
        com.pass.hype.components.kit.HypeAlertDialog(
            onDismissRequest = { showRecoveryScreen = false },
            title = { Text(text = "Recovery Key") },
            properties = DialogProperties(dismissOnClickOutside = false),
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ){
                    Text(modifier = Modifier.fillMaxWidth(), text = "You need to remember this recovery key since it is needed in case you forget your PIN.", textAlign = TextAlign.Start, style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(0.8f)))
                    Spacer(modifier = Modifier.size(18.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors().copy(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(text = recoveryKey,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            fontFamily = com.pass.hype.ui.theme.PasswordFont,
                        )
                    }

                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        value = enteredRecoveryKey,
                        onValueChange = { enteredRecoveryKey = it },
                        label = { Text(text = "Confirm Key") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        isError = enteredRecoveryKey != recoveryKey,
                        )
                }
                   },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRecoveryScreen = false
                        pinSharedPrefs.edit {
                            putInt(
                                "pinLength",
                                maxPinLength
                            )
                        }
                        pinSharedPrefs.edit {
                            putString(
                                "stored_value",
                                enteredPin
                            )
                        }
                        pinSharedPrefs.edit {
                            putBoolean(
                                "isFingerprintEnabled",
                                isFingerprintEnabled
                            )
                        }
                        onBoardSharedPrefs.edit {
                            putString(
                                "isUserNew",
                                "No"
                            )
                        }
                        onBoardSharedPrefs.edit {
                            putString(
                                "RecoveryKey",
                                recoveryKey
                            )
                        }
                        navController.popBackStack()
                        navController.navigate("mainScreen")
                    },
                    enabled = enteredRecoveryKey == recoveryKey
                ) {
                    Text(text = "Done")
                }
            }
        )
    }

    var mismatchCount by remember { mutableIntStateOf(0) }
    val pinFull = enteredPin.length == maxPinLength

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = when {
                    !confirmState -> "Create a PIN"
                    notMatch -> "PINs didn't match"
                    else -> "Confirm your PIN"
                },
                label = "pin title",
            ) { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (notMatch && confirmState) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.size(20.dp))

            androidx.compose.animation.AnimatedVisibility(visible = !confirmState) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    com.pass.hype.components.kit.HypeConnectedButtons(
                        options = listOf(4, 5, 6),
                        selected = maxPinLength,
                        onSelect = {
                            maxPinLength = it
                            selectedIndex = it - 4
                            enteredPin = enteredPin.take(it)
                        },
                        label = { "$it digit" },
                    )
                    if (isFingerprintAvailable(LocalContext.current)) {
                        com.pass.hype.components.kit.HypeSwitchItem(
                            headline = "Fingerprint unlock",
                            checked = isFingerprintEnabled,
                            onCheckedChange = { isFingerprintEnabled = it },
                            position = com.pass.hype.ui.theme.GroupPosition.Single,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            com.pass.hype.components.pin.PinDots(
                length = maxPinLength,
                filled = enteredPin.length,
                isError = notMatch && enteredPin.isEmpty(),
                modifier = Modifier.shake(mismatchCount),
            )

            Spacer(modifier = Modifier.height(40.dp))

            com.pass.hype.components.pin.PinPad(
                onDigit = { d -> if (enteredPin.length < maxPinLength) enteredPin += d },
                onBackspace = { enteredPin = enteredPin.dropLast(1) },
                leftAction = com.pass.hype.components.pin.PinPadAction(
                    iconRes = if (!confirmState) R.drawable.next else R.drawable.done,
                    description = if (!confirmState) "Next" else "Done",
                    enabled = pinFull,
                ) {
                    if (!confirmState) {
                        confirmState = true
                        storedPin = enteredPin
                        enteredPin = ""
                    } else if (storedPin == enteredPin) {
                        showRecoveryScreen = true
                    } else {
                        notMatch = true
                        mismatchCount++
                        enteredPin = ""
                    }
                },
            )
        }
    }
}

fun isFingerprintAvailable(context: Context): Boolean {
    val biometricManager = BiometricManager.from(context)
    return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
        BiometricManager.BIOMETRIC_SUCCESS -> {
            true
        }
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
            false
        }
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
            false
        }
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
            false
        }
        else -> false
    }
}