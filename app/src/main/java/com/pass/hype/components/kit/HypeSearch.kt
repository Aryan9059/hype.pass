package com.pass.hype.components.kit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.pass.hype.R
import com.pass.hype.ui.icons.HypeIcons

private const val SEARCH_SHARED_KEY = "search_field"

/** Wraps the header's search bar so the open search can grow out of it. */
typealias SearchAnchor = @Composable (bar: @Composable (Modifier) -> Unit) -> Unit

/**
 * Phi Launcher's search: the header's bar (put inside the `anchor` given to [content]) grows into
 * the field of the full-screen [overlay], and shrinks back into it on close.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HypeSearchHost(
    open: Boolean,
    overlay: @Composable (fieldModifier: Modifier) -> Unit,
    content: @Composable (anchor: SearchAnchor) -> Unit,
) {
    SharedTransitionLayout(Modifier.fillMaxSize()) {
        val scope = this
        content { bar ->
            with(scope) {
                AnimatedVisibility(
                    visible = !open,
                    modifier = Modifier.fillMaxSize(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    bar(
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(SEARCH_SHARED_KEY),
                            animatedVisibilityScope = this@AnimatedVisibility,
                            clipInOverlayDuringTransition = OverlayClip(CircleShape),
                        )
                    )
                }
            }
        }

        AnimatedVisibility(visible = open, enter = fadeIn(), exit = fadeOut()) {
            overlay(
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(SEARCH_SHARED_KEY),
                    animatedVisibilityScope = this@AnimatedVisibility,
                    clipInOverlayDuringTransition = OverlayClip(CircleShape),
                )
            )
        }
    }
}

/**
 * The header's search bar: a full-width pill with an icon and [hint] when [progress] is 0, a
 * round search button when it is 1. [progress] is read only in layout and draw.
 */
@Composable
fun HypeSearchBar(
    hint: String,
    onClick: () -> Unit,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    /** A button at the end of the wide bar; it goes away as the bar shrinks to a circle. */
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val showTrailing by remember(progress) { derivedStateOf { progress() < 0.4f } }
    val haptics = LocalHapticFeedback.current
    // The wide well fades out over the second half of the collapse, as the circle fades in.
    fun circleAlpha() = ((progress() - 0.5f) / 0.5f).coerceIn(0f, 1f)

    Box(
        modifier
            .clip(CircleShape)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .semantics { contentDescription = hint },
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 1f - circleAlpha() }
                .background(colors.surfaceContainerHighest, CircleShape),
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(44.dp)
                .graphicsLayer { alpha = circleAlpha() }
                .background(colors.surfaceContainerHighest, CircleShape),
        )
        Layout(
            content = {
                Icon(painterResource(R.drawable.search), null, Modifier.size(24.dp), tint = colors.onSurface)
                Text(
                    hint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.graphicsLayer { alpha = (1f - progress() / 0.4f).coerceIn(0f, 1f) },
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val start = 16.dp.roundToPx()
            val icon = measurables[0].measure(Constraints())
            val textStart = start + icon.width + 12.dp.roundToPx()
            val text = measurables[1].measure(
                Constraints(maxWidth = (constraints.maxWidth - textStart - start).coerceAtLeast(0)),
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                // The icon slides from the start of the pill to the middle of the circle.
                val iconX = lerp(start.toFloat(), (constraints.maxWidth - icon.width) / 2f, progress()).toInt()
                icon.place(iconX, (constraints.maxHeight - icon.height) / 2)
                text.place(textStart, (constraints.maxHeight - text.height) / 2)
            }
        }
        if (trailing != null && showTrailing) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .graphicsLayer { alpha = (1f - progress() / 0.4f).coerceIn(0f, 1f) },
            ) { trailing() }
        }
    }
}

/** A search field that looks like the header's search bar, for use in place (e.g. in a sheet). */
@Composable
fun HypeSearchField(
    hint: String,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerHighest,
            unfocusedContainerColor = colors.surfaceContainerHighest,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = { Text(hint) },
        leadingIcon = {
            Icon(painterResource(R.drawable.search), null, Modifier.size(24.dp), tint = colors.onSurface)
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(HypeIcons.Close, contentDescription = "Clear search")
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
    )
}

/**
 * The open search: the field on top, [filters] and then [results] under it. Back closes it, and
 * scrolling the results puts the keyboard away.
 */
@Composable
fun HypeSearchOverlay(
    fieldModifier: Modifier,
    hint: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    filters: @Composable () -> Unit = {},
    results: LazyListScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler(onBack = onClose)

    val hideKeyboardOnScroll = remember(keyboard) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) keyboard?.hide()
                return Offset.Zero
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = colors.surface) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = fieldModifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .focusRequester(focus),
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerHighest,
                    unfocusedContainerColor = colors.surfaceContainerHighest,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = { Text(hint) },
                leadingIcon = {
                    IconButton(onClick = onClose) {
                        Icon(HypeIcons.ArrowBack, contentDescription = "Back")
                    }
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(HypeIcons.Close, contentDescription = "Clear search")
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            )

            filters()

            val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .nestedScroll(hideKeyboardOnScroll),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = navBar + 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = results,
            )
        }
    }
}
