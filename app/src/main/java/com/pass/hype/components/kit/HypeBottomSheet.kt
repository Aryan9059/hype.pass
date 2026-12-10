package com.pass.hype.components.kit

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.pass.hype.ui.icons.HypeIcons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.pass.hype.ui.theme.groupPosition
import com.pass.hype.ui.theme.shape
import kotlinx.coroutines.launch

/**
 * The app's bottom sheet, floating like Phi Launcher's: inset from the sides and bottom with all
 * corners rounded, no drag handle, a back button and a centred [title]. [content] sits in a padded
 * column that animates its size as the content changes. Swipe down, Back or a tap outside close it.
 */
@Composable
fun HypeBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    /** False when [content] scrolls itself (e.g. holds a LazyColumn). */
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val close = rememberSheetCloser(sheetState, onDismissRequest)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        // Set explicitly: derived from a transparent container, the system bar icons come out wrong.
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        TransparentSheetBars()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(12.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())) {
                if (title != null) SheetHeader(title, onBack = { close {} })
                Column(
                    Modifier
                        .fillMaxWidth()
                        .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(start = 16.dp, end = 16.dp, top = if (title == null) 16.dp else 0.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
            }
        }
    }
}

/**
 * The sheet has its own window. Without this the system paints its own colour or contrast scrim
 * behind the navigation bar while a sheet is open.
 */
@Suppress("DEPRECATION")
@Composable
private fun TransparentSheetBars() {
    val view = LocalView.current
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        // Keep the navigation icons as readable as they are on the page.
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
    }
}

/** The back button at the start and the title centred over the whole row. */
@Composable
private fun SheetHeader(title: String, onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(HypeIcons.ArrowBack, contentDescription = "Back")
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 56.dp),
        )
    }
}

/** Animates the sheet away, then runs [then] (e.g. dismiss + act on a choice). */
@Composable
fun rememberSheetCloser(sheetState: SheetState, onDismissRequest: () -> Unit): (then: () -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    return { then ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            then()
            onDismissRequest()
        }
    }
}

@Immutable
data class HypeChoice<T>(val value: T, val label: String, val summary: String? = null, val labelStyle: TextStyle? = null)

/** Pick one value: radio rows in a sheet. Picking closes the sheet, then calls [onSelect]. */
@Composable
fun <T> HypeChoiceSheet(
    title: String,
    options: List<HypeChoice<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val close = rememberSheetCloser(sheetState, onDismissRequest)
    HypeBottomSheet(onDismissRequest, title = title, sheetState = sheetState) {
        HypeGroup(Modifier.selectableGroup()) {
            options.forEachIndexed { i, option ->
                HypeChoiceRow(
                    label = option.label,
                    summary = option.summary,
                    labelStyle = option.labelStyle,
                    selected = option.value == selected,
                    modifier = Modifier.clip(groupPosition(i, options.size).shape()),
                    onClick = { close { onSelect(option.value) } },
                )
            }
        }
    }
}

/** A radio row on the group container colour. */
@Composable
fun HypeChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    labelStyle: TextStyle? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .groupContainer()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = labelStyle ?: MaterialTheme.typography.bodyLarge)
            if (summary != null) {
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        RadioButton(selected = selected, onClick = null)
    }
}
