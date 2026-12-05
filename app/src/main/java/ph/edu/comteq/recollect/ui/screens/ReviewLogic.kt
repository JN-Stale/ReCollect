package ph.edu.comteq.recollect.ui.screens

import ph.edu.comteq.recollect.data.Flashcard
import ph.edu.comteq.recollect.data.SessionResult
import ph.edu.comteq.recollect.data.isIgnoredWord
import ph.edu.comteq.recollect.data.wordPattern
import ph.edu.comteq.recollect.model.ReviewType
import kotlin.math.ceil
import kotlin.random.Random

const val STARTING_LIVES = 3
const val SECONDS_PER_CARD = 15
const val DEFINITION_PASS_RATIO = 0.6
const val ENUMERATION_MIN = 5 // Mixed: the fewest cards in its Enumeration question

// ---------- Checking answers ----------

// Case-insensitive, ignores spaces at the start and end
fun isCorrectAnswer(typed: String, title: String): Boolean =
    typed.trim().equals(title.trim(), ignoreCase = true)

// The key words of a description, lowercase and without duplicates
fun definitionKeywords(description: String): Set<String> {
    val words = wordPattern.findAll(description).map { it.value }.toList()
    val important = words.filter { isImportantWord(it) }
    val keywords = words.filter { !isIgnoredWord(it) }

    // Best: important words. Then any non-filler word. Last resort: any word.
    return important.ifEmpty { keywords }.ifEmpty { words }
        .map { it.lowercase() }
        .toSet()
}

// Counts the description's key words found in the typed answer.
// Word order and extra words don't matter, but spelling does.
fun isCorrectDefinition(typed: String, description: String): Boolean {
    val keywords = definitionKeywords(description)
    if (keywords.isEmpty()) return false

    val typedWords = wordPattern.findAll(typed).map { it.value.lowercase() }.toSet()
    val found = keywords.count { it in typedWords }
    val needed = maxOf(1, ceil(keywords.size * DEFINITION_PASS_RATIO).toInt())
    return found >= needed
}

// ---------- Question order ----------

// How often a card should come up. New cards start at 3, each miss adds 2,
// each correct answer takes away 1, and the weight never drops below 1.
fun reviewWeight(card: Flashcard): Int {
    return maxOf(1, 3 + 2 * card.timesIncorrect - card.timesCorrect)
}

// Random order, but cards with a bigger weight tend to come first.
// Score is weight x a random number between 0 and 1. Highest score goes first.
fun weightedOrder(cards: List<Flashcard>): List<Flashcard> {
    // One random score per card, worked out once before sorting
    val scores = cards.associateWith { card ->
        reviewWeight(card) * Random.nextDouble()
    }
    return cards.sortedByDescending { card -> scores.getValue(card) }
}

// ---------- Building questions ----------

// Multiple choice: the right title plus up to 3 other titles from the same deck, shuffled
fun buildChoices(card: Flashcard, deckCards: List<Flashcard>): List<String> {
    val others = deckCards
        .filter { !it.title.equals(card.title, ignoreCase = true) }
        .map { it.title }
        .distinct()
        .shuffled()
        .take(3)
    return (others + card.title).shuffled()
}

// True or false: half the time show the card's own title, otherwise a title from another card.
// Returns the title to show and whether the pair is really correct.
fun buildStatement(card: Flashcard, deckCards: List<Flashcard>): Pair<String, Boolean> {
    val others = deckCards.filter { !it.title.equals(card.title, ignoreCase = true) }
    return if (others.isEmpty() || Random.nextBoolean()) {
        Pair(card.title, true)
    } else {
        Pair(others.random().title, false)
    }
}

// Fill in the blank: the description with one word hidden, and the word that was hidden
data class BlankQuestion(
    val text: String,
    val answer: String
)

// A word worth hiding: not a filler word, and not a tiny word like "La" or "Me".
// Short all-capital words (RAM, CPU) and numbers still count.
fun isImportantWord(word: String): Boolean {
    if (isIgnoredWord(word)) return false
    val isAcronym = word.length >= 2 && word.all { it.isUpperCase() || it.isDigit() }
    val hasDigit = word.any { it.isDigit() }
    return word.length >= 4 || isAcronym || hasDigit
}

fun buildBlank(card: Flashcard): BlankQuestion {
    val words = wordPattern.findAll(card.description).toList()
    val important = words.filter { isImportantWord(it.value) }
    val keywords = words.filter { !isIgnoredWord(it.value) }

    // Best: important words. Then any non-filler word. Last resort: any word.
    val chosen = important.ifEmpty { keywords }.ifEmpty { words }.randomOrNull()
        ?: return BlankQuestion("_____", card.description.trim()) // description has no words at all

    // Only this one spot is hidden. Other copies of the same word stay visible.
    val hidden = card.description.replaceRange(chosen.range, "_____")
    return BlankQuestion(hidden, chosen.value)
}

// ---------- Sessions ----------

// One question: a card and the review type it is asked in
data class Question(
    val card: Flashcard,
    val type: ReviewType
)

// What a session asks. Mixed can also keep cards back for one Enumeration at the end.
data class ReviewPlan(
    val questions: List<Question>,
    val enumerationCards: List<Flashcard> = emptyList()
)

fun buildPlan(cards: List<Flashcard>, type: ReviewType): ReviewPlan {
    return if (type == ReviewType.MIXED) {
        buildMixedPlan(cards)
    } else {
        ReviewPlan(weightedOrder(cards).map { card -> Question(card, type) })
    }
}

// Mixed: every card is asked once, in a random review type. Because a card is used
// only once, a card asked as Multiple choice is never asked again as Identification.
// Sometimes (7 or more cards) at least ENUMERATION_MIN cards are held back for one
// Enumeration at the end: "list the titles that were not asked in this quiz".
fun buildMixedPlan(cards: List<Flashcard>): ReviewPlan {
    val ordered = weightedOrder(cards)

    // The enumeration needs ENUMERATION_MIN cards, and 2 cards stay for the other questions
    val canEnumerate = ordered.size >= ENUMERATION_MIN + 2
    val enumerationSize = if (canEnumerate && Random.nextBoolean()) {
        Random.nextInt(ENUMERATION_MIN, ordered.size - 1) // from 5 up to size - 2
    } else {
        0
    }

    val questionCards = ordered.take(ordered.size - enumerationSize)
    val enumerationCards = ordered.drop(ordered.size - enumerationSize)

    val questionTypes = listOf(
        ReviewType.MULTIPLE_CHOICE,
        ReviewType.IDENTIFICATION,
        ReviewType.FILL_IN_THE_BLANK,
        ReviewType.TRUE_OR_FALSE,
        ReviewType.DEFINITION
    )
    val questions = questionCards.map { card ->
        Question(card, questionTypes.random())
    }
    return ReviewPlan(questions, enumerationCards)
}

// Mixed: the questions part and the enumeration part become one result
fun mergeResults(first: SessionResult, second: SessionResult): SessionResult {
    return SessionResult(
        correct = first.correct + second.correct,
        answered = first.answered + second.answered,
        missed = first.missed + second.missed,
        survival = second.survival,
        livesLeft = second.livesLeft
    )
}
