package io.github.khaledx5.dominoscore.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import io.github.khaledx5.dominoscore.ui.theme.Spacing

/**
 * The widget can't be switched on and off like a sound: Android lets only the person add or
 * remove it. So this offers the launcher's "Add" dialog, or says how to remove it once it's there.
 */
@Composable
fun WidgetOptions(status: HomeWidgetStatus, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = stringResource(R.string.settings_widget),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (status) {
            HomeWidgetStatus.CAN_ADD -> {
                Hint(stringResource(R.string.settings_widget_hint))
                Button(onClick = onAdd, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_widget_add))
                }
            }

            HomeWidgetStatus.PLACED -> {
                Text(text = stringResource(R.string.settings_widget_placed), style = MaterialTheme.typography.bodyLarge)
                Hint(stringResource(R.string.settings_widget_remove_hint))
            }

            HomeWidgetStatus.ADD_BY_HAND ->
                Hint(stringResource(R.string.settings_widget_by_hand, stringResource(R.string.widget_label)))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview(showBackground = true)
@Composable
private fun WidgetOptionsPreview() {
    DominoTheme { WidgetOptions(status = HomeWidgetStatus.CAN_ADD, onAdd = {}) }
}
