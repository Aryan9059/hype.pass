package com.pass.hype.components.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pass.hype.ui.icons.HypeIcons
import com.pass.hype.ui.theme.GroupPosition

/*
 * Phi Launcher's settings rows: flat on the page, title and summary with no decorative icons,
 * a rounded press highlight, thin inset dividers, and an inset card with an arrow on rows
 * that open something.
 */

private val RowShape = RoundedCornerShape(16.dp)

/** Background of a grouped row. */
@Composable
fun Modifier.groupContainer(color: Color = Color.Transparent): Modifier = background(color)

/** A run of related rows. */
@Composable
fun HypeGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), content = content)
}

/** The small uppercase label over a section. */
@Composable
fun HypeSectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

/** The line between two sections. */
@Composable
fun HypeSectionDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** The line between two rows of a group. */
@Composable
fun HypeDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** A trailing icon from a drawable resource. */
@Composable
fun ListIcon(iconRes: Int, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
}

/** Title and summary, with optional leading and trailing slots. [modifier] carries the click. */
@Composable
private fun RowLayout(
    headline: String,
    modifier: Modifier,
    supporting: String?,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = if (leading != null) 4.dp else 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Only for things that carry information, such as an app's own icon.
        if (leading != null) {
            Box(Modifier.padding(end = 4.dp).size(48.dp), contentAlignment = Alignment.Center) { leading() }
        }
        Column(Modifier.weight(1f).padding(vertical = 14.dp)) {
            Text(headline, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (supporting != null) {
                Text(
                    supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Box(Modifier.padding(start = 12.dp)) { trailing() }
        }
    }
}

/** A row of a list. Pass [containerColor] to make one stand out. */
@Suppress("UNUSED_PARAMETER") // position: every row has the same shape in the flat style
@Composable
fun HypeListItem(
    headline: String,
    position: GroupPosition,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    containerColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    RowLayout(
        headline = headline,
        modifier = modifier
            .clip(RowShape)
            .background(containerColor)
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onClick()
                    }
                } else Modifier
            ),
        supporting = supporting,
        leading = leading,
        trailing = trailing,
    )
}

/** A row that opens a web page: an inset card with a link icon. */
@Composable
fun HypeLinkRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
) {
    HypeListItem(
        headline = title,
        position = GroupPosition.Single,
        modifier = modifier,
        supporting = summary,
        trailing = {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(8.dp)
            ) {
                Icon(
                    HypeIcons.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        onClick = onClick,
    )
}

/** A row that opens a screen or a sheet: an inset card with the current [value] and an arrow. */
@Composable
fun HypeOpenRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    value: String? = null,
) {
    HypeListItem(
        headline = title,
        position = GroupPosition.Single,
        modifier = modifier,
        supporting = summary,
        trailing = { OpenCard(value) },
        onClick = onClick,
    )
}

@Composable
private fun OpenCard(value: String?) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = if (value != null) 14.dp else 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp),
            )
        }
        // Points to the end: this opens something.
        Icon(
            HypeIcons.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp).rotate(-90f),
        )
    }
}

/** A row with a switch; the whole row toggles it. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun HypeSwitchItem(
    headline: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: GroupPosition,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    RowLayout(
        headline = headline,
        modifier = modifier
            .clip(RowShape)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onCheckedChange(it)
            }
            .alpha(if (enabled) 1f else 0.38f),
        supporting = supporting,
        leading = leading,
        trailing = {
            // The row handles the toggle; the switch only shows the state.
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary,
                    checkedBorderColor = colors.primary,
                    uncheckedThumbColor = colors.onSurfaceVariant,
                    uncheckedTrackColor = colors.surfaceContainerHighest,
                    uncheckedBorderColor = colors.onSurfaceVariant,
                ),
            )
        },
    )
}

/** A row with a checkbox, for picking items of a set; the whole row toggles it. */
@Composable
fun HypeCheckboxRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    RowLayout(
        headline = title,
        modifier = modifier
            .clip(RowShape)
            .toggleable(value = checked, role = Role.Checkbox) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onCheckedChange(it)
            },
        supporting = summary,
        leading = null,
        trailing = { HypeCheckbox(checked = checked) },
    )
}
