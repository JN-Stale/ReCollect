package ph.edu.comteq.recollect.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ph.edu.comteq.recollect.data.Flashcard
import ph.edu.comteq.recollect.data.SessionResult
import ph.edu.comteq.recollect.data.isIgnoredWord
import ph.edu.comteq.recollect.data.wordPattern
import ph.edu.comteq.recollect.model.ReviewType
import ph.edu.comteq.recollect.ui.components.TimerBar
import ph.edu.comteq.recollect.ui.theme.CorrectGreen
import ph.edu.comteq.recollect.ui.theme.WrongRed
import ph.edu.comteq.recollect.util.Haptics
import kotlin.math.ceil
import kotlin.random.Random

// Compares typed answer with title case-insensitively.
fun isCorrectAnswer(typed: String, title: String): Boolean =
    typed.trim().equals(title.trim(), ignoreCase = true)

// Calculates card review weight based on accuracy history.
fun reviewWeight(card: Flashcard): Int {
    return maxOf(1, 3 + 2 * card.timesIncorrect - card.timesCorrect)
}

// Sorts cards in weighted pseudo-random review order.
fun weightedOrder(cards: List<Flashcard>): List<Flashcard> {
    val scores = cards.associateWith { card ->
        reviewWeight(card) * Random.nextDouble()
    }
    return cards.sortedByDescending { card -> scores.getValue(card) }
}

// Generates multiple choice options containing the correct answer and distractor titles.
fun buildChoices(card: Flashcard, deckCards: List<Flashcard>): List<String> {
    val others = deckCards
        .filter { !it.title.equals(card.title, ignoreCase = true) }
        .map { it.title }
        .distinct()
        .shuffled()
        .take(3)
    return (others + card.title).shuffled()
}

// Generates a true or false statement for a card by selecting its title or a distractor.
fun buildStatement(card: Flashcard, deckCards: List<Flashcard>): Pair<String, Boolean> {
    val others = deckCards.filter { !it.title.equals(card.title, ignoreCase = true) }
    return if (others.isEmpty() || Random.nextBoolean()) {
        Pair(card.title, true)
    } else {
        Pair(others.random().title, false)
    }
}

// Holds fill-in-the-blank question prompt text and hidden word answer.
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

// Definition: the share of the description's key words the answer must contain.
// Raise it to make Definition harder, lower it to make it easier.
const val DEFINITION_PASS_RATIO = 0.6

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

// Initial life count for survival mode.
const val STARTING_LIVES = 3
const val SECONDS_PER_CARD = 15

@Composable
fun ReviewScreen(
    cards: List<Flashcard>,
    type: ReviewType,
    survival: Boolean,
    timed: Boolean,
    paused: Boolean,
    onAnswered: (Flashcard, Boolean) -> Unit,
    onFinished: (SessionResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val sessionCards = remember { weightedOrder(cards) }
    var index by remember { mutableStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<String?>(null) }
    var pickedTrue by remember { mutableStateOf<Boolean?>(null) }
    var wasCorrect by remember { mutableStateOf<Boolean?>(null) }
    var score by remember { mutableStateOf(0) }
    var lives by remember { mutableStateOf(STARTING_LIVES) }
    val missed = remember { mutableStateListOf<Flashcard>() }
    val context = LocalContext.current
    val isPaused by rememberUpdatedState(paused) // always the latest value, even inside the timer
    var secondsLeft by remember { mutableStateOf(SECONDS_PER_CARD) }
    var timedOut by remember { mutableStateOf(false) }

    // Determines current card or ends session when out of cards or lives.
    val outOfLives = survival && lives == 0 && wasCorrect == null
    val card = if (outOfLives) null else sessionCards.getOrNull(index)
    val position = index + 1

    // Caches fill-in-the-blank question and determines expected answer per card.
    val blank = remember(card?.id) { card?.let { buildBlank(it) } }
    val rightAnswer = when {
        type == ReviewType.FILL_IN_THE_BLANK && blank != null -> blank.answer
        type == ReviewType.DEFINITION -> card?.description ?: ""
        else -> card?.title ?: ""
    }

    // Records the answer result and updates state.
    fun recordResult(card: Flashcard, correct: Boolean) {
        wasCorrect = correct
        if (correct) {
            score++
        } else {
            Haptics.vibrate(context, 200)
            missed.add(card)
            if (survival) lives--
        }
        onAnswered(card, correct)
    }

    fun goToNextCard() {
        index++
        typed = ""
        picked = null
        pickedTrue = null
        wasCorrect = null
        timedOut = false
    }

    val sessionOver = sessionCards.isNotEmpty() && card == null
    LaunchedEffect(sessionOver) {
        if (sessionOver) {
            onFinished(SessionResult(score, index, missed.toList(), survival, lives))
        }
    }

    LaunchedEffect(wasCorrect) {
        val result = wasCorrect
        if (result != null) {
            delay(if (result) 1000L else 2500L)
            goToNextCard()
        }
    }

    // Time Trial: counts down once per second while the card waits for an answer.
    // It restarts for every new card and stops as soon as the card is answered.
    LaunchedEffect(index, wasCorrect) {
        if (timed && wasCorrect == null && card != null) {
            secondsLeft = SECONDS_PER_CARD
            while (secondsLeft > 0) {
                delay(1000L)
                if (isPaused) continue // the end-review dialog is open, so the clock waits
                secondsLeft--
                // one short vibration per second for the last 5 seconds
                if (secondsLeft in 1..5) Haptics.vibrate(context, 100)
            }
            // time is up: counts as a wrong answer (and costs a life in Survival)
            timedOut = true
            recordResult(card, false)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (sessionCards.isEmpty()) {
            item {
                Text("This deck has no cards to review yet.")
            }
        } else if (card != null) {
            if (survival) {
                item {
                    Text("Lives: " + "❤\uFE0F".repeat(lives))
                }
            }
            if (timed) {
                item {
                    TimerBar(
                        secondsLeft = secondsLeft,
                        totalSeconds = SECONDS_PER_CARD
                    )
                }
            }
            item {
                Text("Card $position of ${sessionCards.size}")
            }
            if (type == ReviewType.FILL_IN_THE_BLANK) {
                item {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
            item {
                Text(
                    text = when {
                        type == ReviewType.FILL_IN_THE_BLANK && blank != null -> blank.text
                        type == ReviewType.DEFINITION -> card.title
                        else -> card.description
                    },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }

            if (type == ReviewType.MULTIPLE_CHOICE) {
                item {
                    // Caches multiple choice options per card.
                    val choices = remember(card.id) { buildChoices(card, sessionCards) }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        choices.forEach { choice ->
                            ChoiceButton(
                                text = choice,
                                isRightChoice = choice == card.title,
                                isPicked = choice == picked,
                                answered = wasCorrect != null,
                                onClick = {
                                    picked = choice
                                    recordResult(card, choice == card.title)
                                }
                            )
                        }
                    }
                }
            } else if (type == ReviewType.TRUE_OR_FALSE) {
                item {
                    // Caches true or false statement per card.
                    val statement = remember(card.id) { buildStatement(card, sessionCards) }
                    val shownTitle = statement.first
                    val isPairCorrect = statement.second

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Is the answer \"$shownTitle\"?",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf(true, false).forEach { choice ->
                                ChoiceButton(
                                    text = if (choice) "True" else "False",
                                    isRightChoice = choice == isPairCorrect,
                                    isPicked = choice == pickedTrue,
                                    answered = wasCorrect != null,
                                    onClick = {
                                        pickedTrue = choice
                                        recordResult(card, choice == isPairCorrect)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                // Text input field for non-choice review types.
                item {
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        label = {
                            Text(if (type == ReviewType.DEFINITION) "Your definition" else "Your answer")
                        },
                        singleLine = type != ReviewType.DEFINITION,
                        minLines = if (type == ReviewType.DEFINITION) 3 else 1,
                        enabled = wasCorrect == null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text(
                    text = when (wasCorrect) {
                        true -> "Correct!"
                        false -> if (timedOut) {
                            "Time's up! The answer is: $rightAnswer"
                        } else {
                            "Incorrect. The answer is: $rightAnswer"
                        }
                        null -> " "
                    },
                    color = if (wasCorrect == false) WrongRed else CorrectGreen,
                    textAlign = TextAlign.Center
                )
            }

            // Controls visibility of check/next button.
            val showButton = (type != ReviewType.MULTIPLE_CHOICE && type != ReviewType.TRUE_OR_FALSE) ||
                wasCorrect != null
            if (showButton) {
                item {
                    Button(
                        onClick = {
                            if (wasCorrect == null) {
                                val correct = if (type == ReviewType.DEFINITION) {
                                    isCorrectDefinition(typed, card.description)
                                } else {
                                    isCorrectAnswer(typed, rightAnswer)
                                }
                                recordResult(card, correct)
                            } else {
                                goToNextCard()
                            }
                        }
                    ) {
                        Text(if (wasCorrect == null) "Check" else "Next")
                    }
                }
            }
        }
    }
}

// Renders a styled option button.
@Composable
private fun ChoiceButton(
    text: String,
    isRightChoice: Boolean,
    isPicked: Boolean,
    answered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val showsResult = answered && (isRightChoice || isPicked)
    val containerColor = when {
        answered && isRightChoice -> CorrectGreen
        answered && isPicked -> WrongRed
        else -> MaterialTheme.colorScheme.primary
    }

    Button(
        onClick = {
            if (!answered) onClick()
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = if (showsResult) Color.White else MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier
    ) {
        Text(text)
    }
}
