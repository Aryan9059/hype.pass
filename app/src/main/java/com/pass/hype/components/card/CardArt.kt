package com.pass.hype.components.card

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import kotlin.random.Random

private const val GRAIN_SIZE = 128

/** A tile of faint light and dark speckles, made once. Seeded, so it looks the same every time. */
private val grainBrush: ShaderBrush by lazy {
    val random = Random(7)
    val pixels = IntArray(GRAIN_SIZE * GRAIN_SIZE) {
        val shade = if (random.nextBoolean()) 0xFFFFFF else 0x000000
        (random.nextInt(34) shl 24) or shade
    }
    val bitmap = android.graphics.Bitmap.createBitmap(
        pixels, GRAIN_SIZE, GRAIN_SIZE, android.graphics.Bitmap.Config.ARGB_8888
    )
    ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

/** The card's saved colour, deepened if it is too light for white text. */
internal fun cardColor(hex: String): Color {
    val color = runCatching { Color(hex.toColorInt()) }.getOrDefault(Color(0xFF2C3E50))
    return if (color.luminance() > 0.3f) lerp(color, Color.Black, 0.25f) else color
}

/** The same colour turned [hue] degrees round the wheel, its brightness scaled by [brightness]. */
private fun Color.shifted(hue: Float, brightness: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return Color.hsv(
        hue = (hsv[0] + hue + 360f) % 360f,
        saturation = hsv[1],
        value = (hsv[2] * brightness).coerceIn(0f, 1f),
    )
}

/**
 * The card's background: a mesh gradient grown from [base] (soft pools of neighbouring hues),
 * fine concentric rings, a diagonal sheen and film grain.
 */
internal fun Modifier.cardArt(base: Color): Modifier = drawWithCache {
    val w = size.width
    val h = size.height

    fun pool(color: Color, x: Float, y: Float, radius: Float) = Brush.radialGradient(
        colors = listOf(color, color.copy(alpha = 0f)),
        center = Offset(w * x, h * y),
        radius = w * radius,
    )
    val mesh = listOf(
        pool(base.shifted(32f, 1.7f).copy(alpha = 0.85f), 0.05f, 0f, 0.75f),
        pool(base.shifted(-42f, 1.5f).copy(alpha = 0.8f), 1f, 0.15f, 0.7f),
        pool(base.shifted(18f, 0.45f).copy(alpha = 0.9f), 0.75f, 1.1f, 0.75f),
        pool(base.shifted(70f, 1.25f).copy(alpha = 0.55f), 0.05f, 1.05f, 0.6f),
    )
    val sheen = Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.10f),
        0.45f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.18f),
        start = Offset.Zero,
        end = Offset(w, h),
    )
    val ring = Stroke(width = 1.dp.toPx())
    val gap = 13.dp.toPx()

    onDrawBehind {
        drawRect(base)
        mesh.forEach { drawRect(it) }
        // Two families of rings that cross, like the fine line work on a bank card.
        for (i in 3..18) {
            drawCircle(Color.White.copy(alpha = 0.07f), radius = i * gap, center = Offset(w * 0.95f, h * 1.1f), style = ring)
        }
        for (i in 3..11) {
            drawCircle(Color.White.copy(alpha = 0.04f), radius = i * gap, center = Offset(w * 0.55f, -h * 0.35f), style = ring)
        }
        drawRect(sheen)
        drawRect(grainBrush)
    }
}
