package ph.edu.comteq.recollect.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import ph.edu.comteq.recollect.data.ReviewMode
import ph.edu.comteq.recollect.data.ReviewType

@Composable
fun StartReviewDialog(
    onDismissRequest: () -> Unit,
    onConfirm: (ReviewMode, ReviewType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text("Start review")
        },
        text = {
            Text("Survival gives you 3 lives and ends when they run out.")
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(ReviewMode.SURVIVAL, ReviewType.ALL)
                }
            ) {
                Text("Survival")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onConfirm(ReviewMode.NORMAL, ReviewType.ALL)
                }
            ) {
                Text("Normal")
            }
        }
    )
}
