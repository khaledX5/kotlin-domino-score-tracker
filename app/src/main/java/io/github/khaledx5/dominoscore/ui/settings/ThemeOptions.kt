package io.github.khaledx5.dominoscore.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.khaledx5.dominoscore.R
import io.github.khaledx5.dominoscore.ui.components.ChoiceTile
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import io.github.khaledx5.dominoscore.ui.theme.Spacing

/** Three tiles like the language ones: the phone's theme, light or dark. The change shows at once. */
@Composable
fun ThemeOptions(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = stringResource(R.string.settings_theme),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            ThemeMode.entries.forEach { mode ->
                ChoiceTile(
                    selected = mode == selected,
                    onClick = { onSelect(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    ThemeLabel(mode)
                }
            }
        }
    }
}

@Composable
private fun ThemeLabel(mode: ThemeMode, modifier: Modifier = Modifier) {
    val (emoji, name) = when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_system_emoji to R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.theme_light_emoji to R.string.settings_theme_light
        ThemeMode.DARK -> R.string.theme_dark_emoji to R.string.settings_theme_dark
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(emoji), style = MaterialTheme.typography.titleMedium)
        Text(text = stringResource(name), style = MaterialTheme.typography.labelMedium)
    }
}

@Preview(showBackground = true)
@Composable
private fun ThemeOptionsPreview() {
    DominoTheme { ThemeOptions(selected = ThemeMode.SYSTEM, onSelect = {}) }
}
