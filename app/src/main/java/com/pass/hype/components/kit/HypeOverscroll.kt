package com.pass.hype.components.kit

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** How far a pull can move the page, and how much a fling hitting the edge may throw it. */
private val MaxBounce = 96.dp

/** Pulling past the edge moves the page by this share of the finger, less as it gets further. */
private const val PULL_RESISTANCE = 0.5f

/** A fling that reaches the edge carries this share of its leftover speed into the bounce. */
private const val FLING_CARRY = 0.35f

/** Below this leftover speed (px/s) a fling just stops at the edge. */
private const val MIN_BOUNCE_VELOCITY = 400f

private val BounceSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 300f)

/**
 * The collapsing pages' overscroll: at either end the page itself moves with the finger (with
 * resistance) and springs back, and a fling that reaches the end throws it a little past and
 * back. The page reads [translation] and moves itself, so this draws nothing on its own.
 */
@Stable
class HypeBounceOverscroll internal constructor(
    private val scope: CoroutineScope,
    private val maxPx: Float,
) : OverscrollEffect {

    /** Page offset in px: positive = pulled down past the top, negative = up past the bottom. */
    var translation: Float by mutableFloatStateOf(0f)
        private set

    private var settle: Job? = null

    override val isInProgress: Boolean get() = translation != 0f

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        var dy = delta.y
        var consumedHere = 0f

        // Moving back towards the content first undoes the pull.
        if (translation != 0f && dy != 0f && sign(dy) != sign(translation)) {
            settle?.cancel()
            val next = if (translation > 0f) (translation + dy).coerceAtLeast(0f) else (translation + dy).coerceAtMost(0f)
            consumedHere += next - translation
            dy -= next - translation
            translation = next
        }

        val consumedByScroll = performScroll(Offset(delta.x, dy))
        val left = dy - consumedByScroll.y

        // The list moved while the page was still out (the content grew, e.g. a group opened):
        // the page is not at the edge any more, so let it settle instead of staying offset.
        if (translation != 0f && consumedByScroll.y != 0f && left == 0f) springTo(0f)

        // Only a finger pulls past the edge; flings bounce in applyToFling.
        if (source == NestedScrollSource.UserInput && left != 0f) {
            settle?.cancel()
            val room = 1f - (abs(translation) / maxPx).coerceIn(0f, 1f)
            translation = (translation + left * PULL_RESISTANCE * room).coerceIn(-maxPx, maxPx)
            consumedHere += left
        }
        return Offset(consumedByScroll.x, consumedByScroll.y + consumedHere)
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        if (translation != 0f) {
            // Flung back into the content (or while a bounce is still settling): the page
            // settles and the list still flings. Without this a fling during a bounce was
            // swallowed, and a long list stuck and jittered in one place.
            val intoContent = velocity.y != 0f && sign(velocity.y) != sign(translation)
            if (!intoContent) {
                // Released while pulled: spring home from where the finger left it.
                springTo(velocity.y)
                return
            }
            springTo(0f)
        }
        val left = performFling(velocity)
        if (abs(left.y) > MIN_BOUNCE_VELOCITY) {
            // Starting at 0 with speed, a non-bouncy spring goes out and comes back once.
            springTo((left.y * FLING_CARRY).coerceIn(-maxPx * 30f, maxPx * 30f))
        }
    }

    private fun springTo(initialVelocity: Float) {
        settle?.cancel()
        settle = scope.launch {
            animate(
                initialValue = translation,
                targetValue = 0f,
                initialVelocity = initialVelocity,
                animationSpec = BounceSpring,
            ) { value, _ -> translation = value.coerceIn(-maxPx, maxPx) }
        }
    }
}

@Composable
fun rememberHypeBounceOverscroll(): HypeBounceOverscroll {
    val scope = rememberCoroutineScope()
    val maxPx = with(LocalDensity.current) { MaxBounce.toPx() }
    return remember(scope, maxPx) { HypeBounceOverscroll(scope, maxPx) }
}
