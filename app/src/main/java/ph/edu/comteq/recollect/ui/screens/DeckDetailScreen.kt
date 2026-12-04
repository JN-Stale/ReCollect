package ph.edu.comteq.recollect.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import ph.edu.comteq.recollect.data.Flashcard
import ph.edu.comteq.recollect.ui.components.AddAndTopButtons
import ph.edu.comteq.recollect.viewmodel.FlashcardViewModel

@Composable
fun DeckDetailScreen(
    deck: Deck,
    store: FlashcardViewModel,
    onAddCard: () -> Unit,
    onEditCard: (Flashcard) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var cardToDelete by remember { mutableStateOf<Flashcard?>(null) }
    val cards by store.cards.collectAsStateWithLifecycle()

    // Only the cards that belong to this deck
    val deckCards = cards.filter { it.deckId == deck.id }
    val listState = rememberLazyListState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp
                )
        ) {
            // Empty state, or the list of cards
            if (deckCards.isEmpty()) {
                Text(
                    text = "No cards in this deck yet. Tap the + button to make your first one.",
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 88.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    items(deckCards) { card ->
                        CardRow(
                            card = card,
                            onEdit = { onEditCard(card) },
                            onDelete = { cardToDelete = card }
                        )
                    }
                }
            }
        }

        AddAndTopButtons(
            listState = listState,
            onAddClick = onAddCard,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    // Delete confirmation for a single card
    val deletingCard = cardToDelete
    if (deletingCard != null) {
        AlertDialog(
            onDismissRequest = { cardToDelete = null },
            title = {
                Text("Delete card?")
            },
            text = {
                Text("\"${deletingCard.title}\" will be deleted.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        store.deleteCard(deletingCard.id)
                        cardToDelete = null
                        onMessage("Card deleted")
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// One card in the management list: title, clue, and delete button
@Composable
fun CardRow(
    card: Flashcard,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier.padding(
                start = 16.dp,
                top = 8.dp,
                bottom = 8.dp,
                end = 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                // No maxLines. the full clue is always shown, wrapping onto as many lines as it
                // needs
                Text(
                    text = card.description,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete card"
                )
            }
        }
    }
}
