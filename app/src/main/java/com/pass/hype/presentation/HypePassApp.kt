package com.pass.hype.presentation

import android. view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx. compose.runtime.DisposableEffect
import androidx.compose.runtime. remember
import androidx.compose.ui. platform.LocalContext
import androidx. navigation.compose.rememberNavController
import com.pass.hype.data.local.PreferencesManager
import com.pass.hype.navigation.NavGraph
import com. pass.hype. navigation.Screen
import com. pass.hype. presentation.cards.CardViewModel
import com.pass.hype.presentation.passwords.PasswordViewModel
import com.pass.hype.ui.theme.HypepassTheme

@Composable
fun HypePassApp(
    window: Window?,
    passwordViewModel:  PasswordViewModel,
    cardViewModel: CardViewModel
) {
    HypepassTheme {
        val context = LocalContext.current
        val preferencesManager = remember { PreferencesManager(context) }

        val navController = rememberNavController()

        // Secure window flag
        SecureWindowEffect(window)

        // Navigation
        NavGraph(
            navController = navController,
            startDestination = if (! preferencesManager. isUserNew) Screen.BioScreen. route else Screen.OnBoarding.route,
            passwordViewModel = passwordViewModel,
            cardViewModel = cardViewModel,
            isBoarding = true,
            pinLength = preferencesManager.pinLength,
            storedPin = preferencesManager. storedPin,
            isFingerprintEnabled = preferencesManager.isFingerprintEnabled,
            onOnBoardingClicked = {
                navController. popBackStack()
                navController.navigate(Screen.PinScreen.route)
            }
        )
    }
}

@Composable
private fun SecureWindowEffect(window: Window?) {
    DisposableEffect(Unit) {
        window?. setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams. FLAG_SECURE
        )
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}