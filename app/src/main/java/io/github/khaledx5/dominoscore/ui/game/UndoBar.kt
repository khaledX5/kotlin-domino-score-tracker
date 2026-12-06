package io.github.khaledx5.dominoscore.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.domain.model.ScoreOperationType
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import io.github.khaledx5.dominoscore.ui.theme.Spacing

/**
 * "Sara +5 · Undo" for a few seconds after a move was saved. It keeps the last move it showed
 * while it slides away, so the text never jumps to empty on the way out.
 */
@Composable
fun UndoBar(undo: UndoUi?, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(undo) }
    if (undo != null) shown = undo
    AnimatedVisibility(
        visible = undo != null,
        modifier = modifier,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        shown?.let { move -> UndoBarContent(move = move, onUndo = onUndo) }
    }
}

@Composable
private fun UndoBarContent(move: UndoUi, onUndo: () -> Unit) {
    val text = when (move.type) {
        ScoreOperationType.ADD -> stringResource(R.string.undo_added, move.playerName, move.amount)
        ScoreOperationType.PENALTY -> stringResource(R.string.undo_penalty, move.playerName, move.amount)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.l, end = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onUndo) {
                Text(
                    text = stringResource(R.string.undo),
                    color = MaterialTheme.colorScheme.inversePrimary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Preview
@Composable
private fun UndoBarPreview() {
    DominoTheme {
        UndoBar(undo = UndoUi("Sara", ScoreOperationType.ADD, 5), onUndo = {})
    }
}
