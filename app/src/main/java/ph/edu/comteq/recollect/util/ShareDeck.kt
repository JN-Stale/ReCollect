package ph.edu.comteq.recollect.util

import android.content.Context
import android.content.Intent
import ph.edu.comteq.recollect.data.Deck
import ph.edu.comteq.recollect.data.Flashcard

// The deck as plain text: a header, then a Title line and a Clue line for every card.
// The import looks for those labels at the start of each line, so a title can
// contain any characters, including " - ".
fun buildDeckText(deck: Deck, cards: List<Flashcard>): String {
    val blocks = cards.joinToString("\n\n") { card ->
        "Title: ${card.title}\nClue: ${card.description}"
    }
    return "ReCollect deck: ${deck.name} (${cardCountText(cards.size)})\n\n$blocks"
}

// Opens the Android share sheet (Messenger, Gmail, Bluetooth, Nearby Share, ...)
fun shareText(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share deck"))
}
