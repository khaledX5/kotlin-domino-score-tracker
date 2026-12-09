package io.github.khaledx5.dominoscore.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.khaledx5.dominoscore.R
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** The click of one move in the race replay: a bright tick for points added, a low tock for a penalty. */
enum class Tick {
    ADD,
    PENALTY,
    ;

    companion object {
        fun of(points: Int): Tick = if (points >= 0) ADD else PENALTY
    }
}

/** Very short sounds that can play twice a second, so they stay loaded in memory. */
interface TickSounds {
    /** Loads the sounds ahead, so the first move of a replay already clicks. */
    fun prepare()

    fun play(tick: Tick, volume: Float)
}

/**
 * [SoundPool] instead of a MediaPlayer per click: the two clips are a few KB, load once and start
 * at once. They take no audio focus, so they never stop another app's music, they only mix in.
 */
@Singleton
class SoundPoolTickSounds @Inject constructor(@param:ApplicationContext private val context: Context) : TickSounds {

    private val loaded: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    private val pool: SoundPool by lazy {
        SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
            .apply { setOnLoadCompleteListener { _, id, status -> if (status == LOAD_OK) loaded += id } }
    }

    private val soundIds: Map<Tick, Int> by lazy {
        mapOf(
            Tick.ADD to pool.load(context, R.raw.tick_add, PRIORITY),
            Tick.PENALTY to pool.load(context, R.raw.tick_penalty, PRIORITY),
        )
    }

    override fun prepare() {
        soundIds
    }

    /** A click asked for before its clip finished loading is skipped rather than played late. */
    override fun play(tick: Tick, volume: Float) {
        val id = soundIds.getValue(tick)
        if (id in loaded) pool.play(id, volume, volume, PRIORITY, NO_LOOP, NORMAL_RATE)
    }

    private companion object {
        const val MAX_STREAMS = 2
        const val PRIORITY = 1
        const val LOAD_OK = 0
        const val NO_LOOP = 0
        const val NORMAL_RATE = 1f
    }
}

/**
 * The replay's clicks follow the same switch as the game event sounds and the app's volume, so a
 * table that turned sounds off is never surprised by them.
 */
class ReplayTicks @Inject constructor(private val sounds: TickSounds, private val music: MusicController) {

    fun prepare() {
        if (music.settings.value.eventSoundsEnabled) sounds.prepare()
    }

    /** One click for a move of [points]. */
    fun play(points: Int) {
        val settings = music.settings.value
        if (settings.eventSoundsEnabled) sounds.play(Tick.of(points), settings.volume)
    }
}
