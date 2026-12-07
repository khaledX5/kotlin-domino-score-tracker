package io.github.khaledx5.dominoscore.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.khaledx5.dominoscore.di.ApplicationScope
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** The widgets placed on home screens. An interface, so the refresher is tested without a launcher. */
interface HomeWidgets {
    suspend fun anyPlaced(): Boolean

    suspend fun updateAll()
}

class GlanceHomeWidgets @Inject constructor(@ApplicationContext private val context: Context) : HomeWidgets {

    override suspend fun anyPlaced(): Boolean =
        GlanceAppWidgetManager(context).getGlanceIds(DominoWidget::class.java).isNotEmpty()

    override suspend fun updateAll() {
        DominoWidget().updateAll(context)
    }
}

/**
 * Redraws the widgets after every change to the games (a score, an undo, a rename, a new target, a
 * winner), so the home screen never shows an old score. It only follows the games while a widget
 * is placed: the app starts it on launch and the widget starts it when it is added.
 */
@Singleton
class WidgetRefresher @Inject constructor(
    private val source: WidgetStateSource,
    private val widgets: HomeWidgets,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private var job: Job? = null

    /** Calling it again while it already follows the games does nothing. */
    @OptIn(FlowPreview::class)
    @Synchronized
    fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            if (!widgets.anyPlaced()) return@launch
            source.observe().debounce(SETTLE).collectLatest { widgets.updateAll() }
        }
    }

    companion object {
        /**
         * One score changes the game and its moves one after the other; waiting this long redraws
         * once with both, instead of twice with a half-updated widget in between.
         */
        val SETTLE = 250.milliseconds
    }
}
