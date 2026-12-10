package com.pass.hype.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.pass.hype.R

/** The brand / monospace-style font: the "hype.pass" wordmark and password text. */
val PasswordFont = FontFamily(Font(R.font.password))

val berlinFontFamily = FontFamily(Font(R.font.heading))

private val LatoFontFamily = FontFamily(
    Font(R.font.lato_thin, FontWeight.Thin),
    Font(R.font.lato_thin_italic, FontWeight.Thin, FontStyle.Italic),
    Font(R.font.lato_light, FontWeight.Light),
    Font(R.font.lato_light_italic, FontWeight.Light, FontStyle.Italic),
    Font(R.font.lato_regular, FontWeight.Normal),
    Font(R.font.lato_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.lato_bold, FontWeight.Bold),
    Font(R.font.lato_bold_italic, FontWeight.Bold, FontStyle.Italic),
    Font(R.font.lato_black, FontWeight.Black),
    Font(R.font.lato_black_italic, FontWeight.Black, FontStyle.Italic),
)

/** Fonts the user can pick in Look & Feel. All are bundled already, so no extra download or size. */
enum class AppFont(val label: String, val family: FontFamily) {
    SYSTEM("System default", FontFamily.Default),
    LATO("Lato", LatoFontFamily),
    BERLIN("Berlin", berlinFontFamily),
    SERIF("Serif", FontFamily.Serif),
    MONO("Monospace", FontFamily.Monospace),
}

/** The default M3 type scale with [fontFamily] on every style. */
fun provideTypography(fontFamily: FontFamily): Typography {
    val d = Typography()
    fun TextStyle.f() = copy(fontFamily = fontFamily)
    return Typography(
        displayLarge = d.displayLarge.f(),
        displayMedium = d.displayMedium.f(),
        displaySmall = d.displaySmall.f(),
        headlineLarge = d.headlineLarge.f(),
        headlineMedium = d.headlineMedium.f(),
        headlineSmall = d.headlineSmall.f(),
        titleLarge = d.titleLarge.f(),
        titleMedium = d.titleMedium.f(),
        titleSmall = d.titleSmall.f(),
        bodyLarge = d.bodyLarge.f(),
        bodyMedium = d.bodyMedium.f(),
        bodySmall = d.bodySmall.f(),
        labelLarge = d.labelLarge.f(),
        labelMedium = d.labelMedium.f(),
        labelSmall = d.labelSmall.f(),
    )
}
