package com.pass.hype.components.kit

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

/** A release faster than this (px/s) picks the side by its direction, however far the header got. */
private const val FLICK_VELOCITY = 300f

/**
 * Scrolls the header as [behavior] does, but snaps it hard: let go anywhere in between and it
 * goes straight to fully open or fully collapsed, and the page doesn't fling until it has.
 */
@Composable
fun rememberHardSnapConnection(behavior: TopAppBarScrollBehavior): NestedScrollConnection =
    remember(behavior) {
        val scroll = behavior.nestedScrollConnection
        val state = behavior.state

        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                scroll.onPreScroll(available, source)

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                scroll.onPostScroll(consumed, available, source)

            // Released while half way: the whole fling goes into the snap.
            override suspend fun onPreFling(available: Velocity): Velocity =
                if (snap(available.y)) available else Velocity.Zero

            // A fling of the page that ran out while the header was half way.
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                if (snap(available.y)) available else Velocity.Zero

            /** Returns false if the header was already at one end. */
            private suspend fun snap(velocity: Float): Boolean {
                val limit = state.heightOffsetLimit
                val start = state.heightOffset
                if (start > -0.5f || start < limit + 0.5f) return false

                // Negative velocity is the finger moving up, which collapses.
                val collapse = if (abs(velocity) > FLICK_VELOCITY) velocity < 0f else state.collapsedFraction > 0.5f
                animate(
                    initialValue = start,
                    targetValue = if (collapse) limit else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) { value, _ -> state.heightOffset = value }
                return true
            }
        }
    }
