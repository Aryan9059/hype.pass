package com.pass.hype.data.local

import android.content.Context
import androidx.core.content.edit
import com.materialkolor.PaletteStyle
import com.pass.hype.ui.theme.AppFont
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val amoled: Boolean = false,
    val materialYou: Boolean = true,
    val seedColor: Int = DEFAULT_SEED,
    val paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    val font: AppFont = AppFont.SYSTEM,
) {
    companion object {
        const val DEFAULT_SEED = 0xFF63568F.toInt()
    }
}

/**
 * Look & Feel settings. One instance per process, so the main app and the autofill
 * activities theme themselves from the same state and update live.
 */
class ThemePreferences private constructor(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    fun update(transform: (ThemeSettings) -> ThemeSettings) {
        val new = transform(_settings.value)
        prefs.edit {
            putString(KEY_MODE, new.mode.name)
            putBoolean(KEY_AMOLED, new.amoled)
            putBoolean(KEY_MATERIAL_YOU, new.materialYou)
            putInt(KEY_SEED, new.seedColor)
            putString(KEY_PALETTE, new.paletteStyle.name)
            putString(KEY_FONT, new.font.name)
        }
        _settings.value = new
    }

    private fun read(): ThemeSettings {
        val d = ThemeSettings()
        return ThemeSettings(
            mode = enumOr(prefs.getString(KEY_MODE, null), d.mode),
            amoled = prefs.getBoolean(KEY_AMOLED, d.amoled),
            materialYou = prefs.getBoolean(KEY_MATERIAL_YOU, d.materialYou),
            seedColor = prefs.getInt(KEY_SEED, d.seedColor),
            paletteStyle = enumOr(prefs.getString(KEY_PALETTE, null), d.paletteStyle),
            font = enumOr(prefs.getString(KEY_FONT, null), d.font),
        )
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default

    companion object {
        private const val PREFS_NAME = "theme_prefs"
        private const val KEY_MODE = "mode"
        private const val KEY_AMOLED = "amoled"
        private const val KEY_MATERIAL_YOU = "material_you"
        private const val KEY_SEED = "seed"
        private const val KEY_PALETTE = "palette"
        private const val KEY_FONT = "font"

        @Volatile private var instance: ThemePreferences? = null

        fun get(context: Context): ThemePreferences =
            instance ?: synchronized(this) {
                instance ?: ThemePreferences(context.applicationContext).also { instance = it }
            }
    }
}
