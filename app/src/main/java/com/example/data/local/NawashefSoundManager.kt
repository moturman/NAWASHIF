package com.example.data.local

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import android.util.Log
import com.example.R

/**
 * Lightweight offline sound effects manager for Nawashef start-screen transitions,
 * Shifo interactions, and in-app notification alert chimes.
 *
 * Enforces:
 * - Respects device ringer mode (Silent / Vibrate) and target stream volume.
 * - Debounces duplicate rapid triggers to prevent overlapping audio.
 * - Stops and releases any active player before starting the next sound.
 */
object NawashefSoundManager {
    private const val TAG = "NawashefSound"
    internal const val DUPLICATE_GUARD_MS = 180L

    private val lock = Any()
    private var activePlayer: MediaPlayer? = null
    private var lastResId: Int = 0
    private var lastPlayedAtMs: Long = -DUPLICATE_GUARD_MS

    internal fun isSoundMuted(ringerMode: Int, streamVolume: Int): Boolean =
        ringerMode != AudioManager.RINGER_MODE_NORMAL || streamVolume <= 0

    internal fun shouldSuppressDuplicate(
        lastRes: Int,
        currentRes: Int,
        lastAtMs: Long,
        nowMs: Long,
        windowMs: Long = DUPLICATE_GUARD_MS
    ): Boolean = lastRes == currentRes && nowMs >= lastAtMs && (nowMs - lastAtMs) < windowMs

    fun playSlideTransition(context: Context) {
        playRaw(
            context = context,
            resId = R.raw.start_slide_whoosh,
            usage = AudioAttributes.USAGE_ASSISTANCE_SONIFICATION,
            streamType = AudioManager.STREAM_SYSTEM,
            volume = 0.55f
        )
    }

    fun playShifoChime(context: Context) {
        playRaw(
            context = context,
            resId = R.raw.shifo_tap_pop,
            usage = AudioAttributes.USAGE_ASSISTANCE_SONIFICATION,
            streamType = AudioManager.STREAM_SYSTEM,
            volume = 0.65f
        )
    }

    fun playNotificationAlert(context: Context) {
        playRaw(
            context = context,
            resId = R.raw.notif_chime,
            usage = AudioAttributes.USAGE_NOTIFICATION,
            streamType = AudioManager.STREAM_NOTIFICATION,
            volume = 0.85f
        )
    }

    fun releaseActive() {
        synchronized(lock) {
            releasePlayerLocked(activePlayer)
            activePlayer = null
        }
    }

    private fun releasePlayerLocked(player: MediaPlayer?) {
        if (player == null) return
        runCatching {
            if (player.isPlaying) {
                player.stop()
            }
        }
        runCatching { player.release() }
    }

    private fun playRaw(
        context: Context,
        resId: Int,
        usage: Int,
        streamType: Int,
        volume: Float
    ) {
        runCatching {
            val appCtx = context.applicationContext
            val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager != null) {
                val ringerMode = audioManager.ringerMode
                val streamVolume = audioManager.getStreamVolume(streamType)
                if (isSoundMuted(ringerMode, streamVolume)) {
                    return
                }
            }

            val nowMs = SystemClock.elapsedRealtime()
            val mp: MediaPlayer
            synchronized(lock) {
                if (shouldSuppressDuplicate(lastResId, resId, lastPlayedAtMs, nowMs)) {
                    return
                }
                lastResId = resId
                lastPlayedAtMs = nowMs
                releasePlayerLocked(activePlayer)
                mp = MediaPlayer()
                activePlayer = mp
            }

            val attrs = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            mp.setAudioAttributes(attrs)
            val afd = appCtx.resources.openRawResourceFd(resId)
            if (afd == null) {
                synchronized(lock) {
                    if (activePlayer === mp) activePlayer = null
                    releasePlayerLocked(mp)
                }
                return
            }
            afd.use {
                mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            mp.setVolume(volume, volume)
            mp.setOnCompletionListener { player ->
                synchronized(lock) {
                    if (activePlayer === player) activePlayer = null
                    releasePlayerLocked(player)
                }
            }
            mp.setOnErrorListener { player, _, _ ->
                synchronized(lock) {
                    if (activePlayer === player) activePlayer = null
                    releasePlayerLocked(player)
                }
                true
            }
            mp.setOnPreparedListener { player ->
                synchronized(lock) {
                    if (activePlayer === player) {
                        runCatching { player.start() }
                    } else {
                        releasePlayerLocked(player)
                    }
                }
            }
            mp.prepareAsync()
        }.onFailure { err ->
            Log.w(TAG, "Unable to play sound res=$resId: ${err.message}")
            releaseActive()
        }
    }
}
