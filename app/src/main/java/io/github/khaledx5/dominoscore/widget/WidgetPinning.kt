package io.github.khaledx5.dominoscore.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Puts the widget on the home screen from inside the app. Only the person can add or remove a
 * widget on Android: the app asks the launcher, and the launcher shows its own "Add" dialog.
 * An interface, so the settings are tested without a launcher.
 */
interface WidgetPinning {
    /** False when the launcher cannot add widgets for apps; then people add it from its widget list. */
    fun isSupported(): Boolean

    suspend fun isPlaced(): Boolean

    /** True when the launcher showed its dialog; it does not mean the person accepted it. */
    suspend fun requestPin(): Boolean
}

class GlanceWidgetPinning @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgets: HomeWidgets,
) : WidgetPinning {

    override fun isSupported(): Boolean = AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    override suspend fun isPlaced(): Boolean = widgets.anyPlaced()

    override suspend fun requestPin(): Boolean =
        GlanceAppWidgetManager(context).requestPinGlanceAppWidget(DominoWidgetReceiver::class.java)
}
