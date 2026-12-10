package com.pass.hype.components.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.pass.hype.ui.icons.HypeIcons
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlin.math.roundToInt

/*
 * Phi Launcher's settings page header (itself modelled on Niagara's):
 * - the title sits large, bold and centred in the upper part of the page;
 * - scrolling up moves it to the top and shrinks it to regular weight; a rounded pill appears
 *   around it and widens from hugging the text to the full width, then pins;
 * - when a scroll stops midway the header settles fully open or fully collapsed;
 * - at either end the page bounces.
 */

private val PageGutter = 12.dp

// All below the status bar.
private val PillTop = 12.dp
private val PillHeight = 56.dp
private val PillBottom = 12.dp
private val PillHugPadding = 28.dp
private val PillInset = 6.dp
private val ButtonSize = 44.dp

/** Expanded: the title's centre, and from there to where the content starts. */
private val TitleCenter = 168.dp
private val ContentFromTitle = 64.dp

/** With a search bar the title sits higher and the bar goes under it. */
private val TitleCenterWithSearch = 120.dp
private val SearchTopFromTitle = 40.dp
private val SearchHeight = 56.dp
private val SearchBottom = 16.dp

/** Collapsed, the search bar is a round button this size, this far inside the pill's end. */
private val SearchButton = 48.dp
private val SearchButtonInset = 4.dp

/** With a preview: the title's centre and the top of the preview's card under it. */
private val PreviewTitleCenter = 120.dp
private val PreviewCardTop = 160.dp

/** The card's corners and the space under it; its shape expanded, and how much of it stays under the title row once collapsed. */
private val PreviewCardCorner = 24.dp
private val PreviewCardBottom = 12.dp
private val PreviewContentGap = 4.dp
private val PreviewCollapsedHeight = 170.dp
private const val PREVIEW_ASPECT = 1.586f // an ID-1 card

/** The title shrinks to this size (sp) in the pill. */
private const val COLLAPSED_TITLE_SP = 18f

/** The pill fades in over this first part of the collapse. */
private const val PILL_FADE_END = 0.06f

/** The title goes from bold to regular over this first part of the collapse. */
private const val WEIGHT_SWAP_END = 0.3f

private val PageRippleAlpha = RippleAlpha(
    draggedAlpha = 0.16f,
    focusedAlpha = 0.12f,
    hoveredAlpha = 0.08f,
    pressedAlpha = 0.16f,
)

private enum class HeaderSlot { Pill, TitleBold, TitleRegular, Search, Backdrop }

/**
 * A page with the large collapsing header.
 *
 * @param navigation the round button at the top start: Back, Close or none.
 * @param actions drawn at the top end, level with that button.
 * @param bottomBar pinned under the page (e.g. Save).
 * @param preview a live preview as the header: it fills a card under the title that, on scrolling,
 * spreads to the edges and up behind the title, and stays pinned there. `topInset` is how much of
 * its top (in px, read it in layout) the title row is covering.
 * @param previewTitleColor the title's colour once the preview is behind it.
 */
@Composable
fun HypeCollapsingPage(
    title: String,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier,
    navigation: TopBarNav = TopBarNav.Back,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = PageGutter,
    verticalSpacing: Dp = 0.dp,
    preview: (@Composable (topInset: () -> Float) -> Unit)? = null,
    previewTitleColor: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The header never rests half-collapsed.
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snapConnection = rememberHardSnapConnection(scrollBehavior)
    val overscroll = rememberHypeBounceOverscroll()
    val scrollState = rememberScrollState()
    val colors = MaterialTheme.colorScheme
    // The content runs this far up under the header (its collapsed height) and fades out there.
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    // A preview stays pinned and opaque, so nothing runs under it.
    val underlap = if (preview != null) 0.dp
    else with(density) { statusBarTop.toDp() } + PillTop + PillHeight + PillBottom

    CompositionLocalProvider(
        LocalRippleConfiguration provides RippleConfiguration(color = colors.onSurface, rippleAlpha = PageRippleAlpha),
        LocalContentColor provides colors.onSurface,
    ) {
        Column(
            modifier
                .fillMaxSize()
                .background(colors.surface)
        ) {
            Box(Modifier.weight(1f)) {
                Layout(
                    content = {
                        CollapsingHeader(
                            title = title,
                            state = scrollBehavior.state,
                            hasNavigation = navigation != TopBarNav.None,
                            preview = preview,
                            previewTitleColor = previewTitleColor,
                            modifier = Modifier
                                // Pulled down at the top, the header moves with the page.
                                .graphicsLayer { translationY = overscroll.translation.coerceAtLeast(0f) }
                                .then(
                                    if (preview != null) Modifier else Modifier.background(
                                        Brush.verticalGradient(
                                            0f to colors.surface,
                                            0.5f to colors.surface.copy(alpha = 0.8f),
                                            0.8f to colors.surface.copy(alpha = 0.5f),
                                            1f to colors.surface.copy(alpha = 0f),
                                        )
                                    )
                                )
                                // A drag on the header scrolls the page too.
                                .scrollable(
                                    state = scrollState,
                                    orientation = Orientation.Vertical,
                                    overscrollEffect = overscroll,
                                    reverseDirection = true,
                                ),
                        )
                        Column(
                            Modifier
                                // Clip first, so a bounce up never draws rows over the header.
                                .clipToBounds()
                                .graphicsLayer { translationY = overscroll.translation }
                                .verticalScroll(scrollState, overscrollEffect = overscroll)
                                .padding(horizontal = horizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                        ) {
                            // Keeps the first item below the header at rest.
                            Spacer(Modifier.height((underlap - verticalSpacing).coerceAtLeast(0.dp)))
                            content()
                            Spacer(Modifier.height(16.dp))
                            if (bottomBar == null) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .nestedScroll(snapConnection),
                ) { measurables, constraints ->
                    val header = measurables[0].measure(constraints.copy(minHeight = 0))
                    val bodyTop = (header.height - underlap.roundToPx()).coerceAtLeast(0)
                    val body = measurables[1].measure(
                        Constraints.fixed(constraints.maxWidth, (constraints.maxHeight - bodyTop).coerceAtLeast(0))
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        body.place(0, bodyTop)
                        header.place(0, 0)
                    }
                }

                if (navigation != TopBarNav.None) {
                    HeaderRow(Modifier.align(Alignment.TopStart).padding(start = PageGutter + PillInset)) {
                        HeaderButton(navigation, onNavigate)
                    }
                }
                HeaderRow(Modifier.align(Alignment.TopEnd).padding(end = PageGutter + PillInset)) {
                    Row(content = actions)
                }
            }

            if (bottomBar != null) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
                    Box(Modifier.padding(PageGutter)) { bottomBar() }
                }
            }
        }
    }
}

/**
 * The same header over content that scrolls itself (home's lists). [content] fills the page and
 * must leave [topPadding][Dp] above its first item, so it starts below the header and fades out
 * under it as it scrolls.
 */
@Composable
fun HypeCollapsingScaffold(
    title: String,
    startButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    titleFont: FontFamily? = null,
    search: (@Composable (progress: () -> Float) -> Unit)? = null,
    /** Applied to the title and the search bar, e.g. to fade them while the page changes. */
    titleMotion: GraphicsLayerScope.() -> Unit = {},
    content: @Composable (topPadding: Dp) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snapConnection = rememberHardSnapConnection(scrollBehavior)
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    val underlap = with(density) { statusBarTop.toDp() } + PillTop + PillHeight + PillBottom

    // Another title means another list, which starts at its top: so does the header.
    LaunchedEffect(title) {
        scrollBehavior.state.heightOffset = 0f
        scrollBehavior.state.contentOffset = 0f
    }

    Box(modifier.fillMaxSize()) {
        Layout(
            content = {
                CollapsingHeader(
                    title = title,
                    state = scrollBehavior.state,
                    hasNavigation = true,
                    titleFont = titleFont,
                    search = search,
                    titleMotion = titleMotion,
                    modifier = Modifier.background(
                        Brush.verticalGradient(
                            0f to colors.surface,
                            0.5f to colors.surface.copy(alpha = 0.8f),
                            0.8f to colors.surface.copy(alpha = 0.5f),
                            1f to colors.surface.copy(alpha = 0f),
                        )
                    ),
                )
                Box(Modifier.clipToBounds()) { content(underlap) }
            },
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .nestedScroll(snapConnection),
        ) { measurables, constraints ->
            val header = measurables[0].measure(constraints.copy(minHeight = 0))
            val bodyTop = (header.height - underlap.roundToPx()).coerceAtLeast(0)
            val body = measurables[1].measure(
                Constraints.fixed(constraints.maxWidth, (constraints.maxHeight - bodyTop).coerceAtLeast(0))
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                body.place(0, bodyTop)
                header.place(0, 0)
            }
        }
        HeaderRow(Modifier.align(Alignment.TopStart).padding(start = PageGutter + PillInset)) {
            startButton()
        }
    }
}

/** A spot level with the collapsed pill. */
@Composable
private fun HeaderRow(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(top = PillTop)
            .height(PillHeight),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Back or Close on a small round card, so it reads on the page and inside the pill alike. */
@Composable
private fun HeaderButton(navigation: TopBarNav, onClick: () -> Unit) {
    val close = navigation == TopBarNav.Close
    HypeHeaderButton(onClick) {
        Icon(
            if (close) HypeIcons.Close else HypeIcons.ArrowBack,
            contentDescription = if (close) "Close" else "Back",
            modifier = Modifier.size(24.dp),
        )
    }
}

/** The header's round button. */
@Composable
fun HypeHeaderButton(onClick: () -> Unit, icon: @Composable () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(ButtonSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) { icon() }
}

/** The moving parts read the collapse only in layout and draw, so scrolling never recomposes them. */
@Composable
private fun CollapsingHeader(
    title: String,
    state: TopAppBarState,
    hasNavigation: Boolean,
    modifier: Modifier,
    titleFont: FontFamily? = null,
    search: (@Composable (progress: () -> Float) -> Unit)? = null,
    preview: (@Composable (topInset: () -> Float) -> Unit)? = null,
    previewTitleColor: Color = Color.White,
    titleMotion: GraphicsLayerScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    // Two copies crossfade, because a weight can't be animated by scaling.
    val base = MaterialTheme.typography.headlineMedium
    val titleBase = if (titleFont != null) base.copy(fontFamily = titleFont) else base
    val boldStyle = titleBase.copy(fontWeight = FontWeight.Bold)
    val regularStyle = titleBase.copy(fontWeight = FontWeight.Normal)
    val collapsedScale = (COLLAPSED_TITLE_SP / regularStyle.fontSize.value).takeIf { it in 0f..1f } ?: 0.65f
    val statusBars = WindowInsets.statusBars
    val density = LocalDensity.current
    // How far the preview's top reaches up behind the status bar and the title row.
    val previewTopInset = {
        state.collapsedFraction *
            (statusBars.getTop(density) + with(density) { (PillTop + PillHeight + PreviewContentGap).toPx() })
    }
    // The title changes colour once the preview has slid behind it.
    val overPreview by remember(state) { derivedStateOf { state.collapsedFraction > 0.5f } }
    val titleColor = if (preview != null && overPreview) previewTitleColor else colors.onSurface

    // A light tick when the header pins at the top.
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state, haptics) {
        snapshotFlow { state.collapsedFraction >= 0.999f }
            .distinctUntilChanged()
            .drop(1)
            .collect { pinned -> if (pinned) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
    }

    Layout(
        modifier = modifier,
        content = {
            if (preview != null) {
                // The preview's card: its corners go square as it spreads to the edges.
                Box(
                    Modifier
                        .layoutId(HeaderSlot.Backdrop)
                        .graphicsLayer {
                            shape = RoundedCornerShape(lerp(PreviewCardCorner.toPx(), 0f, state.collapsedFraction))
                            clip = true
                        }
                        .background(colors.surfaceContainer),
                    propagateMinConstraints = true,
                ) { preview(previewTopInset) }
            }
            Box(
                Modifier
                    .layoutId(HeaderSlot.Pill)
                    .graphicsLayer {
                        // The preview's card takes the pill's place.
                        alpha = if (preview != null) 0f else (state.collapsedFraction / PILL_FADE_END).coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(colors.surfaceContainer),
            )
            Text(
                text = title,
                style = boldStyle,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .layoutId(HeaderSlot.TitleBold)
                    .graphicsLayer(titleMotion)
                    .semantics { heading() }
                    .graphicsLayer {
                        val scale = lerp(1f, collapsedScale, state.collapsedFraction)
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - (state.collapsedFraction / WEIGHT_SWAP_END).coerceIn(0f, 1f)
                    },
            )
            Text(
                text = title,
                style = regularStyle,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .layoutId(HeaderSlot.TitleRegular)
                    .graphicsLayer(titleMotion)
                    .clearAndSetSemantics { }
                    .graphicsLayer {
                        val scale = lerp(1f, collapsedScale, state.collapsedFraction)
                        scaleX = scale
                        scaleY = scale
                        alpha = (state.collapsedFraction / WEIGHT_SWAP_END).coerceIn(0f, 1f)
                    },
            )
            if (search != null) {
                Box(
                    Modifier.layoutId(HeaderSlot.Search).graphicsLayer(titleMotion),
                    propagateMinConstraints = true,
                ) {
                    search { state.collapsedFraction }
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val top = statusBars.getTop(this)
        val gutter = PageGutter.toPx()
        val pillH = PillHeight.roundToPx()

        val hasSearch = search != null
        val hasPreview = preview != null
        val titleCenterExpanded = top + when {
            hasPreview -> PreviewTitleCenter
            hasSearch -> TitleCenterWithSearch
            else -> TitleCenter
        }.toPx()
        val belowTitle = if (hasSearch) SearchTopFromTitle + SearchHeight + SearchBottom else ContentFromTitle
        // With a preview: the card sits under the title, and collapsed it reaches the top of the screen.
        val cardTopExpanded = top + PreviewCardTop.toPx()
        val cardBottomExpanded = cardTopExpanded + (width - 2 * gutter) / PREVIEW_ASPECT
        val cardBottomCollapsed = top + (PillTop + PillHeight + PreviewContentGap + PreviewCollapsedHeight).toPx()
        val expanded = if (hasPreview) (cardBottomExpanded + PreviewCardBottom.toPx()).roundToInt()
        else (titleCenterExpanded + belowTitle.toPx()).roundToInt()
        val collapsed = if (hasPreview) cardBottomCollapsed.roundToInt()
        else top + (PillTop + PillHeight + PillBottom).roundToPx()
        val limit = (collapsed - expanded).toFloat()
        // As Material's own top app bars do: the bar tells the scroll state how far it can go.
        if (state.heightOffsetLimit != limit) state.heightOffsetLimit = limit
        val f = state.collapsedFraction
        val height = (expanded + state.heightOffset).roundToInt().coerceIn(collapsed, expanded)

        val pillFullWidth = (width - 2 * gutter).coerceAtLeast(0f)
        val hugPad = PillHugPadding.toPx()
        // The collapsed title keeps clear of the buttons at the pill's ends.
        val buttonRoom = maxOf(
            if (hasNavigation) (PillInset + ButtonSize).toPx() else 0f,
            if (hasSearch) (SearchButtonInset + SearchButton).toPx() else 0f,
        )
        val titleMax = minOf(pillFullWidth - 2 * hugPad, (pillFullWidth - 2 * (buttonRoom + 8.dp.toPx())) / collapsedScale)
            .roundToInt().coerceAtLeast(0)

        val bold = measurables.first { it.layoutId == HeaderSlot.TitleBold }
            .measure(Constraints(maxWidth = titleMax))
        // A little room over the bold width, so rounding never ellipsizes the regular copy.
        val regular = measurables.first { it.layoutId == HeaderSlot.TitleRegular }
            .measure(Constraints(maxWidth = (bold.width + 8.dp.roundToPx()).coerceAtMost(width)))

        val shownTitleWidth = bold.width * lerp(1f, collapsedScale, f)
        val pillWidth = lerp((shownTitleWidth + 2 * hugPad).coerceAtMost(pillFullWidth), pillFullWidth, f)
            .roundToInt()
        val pill = measurables.first { it.layoutId == HeaderSlot.Pill }
            .measure(Constraints.fixed(pillWidth, pillH))

        val centerY = lerp(titleCenterExpanded, top + PillTop.toPx() + pillH / 2f, f)
        val centerX = width / 2f

        // The search bar shrinks from the full width to a round button at the pill's end.
        val button = SearchButton.toPx()
        val searchBar = measurables.firstOrNull { it.layoutId == HeaderSlot.Search }?.measure(
            Constraints.fixed(
                lerp(width - 2 * gutter, button, f).roundToInt().coerceAtLeast(0),
                lerp(SearchHeight.toPx(), button, f).roundToInt(),
            )
        )
        val searchX = lerp(gutter, width - gutter - SearchButtonInset.toPx() - button, f).roundToInt()
        val searchY = lerp(
            titleCenterExpanded + SearchTopFromTitle.toPx(),
            top + PillTop.toPx() + (pillH - button) / 2f,
            f,
        ).roundToInt()

        // The card grows from inset under the title to the full width, up to the top of the screen.
        val cardLeft = lerp(gutter, 0f, f)
        val cardTop = lerp(cardTopExpanded, 0f, f)
        val cardBottom = lerp(cardBottomExpanded, cardBottomCollapsed, f)
        val backdrop = measurables.firstOrNull { it.layoutId == HeaderSlot.Backdrop }?.measure(
            Constraints.fixed(
                (width - 2 * cardLeft).roundToInt().coerceAtLeast(0),
                (cardBottom - cardTop).roundToInt().coerceAtLeast(0),
            )
        )

        layout(width, height) {
            backdrop?.place(cardLeft.roundToInt(), cardTop.roundToInt())
            pill.place((centerX - pill.width / 2f).roundToInt(), (centerY - pillH / 2f).roundToInt())
            bold.place((centerX - bold.width / 2f).roundToInt(), (centerY - bold.height / 2f).roundToInt())
            regular.place((centerX - regular.width / 2f).roundToInt(), (centerY - regular.height / 2f).roundToInt())
            searchBar?.place(searchX, searchY)
        }
    }
}
