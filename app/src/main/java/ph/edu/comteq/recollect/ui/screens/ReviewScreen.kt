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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ph.edu.comteq.recollect.data.Flashcard
import ph.edu.comteq.recollect.data.SessionResult
import ph.edu.comteq.recollect.data.isIgnoredWord
import ph.edu.comteq.recollect.data.wordPattern
import ph.edu.comteq.recollect.model.ReviewType
import ph.edu.comteq.recollect.ui.theme.CorrectGreen
import ph.edu.comteq.recollect.ui.theme.WrongRed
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

// Generates a fill-in-the-blank question by masking a non-ignored keyword in the description.
fun buildBlank(card: Flashcard): BlankQuestion {
    val words = wordPattern.findAll(card.description).toList()
    val keywords = words.filter { !isIgnoredWord(it.value) }
    val chosen = keywords.ifEmpty { words }.randomOrNull()
        ?: return BlankQuestion(card.description, card.title)
    val hidden = card.description.replaceRange(chosen.range, "_____")
    return BlankQuestion(hidden, chosen.value)
}

// Initial life count for survival mode.
const val STARTING_LIVES = 3

@Composable
fun ReviewScreen(
    cards: List<Flashcard>,
    type: ReviewType,
    survival: Boolean,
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

    // Determines current card or ends session when out of cards or lives.
    val outOfLives = survival && lives == 0 && wasCorrect == null
    val card = if (outOfLives) null else sessionCards.getOrNull(index)
    val position = index + 1

    // Caches fill-in-the-blank question and determines expected answer per card.
    val blank = remember(card?.id) { card?.let { buildBlank(it) } }
    val rightAnswer = if (type == ReviewType.FILL_IN_THE_BLANK && blank != null) {
        blank.answer
    } else {
        card?.title ?: ""
    }

    // Records the answer result and updates state.
    fun recordResult(card: Flashcard, correct: Boolean) {
        wasCorrect = correct
        if (correct) {
            score++
        } else {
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
            item {
                Text("Card $position of ${sessionCards.size}")
            }
            item {
                Text(
                    text = if (type == ReviewType.FILL_IN_THE_BLANK && blank != null) {
                        blank.text
                    } else {
                        card.description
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
                        label = { Text("Your answer") },
                        singleLine = true,
                        enabled = wasCorrect == null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text(
                    text = when (wasCorrect) {
                        true -> "Correct!"
                        false -> "Incorrect. The answer is: $rightAnswer"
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
                                recordResult(card, isCorrectAnswer(typed, rightAnswer))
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
