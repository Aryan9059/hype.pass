package com.pass.hype.presentation.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pass.hype.R
import com.pass.hype.components.dialog.AddCardDialog
import com.pass.hype.components.kit.HypeNavBar
import com.pass.hype.components.kit.HypeSearchBar
import com.pass.hype.components.kit.HypeSearchHost
import com.pass.hype.components.kit.HypeCollapsingScaffold
import com.pass.hype.components.kit.HypeHeaderButton
import com.pass.hype.components.kit.NavDestination
import com.pass.hype.components.kit.NavFab
import com.pass.hype.navigation.Screen
import com.pass.hype.presentation.cards.CardSearch
import com.pass.hype.presentation.cards.CardViewModel
import com.pass.hype.presentation.cards.CardsScreen
import com.pass.hype.presentation.passwords.PasswordSearch
import com.pass.hype.presentation.passwords.PasswordViewModel
import com.pass.hype.presentation.passwords.PasswordsScreen
import com.pass.hype.ui.icons.HypeIcons
import kotlin.math.abs
import kotlinx.coroutines.launch

/** The two kinds of saved item, as bottom navigation tabs. */
val VaultDestinations = listOf(
    NavDestination("Passwords", R.drawable.password),
    NavDestination("Cards", R.drawable.card),
)

private const val TAB_PASSWORDS = 0
private const val TAB_CARDS = 1

/** Bottom space lists leave so their last item clears the floating toolbar. */
val FloatingBarClearance = 112.dp

/** How far things slide per page swiped, on top of fading. */
private val PageDrift = 96.dp

/** A page drifts a little with the swipe and fades: out to nothing by half way, then the other drifts in. */
fun Modifier.pageDrift(pagerState: PagerState, page: Int): Modifier = graphicsLayer {
    // How far this page is from the middle of the swipe, in pages.
    val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
    if (abs(offset) < 1f) translationX = offset * (size.width - PageDrift.toPx())
    alpha = (1f - 2f * abs(offset)).coerceIn(0f, 1f)
}

@Composable
fun HomeScreen(
    navController: NavController,
    passwordViewModel: PasswordViewModel,
    cardViewModel: CardViewModel
) {
    val pagerState = rememberPagerState(initialPage = TAB_PASSWORDS) { VaultDestinations.size }
    // Changes half way through a swipe, while both pages are faded out.
    val selectedTab = pagerState.currentPage
    val scope = rememberCoroutineScope()
    var isCardDialogOpen by rememberSaveable { mutableStateOf(false) }
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }
    var showScore by rememberSaveable { mutableStateOf(false) }
    val passwords by passwordViewModel.passwordsList.collectAsState()
    val arrowTurn by animateFloatAsState(if (showScore) 180f else 0f, label = "score arrow")

    val toolbarScroll = FloatingToolbarDefaults.exitAlwaysScrollBehavior(FloatingToolbarExitDirection.Bottom)

    HypeSearchHost(
        open = isSearchOpen,
        overlay = { fieldModifier ->
            if (selectedTab == TAB_CARDS) {
                CardSearch(cardViewModel, fieldModifier, onClose = { isSearchOpen = false })
            } else {
                PasswordSearch(
                    viewModel = passwordViewModel,
                    fieldModifier = fieldModifier,
                    onClose = { isSearchOpen = false },
                    onEditPassword = { navController.navigate(Screen.EditPassword.createRoute(it.passwordId)) },
                )
            }
        },
    ) { searchAnchor ->
        Surface(
            modifier = Modifier.fillMaxSize().nestedScroll(toolbarScroll),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Box(Modifier.fillMaxSize()) {
                HypeCollapsingScaffold(
                    title = if (selectedTab == TAB_CARDS) "Cards" else "Passwords",
                    search = { progress ->
                        searchAnchor { anchored ->
                            HypeSearchBar(
                                hint = if (selectedTab == TAB_CARDS) "Search cards" else "Search passwords",
                                onClick = { isSearchOpen = true },
                                progress = progress,
                                modifier = anchored.fillMaxSize(),
                                // Passwords only, once there's something to score.
                                trailing = if (selectedTab == TAB_PASSWORDS && passwords.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { showScore = !showScore }) {
                                            Icon(
                                                HypeIcons.KeyboardArrowDown,
                                                contentDescription = if (showScore) "Hide password score" else "Show password score",
                                                modifier = Modifier.rotate(arrowTurn),
                                            )
                                        }
                                    }
                                } else null,
                            )
                        }
                    },
                    titleMotion = {
                        // Slides out with the swipe and fades; the new title slides in from the other side.
                        val offset = pagerState.currentPageOffsetFraction
                        translationX = -offset * PageDrift.toPx()
                        alpha = (1f - 2f * abs(offset)).coerceIn(0f, 1f)
                    },
                    startButton = {
                        HypeHeaderButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                            Icon(painterResource(R.drawable.settings), "Settings", Modifier.size(24.dp))
                        }
                    },
                ) { topPadding ->
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        val contentModifier = Modifier
                            .navigationBarsPadding()
                            .pageDrift(pagerState, page)
                        when (page) {
                            TAB_PASSWORDS -> PasswordsScreen(
                                modifier = contentModifier,
                                topPadding = topPadding,
                                viewModel = passwordViewModel,
                                showScore = showScore,
                                onEditPassword = { navController.navigate(Screen.EditPassword.createRoute(it.passwordId)) },
                            )
                            else -> CardsScreen(modifier = contentModifier, topPadding = topPadding, viewModel = cardViewModel)
                        }
                    }
                }

                HypeNavBar(
                    destinations = VaultDestinations,
                    selectedIndex = selectedTab,
                    onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
                    scrollBehavior = toolbarScroll,
                    fab = if (selectedTab == TAB_CARDS) {
                        NavFab(R.drawable.add, "Add card") { isCardDialogOpen = true }
                    } else {
                        NavFab(R.drawable.add, "Add password") { navController.navigate(Screen.AddPassword.route) }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 16.dp),
                )
            }
        }
    }

    if (isCardDialogOpen) {
        AddCardDialog(
            existingCard = null,
            onDismiss = { isCardDialogOpen = false },
            onSave = { card ->
                cardViewModel.addCard(card)
            },
        )
    }
}
