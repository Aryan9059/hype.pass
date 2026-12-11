package com.pass.hype.navigation

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.pass.hype.components.kit.HypeMotion
import com.pass.hype.data.local.PreferencesManager
import com.pass.hype.data.room.model.Passwords
import com.pass.hype.presentation.biometric.BiometricScreen
import com.pass.hype.presentation.boarding.OnBoardPinScreen
import com.pass.hype.presentation.boarding.OnBoarding
import com.pass.hype.presentation.cards.CardViewModel
import com.pass.hype.presentation.home.HomeScreen
import com.pass.hype.presentation.passwords.AddPasswordScreen
import com.pass.hype.presentation.passwords.PasswordViewModel
import com.pass.hype.presentation.settings.ChangePinScreen
import com.pass.hype.presentation.settings.ConfirmPinScreen
import com.pass.hype.presentation.settings.LookAndFeelScreen
import com.pass.hype.presentation.settings.SettingsScreen
import com.pass.hype.presentation.settings.TrashScreen
import com.pass.hype.presentation.settings.backup.BackupScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String,
    passwordViewModel: PasswordViewModel,
    cardViewModel: CardViewModel,
    isBoarding: Boolean,
    pinLength: Int,
    storedPin: String,
    isFingerprintEnabled: Boolean,
    onOnBoardingClicked: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        // Defaults: top-level routes cross-fade.
        enterTransition = HypeMotion.fadeEnter,
        exitTransition = HypeMotion.fadeExit,
        popEnterTransition = HypeMotion.fadeEnter,
        popExitTransition = HypeMotion.fadeExit,
    ) {
        composable(Screen.PinScreen.route) { OnBoardPinScreen(navController) }

        composable(Screen.OnBoarding.route) {
            OnBoarding(onClicked = onOnBoardingClicked, isBoarding = isBoarding)
        }

        composable(
            route = Screen.MainScreen.route,
            // Home stays put underneath: pages fade over it and off it again.
            exitTransition = HypeMotion.stayExit,
            popEnterTransition = HypeMotion.stayEnter,
        ) {
            HomeScreen(
                navController = navController,
                passwordViewModel = passwordViewModel,
                cardViewModel = cardViewModel
            )
        }

        // Editors rise over home.
        composable(
            route = Screen.AddPassword.route,
            enterTransition = HypeMotion.rootEnter,
            popExitTransition = HypeMotion.rootExit,
        ) {
            AddPasswordScreen(
                existingPassword = null,
                onSave = { password ->
                    passwordViewModel.addPassword(password)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EditPassword.route,
            arguments = listOf(navArgument("passwordId") { type = NavType.IntType }),
            enterTransition = HypeMotion.rootEnter,
            popExitTransition = HypeMotion.rootExit,
        ) { backStackEntry ->
            val passwordId = backStackEntry.arguments?.getInt("passwordId") ?: return@composable
            var password by remember { mutableStateOf<Passwords?>(null) }
            LaunchedEffect(passwordId) { password = passwordViewModel.getPasswordById(passwordId) }
            val passwordFromList = passwordViewModel.passwordsList.value.find { it.passwordId == passwordId }
            val finalPassword = password ?: passwordFromList

            if (finalPassword != null) {
                AddPasswordScreen(
                    existingPassword = finalPassword,
                    onSave = { updatedPassword ->
                        passwordViewModel.updatePassword(updatedPassword)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Screen.BioScreen.route) {
            BiometricScreen(
                length = pinLength,
                correctPin = storedPin,
                isFingerprintEnabled = isFingerprintEnabled,
                navController = navController
            )
        }

        // Settings rises over home; between settings pages it is a fade-through.
        composable(
            route = Screen.Settings.route,
            enterTransition = HypeMotion.rootEnter,
            exitTransition = HypeMotion.pageExit,
            popEnterTransition = HypeMotion.pageEnter,
            popExitTransition = HypeMotion.rootExit,
        ) {
            val context = LocalContext.current
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenLookAndFeel = { navController.navigate(Screen.LookAndFeel.route) },
                onOpenBackup = {
                    // Backups ask for the PIN first, when there is one.
                    val locked = PreferencesManager(context).storedPin.isNotEmpty()
                    val route = if (locked) Screen.UnlockBackup.route else Screen.Backup.route
                    navController.navigate(route) { launchSingleTop = true }
                },
                onOpenTrash = { navController.navigate(Screen.Trash.route) { launchSingleTop = true } },
                onOpenChangePin = {
                    navController.navigate(Screen.ChangePin.route) { launchSingleTop = true }
                },
            )
        }

        composable(
            route = Screen.UnlockBackup.route,
            enterTransition = HypeMotion.pageEnter,
            exitTransition = HypeMotion.pageExit,
            popExitTransition = HypeMotion.pageExit,
        ) {
            ConfirmPinScreen(
                reason = "Needed to open your backups",
                onConfirmed = {
                    // Replaces this page, so Back from backups returns to settings.
                    navController.navigate(Screen.Backup.route) {
                        popUpTo(Screen.UnlockBackup.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Screen.ChangePin.route,
            enterTransition = HypeMotion.pageEnter,
            popExitTransition = HypeMotion.pageExit,
        ) {
            ChangePinScreen(
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Screen.LookAndFeel.route,
            enterTransition = HypeMotion.pageEnter,
            popExitTransition = HypeMotion.pageExit,
        ) {
            LookAndFeelScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Screen.Trash.route,
            enterTransition = HypeMotion.pageEnter,
            popExitTransition = HypeMotion.pageExit,
        ) {
            TrashScreen(
                passwordViewModel = passwordViewModel,
                cardViewModel = cardViewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Screen.Backup.route,
            enterTransition = HypeMotion.pageEnter,
            popExitTransition = HypeMotion.pageExit,
        ) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
    }
}
