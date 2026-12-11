package com.pass.hype.presentation.boarding

import com.pass.hype.ui.icons.HypeIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pass.hype.R
import com.pass.hype.components.kit.HypePrimaryButton

/**
 * First-run welcome. The background illustration is light, so the text stays dark
 * whatever the theme; the parts rise in one after another.
 */
@Composable
fun OnBoarding(onClicked: () -> Unit, isBoarding: Boolean, modifier: Modifier = Modifier) {
    if (!isBoarding) return
    val motion = MaterialTheme.motionScheme

    @Composable
    fun Rise(index: Int, content: @Composable () -> Unit) {
        val state = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = state,
            enter = fadeIn(motion.slowEffectsSpec()) +
                slideInVertically(motion.slowSpatialSpec()) { it / 2 + index * 40 },
        ) { content() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .paint(painterResource(R.drawable.onboard_bg), contentScale = ContentScale.FillBounds)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.size(40.dp))
        Rise(0) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.large),
            )
        }
        Rise(1) {
            Text(
                text = "passwords.\nmade.\nsecure.",
                color = Color.Black,
                fontSize = 48.sp,
                lineHeight = 56.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Rise(2) {
            Text(
                text = "hype.pass keeps your passwords & card details offline, on this device, behind your PIN.",
                color = Color.Black.copy(alpha = 0.75f),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Spacer(Modifier.weight(1f, fill = true).size(24.dp))
        Rise(3) {
            HypePrimaryButton(
                text = "Get started",
                icon = HypeIcons.ArrowForward,
                onClick = onClicked,
                // Fixed, like the text above: the background is light in either theme.
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White),
            )
        }
    }
}
