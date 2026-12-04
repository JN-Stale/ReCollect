package ph.edu.comteq.recollect.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ph.edu.comteq.recollect.ui.theme.WrongRed

// Seconds left and a bar that shrinks. Turns red for the last 5 seconds.
@Composable
fun TimerBar(
    secondsLeft: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier
) {
    val color = if (secondsLeft <= 5) WrongRed else MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$secondsLeft s",
            color = color,
            style = MaterialTheme.typography.titleMedium
        )
        LinearProgressIndicator(
            progress = secondsLeft / totalSeconds.toFloat(),
            color = color,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
