package com.pass.hype.components.password

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pass.hype.data.room.model.Passwords
import com.pass.hype.utils.PasswordStrength
import com.pass.hype.utils.PasswordUtils
import kotlin.math.roundToInt

private fun strengthOf(score: Int): PasswordStrength = when {
    score >= 80 -> PasswordStrength.VERY_STRONG
    score >= 65 -> PasswordStrength.STRONG
    score >= 50 -> PasswordStrength.GOOD
    score >= 35 -> PasswordStrength.FAIR
    score >= 20 -> PasswordStrength.WEAK
    else -> PasswordStrength.VERY_WEAK
}

/** The average score of the saved passwords, in a ring that fills as it appears. */
@Composable
fun PasswordScoreCard(passwords: List<Passwords>, modifier: Modifier = Modifier) {
    val score = remember(passwords) {
        if (passwords.isEmpty()) 0
        else passwords.map { PasswordUtils.analyzePassword(it.password).score }.average().roundToInt()
    }
    val strength = strengthOf(score)
    val color = Color(strength.color)
    val filled = remember { Animatable(0f) }
    LaunchedEffect(score) { filled.animateTo(score / 100f, tween(900)) }
    val colors = MaterialTheme.colorScheme

    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceContainerHighest)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Password score",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
            )
            Text(
                if (passwords.size == 1) "Across 1 password" else "Across ${passwords.size} passwords",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                strength.label,
                style = MaterialTheme.typography.titleSmall,
                color = color,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { filled.value },
                color = color,
                trackColor = colors.outlineVariant,
                strokeWidth = 9.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                "${(filled.value * 100).roundToInt()}",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
            )
        }
    }
}
