package com.pass.hype.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pass.hype.R
import com.pass.hype.components.EmptyScreen
import com.pass.hype.components.TrashEntryActions
import com.pass.hype.components.VaultEntry
import com.pass.hype.components.kit.HypeAlertDialog
import com.pass.hype.components.kit.HypeCollapsingScaffold
import com.pass.hype.components.kit.HypeHeaderButton
import com.pass.hype.components.kit.HypeNavBar
import com.pass.hype.components.kit.NavFab
import com.pass.hype.data.trash.TRASH_DAYS
import com.pass.hype.data.trash.daysLeft
import com.pass.hype.data.trash.purgeExpiredTrash
import com.pass.hype.presentation.cards.CardViewModel
import com.pass.hype.presentation.home.FloatingBarClearance
import com.pass.hype.presentation.home.VaultDestinations
import com.pass.hype.presentation.home.pageDrift
import com.pass.hype.presentation.passwords.PasswordViewModel
import com.pass.hype.ui.icons.HypeIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A deleted password or card, with what can be done to it. */
private class TrashEntry(
    val id: String,
    val name: String,
    val detail: String,
    val daysLeft: Int,
    val restore: () -> Unit,
    val deleteForever: () -> Unit,
)

/** Deleted passwords and cards, each restorable until its days run out. */
@Composable
fun TrashScreen(
    passwordViewModel: PasswordViewModel,
    cardViewModel: CardViewModel,
    onBack: () -> Unit,
) {
    val trashedPasswords by passwordViewModel.trash.collectAsState()
    val trashedCards by cardViewModel.trash.collectAsState()

    // The app may have been running since before something expired.
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { runCatching { purgeExpiredTrash() } }
    }

    val passwords = trashedPasswords.map { password ->
        TrashEntry(
            id = "password-${password.passwordId}",
            name = password.appName,
            detail = password.email,
            daysLeft = daysLeft(password.deletedAt ?: System.currentTimeMillis()),
            restore = { passwordViewModel.restore(password.passwordId) },
            deleteForever = { passwordViewModel.deleteForever(password.passwordId) },
        )
    }
    val cards = trashedCards.map { card ->
        TrashEntry(
            id = "card-${card.cardId}",
            name = card.cardName,
            detail = card.cardNumberMasked,
            daysLeft = daysLeft(card.deletedAt ?: System.currentTimeMillis()),
            restore = { cardViewModel.restore(card.cardId) },
            deleteForever = { cardViewModel.deleteForever(card) },
        )
    }
    val isEmpty = passwords.isEmpty() && cards.isEmpty()

    val pagerState = rememberPagerState { VaultDestinations.size }
    val scope = rememberCoroutineScope()
    val expandedId = rememberSaveable { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<TrashEntry?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }

    val toolbarScroll = FloatingToolbarDefaults.exitAlwaysScrollBehavior(FloatingToolbarExitDirection.Bottom)

    Surface(
        modifier = Modifier.fillMaxSize().nestedScroll(toolbarScroll),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(Modifier.fillMaxSize()) {
            HypeCollapsingScaffold(
                title = "Trash",
                startButton = {
                    HypeHeaderButton(onClick = onBack) {
                        Icon(HypeIcons.ArrowBack, contentDescription = "Back", modifier = Modifier.size(24.dp))
                    }
                },
            ) { topPadding ->
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val pageModifier = Modifier
                        .navigationBarsPadding()
                        .pageDrift(pagerState, page)
                    val showingCards = page == 1
                    val entries = if (showingCards) cards else passwords

                    if (entries.isEmpty()) {
                        val kind = if (showingCards) "cards" else "passwords"
                        Box(pageModifier.fillMaxSize().padding(top = topPadding)) {
                            EmptyScreen(
                                modifier = Modifier.padding(bottom = 64.dp),
                                screenText = "Deleted $kind stay here for $TRASH_DAYS days",
                            )
                        }
                    } else {
                        TrashList(
                            entries = entries,
                            expandedId = expandedId,
                            onDelete = { toDelete = it },
                            topPadding = topPadding,
                            modifier = pageModifier,
                        )
                    }
                }
            }

            HypeNavBar(
                destinations = VaultDestinations,
                selectedIndex = pagerState.currentPage,
                onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
                scrollBehavior = toolbarScroll,
                fab = NavFab(R.drawable.delete, "Empty trash", destructive = true) {
                    if (!isEmpty) confirmEmpty = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp),
            )
        }
    }

    toDelete?.let { entry ->
        HypeAlertDialog(
            onDismissRequest = { toDelete = null },
            title = "Delete forever?",
            text = "\"${entry.name}\" will be removed for good. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                entry.deleteForever()
                toDelete = null
            },
            destructive = true,
        )
    }

    if (confirmEmpty) {
        HypeAlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = "Empty trash?",
            text = "All deleted passwords and cards will be removed for good. This can't be undone.",
            confirmLabel = "Empty",
            onConfirm = {
                passwordViewModel.emptyTrash()
                cardViewModel.emptyTrash()
                confirmEmpty = false
            },
            destructive = true,
        )
    }
}

@Composable
private fun TrashList(
    entries: List<TrashEntry>,
    /** The one open row, if any. */
    expandedId: MutableState<String?>,
    onDelete: (TrashEntry) -> Unit,
    topPadding: Dp,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding, bottom = FloatingBarClearance),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(entries, key = { it.id }) { entry ->
            VaultEntry(
                expanded = expandedId.value == entry.id,
                onToggle = { expandedId.value = entry.id.takeIf { it != expandedId.value } },
                title = entry.name,
                summary = entry.detail,
                modifier = Modifier.animateItem(),
                trailing = { DaysChip(entry.daysLeft) },
            ) {
                TrashEntryActions(onRestore = entry.restore, onDelete = { onDelete(entry) })
            }
        }
    }
}

/** How long the item has before it's removed. */
@Composable
private fun DaysChip(days: Int) {
    Text(
        if (days == 1) "1 day" else "$days days",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
