package com.playereden.edensatchel

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View

/** Platform-provided short cues; no media assets, background playback or extra permission. */
internal class DiceFeedback(private val view: View) {
    fun accepted(sound: Boolean, tactile: Boolean) {
        if (sound) runCatching { view.playSoundEffect(SoundEffectConstants.CLICK) }
        if (tactile) runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
    fun settled(tactile: Boolean) {
        if (tactile) runCatching { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
    }
}
