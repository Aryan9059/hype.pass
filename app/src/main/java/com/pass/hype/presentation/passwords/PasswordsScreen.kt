package com.pass.hype.presentation.passwords

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.pass.hype.components.dialog.DeleteDialog
import com.pass.hype.components.kit.HypeSearchOverlay
import com.pass.hype.components.password.PasswordItem
import com.pass.hype.components.password.PasswordScoreCard
import com.pass.hype.components.password.SwipeToDeleteContainer
import com.pass.hype.data.room.model.Passwords
import com.pass.hype.presentation.home.FloatingBarClearance

/** Every saved password, newest first. */
@Composable
fun PasswordsScreen(
    modifier: Modifier = Modifier,
    viewModel: PasswordViewModel,
    topPadding: Dp,
    showScore: Boolean,
    onEditPassword: (Passwords) -> Unit
) {
    val passwordList by viewModel.passwordsList.collectAsState()
    val passwords = remember(passwordList) {
        passwordList.sortedByDescending { it.editTime.toLongOrNull() ?: 0L }
    }
    val askDelete = rememberDeletePassword(viewModel)
    val expandedId = rememberSaveable { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()

    // Opening the score brings it into view.
    var scoreWasShown by remember { mutableStateOf(showScore) }
    LaunchedEffect(showScore) {
        val opened = showScore && !scoreWasShown
        scoreWasShown = showScore
        if (opened) listState.animateScrollToItem(0)
    }

    if (passwords.isEmpty()) {
        Box(modifier.fillMaxSize().padding(top = topPadding)) {
            EmptyScreen(
                modifier = Modifier.padding(bottom = 64.dp),
                screenText = "Tap the + button to add passwords"
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                // Less the gap that follows the score's slot, which is empty while it's closed.
                start = 12.dp, end = 12.dp, top = topPadding - 10.dp, bottom = FloatingBarClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Always here, so opening it pushes the list down rather than appearing above it.
            item(key = "score") {
                AnimatedVisibility(
                    visible = showScore,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    PasswordScoreCard(passwordList)
                }
            }
            // No swipe to delete here: a sideways swipe changes page.
            passwordItems(passwords, viewModel, expandedId, onEditPassword, askDelete, swipeToDelete = false)
        }
    }
}

/** The open search over the passwords. */
@Composable
fun PasswordSearch(
    viewModel: PasswordViewModel,
    fieldModifier: Modifier,
    onClose: () -> Unit,
    onEditPassword: (Passwords) -> Unit
) {
    val passwordList by viewModel.passwordsList.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    val askDelete = rememberDeletePassword(viewModel)
    val expandedId = rememberSaveable { mutableStateOf<Int?>(null) }

    val text = query.trim()
    val results = if (text.isEmpty()) emptyList() else passwordList.filter {
        it.appName.contains(text, ignoreCase = true) || it.email.contains(text, ignoreCase = true)
    }

    HypeSearchOverlay(
        fieldModifier = fieldModifier,
        hint = "Search passwords",
        query = query,
        onQueryChange = { query = it },
        onClose = onClose,
    ) {
        if (text.isNotEmpty() && results.isEmpty()) {
            item(key = "no_results") {
                EmptyScreen(
                    modifier = Modifier.fillParentMaxHeight(0.8f),
                    screenText = "No passwords match \"$text\""
                )
            }
        }
        passwordItems(results, viewModel, expandedId, onEditPassword, askDelete, swipeToDelete = true)
    }
}

/** Shows the delete confirmation; call the result with the id to ask about. */
@Composable
private fun rememberDeletePassword(viewModel: PasswordViewModel): (Int) -> Unit {
    var pendingId by rememberSaveable { mutableStateOf<Int?>(null) }
    DeleteDialog(
        isOpen = pendingId != null,
        item = "Password",
        onDelete = {
            pendingId?.let { viewModel.deletePassword(it) }
            pendingId = null
        },
        onDismissRequest = { pendingId = null }
    )
    return { id -> pendingId = id }
}

private fun LazyListScope.passwordItems(
    passwords: List<Passwords>,
    viewModel: PasswordViewModel,
    /** The one open row, if any. */
    expandedId: MutableState<Int?>,
    onEdit: (Passwords) -> Unit,
    onDelete: (Int) -> Unit,
    swipeToDelete: Boolean
) {
    items(items = passwords, key = { it.passwordId }) { password ->
        val row: @Composable () -> Unit = {
            PasswordItem(
                item = password,
                expanded = expandedId.value == password.passwordId,
                onToggle = {
                    expandedId.value = password.passwordId.takeIf { it != expandedId.value }
                },
                onEdit = onEdit,
                onDelete = onDelete,
                modifier = Modifier.animateItem()
            )
        }
        if (swipeToDelete) {
            SwipeToDeleteContainer(
                item = password,
                onDelete = { viewModel.deletePassword(password.passwordId) }
            ) { row() }
        } else {
            row()
        }
    }
}
