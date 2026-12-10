package com.pass.hype.components.kit

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavBackStackEntry

private typealias Enter = AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
private typealias Exit = AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition

/** NavHost transitions, as in Phi Launcher. */
object HypeMotion {
    private const val FADE_MS = 300

    // Top-level destinations (lock screen, onboarding): cross-fade.
    val fadeEnter: Enter = { fadeIn(tween(FADE_MS)) }
    val fadeExit: Exit = { fadeOut(tween(FADE_MS)) }

    // Between settings pages: a fade-through, the same forwards and back. The old page fades out
    // while shrinking a little, then the new one fades in while growing back to full size.
    private const val OUT_MS = 150
    private const val IN_MS = 250
    private const val SCALE = 0.92f
    private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    val pageExit: Exit = {
        fadeOut(tween(OUT_MS, easing = EmphasizedAccelerate)) +
            scaleOut(tween(OUT_MS, easing = EmphasizedAccelerate), targetScale = SCALE)
    }
    val pageEnter: Enter = {
        fadeIn(tween(IN_MS, delayMillis = OUT_MS, easing = EmphasizedDecelerate)) +
            scaleIn(tween(IN_MS, delayMillis = OUT_MS, easing = EmphasizedDecelerate), initialScale = SCALE)
    }

    // Opening from home: fade in while rising a little, and the reverse on the way back.
    private const val ROOT_MS = 420

    val rootEnter: Enter = { fadeIn(tween(ROOT_MS)) + slideInVertically(tween(ROOT_MS)) { it / 16 } }
    val rootExit: Exit = { fadeOut(tween(ROOT_MS)) + slideOutVertically(tween(ROOT_MS)) { it / 16 } }

    // The page underneath doesn't move.
    val stayEnter: Enter = { EnterTransition.None }
    val stayExit: Exit = { ExitTransition.None }
}
