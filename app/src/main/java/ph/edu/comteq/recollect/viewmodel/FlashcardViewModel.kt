package ph.edu.comteq.recollect.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ph.edu.comteq.recollect.data.AppDatabase
import ph.edu.comteq.recollect.data.Deck
import ph.edu.comteq.recollect.data.Flashcard

// Holds all deck/card logic.
class FlashcardViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val dao = AppDatabase
        .getInstance(application)
        .recollectDao()

    // Live lists. Room sends a new list after every insert, rename, or delete.
    val decks: StateFlow<List<Deck>> = dao.observeDecks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val cards: StateFlow<List<Flashcard>> = dao.observeCards()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun cardsOf(deckId: Int): List<Flashcard> {
        return cards.value.filter { it.deckId == deckId }
    }

    // Same name as another deck? Case and outer spaces are ignored.
    // exceptId lets a deck keep its own name when it is renamed.
    fun deckNameExists(name: String, exceptId: Int? = null): Boolean {
        return decks.value.any { deck ->
            deck.id != exceptId && deck.name.trim().equals(name.trim(), ignoreCase = true)
        }
    }

    // "Computer Parts" becomes "Computer Parts (2)" if the name is taken
    fun uniqueDeckName(name: String): String {
        var candidate = name
        var number = 2
        while (deckNameExists(candidate)) {
            candidate = "$name ($number)"
            number++
        }
        return candidate
    }

    // Same title as another card in the same deck?
    fun cardTitleExists(deckId: Int, title: String, exceptCardId: Int? = null): Boolean {
        return cards.value.any { card ->
            card.deckId == deckId &&
                card.id != exceptCardId &&
                card.title.trim().equals(title.trim(), ignoreCase = true)
        }
    }

    fun addDeck(name: String) {
        viewModelScope.launch {
            dao.insertDeck(Deck(name = name.trim())) // id stays 0, Room picks the real one
        }
    }

    // Creates a deck, then its cards (title to description pairs)
    fun importDeck(name: String, cardsToImport: List<Pair<String, String>>) {
        viewModelScope.launch {
            val deckId = dao.insertDeck(Deck(name = name.trim())).toInt()
            cardsToImport.forEach { (title, description) ->
                dao.insertCard(
                    Flashcard(
                        deckId = deckId,
                        title = title,
                        description = description
                    )
                )
            }
        }
    }

    fun renameDeck(deckId: Int, newName: String) {
        viewModelScope.launch {
            dao.renameDeck(deckId, newName.trim())
        }
    }

    fun deleteDeck(deckId: Int) {
        viewModelScope.launch {
            dao.deleteDeck(deckId) // its cards are deleted too.
        }
    }

    fun addCard(deckId: Int, title: String, description: String) {
        viewModelScope.launch {
            dao.insertCard(
                Flashcard(
                    deckId = deckId,
                    title = title.trim(),
                    description = description.trim()
                )
            )
        }
    }

    fun updateCard(cardId: Int, title: String, description: String) {
        viewModelScope.launch {
            dao.updateCardText(cardId, title.trim(), description.trim())
        }
    }

    fun deleteCard(cardId: Int) {
        viewModelScope.launch {
            dao.deleteCard(cardId)
        }
    }

    // Saves one answer, bumps the right counter and stamps the time
    fun recordAnswer(card: Flashcard, wasCorrect: Boolean) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (wasCorrect) {
                dao.recordCorrect(card.id, now)
            } else {
                dao.recordIncorrect(card.id, now)
            }
        }
    }
}
