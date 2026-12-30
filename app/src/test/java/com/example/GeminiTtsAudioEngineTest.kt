package com.example

import com.example.data.ai.GeminiTtsAudioEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiTtsAudioEngineTest {

    @Test
    fun buildTtsPrompt_includesStyleInstructionAndCapsLength() {
        val prompt = GeminiTtsAudioEngine.buildTtsPrompt(
            text = "  مرحباً بك في مطبخ Nawachif  ",
            styleInstruction = "Speak warmly in Levantine Arabic"
        )
        assertEquals("Speak warmly in Levantine Arabic:\nمرحباً بك في مطبخ Nawachif", prompt)

        val longText = "a".repeat(GeminiTtsAudioEngine.MAX_SPEECH_CHARS + 250)
        val clipped = GeminiTtsAudioEngine.buildTtsPrompt(longText, "")
        assertEquals(GeminiTtsAudioEngine.MAX_SPEECH_CHARS, clipped.length)
    }

    @Test
    fun parseSampleRate_extractsValidRateOrFallsBackToDefault() {
        assertEquals(24_000, GeminiTtsAudioEngine.parseSampleRate("audio/L16;codec=pcm;rate=24000"))
        assertEquals(16_000, GeminiTtsAudioEngine.parseSampleRate("audio/pcm;rate=16000"))
        assertEquals(48_000, GeminiTtsAudioEngine.parseSampleRate("audio/L16;rate=48000"))
        assertEquals(
            GeminiTtsAudioEngine.DEFAULT_SAMPLE_RATE,
            GeminiTtsAudioEngine.parseSampleRate("audio/L16;rate=999999")
        )
        assertEquals(
            GeminiTtsAudioEngine.DEFAULT_SAMPLE_RATE,
            GeminiTtsAudioEngine.parseSampleRate("audio/mpeg")
        )
    }

    @Test
    fun mimeTypeHelpers_detectRawPcmAndExtensionsAccurately() {
        assertTrue(GeminiTtsAudioEngine.isRawPcmMimeType("audio/L16;codec=pcm;rate=24000"))
        assertTrue(GeminiTtsAudioEngine.isRawPcmMimeType("audio/pcm"))
        assertFalse(GeminiTtsAudioEngine.isRawPcmMimeType("audio/wav"))
        assertFalse(GeminiTtsAudioEngine.isRawPcmMimeType("audio/mpeg"))

        assertEquals("wav", GeminiTtsAudioEngine.fileExtensionForMimeType("audio/wav"))
        assertEquals("ogg", GeminiTtsAudioEngine.fileExtensionForMimeType("audio/ogg; codecs=opus"))
        assertEquals("m4a", GeminiTtsAudioEngine.fileExtensionForMimeType("audio/mp4"))
        assertEquals("mp3", GeminiTtsAudioEngine.fileExtensionForMimeType("audio/mpeg"))
    }

    @Test
    fun computePcm16Rms_handlesSilenceAndLoudSignal() {
        assertEquals(0f, GeminiTtsAudioEngine.computePcm16Rms(ByteArray(0), 0), 0.0001f)

        val silence = ByteArray(200)
        assertEquals(0.05f, GeminiTtsAudioEngine.computePcm16Rms(silence, silence.size), 0.0001f)

        // Loud alternating 16-bit LE samples (~16384 = 0x4000)
        val loud = ByteArray(8)
        var i = 0
        while (i < loud.size) {
            loud[i] = 0x00
            loud[i + 1] = 0x40
            i += 2
        }
        val rms = GeminiTtsAudioEngine.computePcm16Rms(loud, loud.size)
        assertTrue("Expected loud RMS > 0.5f, got $rms", rms > 0.5f)
        assertTrue("Expected clamped RMS <= 1f, got $rms", rms <= 1f)
    }
}
