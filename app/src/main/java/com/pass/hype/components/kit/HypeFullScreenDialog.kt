package com.pass.hype.components.kit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * A full-screen dialog: a large collapsing title with a close (✕) button, scrolling [content],
 * and an optional [bottomBar] pinned at the bottom (e.g. Save). It slides up and fades in;
 * ✕, system Back and the bar's `close` play the exit animation, then call [onDismissRequest].
 */
@Composable
fun HypeFullScreenDialog(
    title: String,
    onDismissRequest: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable (close: () -> Unit) -> Unit)? = null,
    preview: (@Composable (topInset: () -> Float) -> Unit)? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val dismissed by rememberUpdatedState(onDismissRequest)
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    LaunchedEffect(state.currentState, state.targetState) {
        if (!state.currentState && !state.targetState) dismissed()
    }
    val close: () -> Unit = { state.targetState = false }
    val motion = MaterialTheme.motionScheme

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler(onBack = close)
        AnimatedVisibility(
            visibleState = state,
            enter = slideInVertically(motion.defaultSpatialSpec()) { it / 8 } + fadeIn(motion.defaultEffectsSpec()),
            exit = slideOutVertically(motion.fastSpatialSpec()) { it / 8 } + fadeOut(motion.fastEffectsSpec()),
        ) {
            // Typed here so the compiler knows the pinned bar is composable.
            val pinned: (@Composable () -> Unit)? = if (bottomBar == null) null else {
                @Composable { bottomBar(close) }
            }
            HypeCollapsingPage(
                title = title,
                navigation = TopBarNav.Close,
                onNavigate = close,
                actions = actions,
                bottomBar = pinned,
                preview = preview,
                horizontalPadding = 16.dp,
                verticalSpacing = 12.dp,
            ) { content(close) }
        }
    }
}
