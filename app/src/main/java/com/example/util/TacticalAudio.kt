package com.example.util

import android.media.AudioManager
import android.media.ToneGenerator

object TacticalAudio {
    private var toneGenerator: ToneGenerator? = null

    private fun generator(): ToneGenerator? {
        return try {
            toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 42).also {
                toneGenerator = it
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun playRadarPing(enabled: Boolean) {
        if (!enabled) return
        try {
            generator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
        } catch (_: Throwable) {
        }
    }

    fun playTargetLock(enabled: Boolean) {
        if (!enabled) return
        try {
            generator()?.startTone(ToneGenerator.TONE_PROP_ACK, 90)
        } catch (_: Throwable) {
        }
    }

    fun playMissionComplete(enabled: Boolean) {
        if (!enabled) return
        try {
            generator()?.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
        } catch (_: Throwable) {
        }
    }

    fun playTacticalClick(enabled: Boolean) {
        if (!enabled) return
        try {
            generator()?.startTone(ToneGenerator.TONE_CDMA_PIP, 35)
        } catch (_: Throwable) {
        }
    }
}
