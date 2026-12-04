package ph.edu.comteq.recollect.util

import android.content.Context
import android.content.Intent
import ph.edu.comteq.recollect.data.Deck
import ph.edu.comteq.recollect.data.Flashcard

// The deck as plain text: a header, then one numbered line per card
fun buildDeckText(deck: Deck, cards: List<Flashcard>): String {
    val lines = cards.mapIndexed { index, card ->
        "${index + 1}. ${card.title} - ${card.description}"
    }
    return "ReCollect deck: ${deck.name} (${cards.size} cards)\n\n" + lines.joinToString("\n")
}

// Opens the Android share sheet (Messenger, Gmail, Bluetooth, Nearby Share, ...)
fun shareText(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share deck"))
}
