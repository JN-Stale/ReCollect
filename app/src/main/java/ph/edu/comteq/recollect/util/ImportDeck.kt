package ph.edu.comteq.recollect.util

data class ImportedDeck(
    val name: String,
    val cards: List<Pair<String, String>> // title to description
)

// One card line, like: 1. Jose Rizal - National hero who wrote Noli Me Tangere
private val cardLine = Regex("^\\d+\\.\\s+(.+?)\\s+-\\s+(.+)$")

// Reads the text made by buildDeckText. Returns null if it isn't a ReCollect deck.
fun parseDeckText(text: String): ImportedDeck? {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }

    val header = lines.firstOrNull { it.startsWith("ReCollect deck:", ignoreCase = true) }
        ?: return null
    // "ReCollect deck: Computer Parts (12 cards)" becomes "Computer Parts"
    val name = header
        .substringAfter(":")
        .replace(Regex("\\s*\\(\\d+ cards?\\)\\s*$"), "")
        .trim()
    if (name.isEmpty()) return null

    val cards = lines
        .mapNotNull { line -> cardLine.matchEntire(line) }
        .map { match -> Pair(match.groupValues[1].trim(), match.groupValues[2].trim()) }
        .distinctBy { it.first.lowercase() } // same title twice: keep the first
    if (cards.isEmpty()) return null

    return ImportedDeck(name, cards)
}
