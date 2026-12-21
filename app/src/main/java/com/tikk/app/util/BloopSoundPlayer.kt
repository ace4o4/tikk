package com.tikk.app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.tikk.app.R

class BloopSoundPlayer(context: Context) {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val popId = soundPool.load(context, R.raw.bloop_pop, 1)
    private val boopId = soundPool.load(context, R.raw.bloop_boop, 1)
    private val chimeId = soundPool.load(context, R.raw.bloop_chime, 1)

    fun playPop(enabled: Boolean) {
        if (enabled) soundPool.play(popId, 0.7f, 0.7f, 1, 0, 1f)
    }

    fun playBoop(enabled: Boolean) {
        if (enabled) soundPool.play(boopId, 0.65f, 0.65f, 1, 0, 1f)
    }

    fun playChime(enabled: Boolean) {
        if (enabled) soundPool.play(chimeId, 0.8f, 0.8f, 1, 0, 1f)
    }
}

