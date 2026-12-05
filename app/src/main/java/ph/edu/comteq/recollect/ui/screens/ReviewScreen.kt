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
import ph.edu.comteq.recollect.model.ReviewType
import ph.edu.comteq.recollect.ui.components.TimerBar
import ph.edu.comteq.recollect.ui.theme.CorrectGreen
import ph.edu.comteq.recollect.ui.theme.WrongRed
import ph.edu.comteq.recollect.util.Haptics

@Composable
fun ReviewScreen(
    cards: List<Flashcard>, // the cards of the deck
    type: ReviewType,
    survival: Boolean, // true = Survival mode
    timed: Boolean, // true = Time Trial
    paused: Boolean, // true while the end-review dialog is open
    onAnswered: (Flashcard, Boolean) -> Unit,
    onFinished: (SessionResult) -> Unit,
    modifier: Modifier = Modifier
) {
    // Built once per session. Every question is a card plus the review type it is asked in.
    val plan = remember { buildPlan(cards, type) }
    val questions = plan.questions

    var index by remember { mutableStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<String?>(null) } // Multiple choice: the tapped choice
    var pickedTrue by remember { mutableStateOf<Boolean?>(null) } // True or false: the tapped button
    var wasCorrect by remember { mutableStateOf<Boolean?>(null) }
    var score by remember { mutableStateOf(0) }
    var lives by remember { mutableStateOf(STARTING_LIVES) }
    var secondsLeft by remember { mutableStateOf(SECONDS_PER_CARD) }
    var timedOut by remember { mutableStateOf(false) }
    // Mixed: the result of the questions, kept while the final Enumeration is shown
    var questionsResult by remember { mutableStateOf<SessionResult?>(null) }
    val missed = remember { mutableStateListOf<Flashcard>() }
    val context = LocalContext.current
    val isPaused by rememberUpdatedState(paused) // always the latest value, even inside the timer

    // No question means the session is over. In Survival mode it also ends
    // when lives hit 0, but only after the feedback is done (wasCorrect == null),
    // so the player still sees the right answer for the last mistake.
    val outOfLives = survival && lives == 0 && wasCorrect == null
    val question = if (outOfLives) null else questions.getOrNull(index)
    val card = question?.card
    val questionType = question?.type ?: type
    val position = index + 1

    // Fill in the blank: built once per card, so it doesn't change on every redraw
    val blank = remember(card?.id) { card?.let { buildBlank(it) } }
    val rightAnswer = when {
        questionType == ReviewType.FILL_IN_THE_BLANK && blank != null -> blank.answer
        questionType == ReviewType.DEFINITION -> card?.description ?: ""
        else -> card?.title ?: ""
    }
    // The big text on the screen
    val promptText = when {
        card == null -> ""
        questionType == ReviewType.FILL_IN_THE_BLANK && blank != null -> blank.text
        questionType == ReviewType.DEFINITION -> card.title
        else -> card.description
    }

    // Shared by every review type: save the result of one answer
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
        timedOut = false
        wasCorrect = null
    }

    val sessionOver = questions.isNotEmpty() && question == null
    LaunchedEffect(sessionOver) {
        if (sessionOver) {
            val part = SessionResult(score, index, missed.toList(), survival, lives)
            if (plan.enumerationCards.isNotEmpty() && lives > 0) {
                questionsResult = part // Mixed: the Enumeration comes next
            } else {
                onFinished(part)
            }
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

    val enumerationStage = questionsResult
    if (enumerationStage != null) {
        // Mixed: the last part of the quiz
        EnumerationScreen(
            cards = plan.enumerationCards,
            survival = survival,
            timed = timed,
            paused = paused,
            onAnswered = onAnswered,
            onFinished = { second ->
                onFinished(mergeResults(enumerationStage, second))
            },
            startingLives = enumerationStage.livesLeft,
            leftoverMode = true,
            modifier = modifier
        )
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (questions.isEmpty()) {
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
                    Text("Card $position of ${questions.size}")
                }
                if (type == ReviewType.MIXED) {
                    // Mixed: say which review type this question is
                    item {
                        Text(
                            text = questionType.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (questionType == ReviewType.FILL_IN_THE_BLANK) {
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
                        text = promptText,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                }

                when (questionType) {
                    ReviewType.MULTIPLE_CHOICE -> {
                        item {
                            // remember per card, so the choices don't reshuffle on every redraw
                            val choices = remember(card.id) { buildChoices(card, cards) }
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
                    }
                    ReviewType.TRUE_OR_FALSE -> {
                        item {
                            // remember per card, so the statement doesn't change on every redraw
                            val statement = remember(card.id) { buildStatement(card, cards) }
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
                    }
                    else -> {
                        // Identification, Fill in the blank, and Definition: type the answer
                        item {
                            OutlinedTextField(
                                value = typed,
                                onValueChange = { typed = it },
                                label = {
                                    Text(
                                        if (questionType == ReviewType.DEFINITION) {
                                            "Your definition"
                                        } else {
                                            "Your answer"
                                        }
                                    )
                                },
                                singleLine = questionType != ReviewType.DEFINITION,
                                minLines = if (questionType == ReviewType.DEFINITION) 3 else 1,
                                enabled = wasCorrect == null,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
                            null -> " " // keeps the space so nothing jumps
                        },
                        color = if (wasCorrect == false) WrongRed else CorrectGreen,
                        textAlign = TextAlign.Center
                    )
                }

                // Multiple choice and True or false answer by tapping, so they only need Next
                val showButton = (questionType != ReviewType.MULTIPLE_CHOICE &&
                    questionType != ReviewType.TRUE_OR_FALSE) || wasCorrect != null
                if (showButton) {
                    item {
                        Button(
                            onClick = {
                                if (wasCorrect == null) {
                                    val correct = if (questionType == ReviewType.DEFINITION) {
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
}

// One answer button for Multiple choice and True or false. After answering, the right
// choice turns green and a wrong pick turns red.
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
            if (!answered) onClick() // locked after the first tap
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
