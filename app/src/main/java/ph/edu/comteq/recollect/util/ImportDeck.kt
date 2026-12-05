package ph.edu.comteq.recollect.util

data class ImportedDeck(
    val name: String,
    val cards: List<Pair<String, String>> // title to description
)

// Reads the text made by buildDeckText. Returns null if it isn't a ReCollect deck.
fun parseDeckText(text: String): ImportedDeck? {
    val lines = text.lines().map { it.trim() }

    val header = lines.firstOrNull { it.startsWith("ReCollect deck:", ignoreCase = true) }
        ?: return null
    // "ReCollect deck: Computer Parts (12 cards)" becomes "Computer Parts"
    val name = header
        .substringAfter(":")
        .replace(Regex("\\s*\\(\\d+ cards?\\)\\s*$"), "")
        .trim()
    if (name.isEmpty()) return null

    val cards = mutableListOf<Pair<String, String>>()
    var currentTitle: String? = null
    var currentClue = ""

    // Saves the card being read, if it has both a title and a clue
    fun saveCard() {
        val title = currentTitle
        if (title != null && title.isNotBlank() && currentClue.isNotBlank()) {
            cards.add(Pair(title, currentClue.trim()))
        }
        currentTitle = null
        currentClue = ""
    }

    for (line in lines) {
        when {
            line.startsWith("Title:") -> {
                saveCard()
                currentTitle = line.removePrefix("Title:").trim()
            }
            line.startsWith("Clue:") -> {
                currentClue = line.removePrefix("Clue:").trim()
            }
            // a clue that continues on the next line
            line.isNotEmpty() && currentTitle != null && currentClue.isNotEmpty() -> {
                currentClue += "\n" + line
            }
        }
    }
    saveCard()

    val uniqueCards = cards.distinctBy { it.first.lowercase() } // same title twice: keep the first
    if (uniqueCards.isEmpty()) return null

    return ImportedDeck(name, uniqueCards)
}
