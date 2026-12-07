package io.github.khaledx5.dominoscore

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.khaledx5.dominoscore.navigation.LaunchTarget
import io.github.khaledx5.dominoscore.ui.settings.ThemeMode
import io.github.khaledx5.dominoscore.ui.settings.ThemeSettingsStore
import io.github.khaledx5.dominoscore.ui.startup.StartupViewModel
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import io.github.khaledx5.dominoscore.ui.theme.Motion
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val startupViewModel: StartupViewModel by viewModels()

    @Inject
    lateinit var themeSettings: ThemeSettingsStore

    /** The screen a widget tap asked for, until the navigation has opened it. */
    private val launchTarget = MutableStateFlow<LaunchTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Only a fresh start follows the intent: after a rotation the screen it opened is already shown.
        if (savedInstanceState == null) launchTarget.value = LaunchTarget.from(intent)
        // The system splash leaves with the first frame; the loading screen under it takes over.
        splashScreen.setOnExitAnimationListener { splash ->
            splash.view.animate()
                .alpha(0f)
                .setDuration(Motion.QUICK_MS.toLong())
                .withEndAction(splash::remove)
                .start()
        }
        setContent {
            val themeMode by themeSettings.mode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val darkTheme = themeMode.isDark(systemIsDark = isSystemInDarkTheme())
            // The bar icons follow the app's theme, not only the phone's, so they stay readable either way.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                )
                onDispose {}
            }
            DominoTheme(darkTheme = darkTheme) {
                val startupState by startupViewModel.uiState.collectAsStateWithLifecycle()
                val target by launchTarget.collectAsStateWithLifecycle()
                DominoApp(
                    startupState = startupState,
                    launchTarget = target,
                    onLaunchHandle = { launchTarget.value = null },
                )
            }
        }
    }

    /** A widget tap while the app is open brings it back here with the screen to show. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchTarget.value = LaunchTarget.from(intent)
    }
}
