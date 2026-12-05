package ph.edu.comteq.recollect.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ph.edu.comteq.recollect.data.Flashcard
import ph.edu.comteq.recollect.data.SessionResult
import ph.edu.comteq.recollect.ui.components.TimerBar
import ph.edu.comteq.recollect.ui.theme.CorrectGreen
import ph.edu.comteq.recollect.ui.theme.WrongRed
import ph.edu.comteq.recollect.util.Haptics

// Screen for enumeration review mode where users type all deck titles one by one.
@Composable
fun EnumerationScreen(
    cards: List<Flashcard>,
    survival: Boolean,
    timed: Boolean,
    paused: Boolean,
    onAnswered: (Flashcard, Boolean) -> Unit,
    onFinished: (SessionResult) -> Unit,
    startingLives: Int = STARTING_LIVES,
    leftoverMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val found = remember { mutableStateListOf<Flashcard>() }
    var typed by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var feedbackIsGood by remember { mutableStateOf(true) }
    var lives by remember { mutableStateOf(startingLives) }
    var finished by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isPaused by rememberUpdatedState(paused) // always the latest value, even inside the timer
    var secondsLeft by remember { mutableStateOf(SECONDS_PER_CARD) }
    var entryCount by remember { mutableStateOf(0) } // goes up after every entry, which restarts the clock

    // Finalizes review session and records stats for all deck cards.
    fun finish() {
        if (finished) return
        finished = true
        val missed = cards.filter { card -> found.none { it.id == card.id } }
        cards.filter { card -> found.none { it.id == card.id } }.forEach { card ->
            onAnswered(card, false)
        }
        onFinished(SessionResult(found.size, cards.size, missed, survival, lives))
    }

    // Validates typed answer against remaining deck titles and updates lives.
    fun submit() {
        if (typed.isBlank()) return

        val match = cards.firstOrNull { card ->
            isCorrectAnswer(typed, card.title) && found.none { it.id == card.id }
        }
        val alreadyListed = found.any { isCorrectAnswer(typed, it.title) }

        if (match != null) {
            found.add(match)
            onAnswered(match, true)
            feedback = "Correct!"
            feedbackIsGood = true
        } else if (alreadyListed) {
            feedback = "You already listed that one."
            feedbackIsGood = false
        } else {
            feedback = if (leftoverMode) "Not one of the remaining titles." else "Not in this deck."
            feedbackIsGood = false
            Haptics.vibrate(context, 200)
            if (survival) lives--
        }
        typed = ""

        if (found.size == cards.size || (survival && lives == 0)) {
            finish()
        }
        entryCount++
    }

    LaunchedEffect(entryCount, finished) {
        if (timed && !finished && cards.isNotEmpty()) {
            secondsLeft = SECONDS_PER_CARD
            while (secondsLeft > 0) {
                delay(1000L)
                if (isPaused) continue
                secondsLeft--
                if (secondsLeft in 1..5) Haptics.vibrate(context, 100)
            }
            // time is up
            feedback = "Time's up!"
            feedbackIsGood = false
            Haptics.vibrate(context, 200)
            if (survival) {
                lives--
                if (lives == 0) finish() else entryCount++
            } else {
                finish()
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (cards.isEmpty()) {
            item {
                Text("This deck has no cards to review yet.")
            }
        } else {
            item {
                Text(
                    text = if (leftoverMode) {
                        "List the ${cards.size} titles that were not asked in this quiz"
                    } else {
                        "List all ${cards.size} titles in this deck"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (timed) {
                item {
                    TimerBar(
                        secondsLeft = secondsLeft,
                        totalSeconds = SECONDS_PER_CARD
                    )
                }
            }
            if (survival) {
                item {
                    Text("Lives: " + "❤\uFE0F".repeat(lives))
                }
            }
            item {
                Text("Found ${found.size} of ${cards.size}")
            }
            item {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    label = { Text("Type a title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    text = if (feedback.isEmpty()) " " else feedback,
                    color = if (feedbackIsGood) CorrectGreen else WrongRed
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { submit() }) {
                        Text("Add")
                    }
                    OutlinedButton(onClick = { finish() }) {
                        Text("Finish")
                    }
                }
            }
            items(found) { card ->
                Text(
                    text = "✓ ${card.title}",
                    color = CorrectGreen
                )
            }
        }
    }
}
