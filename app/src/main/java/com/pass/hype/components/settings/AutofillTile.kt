package com.pass.hype.components.settings

import com.pass.hype.components.kit.HypeOpenRow

import android.content. Context
import android. content.Intent
import android.os.Build
import android.provider.Settings
import android.view.autofill.AutofillManager
import androidx. compose.foundation.layout.Column
import androidx.compose.foundation.layout. Row
import androidx. compose.foundation.layout.Spacer
import androidx.compose. foundation.layout.fillMaxWidth
import androidx.compose.foundation. layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose. foundation.layout.width
import androidx.compose.foundation.shape. RoundedCornerShape
import androidx. compose.material3.Card
import androidx. compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx. compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime. mutableStateOf
import androidx.compose. runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui. Alignment
import androidx.compose.ui. Modifier
import androidx.compose.ui. platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx. compose.ui.res.painterResource
import androidx.compose. ui.text.font.FontWeight
import androidx.compose.ui.unit. dp
import androidx. lifecycle.Lifecycle
import androidx.lifecycle. LifecycleEventObserver
import com.pass.hype.R

@Composable
fun AutofillSettingsTile(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isAutofillEnabled by remember { mutableStateOf(false) }

    // Check autofill status on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event. ON_RESUME) {
                isAutofillEnabled = isAutofillServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        // Initial check
        isAutofillEnabled = isAutofillServiceEnabled(context)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    HypeOpenRow(
        title = "Autofill service",
        summary = if (isAutofillEnabled) "hype.pass is your autofill provider" else "Tap to enable autofill",
        value = if (isAutofillEnabled) "On" else "Off",
        modifier = modifier,
        onClick = { openAutofillSettings(context, isAutofillEnabled) },
    )
}

private fun isAutofillServiceEnabled(context:  Context): Boolean {
    if (Build.VERSION. SDK_INT < Build.VERSION_CODES.O) {
        return false
    }

    val autofillManager = context.getSystemService(AutofillManager::class.java)
    return autofillManager?. hasEnabledAutofillServices() == true
}

private fun openAutofillSettings(context: Context, isEnabled: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        // Asked to set the service that's already set, the system closes without showing
        // anything. Naming no real package makes it open the list instead.
        val target = if (isEnabled) "none" else context.packageName
        val intent = Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
            data = android.net.Uri.parse("package:$target")
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback to general autofill settings
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (e: Exception) {
                // Ignore if settings can't be opened
            }
        }
    }
}
