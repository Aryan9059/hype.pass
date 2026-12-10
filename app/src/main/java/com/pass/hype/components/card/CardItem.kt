package com.pass.hype.components.card

import android.content.ClipData
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pass.hype.R
import com.pass.hype.components.LocalImage
import com.pass.hype.components.VaultEntryActions
import com.pass.hype.components.VaultField
import com.pass.hype.data.room.model.Card
import com.pass.hype.ui.icons.HypeIcons
import com.pass.hype.utils.CardUtils
import kotlinx.coroutines.delay

/**
 * A card in the list, shown as the card itself (its photo, or else the drawn face) with copy and
 * turn buttons on it. Tapped, it shows the name, type, issuing bank, notes and Edit | Share | Delete
 * under the card.
 */
@Composable
fun CardItem(
    card: Card,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCardAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboard.current.nativeClipboard
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showBack by rememberSaveable { mutableStateOf(false) }
    var showFullNumber by rememberSaveable { mutableStateOf(false) }
    var showCvv by rememberSaveable { mutableStateOf(false) }

    // Auto-hide sensitive data
    LaunchedEffect(showFullNumber) {
        if (showFullNumber) { delay(10000); showFullNumber = false }
    }
    LaunchedEffect(showCvv) {
        if (showCvv) { delay(10000); showCvv = false }
    }

    val turn by animateFloatAsState(
        targetValue = if (showBack) 180f else 0f,
        animationSpec = tween(450),
        label = "card turn",
    )
    // Past halfway the other side is facing us.
    val backFacing = turn > 90f
    val photo = if (backFacing) card.backImageUri else card.frontImageUri

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceContainer)
            .padding(12.dp)
    ) {
        Box {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.586f)
                    .graphicsLayer {
                        // The back is turned a further half so it isn't mirrored.
                        rotationY = if (backFacing) turn - 180f else turn
                        cameraDistance = 12f * density
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        expanded = !expanded
                        if (expanded) onCardAccess()
                    }
            ) {
                val face = Modifier.matchParentSize()
                when {
                    !photo.isNullOrEmpty() -> LocalImage(
                        source = photo,
                        contentDescription = card.cardName,
                        contentScale = ContentScale.Crop,
                        modifier = face
                    )
                    backFacing -> GenericCardBack(
                        card = card,
                        modifier = face,
                        showCvv = showCvv,
                        onToggleCvv = {
                            showCvv = !showCvv
                            if (showCvv) onCardAccess()
                        }
                    )
                    else -> GenericCardDesign(
                        card = card,
                        showFullNumber = showFullNumber,
                        onToggleVisibility = {
                            showFullNumber = !showFullNumber
                            if (showFullNumber) onCardAccess()
                        },
                        modifier = face
                    )
                }
            }
            Row(
                Modifier.align(Alignment.TopEnd).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardButton(painterResource(R.drawable.copy), "Copy card number") {
                    clipboardManager.setPrimaryClip(ClipData.newPlainText("Card number", card.cardNumber))
                    onCardAccess()
                }
                CardButton(rememberVectorPainter(HypeIcons.Flip), "Turn card over") { showBack = !showBack }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp)) {
                Column(
                    Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        card.cardName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        CardUtils.getCardSubTypeDisplayName(card.cardSubType),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                card.issuer?.takeIf { it.isNotBlank() }?.let {
                    VaultField(label = "Issuing bank", value = it, horizontalPadding = 4.dp)
                }
                if (card.notes.isNotBlank()) {
                    VaultField(label = "Notes", value = card.notes, horizontalPadding = 4.dp)
                }
                VaultEntryActions(
                    onEdit = onEdit,
                    onShare = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, buildCardShareText(card))
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Card"))
                    },
                    onDelete = onDelete,
                    horizontalPadding = 0.dp,
                )
            }
        }
    }
}

/** A round button over the card: dark, so it reads on any colour or photo. */
@Composable
private fun CardButton(icon: Painter, label: String, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

private fun buildCardShareText(card: Card): String {
    return buildString {
        appendLine("Card: ${card.cardName}")
        appendLine("Type: ${CardUtils.getCardSubTypeDisplayName(card.cardSubType)}")
        appendLine("Holder: ${card.holderName}")
        appendLine("Number: ${card.cardNumberMasked}")
        card.expiryDate?.let { appendLine("Expires: $it") }
        card.issuer?.let { appendLine("Issuer: $it") }
    }
}
