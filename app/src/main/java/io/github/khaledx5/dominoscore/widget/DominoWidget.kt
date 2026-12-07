package io.github.khaledx5.dominoscore.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

/**
 * The home screen widget: the game in progress at a glance. It reads the same local database as
 * the app, so it needs no internet and no permission.
 */
class DominoWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
        // A widget was just added or redrawn: from now on every score redraws it too.
        entryPoint.widgetRefresher().start()
        val states = entryPoint.widgetStateSource().observe()
        val first = states.first()
        provideContent {
            val state by states.collectAsState(initial = first)
            DominoWidgetContent(state)
        }
    }
}

/** Registered in the manifest: the launcher talks to the widget through it. */
class DominoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DominoWidget()
}

/** The launcher creates the widget, not Hilt, so it fetches what it needs from the app graph. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun widgetStateSource(): WidgetStateSource

    fun widgetRefresher(): WidgetRefresher
}
