package io.github.khaledx5.dominoscore.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import androidx.glance.testing.unit.hasTextEqualTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DominoWidgetContentTest {

    private val inProgress = WidgetState.InProgress(
        target = 51,
        rows = listOf(
            WidgetRow(name = "Omar", score = 42, colorIndex = 4, isKing = true, isKooz = false),
            WidgetRow(name = "Ali", score = 31, colorIndex = 5, isKing = false, isKooz = false),
            WidgetRow(name = "Mona", score = 12, colorIndex = 7, isKing = false, isKooz = true),
        ),
        lastMove = WidgetMove(name = "Omar", points = 6),
    )

    @Test
    fun `shows the game in progress with its titles and last move`() = runGlanceAppWidgetUnitTest {
        setContext(ApplicationProvider.getApplicationContext())
        setAppWidgetSize(DpSize(width = 250.dp, height = 180.dp))
        provideComposable { DominoWidgetContent(inProgress) }

        onNode(hasTextEqualTo("Game in progress")).assertExists()
        onNode(hasTextEqualTo("Target 51")).assertExists()
        listOf("Omar", "Ali", "Mona", "42", "31", "12").forEach { onNode(hasTextEqualTo(it)).assertExists() }
        onNode(hasTextEqualTo("👑 KING")).assertExists()
        onNode(hasTextEqualTo("🪣 KOOZ")).assertExists()
        onNode(hasText("Last move: Omar")).assertExists()
    }

    @Test
    fun `says so when no game is in progress`() = runGlanceAppWidgetUnitTest {
        setContext(ApplicationProvider.getApplicationContext())
        provideComposable { DominoWidgetContent(WidgetState.Idle) }

        onNode(hasTextEqualTo("No game in progress")).assertExists()
    }
}
