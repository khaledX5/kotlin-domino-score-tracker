package io.github.khaledx5.dominoscore.navigation

import android.content.Context
import android.content.Intent
import io.github.khaledx5.dominoscore.MainActivity

/** A screen the app opens on, instead of Home, when the home screen widget is tapped. */
enum class LaunchTarget {
    GAME,
    NEW_GAME,
    ;

    companion object {
        /**
         * The target travels in the action, not in an extra: actions tell pending intents apart,
         * so each widget button keeps its own.
         */
        private const val ACTION_PREFIX = "io.github.khaledx5.dominoscore.action.OPEN_"
        private const val ACTION_HOME = "${ACTION_PREFIX}HOME"

        /**
         * Opens the app on [target], or where it was (Home on a cold start) when [target] is null.
         * A running app is brought back with the new intent instead of stacking a second copy.
         */
        fun intent(context: Context, target: LaunchTarget?): Intent = Intent(context, MainActivity::class.java)
            .setAction(target?.let { ACTION_PREFIX + it.name } ?: ACTION_HOME)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )

        /** Any app may start the launcher activity, so only a known target is followed; anything else opens nothing. */
        fun from(intent: Intent?): LaunchTarget? {
            val name = intent?.action?.removePrefix(ACTION_PREFIX)?.takeIf { it != intent.action } ?: return null
            return entries.firstOrNull { it.name == name }
        }
    }
}
