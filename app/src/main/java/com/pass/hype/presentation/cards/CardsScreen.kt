package com.pass.hype.presentation.cards

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pass.hype.components.EmptyScreen
import com.pass.hype.components.card.CardItem
import com.pass.hype.components.dialog.AddCardDialog
import com.pass.hype.components.dialog.DeleteDialog
import com.pass.hype.components.kit.HypeSearchOverlay
import com.pass.hype.components.password.SwipeToDeleteContainer
import com.pass.hype.data.room.model.Card
import com.pass.hype.data.room.model.CardType
import com.pass.hype.presentation.home.FloatingBarClearance
import com.pass.hype.utils.CardUtils

/** Every saved card, the most recently changed first. */
@Composable
fun CardsScreen(
    modifier: Modifier = Modifier,
    viewModel: CardViewModel,
    topPadding: Dp
) {
    val cardList by viewModel.cardList.collectAsState()
    val cards = remember(cardList) { cardList.inListOrder() }
    val dialogs = rememberCardDialogs(viewModel)
    val expandedId = rememberSaveable { mutableStateOf<Int?>(null) }

    if (cards.isEmpty()) {
        Box(modifier.fillMaxSize().padding(top = topPadding)) {
            EmptyScreen(
                modifier = Modifier.padding(bottom = 64.dp),
                screenText = "Tap the + button to add cards"
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp, end = 12.dp, top = topPadding, bottom = FloatingBarClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // No swipe to delete here: a sideways swipe changes page.
            cardItems(cards, viewModel, expandedId, dialogs, swipeToDelete = false)
        }
    }
}

/** The open search over the cards, with type and expiry filters under the field. */
@Composable
fun CardSearch(
    viewModel: CardViewModel,
    fieldModifier: Modifier,
    onClose: () -> Unit
) {
    val cardList by viewModel.cardList.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<CardType?>(null) }
    var onlyExpiring by rememberSaveable { mutableStateOf(false) }
    val dialogs = rememberCardDialogs(viewModel)
    val expandedId = rememberSaveable { mutableStateOf<Int?>(null) }

    val text = query.trim()
    val isSearching = text.isNotEmpty() || type != null || onlyExpiring
    val results = if (!isSearching) emptyList() else cardList.filter { card ->
        val matchesText = text.isEmpty() ||
                card.cardName.contains(text, ignoreCase = true) ||
                card.holderName.contains(text, ignoreCase = true) ||
                card.cardNumber.contains(text) ||
                card.issuer?.contains(text, ignoreCase = true) == true
        val matchesExpiry = !onlyExpiring ||
                CardUtils.isExpiringSoon(card.expiryDate) ||
                CardUtils.isExpired(card.expiryDate)
        matchesText && matchesExpiry && (type == null || card.cardType == type)
    }.inListOrder()

    HypeSearchOverlay(
        fieldModifier = fieldModifier,
        hint = "Search cards",
        query = query,
        onQueryChange = { query = it },
        onClose = onClose,
        filters = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = onlyExpiring,
                    onClick = { onlyExpiring = !onlyExpiring },
                    label = { Text("Expiring Soon") }
                )
                (CardUtils.cardCategories + cardList.map { it.cardType }).distinct().forEach { entry ->
                    FilterChip(
                        selected = type == entry,
                        onClick = { type = if (type == entry) null else entry },
                        label = { Text(CardUtils.getCardTypeDisplayName(entry)) }
                    )
                }
            }
        }
    ) {
        if (isSearching && results.isEmpty()) {
            item(key = "no_results") {
                EmptyScreen(
                    modifier = Modifier.fillParentMaxHeight(0.8f),
                    screenText = if (text.isNotEmpty()) "No cards match \"$text\""
                    else "No cards match the selected filters"
                )
            }
        }
        cardItems(results, viewModel, expandedId, dialogs, swipeToDelete = true)
    }
}

private fun List<Card>.inListOrder(): List<Card> = sortedByDescending { it.updatedAt }

private class CardDialogs(val edit: (Card) -> Unit, val delete: (Card) -> Unit)

/** Hosts the edit and delete dialogs a list of cards can open. */
@Composable
private fun rememberCardDialogs(viewModel: CardViewModel): CardDialogs {
    var cardToEdit by remember { mutableStateOf<Card?>(null) }
    var cardToDelete by remember { mutableStateOf<Card?>(null) }

    cardToEdit?.let { editing ->
        AddCardDialog(
            existingCard = editing,
            onDismiss = { cardToEdit = null },
            onSave = { card -> viewModel.updateCard(card) }
        )
    }
    DeleteDialog(
        isOpen = cardToDelete != null,
        item = "Card",
        onDelete = {
            cardToDelete?.let { viewModel.deleteCard(it.cardId) }
            cardToDelete = null
        },
        onDismissRequest = { cardToDelete = null }
    )
    return CardDialogs(edit = { cardToEdit = it }, delete = { cardToDelete = it })
}

private fun LazyListScope.cardItems(
    cards: List<Card>,
    viewModel: CardViewModel,
    /** The one open card, if any. */
    expandedId: MutableState<Int?>,
    dialogs: CardDialogs,
    swipeToDelete: Boolean
) {
    items(items = cards, key = { it.cardId }) { card ->
        val row: @Composable () -> Unit = {
            CardItem(
                card = card,
                expanded = expandedId.value == card.cardId,
                onToggle = { expandedId.value = card.cardId.takeIf { it != expandedId.value } },
                onEdit = { dialogs.edit(card) },
                onDelete = { dialogs.delete(card) },
                onCardAccess = { viewModel.recordCardAccess(card.cardId) },
                modifier = Modifier.animateItem()
            )
        }
        if (swipeToDelete) {
            SwipeToDeleteContainer(
                item = card,
                onDelete = { viewModel.deleteCard(card.cardId) }
            ) { row() }
        } else {
            row()
        }
    }
}
