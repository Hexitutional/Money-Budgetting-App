package com.example.budget.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.budget.R

/** Short UI sounds played for taps and successful saves. */
enum class SoundEffect {
    /** Generic tap sound for buttons, tabs, rows and chips. */
    CLICK,

    /** Higher-pitched key sound for calculator keys. */
    KEY,

    /** Bell-like confirmation played when an entry is saved. */
    DING,
}

/** Process-wide player for the bundled UI sound effects. */
object SoundEffects {
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundEffect, Int>()

    /** Loads the bundled sounds once; safe to call from the Application. */
    fun init(context: Context) {
        if (soundPool != null) return
        val pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        val appContext = context.applicationContext
        soundIds[SoundEffect.CLICK] = pool.load(appContext, R.raw.click, 1)
        soundIds[SoundEffect.KEY] = pool.load(appContext, R.raw.key, 1)
        soundIds[SoundEffect.DING] = pool.load(appContext, R.raw.ding, 1)
        soundPool = pool
    }

    /** Plays [effect] if it has finished loading; playback is fire-and-forget. */
    fun play(effect: SoundEffect) {
        val pool = soundPool ?: return
        val soundId = soundIds[effect] ?: return
        val volume = if (effect == SoundEffect.DING) 0.8f else 0.6f
        pool.play(soundId, volume, volume, 1, 0, 1f)
    }
}
