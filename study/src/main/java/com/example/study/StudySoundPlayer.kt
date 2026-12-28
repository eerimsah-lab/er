package com.example.study

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

class StudySoundPlayer {
    private val handler = Handler(Looper.getMainLooper())

    fun play(enabled: Boolean) {
        if (!enabled) return
        try {
            val generator = ToneGenerator(AudioManager.STREAM_MUSIC, 35)
            generator.startTone(ToneGenerator.TONE_PROP_ACK, 120)
            handler.postDelayed({ generator.release() }, 180)
        } catch (_: RuntimeException) {
        }
    }
}
