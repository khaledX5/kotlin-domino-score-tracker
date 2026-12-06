package io.github.khaledx5.dominoscore.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.ui.theme.DominoThemeExtras
import io.github.khaledx5.dominoscore.ui.theme.Spacing
import io.github.khaledx5.dominoscore.ui.theme.forNumbers

/**
 * The last check before a score is saved: who, how much, and the score before and after.
 * Cancel goes back to the amounts; only Confirm writes anything.
 */
@Composable
fun ScoreConfirmDialog(
    playerName: String,
    type: ScoreOperationType,
    amount: Int,
    currentScore: Int?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPenalty = type == ScoreOperationType.PENALTY
    val gameColors = DominoThemeExtras.gameColors
    val accent = if (isPenalty) gameColors.penalty else gameColors.add
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        title = {
            Text(
                text = stringResource(
                    if (isPenalty) R.string.score_confirm_penalty_title else R.string.score_confirm_add_title,
                    playerName,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                Text(
                    text = stringResource(
                        if (isPenalty) R.string.score_delta_penalty else R.string.score_delta_add,
                        amount,
                    ),
                    style = MaterialTheme.typography.displaySmall.forNumbers(),
                    color = accent,
                )
                currentScore?.let { before ->
                    val after = if (isPenalty) before - amount else before + amount
                    Text(
                        text = stringResource(R.string.score_confirm_change, before, after),
                        style = MaterialTheme.typography.titleMedium.forNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                Text(stringResource(R.string.score_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}
