package com.pass.hype.components.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.pass.hype.ui.icons.HypeIcons
import com.pass.hype.ui.theme.GroupPosition
import kotlinx.coroutines.delay

private val ValueCardShape = RoundedCornerShape(12.dp)
private val MenuCardShape = RoundedCornerShape(20.dp)
private val MenuRowShape = RoundedCornerShape(12.dp)

/** Scrim behind the menu at full open. */
private const val MENU_SCRIM_ALPHA = 0.32f

/** Each row fades and slides in this much later than the one above it. */
private const val ROW_STAGGER_MS = 60L
private const val ROW_ENTER_MS = 220

/**
 * Phi Launcher's dropdown row: the title on the start side, the current option in a small card
 * with a down arrow on the end side. Tapping the row pops a menu out of that card.
 */
@Composable
fun <T> HypeDropdownRow(
    title: String,
    selected: T,
    options: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(Rect.Zero) }

    HypeListItem(
        headline = title,
        position = GroupPosition.Single,
        modifier = modifier,
        trailing = {
            ValueCard(
                text = label(selected),
                expanded = open,
                modifier = Modifier.onGloballyPositioned {
                    anchor = Rect(it.positionOnScreen(), it.size.toSize())
                },
            )
            PopupMenu(
                expanded = open,
                onDismissRequest = { open = false },
                anchor = anchor,
                options = options,
                selected = selected,
                label = label,
                onSelect = onSelect,
            )
        },
        onClick = { open = true },
    )
}

/** The header's three-dot button; its menu runs the picked action. [actions] are label to action. */
@Composable
fun HypeOverflowMenu(actions: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(Rect.Zero) }

    Box(Modifier.onGloballyPositioned { anchor = Rect(it.positionOnScreen(), it.size.toSize()) }) {
        HypeHeaderButton(onClick = { open = true }) {
            Icon(HypeIcons.MoreVert, contentDescription = "More options", modifier = Modifier.size(24.dp))
        }
        PopupMenu(
            expanded = open,
            onDismissRequest = { open = false },
            anchor = anchor,
            options = actions,
            selected = null,
            label = { it.first },
            onSelect = { it.second() },
        )
    }
}

/** The current option, with an arrow that flips while the menu is open. */
@Composable
private fun ValueCard(text: String, expanded: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val arrowTurn by animateFloatAsState(if (expanded) 180f else 0f, label = "dropdownArrow")
    Row(
        modifier
            .clip(ValueCardShape)
            .background(colors.surfaceContainerHighest)
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp),
        )
        Icon(
            HypeIcons.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = arrowTurn },
        )
    }
}

/**
 * A card of choices on a light scrim. It scales out of the [anchor]'s end corner (under it, or
 * above when there is no room), its rows stagger in, and it closes with the reverse animation.
 */
@Composable
private fun <T> PopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchor: Rect,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismissRequest)
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    // Kept until the close animation ends.
    if (!state.currentState && !state.targetState) return

    val transition = rememberTransition(state, label = "menu")
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val progress by transition.animateFloat(transitionSpec = { spec }, label = "menuProgress") { open ->
        if (open) 1f else 0f
    }

    Popup(
        popupPositionProvider = WindowOrigin,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true, clippingEnabled = false),
    ) {
        val colors = MaterialTheme.colorScheme
        var popupOrigin by remember { mutableStateOf(Offset.Zero) }
        var above by remember { mutableStateOf(false) }

        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { popupOrigin = it.positionOnScreen() }
                .drawBehind { drawRect(colors.scrim, alpha = MENU_SCRIM_ALPHA * progress.coerceIn(0f, 1f)) }
                // A tap anywhere outside the card closes the menu.
                .pointerInput(Unit) { detectTapGestures(onPress = { dismiss() }) },
        ) {
            Layout(
                content = {
                    Column(
                        Modifier
                            .graphicsLayer {
                                val p = progress.coerceAtLeast(0f)
                                scaleX = 0.6f + 0.4f * p
                                scaleY = 0.6f + 0.4f * p
                                alpha = (p * 3f).coerceAtMost(1f)
                                transformOrigin = TransformOrigin(1f, if (above) 1f else 0f)
                            }
                            .clip(MenuCardShape)
                            .background(colors.surfaceContainer)
                            // Taps inside the card don't reach the scrim.
                            .pointerInput(Unit) { detectTapGestures { } }
                            .widthIn(min = 160.dp, max = 280.dp)
                            .width(IntrinsicSize.Max)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        options.forEachIndexed { index, option ->
                            StaggeredRow(index) {
                                MenuRow(label(option), option == selected) {
                                    onDismissRequest()
                                    if (option != selected) onSelect(option)
                                }
                            }
                        }
                    }
                },
            ) { measurables, constraints ->
                val card = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
                val gap = 6.dp.roundToPx()
                val gutter = 12.dp.roundToPx()
                val local = anchor.translate(-popupOrigin.x, -popupOrigin.y)
                val maxX = (constraints.maxWidth - card.width - gutter).coerceAtLeast(gutter)
                val x = (local.right.toInt() - card.width).coerceIn(gutter, maxX)
                val below = local.bottom.toInt() + gap
                val fitsBelow = below + card.height <= constraints.maxHeight - gutter
                above = !fitsBelow
                val y = if (fitsBelow) below else (local.top.toInt() - gap - card.height).coerceAtLeast(gutter)
                layout(constraints.maxWidth, constraints.maxHeight) { card.place(x, y) }
            }
        }
    }
}

/** A choice: an inset well, highlighted when it is the current one. */
@Composable
private fun MenuRow(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MenuRowShape)
            .background(if (isSelected) colors.secondaryContainer else colors.surfaceContainerHighest)
            .clickable(role = Role.RadioButton) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .semantics { selected = isSelected }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Medium else null,
            color = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Fades and slides a row in after the ones above it. Draw-only, so the card never resizes. */
@Composable
private fun StaggeredRow(index: Int, content: @Composable () -> Unit) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(ROW_STAGGER_MS * index)
        reveal.animateTo(1f, tween(ROW_ENTER_MS))
    }
    Box(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = reveal.value
            translationY = (1f - reveal.value) * size.height / 3f
        },
    ) { content() }
}

/** Puts the popup at the window's origin; the menu places its card itself. */
private object WindowOrigin : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset.Zero
}
