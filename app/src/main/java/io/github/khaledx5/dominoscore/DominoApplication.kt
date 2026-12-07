package io.github.khaledx5.dominoscore

import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import io.github.khaledx5.dominoscore.audio.MusicController
import io.github.khaledx5.dominoscore.widget.WidgetRefresher
import javax.inject.Inject

@HiltAndroidApp
class DominoApplication : Application() {

    /** Lazy: nothing about music is created until the app actually goes to the background. */
    @Inject
    lateinit var musicController: Lazy<MusicController>

    /** Keeps a placed home screen widget in step with every score; does nothing when none is placed. */
    @Inject
    lateinit var widgetRefresher: WidgetRefresher

    override fun onCreate() {
        super.onCreate()
        widgetRefresher.start()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) musicController.get().onAppBackground()
            },
        )
    }
}
