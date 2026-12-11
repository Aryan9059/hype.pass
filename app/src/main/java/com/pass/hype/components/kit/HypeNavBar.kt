package com.pass.hype.components.kit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

class NavDestination(val label: String, val iconRes: Int)

/** FAB attached to the nav toolbar; its icon / description swap with the tab. [destructive] makes it red. */
class NavFab(val iconRes: Int, val description: String, val destructive: Boolean = false, val onClick: () -> Unit)

/** Material's floating toolbar height. */
private val ToolbarHeight = 64.dp

/**
 * Floating bottom navigation: a pill toolbar of circular toggle buttons; the selected one
 * grows to show its label. Hides on scroll down via [scrollBehavior]. [fab] sits at its end.
 */
@Composable
fun HypeNavBar(
    destinations: List<NavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    fab: NavFab,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        scrollBehavior = scrollBehavior,
        floatingActionButton = {
            val toolbarColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = fab.onClick,
                containerColor = if (fab.destructive) colors.errorContainer else toolbarColors.fabContainerColor,
                contentColor = if (fab.destructive) colors.onErrorContainer else toolbarColors.fabContentColor,
                // As tall as the toolbar beside it; the toolbar would otherwise make it 56dp.
                modifier = Modifier.requiredSize(ToolbarHeight),
            ) {
                AnimatedContent(
                    targetState = fab.iconRes,
                    transitionSpec = {
                        (fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f)) togetherWith
                            (fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f))
                    },
                    label = "fab icon",
                ) { iconRes -> Icon(painterResource(iconRes), contentDescription = fab.description, modifier = Modifier.size(24.dp)) }
            }
        },
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = index == selectedIndex
            ToggleButton(
                checked = selected,
                onCheckedChange = { if (!selected) onSelect(index) },
                shapes = ToggleButtonShapes(CircleShape, CircleShape, CircleShape),
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    checkedContainerColor = colors.primary,
                    checkedContentColor = colors.onPrimary,
                ),
                modifier = Modifier.height(56.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(dest.iconRes), contentDescription = dest.label, modifier = Modifier.size(22.dp))
                    AnimatedVisibility(
                        visible = selected,
                        enter = expandHorizontally(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                        exit = shrinkHorizontally(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                    ) {
                        Row {
                            Spacer(Modifier.width(8.dp))
                            Text(dest.label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
