package com.pass.hype.presentation.settings

import com.pass.hype.ui.icons.HypeIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import kotlin.math.roundToInt
import com.materialkolor.PaletteStyle
import com.pass.hype.components.kit.HypeChoice
import com.pass.hype.components.kit.HypeChoiceSheet
import com.pass.hype.components.kit.HypeCollapsingPage
import com.pass.hype.components.kit.HypeConnectedButtons
import com.pass.hype.components.kit.HypeOpenRow
import com.pass.hype.components.kit.HypeSectionDivider
import com.pass.hype.components.kit.HypeSwitchItem
import com.pass.hype.data.local.ThemeMode
import com.pass.hype.data.local.ThemePreferences
import com.pass.hype.data.local.ThemeSettings
import com.pass.hype.ui.theme.AppFont
import com.pass.hype.ui.theme.GroupPosition
import com.pass.hype.ui.theme.PasswordFont
import com.pass.hype.ui.theme.supportsMaterialYou

private val SeedPresets = listOf(
    ThemeSettings.DEFAULT_SEED,
    0xFF6750A4.toInt(), 0xFF3F51B5.toInt(), 0xFF1E88E5.toInt(), 0xFF00897B.toInt(),
    0xFF43A047.toInt(), 0xFF7CB342.toInt(), 0xFFF9A825.toInt(), 0xFFFB8C00.toInt(),
    0xFFE53935.toInt(), 0xFFD81B60.toInt(), 0xFF8E24AA.toInt(), 0xFF6D4C41.toInt(),
)

private fun PaletteStyle.label(): String = when (this) {
    PaletteStyle.TonalSpot -> "Tonal spot"
    PaletteStyle.FruitSalad -> "Fruit salad"
    else -> name
}

/** Theme mode, AMOLED, Material You, seed colour, palette style and font. Changes apply live. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookAndFeelScreen(onBack: () -> Unit) {
    val prefs = ThemePreferences.get(LocalContext.current)
    val settings by prefs.settings.collectAsState()
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val useMaterialYou = settings.materialYou && supportsMaterialYou

    HypeCollapsingPage(
        title = "Look & feel",
        onNavigate = onBack,
        preview = { topInset -> ThemePreview(topInset) },
        // The preview follows the theme, so white wouldn't read on a light one.
        previewTitleColor = MaterialTheme.colorScheme.onSurface,
    ) {
        HypeConnectedButtons(
            options = ThemeMode.entries,
            selected = settings.mode,
            onSelect = { mode -> prefs.update { it.copy(mode = mode) } },
            label = {
                when (it) {
                    ThemeMode.SYSTEM -> "System"
                    ThemeMode.LIGHT -> "Light"
                    ThemeMode.DARK -> "Dark"
                }
            },
            icon = {
                when (it) {
                    ThemeMode.SYSTEM -> HypeIcons.PhoneAndroid
                    ThemeMode.LIGHT -> HypeIcons.LightMode
                    ThemeMode.DARK -> HypeIcons.DarkMode
                }
            },
            modifier = Modifier.padding(vertical = 12.dp),
        )
        HypeSwitchItem(
            headline = "Pure black",
            supporting = "AMOLED black backgrounds in dark theme",
            checked = settings.amoled,
            onCheckedChange = { on -> prefs.update { it.copy(amoled = on) } },
            position = GroupPosition.Single,
        )

        HypeSectionDivider()
        if (supportsMaterialYou) {
            HypeSwitchItem(
                headline = "Material You",
                supporting = "Use colours from your wallpaper",
                checked = settings.materialYou,
                onCheckedChange = { on -> prefs.update { it.copy(materialYou = on) } },
                position = GroupPosition.Single,
            )
        }
        AnimatedVisibility(visible = !useMaterialYou) {
            Column {
                HypeOpenRow(
                    title = "Palette style",
                    value = settings.paletteStyle.label(),
                    onClick = { sheet = "palette" },
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SeedPresets.forEach { seed ->
                        SeedSwatch(
                            color = Color(seed),
                            selected = settings.seedColor == seed,
                            onClick = { prefs.update { it.copy(seedColor = seed) } },
                        )
                    }
                }
            }
        }
        HypeOpenRow(
            title = "Font",
            value = settings.font.label,
            onClick = { sheet = "font" },
        )
    }

    when (sheet) {
        "palette" -> HypeChoiceSheet(
            title = "Palette style",
            options = PaletteStyle.entries.map { HypeChoice(it, it.label()) },
            selected = settings.paletteStyle,
            onSelect = { style -> prefs.update { it.copy(paletteStyle = style) } },
            onDismissRequest = { sheet = null },
        )
        "font" -> HypeChoiceSheet(
            title = "Font",
            options = AppFont.entries.map {
                HypeChoice(it, it.label, labelStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = it.family))
            },
            selected = settings.font,
            onSelect = { font -> prefs.update { it.copy(font = font) } },
            onDismissRequest = { sheet = null },
        )
    }
}

/** A small mock-up of the app in the current colours, filling the header's preview. */
@Composable
private fun ThemePreview(topInset: () -> Float) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            // Keeps clear of the title row as the preview slides up behind it.
            .layout { measurable, constraints ->
                val inset = topInset().roundToInt()
                val placeable = measurable.measure(constraints.offset(vertical = -inset))
                layout(placeable.width, placeable.height + inset) { placeable.place(0, inset) }
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("hype.pass", style = MaterialTheme.typography.headlineSmall.merge(TextStyle(fontFamily = PasswordFont)))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(c.primary, c.secondary, c.tertiary, c.primaryContainer).forEach {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(it))
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surfaceContainerHigh)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    "The quick brown fox jumps over the lazy dog",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SeedSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val corner by animateDpAsState(
        if (selected) 14.dp else 24.dp,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "swatch corner",
    )
    val border by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "swatch border",
    )
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(corner))
            .border(3.dp, border, RoundedCornerShape(corner))
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(HypeIcons.Check, contentDescription = "Selected", tint = Color.White)
    }
}
