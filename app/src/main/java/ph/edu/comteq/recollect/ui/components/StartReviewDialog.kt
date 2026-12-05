package ph.edu.comteq.recollect.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ph.edu.comteq.recollect.model.MIXED_MIN_CARDS
import ph.edu.comteq.recollect.model.ReviewMode
import ph.edu.comteq.recollect.model.ReviewType

// Decks smaller than this make choice-based quizzes too easy
private const val SMALL_DECK_SIZE = 4

@Composable
fun StartReviewDialog(
    cardCount: Int,
    onDismiss: () -> Unit,
    onStart: (ReviewType, ReviewMode) -> Unit
) {
    var selectedType by remember { mutableStateOf(ReviewType.IDENTIFICATION) }
    var selectedMode by remember { mutableStateOf(ReviewMode.NORMAL) }

    // Fewest cards each review type needs
    val minCards = when (selectedType) {
        ReviewType.MIXED -> MIXED_MIN_CARDS
        ReviewType.MULTIPLE_CHOICE, ReviewType.TRUE_OR_FALSE -> 2
        else -> 1
    }
    val notEnoughCards = cardCount < minCards
    val needsTwoCards = selectedType == ReviewType.MULTIPLE_CHOICE ||
        selectedType == ReviewType.TRUE_OR_FALSE
    val tooEasyWarning = needsTwoCards && cardCount in 2 until SMALL_DECK_SIZE

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Start review",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                SectionLabel(text = "Review type")
                ReviewType.entries.forEach { type ->
                    OptionRow(
                        label = type.label,
                        description = null,
                        selected = type == selectedType,
                        onClick = { selectedType = type }
                    )
                }

                if (selectedType == ReviewType.MIXED) {
                    Text(
                        text = "Each card is asked once, in a random review type. A deck of 7 or more cards may end with an enumeration of the cards that were not asked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SectionLabel(text = "Review mode")
                ReviewMode.entries.forEach { mode ->
                    OptionRow(
                        label = mode.label,
                        description = mode.description,
                        selected = mode == selectedMode,
                        onClick = { selectedMode = mode }
                    )
                }

                if (notEnoughCards) {
                    Text(
                        text = if (cardCount < 1) {
                            "Add at least 1 card to start."
                        } else {
                            "This review type needs at least $minCards cards."
                        },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                } else if (tooEasyWarning) {
                    Text(
                        text = "This deck has very few cards, so the quiz will be too easy.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onStart(selectedType, selectedMode) },
                enabled = !notEnoughCards
            ) {
                Text(text = "Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun OptionRow(
    label: String,
    description: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
