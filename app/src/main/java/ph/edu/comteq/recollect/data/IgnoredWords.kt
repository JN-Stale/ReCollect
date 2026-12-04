package ph.edu.comteq.recollect.data

// One shared list. Fill in the blank never hides these words,
// and Definition will never count them.
val ignoredWords = setOf(
    // Articles
    "a", "an", "the",
    // Forms of "to be" and helpers
    "is", "are", "was", "were", "be", "been", "has", "have", "had", "do", "does",
    // Prepositions
    "of", "to", "in", "on", "at", "by", "for", "with", "from", "as", "into", "about",
    // Conjunctions and linking words
    "and", "or", "but", "so", "that", "which", "than", "then",
    // Pronouns and pointers
    "it", "its", "this", "these", "those", "they", "them", "their",
    // Extra filler words common in descriptions
    "while", "when", "where", "often", "also", "such", "called", "known", "each", "other"
)

// A word is letters or digits, and may have an inner ' or - (Android's, Lapu-Lapu)
val wordPattern = Regex("[\\p{L}\\p{N}]+(?:['’-][\\p{L}\\p{N}]+)*")

// Checks if a given word is contained in the ignored words list.
fun isIgnoredWord(word: String): Boolean = word.lowercase() in ignoredWords
