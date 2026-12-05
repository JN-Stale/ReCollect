package ph.edu.comteq.recollect.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ph.edu.comteq.recollect.data.Deck
import ph.edu.comteq.recollect.ui.components.AddAndTopButtons
import ph.edu.comteq.recollect.util.cardCountText
import ph.edu.comteq.recollect.viewmodel.FlashcardViewModel

@Composable
fun DeckListScreen(
    store: FlashcardViewModel,
    onDeckClick: (Deck) -> Unit,
    onPlayDeck: (Deck) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val decks by store.decks.collectAsStateWithLifecycle()
    val cards by store.cards.collectAsStateWithLifecycle()

    var searchText by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    // Which deck a popup is about. null means that popup is hidden.
    var deckToRename by remember { mutableStateOf<Deck?>(null) }
    var deckToDelete by remember { mutableStateOf<Deck?>(null) }

    val visibleDecks = decks.filter { it.name.contains(searchText, ignoreCase = true) }
    val listState = rememberLazyListState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp
                )   // top = space under the top bar
        ) {
            // Search bar
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Search decks") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Empty state, or the list
            if (visibleDecks.isEmpty()) {
                Text(
                    text = if (decks.isEmpty()) {
                        "No decks yet. Tap the + button to create your first deck."
                    } else {
                        "No deck matches \"$searchText\"."
                    },
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 88.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    items(visibleDecks) { deck ->
                        DeckCard(
                            deck = deck,
                            cardCount = cards.count { it.deckId == deck.id },
                            onClick = { onDeckClick(deck) },
                            onPlay = { onPlayDeck(deck) },
                            // remember WHICH deck, which opens the popup
                            onRename = { deckToRename = deck },
                            onDelete = { deckToDelete = deck }
                        )
                    }
                }
            }
        }

        AddAndTopButtons(
            listState = listState,
            onAddClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    // New deck popup
    if (showAddDialog) {
        var newDeckName by remember { mutableStateOf("") }
        val nameTaken = store.deckNameExists(newDeckName)
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text("New deck")
            },
            text = {
                OutlinedTextField(
                    value = newDeckName,
                    onValueChange = { newDeckName = it },
                    label = { Text("Deck name") },
                    singleLine = true,
                    isError = nameTaken,
                    supportingText = {
                        if (nameTaken) Text("A deck with this name already exists.")
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        store.addDeck(newDeckName)
                        showAddDialog = false
                        onMessage("Deck created")
                    },
                    enabled = newDeckName.isNotBlank() && !nameTaken
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val renamingDeck = deckToRename
    if (renamingDeck != null) {
        // starts with the current name
        var newName by remember { mutableStateOf(renamingDeck.name) }
        val nameTaken = store.deckNameExists(newName, renamingDeck.id)
        AlertDialog(
            onDismissRequest = { deckToRename = null },
            title = {
                Text("Rename deck")
            },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Deck name") },
                    singleLine = true,
                    isError = nameTaken,
                    supportingText = {
                        if (nameTaken) Text("A deck with this name already exists.")
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        store.renameDeck(renamingDeck.id, newName)
                        deckToRename = null
                        onMessage("Deck renamed")
                    },
                    enabled = newName.isNotBlank() && !nameTaken
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { deckToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete confirmation. Deleting a deck also deletes its cards, so we ask first.
    val deletingDeck = deckToDelete
    if (deletingDeck != null) {
        val cardCount = cards.count { it.deckId == deletingDeck.id }
        AlertDialog(
            onDismissRequest = { deckToDelete = null },
            title = {
                Text("Delete deck?")
            },
            text = {
                Text("\"${deletingDeck.name}\" and its ${cardCountText(cardCount)} will be deleted.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        store.deleteDeck(deletingDeck.id)
                        deckToDelete = null
                        onMessage("Deck deleted")
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deckToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// One deck card: name, card count, pen (options menu), play button
@Composable
fun DeckCard(
    deck: Deck,
    cardCount: Int,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) } // each card has its own menu state

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(
                start = 20.dp,
                top = 16.dp,
                bottom = 16.dp,
                end = 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deck.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = cardCountText(cardCount),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // The Box makes the menu appear right under the pen
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Deck options"
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        onClick = {
                            menuOpen = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
            }

            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Review ${deck.name}",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
