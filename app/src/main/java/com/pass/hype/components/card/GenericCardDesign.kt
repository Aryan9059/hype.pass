package com.pass.hype.components.card

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pass.hype.data.room.model.Card
import com.pass.hype.data.room.model.CardNetwork
import com.pass.hype.data.room.model.CardSubType
import com.pass.hype.data.room.model.CardType
import com.pass.hype.ui.icons.HypeIcons
import com.pass.hype.utils.CardUtils

private val Ink = Color.White
private val FaintInk = Color.White.copy(alpha = 0.65f)

private val Caption = TextStyle(fontSize = 9.sp, letterSpacing = 1.5.sp, color = FaintInk)
private val Value = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp, color = Ink)

/** The one card face, used for every kind of card. It fills the size [modifier] gives it. */
@Composable
fun GenericCardDesign(
    card: Card,
    showFullNumber: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentModifier: Modifier = Modifier
) {
    val isFinancial = card.cardType == CardType.FINANCIAL
    val number = if (showFullNumber) card.cardNumber else card.cardNumberMasked
    // Bank and Aadhaar numbers are read in fours.
    val shownNumber = if (isFinancial || card.cardSubType == CardSubType.AADHAAR) {
        CardUtils.formatCardNumber(number)
    } else {
        number
    }

    Box(
        modifier
            .clip(shape)
            .cardArt(cardColor(card.baseColor))
    ) {
        Column(
            contentModifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Spacer(Modifier.weight(1f))

            if (isFinancial) {
                Chip()
                Spacer(Modifier.height(8.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    shownNumber,
                    style = TextStyle(
                        fontSize = 19.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp,
                        color = Ink
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleVisibility, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (showFullNumber) HypeIcons.VisibilityOff else HypeIcons.Visibility,
                        contentDescription = if (showFullNumber) "Hide number" else "Show number",
                        tint = FaintInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.weight(1f)) {
                    Text("HOLDER", style = Caption)
                    Text(card.holderName.uppercase(), style = Value, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                (card.validUntil ?: card.expiryDate)?.takeIf { it.isNotBlank() }?.let {
                    Column {
                        Text("VALID THRU", style = Caption)
                        Text(it, style = Value, maxLines = 1)
                    }
                }
                val brand = card.cardNetwork
                    ?.takeIf { isFinancial && it != CardNetwork.UNKNOWN }
                    ?.name?.replace('_', ' ')
                    ?: card.issuer?.uppercase()
                brand?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = Ink),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** The back of [GenericCardDesign]: the same art, with the CVV strip over a stripe near the bottom. */
@Composable
fun GenericCardBack(
    card: Card,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentModifier: Modifier = Modifier,
    showCvv: Boolean = false,
    onToggleCvv: (() -> Unit)? = null
) {
    Box(
        modifier
            .clip(shape)
            .cardArt(cardColor(card.baseColor))
    ) {
        Column(contentModifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            if (!card.cvv.isNullOrBlank()) {
                Box(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
                        .then(
                            if (onToggleCvv != null) {
                                Modifier.clickable(onClickLabel = if (showCvv) "Hide CVV" else "Show CVV", onClick = onToggleCvv)
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text("CVV  ${if (showCvv) card.cvv else "•••"}", style = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = Color.Black))
                }
                Spacer(Modifier.height(16.dp))
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(Color.Black.copy(alpha = 0.8f))
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** A gold contact chip. */
@Composable
private fun Chip() {
    Canvas(Modifier.width(36.dp).height(26.dp)) {
        val corner = CornerRadius(5.dp.toPx())
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFFF3DC9B), Color(0xFFC9A24B), Color(0xFFEAD08A))),
            cornerRadius = corner
        )
        val line = Color(0xFF7A5C1E).copy(alpha = 0.6f)
        val stroke = 1.dp.toPx()
        for (fraction in listOf(0.33f, 0.67f)) {
            drawLine(line, Offset(0f, size.height * fraction), Offset(size.width * 0.34f, size.height * fraction), stroke)
            drawLine(line, Offset(size.width * 0.66f, size.height * fraction), Offset(size.width, size.height * fraction), stroke)
        }
        drawRoundRect(
            line,
            topLeft = Offset(size.width * 0.34f, size.height * 0.2f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.6f),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Stroke(stroke)
        )
    }
}
