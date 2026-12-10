package com.pass.hype.components.kit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val FILL_MS = 140
private const val TICK_DRAW_MS = 220
private const val TICK_ERASE_MS = 120

/**
 * Phi Launcher's checkbox: a rounded square with an outline when off; when on it fills with the
 * primary colour, gives a small bounce, and the tick draws itself (and erases when turned off).
 * Display only: the row around it handles the tap and semantics.
 */
@Composable
fun HypeCheckbox(checked: Boolean, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val c = MaterialTheme.colorScheme
    val shape = remember(size) { RoundedCornerShape(size * 0.28f) }
    val fill by animateColorAsState(if (checked) c.primary else Color.Transparent, tween(FILL_MS), label = "checkFill")
    val border by animateColorAsState(
        if (checked) c.primary else c.outlineVariant, tween(FILL_MS), label = "checkBorder",
    )
    val drawn = remember { Animatable(if (checked) 1f else 0f) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked == (drawn.targetValue == 1f) && drawn.value == drawn.targetValue) return@LaunchedEffect
        if (checked) {
            launch {
                scale.snapTo(0.85f)
                scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
            drawn.animateTo(1f, tween(TICK_DRAW_MS, delayMillis = FILL_MS / 2, easing = FastOutSlowInEasing))
        } else {
            drawn.animateTo(0f, tween(TICK_ERASE_MS))
        }
    }
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .background(fill, shape)
            .border(1.5.dp, border, shape),
        contentAlignment = Alignment.Center,
    ) {
        val tint = c.onPrimary
        val path = remember { Path() }
        val part = remember { Path() }
        val measure = remember { PathMeasure() }
        Canvas(Modifier.size(size * 0.62f)) {
            if (drawn.value <= 0f) return@Canvas
            val w = this.size.width
            val h = this.size.height
            path.reset()
            // The tick: a short stroke down, then a long one up to the right.
            path.moveTo(w * 0.10f, h * 0.52f)
            path.lineTo(w * 0.40f, h * 0.82f)
            path.lineTo(w * 0.92f, h * 0.20f)
            measure.setPath(path, false)
            part.reset()
            measure.getSegment(0f, measure.length * drawn.value, part, true)
            drawPath(part, color = tint, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
