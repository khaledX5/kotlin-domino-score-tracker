package io.github.khaledx5.dominoscore.testing

import io.github.khaledx5.dominoscore.audio.Tick
import io.github.khaledx5.dominoscore.audio.TickSounds

/** Remembers which replay clicks played, and how loud, instead of playing them. */
class RecordingTicks : TickSounds {
    val played = mutableListOf<Tick>()
    var volume = -1f
        private set
    var prepared = 0
        private set

    override fun prepare() {
        prepared++
    }

    override fun play(tick: Tick, volume: Float) {
        played += tick
        this.volume = volume
    }
}
