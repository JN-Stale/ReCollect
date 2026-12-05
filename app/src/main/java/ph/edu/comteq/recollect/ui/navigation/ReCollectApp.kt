package ph.edu.comteq.recollect.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ph.edu.comteq.recollect.R
import ph.edu.comteq.recollect.data.Deck
import ph.edu.comteq.recollect.data.SessionResult
import ph.edu.comteq.recollect.model.ReviewMode
import ph.edu.comteq.recollect.model.ReviewType
import ph.edu.comteq.recollect.ui.components.StartReviewDialog
import ph.edu.comteq.recollect.ui.components.ImportDeckDialog
import ph.edu.comteq.recollect.ui.screens.AboutScreen
import ph.edu.comteq.recollect.ui.screens.CardFormScreen
import ph.edu.comteq.recollect.ui.screens.DeckDetailScreen
import ph.edu.comteq.recollect.ui.screens.DeckListScreen
import ph.edu.comteq.recollect.ui.screens.EnumerationScreen
import ph.edu.comteq.recollect.ui.screens.ResultsScreen
import ph.edu.comteq.recollect.ui.screens.ReviewScreen
import ph.edu.comteq.recollect.ui.theme.ReCollectTheme
import ph.edu.comteq.recollect.ui.theme.CorrectGreen
import ph.edu.comteq.recollect.ui.theme.WrongRed
import ph.edu.comteq.recollect.util.buildDeckText
import ph.edu.comteq.recollect.util.cardCountText
import ph.edu.comteq.recollect.util.parseDeckText
import ph.edu.comteq.recollect.util.shareText
import ph.edu.comteq.recollect.viewmodel.FlashcardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReCollectApp() {
    val store: FlashcardViewModel = viewModel()
    val decks by store.decks.collectAsStateWithLifecycle()
    val cards by store.cards.collectAsStateWithLifecycle()

    // Theme state: light mode by default (false = light, true = dark)
    var isDarkTheme by remember { mutableStateOf(false) }

    // State variable that decides which screen is shown
    var currentScreen by remember { mutableStateOf(Screen.DECK_LIST) }
    // The header slides away when a list scrolls and comes back as soon as you scroll up.
    // Only on the two list screens, so Review and the forms keep a steady header.
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(
        canScroll = { currentScreen == Screen.DECK_LIST || currentScreen == Screen.DECK_DETAIL }
    )

    // A new screen always starts with the header showing
    LaunchedEffect(currentScreen) {
        scrollBehavior.state.heightOffset = 0f
    }
    // Keep only the id of the tapped deck, then look up the current Deck from the store
    var selectedDeckId by remember { mutableStateOf<Int?>(null) }
    val selectedDeck = decks.find { it.id == selectedDeckId } // null if nothing matches
    var modeDeck by remember { mutableStateOf<Deck?>(null) } // deck waiting for a mode choice
    var survivalMode by remember { mutableStateOf(false) } // the chosen mode
    var timedMode by remember { mutableStateOf(false) }
    var reviewType by remember { mutableStateOf(ReviewType.IDENTIFICATION) } // the chosen review type
    // The id of the card being edited. null means we're adding a new card.
    var editingCardId by remember { mutableStateOf<Int?>(null) }
    val editingCard = cards.find { it.id == editingCardId } // null when adding
    var sessionResult by remember { mutableStateOf<SessionResult?>(null) }
    val context = LocalContext.current
    var showEndReviewDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var messageJob by remember { mutableStateOf<Job?>(null) }
    var messageIsError by remember { mutableStateOf(false) }

    // Shows a message at the top for 3 seconds. A new message replaces the old one.
    // Green for success, red when isError is true.
    fun showMessage(text: String, isError: Boolean = false) {
        messageJob?.cancel()
        messageIsError = isError
        messageJob = scope.launch {
            // Indefinite, because the built-in Short lasts about 4 seconds.
            // withTimeoutOrNull stops it (and hides it) after exactly 3.
            withTimeoutOrNull(3000L) {
                snackbarHostState.showSnackbar(
                    message = text,
                    duration = SnackbarDuration.Indefinite
                )
            }
        }
    }

    // used by the top bar arrow and the phone's Back button
    fun goBack() {
        when (currentScreen) {
            Screen.CARD_FORM -> currentScreen = Screen.DECK_DETAIL
            Screen.REVIEW -> showEndReviewDialog = true
            else -> currentScreen = Screen.DECK_LIST
        }
    }

    // The phone's Back button or swipe. Off on the Deck List so Back closes the app there.
    BackHandler(enabled = currentScreen != Screen.DECK_LIST) {
        goBack()
    }

    ReCollectTheme(darkTheme = isDarkTheme) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        scrolledContainerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    title = {
                        when (currentScreen) {
                            Screen.DECK_LIST -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.appicon),
                                        contentDescription = "ReCollect logo",
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "ReCollect",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Screen.DECK_DETAIL -> Text(selectedDeck?.name ?: "")
                            Screen.CARD_FORM -> Text(
                                if (editingCard == null) "Add card" else "Edit card"
                            )
                            Screen.REVIEW -> Text(selectedDeck?.name ?: "Review")
                            Screen.RESULTS -> Text("Results")
                            Screen.ABOUT -> Text("About")
                        }
                    },
                    navigationIcon = {
                        if (currentScreen != Screen.DECK_LIST) {
                            IconButton(onClick = { goBack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentScreen == Screen.DECK_LIST) {
                            IconButton(onClick = { showImportDialog = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Input,
                                    contentDescription = "Import deck"
                                )
                            }
                            IconButton(onClick = { isDarkTheme = !isDarkTheme }) {
                                Icon(
                                    imageVector = if (isDarkTheme) {
                                        Icons.Default.LightMode
                                    } else {
                                        Icons.Default.DarkMode
                                    },
                                    contentDescription = if (isDarkTheme) {
                                        "Switch to light mode"
                                    } else {
                                        "Switch to dark mode"
                                    }
                                )
                            }
                            IconButton(onClick = { currentScreen = Screen.ABOUT }) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "About ReCollect"
                                )
                            }
                        }
                        if (currentScreen == Screen.DECK_DETAIL && selectedDeck != null) {
                            IconButton(
                                onClick = {
                                    val deckCards = store.cardsOf(selectedDeck.id)
                                    if (deckCards.isEmpty()) {
                                        showMessage("This deck has no cards to share", isError = true)
                                    } else {
                                        shareText(context, buildDeckText(selectedDeck, deckCards))
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share deck"
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                // Show a different screen depending on currentScreen
                when (currentScreen) {
                Screen.DECK_LIST -> DeckListScreen(
                    store = store,
                    modifier = Modifier.padding(innerPadding),
                    onDeckClick = { deck ->
                        selectedDeckId = deck.id
                        currentScreen = Screen.DECK_DETAIL
                    },
                    onPlayDeck = { deck ->
                        modeDeck = deck
                    },
                    onMessage = { showMessage(it) }
                )
                Screen.DECK_DETAIL -> {
                    if (selectedDeck != null) {
                        DeckDetailScreen(
                            deck = selectedDeck,
                            store = store,
                            onAddCard = {
                                editingCardId = null // null = adding
                                currentScreen = Screen.CARD_FORM
                            },
                            onEditCard = { card ->
                                editingCardId = card.id // remember which card
                                currentScreen = Screen.CARD_FORM
                            },
                            onMessage = { showMessage(it) },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
                Screen.CARD_FORM -> {
                    if (selectedDeck != null) {
                        CardFormScreen(
                            card = editingCard,
                            isDuplicate = { title ->
                                store.cardTitleExists(selectedDeck.id, title, editingCard?.id)
                            },
                            onSave = { title, description ->
                                if (editingCard == null) {
                                    store.addCard(selectedDeck.id, title, description)
                                    showMessage("Card added")
                                } else {
                                    store.updateCard(editingCard.id, title, description)
                                    showMessage("Card updated")
                                }
                                currentScreen = Screen.DECK_DETAIL // back to the card list
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
                Screen.REVIEW -> {
                    if (selectedDeck != null) {
                        if (reviewType == ReviewType.ENUMERATION) {
                            EnumerationScreen(
                                cards = store.cardsOf(selectedDeck.id),
                                survival = survivalMode,
                                timed = timedMode,
                                paused = showEndReviewDialog,
                                onAnswered = { card, correct -> store.recordAnswer(card, correct) },
                                onFinished = { result ->
                                    sessionResult = result
                                    currentScreen = Screen.RESULTS
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        } else {
                            ReviewScreen(
                                cards = store.cardsOf(selectedDeck.id),
                                type = reviewType,
                                survival = survivalMode,
                                timed = timedMode,
                                paused = showEndReviewDialog,
                                onAnswered = { card, correct -> store.recordAnswer(card, correct) },
                                onFinished = { result ->
                                    sessionResult = result
                                    currentScreen = Screen.RESULTS
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }
                Screen.RESULTS -> {
                    sessionResult?.let { result ->
                        ResultsScreen(
                            result = result,
                            onDone = { currentScreen = Screen.DECK_LIST },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }

                Screen.ABOUT -> AboutScreen(
                    modifier = Modifier.padding(innerPadding)
                )
                }

                // Messages sit just below the header, over the content
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(innerPadding)
                        .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (messageIsError) WrongRed else CorrectGreen,
                        contentColor = Color.White
                    )
                }
            }
        }

        // Mode selection dialog when a deck is chosen to review
        modeDeck?.let { deck ->
            val cardsInDeck = store.cardsOf(deck.id)
            StartReviewDialog(
                cardCount = cardsInDeck.size,
                onDismiss = { modeDeck = null },
                onStart = { type, mode ->
                    selectedDeckId = deck.id
                    survivalMode = mode == ReviewMode.SURVIVAL || mode == ReviewMode.TIME_SURVIVAL
                    timedMode = mode == ReviewMode.TIME_TRIAL || mode == ReviewMode.TIME_SURVIVAL
                    reviewType = type
                    modeDeck = null
                    currentScreen = Screen.REVIEW
                }
            )
        }

        if (showEndReviewDialog) {
            AlertDialog(
                onDismissRequest = { showEndReviewDialog = false },
                title = {
                    Text("End review?")
                },
                text = {
                    Text("Your answers so far are saved, but this session will end without a results screen.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showEndReviewDialog = false
                            currentScreen = Screen.DECK_LIST
                        }
                    ) {
                        Text("End review")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEndReviewDialog = false }) {
                        Text("Keep going")
                    }
                }
            )
        }

        if (showImportDialog) {
            ImportDeckDialog(
                onDismiss = { showImportDialog = false },
                onImport = { text ->
                    val imported = parseDeckText(text)
                    if (imported == null) {
                        "Couldn't read this text. Paste a deck shared from ReCollect."
                    } else {
                        // a name that's already taken gets (2), (3), ... added
                        val finalName = store.uniqueDeckName(imported.name)
                        store.importDeck(finalName, imported.cards)
                        showMessage("Imported \"$finalName\" with ${cardCountText(imported.cards.size)}")
                        null
                    }
                }
            )
        }
    }
}
