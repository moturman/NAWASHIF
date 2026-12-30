package com.example

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NawashefSoundManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NawashefSoundManagerTest {

    @Test
    fun `start slide transition WAV is 135ms mono 24kHz PCM with safe headroom`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val bytes = context.resources.openRawResource(R.raw.start_slide_whoosh).use { it.readBytes() }
        assertTrue("WAV header must be at least 44 bytes", bytes.size > 44)
        assertEquals("RIFF", String(bytes, 0, 4))
        assertEquals("WAVE", String(bytes, 8, 4))

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val audioFormat = buf.getShort(20).toInt()
        val channels = buf.getShort(22).toInt()
        val sampleRate = buf.getInt(24)
        val bitsPerSample = buf.getShort(34).toInt()
        val dataBytes = buf.getInt(40)
        val numFrames = dataBytes / (channels * (bitsPerSample / 8))
        val durationMs = (numFrames * 1000.0) / sampleRate

        assertEquals(1, audioFormat) // Linear PCM
        assertEquals(1, channels)
        assertEquals(24000, sampleRate)
        assertEquals(16, bitsPerSample)
        assertEquals(135.0, durationMs, 1.0)

        var maxAbs = 0
        var offset = 44
        while (offset + 1 < bytes.size) {
            val sample = kotlin.math.abs(buf.getShort(offset).toInt())
            if (sample > maxAbs) maxAbs = sample
            offset += 2
        }
        assertTrue("Audio should be audible (> 1000 peak)", maxAbs > 1000)
        assertTrue("Audio must not clip (< 30000 peak)", maxAbs < 30000)
    }

    @Test
    fun `mute detection honors silent vibrate and zero stream volume`() {
        assertTrue(NawashefSoundManager.isSoundMuted(AudioManager.RINGER_MODE_SILENT, 5))
        assertTrue(NawashefSoundManager.isSoundMuted(AudioManager.RINGER_MODE_VIBRATE, 5))
        assertTrue(NawashefSoundManager.isSoundMuted(AudioManager.RINGER_MODE_NORMAL, 0))
        assertTrue(NawashefSoundManager.isSoundMuted(AudioManager.RINGER_MODE_NORMAL, -1))
        assertFalse(NawashefSoundManager.isSoundMuted(AudioManager.RINGER_MODE_NORMAL, 3))
    }

    @Test
    fun `duplicate suppression blocks rapid repeats and allows distinct or later sounds`() {
        val guard = NawashefSoundManager.DUPLICATE_GUARD_MS
        assertTrue(
            NawashefSoundManager.shouldSuppressDuplicate(
                lastRes = R.raw.start_slide_whoosh,
                currentRes = R.raw.start_slide_whoosh,
                lastAtMs = 1000L,
                nowMs = 1000L + guard - 1L
            )
        )
        assertFalse(
            NawashefSoundManager.shouldSuppressDuplicate(
                lastRes = R.raw.start_slide_whoosh,
                currentRes = R.raw.start_slide_whoosh,
                lastAtMs = 1000L,
                nowMs = 1000L + guard
            )
        )
        assertFalse(
            NawashefSoundManager.shouldSuppressDuplicate(
                lastRes = R.raw.start_slide_whoosh,
                currentRes = R.raw.shifo_tap_pop,
                lastAtMs = 1000L,
                nowMs = 1050L
            )
        )
    }
}
