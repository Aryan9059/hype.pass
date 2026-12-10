package com.pass.hype.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.pass.hype.data.room.model.CardNetwork
import com.pass.hype.data.room.model.CardSubType
import com.pass.hype.data.room.model.CardType

/**
 * How a card's number is typed.
 *
 * @param maxLength the most characters it can have, not counting spaces
 * @param breaks the character positions a space is shown before
 */
data class NumberFormat(
    val maxLength: Int,
    val digitsOnly: Boolean,
    val breaks: List<Int> = emptyList(),
) {
    /** [input] without anything this number can't contain, cut to length. */
    fun clean(input: String): String = input
        .filter { if (digitsOnly) it.isDigit() else it.isLetterOrDigit() }
        .uppercase()
        .take(maxLength)
}

fun numberFormat(type: CardType, subType: CardSubType, network: CardNetwork?): NumberFormat = when {
    type == CardType.FINANCIAL -> when (network) {
        CardNetwork.AMEX -> NumberFormat(15, digitsOnly = true, breaks = listOf(4, 10))
        CardNetwork.DINERS -> NumberFormat(14, digitsOnly = true, breaks = listOf(4, 10))
        CardNetwork.MAESTRO -> NumberFormat(19, digitsOnly = true, breaks = listOf(4, 8, 12, 16))
        else -> NumberFormat(16, digitsOnly = true, breaks = listOf(4, 8, 12))
    }
    subType == CardSubType.AADHAAR -> NumberFormat(12, digitsOnly = true, breaks = listOf(4, 8))
    subType == CardSubType.PAN -> NumberFormat(10, digitsOnly = false) // ABCDE1234F
    subType == CardSubType.VOTER_ID -> NumberFormat(10, digitsOnly = false) // ABC1234567
    subType == CardSubType.PASSPORT -> NumberFormat(8, digitsOnly = false) // A1234567
    subType == CardSubType.DRIVING_LICENSE -> NumberFormat(15, digitsOnly = false, breaks = listOf(4)) // MH12 20110012345
    else -> NumberFormat(20, digitsOnly = false)
}

/** Shows [separator] before the characters at [breaks] without adding it to the text itself. */
class GroupingTransformation(
    private val breaks: List<Int>,
    private val separator: Char = ' ',
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val shown = buildString {
            raw.forEachIndexed { index, char ->
                if (index in breaks) append(separator)
                append(char)
            }
        }
        val used = breaks.filter { it < raw.length }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset + used.count { it < offset }

            override fun transformedToOriginal(offset: Int): Int =
                (offset - used.indices.count { used[it] + it < offset }).coerceIn(0, raw.length)
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }

    override fun equals(other: Any?): Boolean =
        other is GroupingTransformation && other.breaks == breaks && other.separator == separator

    override fun hashCode(): Int = 31 * breaks.hashCode() + separator.hashCode()
}

/** Up to eight typed digits as DD/MM/YYYY. */
fun formatDate(digits: String): String = buildString {
    digits.filter(Char::isDigit).take(8).forEachIndexed { index, char ->
        if (index == 2 || index == 4) append('/')
        append(char)
    }
}
