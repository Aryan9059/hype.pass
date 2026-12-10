package com.pass.hype.components.pin

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pass.hype.R
import com.pass.hype.components.kit.HypeHeaderButton
import com.pass.hype.ui.icons.HypeIcons

/**
 * A full page for typing a PIN: the lock screen, autofill unlock, and the PIN steps in settings.
 *
 * @param onBack shows a Back button at the top; null on the lock screen, which has nowhere to go.
 * @param options sits between the hint and the dots.
 * @param footer sits under the keypad.
 */
@Composable
fun PinPage(
    title: String,
    hint: String,
    isError: Boolean,
    length: Int,
    filled: Int,
    wrongAttempts: Int,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    leftAction: PinPadAction?,
    onBack: (() -> Unit)? = null,
    options: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.surface, contentColor = colors.onSurface) {
        Box(Modifier.systemBarsPadding()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    // Clear of the Back button.
                    .padding(top = if (onBack != null) 64.dp else 0.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painterResource(R.drawable.lock),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(40.dp),
                )
                Spacer(Modifier.height(16.dp))
                AnimatedContent(targetState = title, label = "pin title") {
                    Text(it, style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.height(4.dp))
                AnimatedContent(targetState = hint to isError, label = "pin hint") { (text, error) ->
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (error) colors.error else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                options()
                Spacer(Modifier.height(32.dp))
                PinDots(
                    length = length,
                    filled = filled,
                    isError = isError && filled == 0,
                    modifier = Modifier.shake(wrongAttempts),
                )
                Spacer(Modifier.height(40.dp))
                PinPad(onDigit = onDigit, onBackspace = onBackspace, leftAction = leftAction)
                footer()
            }
            if (onBack != null) {
                Box(Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 16.dp)) {
                    HypeHeaderButton(onBack) { Icon(HypeIcons.ArrowBack, contentDescription = "Back") }
                }
            }
        }
    }
}
