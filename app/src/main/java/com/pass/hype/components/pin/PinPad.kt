package com.pass.hype.components.pin

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pass.hype.R

/** The bottom-left key of a [PinPad] (e.g. fingerprint, or next / done). */
class PinPadAction(val iconRes: Int, val description: String, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * The PIN keypad shared by PIN creation, the lock screen and autofill auth: 3×4 keys that
 * morph from circles to rounded squares while pressed. The bottom-left key is [leftAction]
 * (empty when null); the bottom-right key is backspace.
 */
@Composable
fun PinPad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    leftAction: PinPadAction? = null,
    keySize: androidx.compose.ui.unit.Dp = 80.dp,
) {
    val rows = listOf("123", "456", "789")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { d -> PinKey(keySize, onClick = { onDigit(d) }) { DigitText(d) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (leftAction != null) {
                PinKey(keySize, accent = true, enabled = leftAction.enabled, onClick = leftAction.onClick) {
                    Icon(painterResource(leftAction.iconRes), leftAction.description, Modifier.size(30.dp))
                }
            } else {
                Spacer(Modifier.size(keySize))
            }
            PinKey(keySize, onClick = { onDigit('0') }) { DigitText('0') }
            PinKey(keySize, accent = true, onClick = onBackspace) {
                Icon(painterResource(R.drawable.backspace), "Backspace", Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun DigitText(d: Char) {
    Text(d.toString(), style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp))
}

@Composable
private fun PinKey(
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    accent: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = MaterialTheme.motionScheme
    val corner by animateDpAsState(if (pressed) size * 0.28f else size / 2, motion.fastSpatialSpec(), label = "key corner")
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, motion.fastSpatialSpec(), label = "key scale")
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when {
            pressed && accent -> colors.primary
            pressed -> colors.primaryContainer
            accent -> colors.secondaryContainer
            else -> colors.surfaceContainerHigh
        },
        motion.fastEffectsSpec(),
        label = "key colour",
    )
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
            onClick()
        },
        shape = RoundedCornerShape(corner),
        color = container,
        contentColor = if (pressed && accent) colors.onPrimary else colors.onSurface,
        interactionSource = interaction,
        enabled = enabled,
        modifier = Modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

/** One dot per PIN digit; filled dots grow and take the primary colour. */
@Composable
fun PinDots(length: Int, filled: Int, modifier: Modifier = Modifier, isError: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(length) { i ->
            val on = i < filled
            val motion = MaterialTheme.motionScheme
            val size by animateDpAsState(if (on) 16.dp else 12.dp, motion.fastSpatialSpec(), label = "dot size")
            val color by animateColorAsState(
                when {
                    isError -> MaterialTheme.colorScheme.error
                    on -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                motion.fastEffectsSpec(),
                label = "dot colour",
            )
            Box(Modifier.size(size).clip(CircleShape).background(color))
        }
    }
}

/** Shakes sideways each time [trigger] changes to a value above 0 (e.g. a wrong-PIN counter). */
@Composable
fun Modifier.shake(trigger: Int): Modifier {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            offset.animateTo(0f, keyframes {
                durationMillis = 400
                -24f at 50
                24f at 100
                -18f at 150
                18f at 200
                -10f at 250
                10f at 300
                -4f at 350
            })
        }
    }
    return graphicsLayer { translationX = offset.value }
}
