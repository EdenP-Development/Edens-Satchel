package com.playereden.edensatchel

import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View

/** One tray-scoped short-effect owner; never queues a cue while assets load. */
internal class DiceFeedback(private val view: View) {
    private var pool: SoundPool? = null
    private val ready = mutableSetOf<Int>()
    private var ids = intArrayOf()
    private var stream = 0
    fun prepare() {
        if (pool != null) return
        runCatching {
            val owner = SoundPool.Builder().setMaxStreams(1)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
            pool = owner
            owner.setOnLoadCompleteListener { callbackPool, id, status ->
                if (pool === callbackPool && status == 0) ready.add(id)
            }
            ids = intArrayOf(owner.load(view.context,R.raw.dice_single,1),
                owner.load(view.context,R.raw.dice_small,1), owner.load(view.context,R.raw.dice_large,1))
        }.onFailure { release() }
    }
    fun stop() {
        if (stream != 0) runCatching { pool?.stop(stream) }
        stream = 0
    }
    fun release() {
        stop()
        val owner = pool
        pool = null
        ready.clear()
        ids = intArrayOf()
        runCatching { owner?.release() }
    }
    fun accepted(sound: Boolean, tactile: Boolean, quantity: Int) {
        stop()
        if (sound) {
            val id = ids.getOrNull(if (quantity == 1) 0 else if (quantity <= 4) 1 else 2)
            val played = if (id != null && id in ready) runCatching {
                pool?.play(id,.65f,.65f,1,0,1f) ?: 0
            }.getOrDefault(0) else 0
            stream = played
            if (played == 0) runCatching { view.playSoundEffect(SoundEffectConstants.CLICK) }
        }
        if (tactile) runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
    fun settled(tactile: Boolean) {
        if (tactile) runCatching { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
    }
}
