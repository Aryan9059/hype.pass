package com.pass.hype.components.kit

import com.pass.hype.ui.icons.HypeIcons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class TopBarStyle { CenterAligned, LargeFlexible }
enum class TopBarNav { None, Back, Close }

/**
 * The page header, fading into the page, with Back / Close on a round button.
 * [TopBarStyle.LargeFlexible] for top-level pages, [TopBarStyle.CenterAligned] for small ones.
 */
@Composable
fun HypeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    style: TopBarStyle = TopBarStyle.LargeFlexible,
    navigation: TopBarNav = TopBarNav.None,
    onNavigate: () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val surface = MaterialTheme.colorScheme.surface
    val gradient = Brush.verticalGradient(
        0f to surface,
        0.5f to surface.copy(alpha = 0.8f),
        0.8f to surface.copy(alpha = 0.5f),
        1f to surface.copy(alpha = 0f),
    )
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
    )
    val titleSlot: @Composable () -> Unit = titleContent ?: {
        Text(title, fontWeight = if (style == TopBarStyle.LargeFlexible) FontWeight.Bold else null, maxLines = 1)
    }
    val navSlot: @Composable () -> Unit = {
        when (navigation) {
            TopBarNav.None -> Unit
            TopBarNav.Back -> NavButton(onNavigate) { Icon(HypeIcons.ArrowBack, "Back") }
            TopBarNav.Close -> NavButton(onNavigate) { Icon(HypeIcons.Close, "Close") }
        }
    }
    when (style) {
        TopBarStyle.LargeFlexible -> LargeFlexibleTopAppBar(
            title = titleSlot,
            navigationIcon = navSlot,
            actions = actions,
            colors = colors,
            scrollBehavior = scrollBehavior,
            modifier = modifier.background(gradient),
        )
        TopBarStyle.CenterAligned -> CenterAlignedTopAppBar(
            title = titleSlot,
            navigationIcon = navSlot,
            actions = actions,
            colors = colors,
            scrollBehavior = scrollBehavior,
            modifier = modifier.background(gradient),
        )
    }
}

@Composable
private fun NavButton(onClick: () -> Unit, icon: @Composable () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.padding(horizontal = 8.dp),
    ) { icon() }
}
