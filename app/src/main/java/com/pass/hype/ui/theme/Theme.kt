package com.pass.hype.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.rememberDynamicColorScheme
import com.pass.hype.data.local.ThemeMode
import com.pass.hype.data.local.ThemePreferences

/** Material You (wallpaper colours) is only on Android 12+. */
val supportsMaterialYou: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * The app theme: Material 3 Expressive with the expressive motion scheme. Colours come
 * from the wallpaper (Material You) or from the user's seed colour via MaterialKolor;
 * everything is driven by [ThemePreferences], so Look & Feel changes apply live.
 */
@Composable
fun HypepassTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings by ThemePreferences.get(context).settings.collectAsState()

    val isDark = when (settings.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val amoled = isDark && settings.amoled

    val seedScheme = rememberDynamicColorScheme(
        seedColor = Color(settings.seedColor),
        isDark = isDark,
        isAmoled = amoled,
        style = settings.paletteStyle,
    )
    val colorScheme = if (settings.materialYou && supportsMaterialYou) {
        val base = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (amoled) base.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
        ) else base
    } else seedScheme

    val typography = remember(settings.font) { provideTypography(settings.font.family) }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = typography,
        content = content,
    )
}
