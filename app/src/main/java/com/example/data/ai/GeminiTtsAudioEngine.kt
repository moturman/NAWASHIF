package com.example.data.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.IOException
import java.net.UnknownHostException
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt

enum class TtsErrorKind {
    OFFLINE,
    APP_CHECK_FORBIDDEN,
    UNAUTHORIZED,
    INVALID_REQUEST,
    QUOTA_EXCEEDED,
    TIMEOUT,
    SERVER_UNAVAILABLE,
    EMPTY_AUDIO,
    PLAYBACK_FAILED,
    UNKNOWN
}

class GeminiTtsException(
    val kind: TtsErrorKind,
    override val message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)

data class SynthesizedAudio(
    val bytes: ByteArray,
    val mimeType: String
)

/**
 * Neural speech synthesis powered by Firebase AI Logic Gemini TTS (`gemini-3.1-flash-tts-preview`).
 * Uses App Check attestation via `Firebase.ai` (no client-side API keys required).
 * Includes typed error classification, bounded retry for transient failures only,
 * AudioFocus handling, AudioTrack initialization validation, and zero transcript logging.
 */
object GeminiTtsAudioEngine {
    private const val TAG = "GeminiTtsAudioEngine"
    const val MODEL_ID = "gemini-3.1-flash-tts-preview"
    const val DEFAULT_SAMPLE_RATE = 24_000
    const val MAX_SPEECH_CHARS = 900
    const val MAX_CHUNK_CHARS = 240
    const val MAX_SPOKEN_CHUNKS = 3
    const val MAX_TRANSIENT_RETRIES = 2
    private const val SYNTHESIS_TIMEOUT_MS = 32_000L
    private const val INITIAL_RETRY_BACKOFF_MS = 600L
    private const val PCM_CHUNK_BYTES = 1_920 // ~40ms at 24kHz mono 16-bit PCM

    private val SAMPLE_RATE_REGEX = Regex("""rate=(\d+)""", RegexOption.IGNORE_CASE)
    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var activePlayer: MediaPlayer? = null

    @Volatile
    private var activeTempFile: File? = null

    @Volatile
    private var activeAudioManager: AudioManager? = null

    @Volatile
    private var activeFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var activeLegacyFocusListener: AudioManager.OnAudioFocusChangeListener? = null

    @OptIn(PublicPreviewAPI::class)
    private fun modelForVoice(geminiVoiceName: String): GenerativeModel =
        modelCache.getOrPut(geminiVoiceName) {
            Firebase.ai.generativeModel(
                modelName = MODEL_ID,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(geminiVoiceName))
                }
            )
        }

    fun classifyError(error: Throwable): TtsErrorKind {
        if (error is GeminiTtsException) return error.kind
        if (error is TimeoutCancellationException) return TtsErrorKind.TIMEOUT
        if (error is UnknownHostException) return TtsErrorKind.OFFLINE
        val msg = error.message.orEmpty().lowercase(Locale.US)
        val className = error.javaClass.simpleName.lowercase(Locale.US)
        return when {
            msg.contains("app check") || msg.contains("appcheck") || msg.contains("recaptcha") ||
                (msg.contains("403") && msg.contains("attest")) -> TtsErrorKind.APP_CHECK_FORBIDDEN
            msg.contains("403") || msg.contains("permission_denied") || msg.contains("forbidden") ->
                TtsErrorKind.APP_CHECK_FORBIDDEN
            msg.contains("401") || msg.contains("unauthenticated") || msg.contains("unauthorized") ->
                TtsErrorKind.UNAUTHORIZED
            msg.contains("429") || msg.contains("resource_exhausted") || msg.contains("quota") ||
                msg.contains("rate limit") -> TtsErrorKind.QUOTA_EXCEEDED
            msg.contains("400") || msg.contains("invalid_argument") || msg.contains("bad request") ->
                TtsErrorKind.INVALID_REQUEST
            msg.contains("503") || msg.contains("504") || msg.contains("unavailable") ||
                msg.contains("500") || msg.contains("internal error") || msg.contains("bad gateway") ->
                TtsErrorKind.SERVER_UNAVAILABLE
            msg.contains("timeout") || msg.contains("timed out") || msg.contains("deadline") ->
                TtsErrorKind.TIMEOUT
            msg.contains("network") || msg.contains("unable to resolve host") ||
                msg.contains("no address associated") || msg.contains("offline") ->
                TtsErrorKind.OFFLINE
            msg.contains("no audio payload") || msg.contains("empty") ->
                TtsErrorKind.EMPTY_AUDIO
            className.contains("ioexception") || error is IOException -> TtsErrorKind.OFFLINE
            else -> TtsErrorKind.UNKNOWN
        }
    }

    /**
     * Strictly retry only transient network/server timeouts so we never waste paid calls
     * or loop forever on 400/401/403/App Check/quota/offline errors.
     */
    fun isRetryable(kind: TtsErrorKind): Boolean =
        kind == TtsErrorKind.TIMEOUT ||
            kind == TtsErrorKind.SERVER_UNAVAILABLE ||
            kind == TtsErrorKind.EMPTY_AUDIO

    fun retryBackoffMs(attemptIndex: Int): Long =
        when (attemptIndex) {
            0 -> INITIAL_RETRY_BACKOFF_MS
            else -> INITIAL_RETRY_BACKOFF_MS * 2L + 200L
        }

    fun userFacingMessage(kind: TtsErrorKind, isArabic: Boolean): String = when (kind) {
        TtsErrorKind.OFFLINE -> if (isArabic) {
            "لا يوجد اتصال بالإنترنت — تم التحويل مؤقتاً لصوت الجهاز."
        } else {
            "No internet connection — using on-device voice fallback."
        }
        TtsErrorKind.APP_CHECK_FORBIDDEN -> if (isArabic) {
            "تعذر التحقق من خدمة صوت Gemini السحابية (App Check/الصلاحيات) — تم التحويل لصوت الجهاز."
        } else {
            "Cloud Gemini voice verification failed (App Check/permissions) — using on-device fallback."
        }
        TtsErrorKind.UNAUTHORIZED -> if (isArabic) {
            "جلسة الاتصال بخدمة الصوت غير مصرح بها — تم التحويل لصوت الجهاز."
        } else {
            "Cloud voice session is unauthorized — using on-device fallback."
        }
        TtsErrorKind.QUOTA_EXCEEDED -> if (isArabic) {
            "تم بلوغ حد استخدام صوت Gemini مؤقتاً — تم التحويل لصوت الجهاز."
        } else {
            "Cloud voice quota temporarily reached — using on-device fallback."
        }
        TtsErrorKind.TIMEOUT -> if (isArabic) {
            "انتهت مهلة الاتصال بصوت Gemini السحابي — تم التحويل لصوت الجهاز."
        } else {
            "Gemini cloud voice timed out — using on-device fallback."
        }
        TtsErrorKind.SERVER_UNAVAILABLE -> if (isArabic) {
            "خدمة صوت Gemini السحابية غير متاحة حالياً — تم التحويل لصوت الجهاز."
        } else {
            "Gemini cloud voice is temporarily unavailable — using on-device fallback."
        }
        TtsErrorKind.INVALID_REQUEST, TtsErrorKind.EMPTY_AUDIO -> if (isArabic) {
            "لم يرجع صوت Gemini ملفاً صوتياً صالحاً — تم التحويل لصوت الجهاز."
        } else {
            "Gemini voice returned no playable audio — using on-device fallback."
        }
        TtsErrorKind.PLAYBACK_FAILED -> if (isArabic) {
            "تعذر تشغيل الصوت السحابي على الجهاز — تم التحويل لصوت الجهاز."
        } else {
            "Could not play cloud audio on this device — using on-device fallback."
        }
        TtsErrorKind.UNKNOWN -> if (isArabic) {
            "تعذر الاتصال بصوت Gemini السحابي — تم التحويل مؤقتاً لصوت الجهاز."
        } else {
            "Cloud Gemini voice unavailable — using on-device voice fallback."
        }
    }

    fun splitIntoSpeechChunks(
        rawText: String,
        maxChunkChars: Int = MAX_CHUNK_CHARS,
        maxChunks: Int = MAX_SPOKEN_CHUNKS
    ): List<String> {
        val cleaned = rawText.replace(Regex("""\s+"""), " ").trim().take(MAX_SPEECH_CHARS)
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.length <= maxChunkChars) return listOf(cleaned)

        val sentenceDelimiters = Regex("""(?<=[.!?؟۔؛:\n])\s+""")
        val units = cleaned.split(sentenceDelimiters).map { it.trim() }.filter { it.isNotEmpty() }
        val chunks = mutableListOf<String>()
        val current = StringBuilder()

        fun flushCurrent() {
            val s = current.toString().trim()
            if (s.isNotEmpty()) chunks += s
            current.clear()
        }

        for (unit in units) {
            if (chunks.size >= maxChunks) break
            if (unit.length > maxChunkChars) {
                flushCurrent()
                var remaining = unit
                while (remaining.isNotEmpty() && chunks.size < maxChunks) {
                    if (remaining.length <= maxChunkChars) {
                        chunks += remaining.trim()
                        break
                    }
                    val cut = remaining.lastIndexOf(' ', maxChunkChars)
                        .takeIf { it > maxChunkChars / 3 } ?: maxChunkChars
                    chunks += remaining.substring(0, cut).trim()
                    remaining = remaining.substring(cut).trim()
                }
                continue
            }
            val candidateLen = if (current.isEmpty()) unit.length else current.length + 1 + unit.length
            if (candidateLen <= maxChunkChars) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(unit)
            } else {
                flushCurrent()
                if (chunks.size < maxChunks) current.append(unit)
            }
        }
        if (chunks.size < maxChunks) flushCurrent()
        return chunks.filter { it.isNotBlank() }.take(maxChunks)
    }

    fun buildTtsPrompt(text: String, styleInstruction: String): String {
        val clipped = text.trim().take(MAX_SPEECH_CHARS)
        return if (styleInstruction.isBlank()) {
            clipped
        } else {
            "$styleInstruction:\n$clipped"
        }
    }

    fun parseSampleRate(mimeType: String): Int {
        val match = SAMPLE_RATE_REGEX.find(mimeType)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return if (match != null && match in 8_000..48_000) match else DEFAULT_SAMPLE_RATE
    }

    fun isRawPcmMimeType(mimeType: String): Boolean {
        val lower = mimeType.lowercase(Locale.US)
        return lower.contains("l16") || lower.contains("pcm") || lower.contains("raw")
    }

    fun fileExtensionForMimeType(mimeType: String): String {
        val lower = mimeType.lowercase(Locale.US)
        return when {
            lower.contains("wav") -> "wav"
            lower.contains("ogg") || lower.contains("opus") -> "ogg"
            lower.contains("mp4") || lower.contains("m4a") || lower.contains("aac") -> "m4a"
            else -> "mp3"
        }
    }

    fun computePcm16Rms(buffer: ByteArray, length: Int): Float {
        val sampleCount = length / 2
        if (sampleCount <= 0) return 0f
        var sumSquares = 0.0
        var i = 0
        while (i + 1 < length) {
            val lo = buffer[i].toInt() and 0xFF
            val hi = buffer[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val normalized = sample / 32768.0
            sumSquares += normalized * normalized
            i += 2
        }
        val rms = sqrt(sumSquares / sampleCount).toFloat()
        return (rms * 3.8f).coerceIn(0.05f, 1f)
    }

    /**
     * Synthesizes neural speech with bounded exponential backoff strictly for transient errors.
     * Injectable [invokeModel] overload enables deterministic unit testing without live cloud calls.
     */
    suspend fun synthesize(
        text: String,
        geminiVoiceName: String,
        styleInstruction: String
    ): Result<SynthesizedAudio> = synthesizeWithExecutor(
        text = text,
        geminiVoiceName = geminiVoiceName,
        styleInstruction = styleInstruction,
        invokeModel = { prompt ->
            val response = modelForVoice(geminiVoiceName).generateContent(prompt)
            val audioPart = response.inlineDataParts.firstOrNull { part ->
                part.mimeType.startsWith("audio/", ignoreCase = true) || part.inlineData.isNotEmpty()
            }
            val fallbackPart = if (audioPart == null) {
                response.candidates
                    .asSequence()
                    .flatMap { it.content.parts.asSequence() }
                    .filterIsInstance<com.google.firebase.ai.type.InlineDataPart>()
                    .firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) || it.inlineData.isNotEmpty() }
            } else null
            val resolvedPart = audioPart ?: fallbackPart ?: throw GeminiTtsException(
                kind = TtsErrorKind.EMPTY_AUDIO,
                message = "Gemini TTS returned no audio payload."
            )
            if (resolvedPart.inlineData.isEmpty()) {
                throw GeminiTtsException(
                    kind = TtsErrorKind.EMPTY_AUDIO,
                    message = "Gemini TTS returned empty audio bytes."
                )
            }
            SynthesizedAudio(
                bytes = resolvedPart.inlineData,
                mimeType = resolvedPart.mimeType.ifBlank { "audio/L16;codec=pcm;rate=$DEFAULT_SAMPLE_RATE" }
            )
        }
    )

    internal suspend fun synthesizeWithExecutor(
        text: String,
        geminiVoiceName: String,
        styleInstruction: String,
        invokeModel: suspend (prompt: String) -> SynthesizedAudio
    ): Result<SynthesizedAudio> = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(
                GeminiTtsException(TtsErrorKind.INVALID_REQUEST, "Empty speech text")
            )
        }
        val prompt = buildTtsPrompt(cleanText, styleInstruction)
        var lastError: Throwable? = null
        var attempt = 0
        while (attempt <= MAX_TRANSIENT_RETRIES) {
            coroutineContext.ensureActive()
            try {
                val result = withTimeout(SYNTHESIS_TIMEOUT_MS) {
                    invokeModel(prompt)
                }
                if (result.bytes.isEmpty()) {
                    throw GeminiTtsException(TtsErrorKind.EMPTY_AUDIO, "Gemini TTS returned empty audio bytes.")
                }
                return@withContext Result.success(result)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    lastError = GeminiTtsException(TtsErrorKind.TIMEOUT, "Gemini TTS request timed out.", e)
                    if (attempt < MAX_TRANSIENT_RETRIES) {
                        delay(retryBackoffMs(attempt))
                        attempt++
                        continue
                    }
                    break
                }
                throw e
            } catch (e: Throwable) {
                val kind = classifyError(e)
                lastError = if (e is GeminiTtsException) e else GeminiTtsException(kind, e.message ?: kind.name, e)
                // Do not log prompt or speech text — only preset & error category.
                Log.w(TAG, "Gemini TTS failed voice=$geminiVoiceName kind=$kind attempt=${attempt + 1}")
                if (isRetryable(kind) && attempt < MAX_TRANSIENT_RETRIES) {
                    modelCache.remove(geminiVoiceName)
                    delay(retryBackoffMs(attempt))
                    attempt++
                    continue
                }
                break
            }
        }
        Result.failure(lastError ?: GeminiTtsException(TtsErrorKind.UNKNOWN, "Gemini TTS failed."))
    }

    suspend fun playAudio(
        context: Context,
        audio: SynthesizedAudio,
        onRmsLevel: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        stopPlayback()
        if (audio.bytes.isEmpty()) {
            return@withContext Result.failure(
                GeminiTtsException(TtsErrorKind.EMPTY_AUDIO, "Empty audio payload")
            )
        }
        requestAudioFocus(context)
        try {
            if (isRawPcmMimeType(audio.mimeType)) {
                playRawPcm16(audio.bytes, parseSampleRate(audio.mimeType), onRmsLevel)
            } else {
                playEncodedContainer(context, audio.bytes, audio.mimeType, onRmsLevel)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            stopPlayback()
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini TTS playback failed mime=${audio.mimeType}")
            stopPlayback()
            Result.failure(
                if (e is GeminiTtsException) e
                else GeminiTtsException(TtsErrorKind.PLAYBACK_FAILED, e.message ?: "Playback failed", e)
            )
        } finally {
            abandonAudioFocus()
            onRmsLevel(0f)
        }
    }

    private fun requestAudioFocus(context: Context) {
        val manager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        activeAudioManager = manager
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                stopPlayback()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(listener)
                .build()
            activeFocusRequest = request
            runCatching { manager.requestAudioFocus(request) }
        } else {
            activeLegacyFocusListener = listener
            @Suppress("DEPRECATION")
            runCatching {
                manager.requestAudioFocus(
                    listener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val manager = activeAudioManager
        val request = activeFocusRequest
        val legacyListener = activeLegacyFocusListener
        activeFocusRequest = null
        activeLegacyFocusListener = null
        if (manager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && request != null) {
                runCatching { manager.abandonAudioFocusRequest(request) }
            } else if (legacyListener != null) {
                @Suppress("DEPRECATION")
                runCatching { manager.abandonAudioFocus(legacyListener) }
            }
        }
    }

    private suspend fun playRawPcm16(
        pcmBytes: ByteArray,
        sampleRate: Int,
        onRmsLevel: (Float) -> Unit
    ) {
        if (pcmBytes.isEmpty()) return
        val rawMinBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val minBuf = if (rawMinBuf > 0) {
            maxOf(rawMinBuf * 2, PCM_CHUNK_BYTES * 4)
        } else {
            PCM_CHUNK_BYTES * 4
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            throw GeminiTtsException(
                TtsErrorKind.PLAYBACK_FAILED,
                "AudioTrack failed to initialize (rate=$sampleRate)."
            )
        }

        activeTrack = track
        try {
            track.play()
            var offset = 0
            while (offset < pcmBytes.size) {
                coroutineContext.ensureActive()
                val chunkLen = minOf(PCM_CHUNK_BYTES, pcmBytes.size - offset)
                val chunk = pcmBytes.copyOfRange(offset, offset + chunkLen)
                onRmsLevel(computePcm16Rms(chunk, chunk.size))
                val written = track.write(chunk, 0, chunk.size)
                if (written < 0) {
                    throw GeminiTtsException(
                        TtsErrorKind.PLAYBACK_FAILED,
                        "AudioTrack write error code=$written"
                    )
                }
                offset += chunkLen
            }
            coroutineContext.ensureActive()
            val tailMs = ((minBuf.toDouble() / (sampleRate * 2.0)) * 1000.0).toLong().coerceIn(80L, 450L)
            delay(tailMs)
        } finally {
            if (activeTrack === track) {
                activeTrack = null
            }
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.release() }
        }
    }

    private suspend fun playEncodedContainer(
        context: Context,
        bytes: ByteArray,
        mimeType: String,
        onRmsLevel: (Float) -> Unit
    ) {
        val ext = fileExtensionForMimeType(mimeType)
        val tempFile = File(context.cacheDir, "shifo_gemini_tts_${UUID.randomUUID()}.$ext")
        tempFile.writeBytes(bytes)
        activeTempFile = tempFile

        val player = MediaPlayer()
        activePlayer = player
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(tempFile.absolutePath)
            player.prepare()
            player.start()
            onRmsLevel(0.55f)
            while (player.isPlaying) {
                coroutineContext.ensureActive()
                delay(80L)
            }
        } finally {
            if (activePlayer === player) activePlayer = null
            if (activeTempFile === tempFile) activeTempFile = null
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
            runCatching { tempFile.delete() }
        }
    }

    fun stopPlayback() {
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
        val player = activePlayer
        activePlayer = null
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
        }
        val temp = activeTempFile
        activeTempFile = null
        if (temp != null) {
            runCatching { temp.delete() }
        }
        abandonAudioFocus()
    }
}
