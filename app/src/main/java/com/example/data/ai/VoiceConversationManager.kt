package com.example.data.ai

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.model.NawashefHelpers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class VoiceSessionState {
    READY,
    LISTENING,
    PROCESSING,
    SPEAKING,
    PAUSED,
    ERROR
}

/**
 * Explicit voice pipeline connection state machine separating cloud TTS connectivity,
 * mic permission, active STT/TTS stages, honest fallback, offline disconnection, and errors.
 */
enum class VoiceConnectionState {
    IDLE,
    REQUESTING_PERMISSION,
    CONNECTING,
    CONNECTED,
    LISTENING,
    PROCESSING,
    SPEAKING,
    FALLBACK,
    ERROR,
    DISCONNECTED
}

data class ShifoVoiceOption(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val dialectAr: String,
    val dialectEn: String,
    val pitch: Float,
    val speechRate: Float,
    val localeTag: String,
    val geminiVoiceName: String = "Aoede",
    val styleInstructionAr: String = "اقرأ النص التالي بصوت دافئ وطبيعي وودود باللهجة العربية الواضحة كمساعد طهي ذكي",
    val styleInstructionEn: String = "Read the following warmly and naturally as a friendly culinary assistant",
    val systemVoiceName: String? = null,
    val sampleAr: String = "أهلاً فيك بنواشف، أنا شيفو! كيف بقدر أساعدك بطبخة صحية اليوم؟",
    val sampleEn: String = "Welcome to Nawachif, I'm Shifo! How can I help you cook something healthy today?"
)

data class VoiceCapabilities(
    val speechRecognizerAvailable: Boolean = false,
    val ttsReady: Boolean = false,
    val arabicTtsSupported: Boolean = false,
    val englishTtsSupported: Boolean = false,
    val matchedFemaleVoice: Boolean = false,
    val geminiTtsEnabled: Boolean = true,
    val isUsingFallback: Boolean = false,
    val isOnline: Boolean = true,
    val lastErrorKind: TtsErrorKind? = null,
    val activeVoiceDescription: String = "",
    val activeEngineLabel: String = "Gemini Cloud TTS • Aoede",
    val sttEngineLabel: String = "Android Speech Recognition",
    val ttsEngineLabel: String = "Gemini Cloud TTS",
    val selectedVoiceId: String = VoiceConversationManager.DEFAULT_VOICE_ID,
    val remainingDailyTurns: Int = VoiceConversationManager.MAX_DAILY_VOICE_TURNS,
    val maxDailyTurns: Int = VoiceConversationManager.MAX_DAILY_VOICE_TURNS
)

class VoiceConversationManager(
    context: Context,
    private val onTranscriptReady: (String) -> Unit
) {
    companion object {
        const val PREFS_NAME = "nawashef_voice_prefs"
        private const val KEY_SELECTED_VOICE = "selected_voice_id"
        private const val KEY_ALLOW_DEVICE_FALLBACK = "allow_device_tts_fallback"
        private const val KEY_QUOTA_DAY = "voice_quota_day"
        private const val KEY_QUOTA_USED = "voice_quota_used"
        const val DEFAULT_VOICE_ID = "shifo_jo_warm"
        const val MAX_DAILY_VOICE_TURNS = 40
        const val GEMINI_CLOUD_TTS_MODEL_ID = GeminiTtsAudioEngine.MODEL_ID

        val defaultPresets: List<ShifoVoiceOption> = listOf(
            ShifoVoiceOption(
                id = "shifo_jo_warm",
                labelAr = "شيفو — Aoede (دافئ وطبيعي)",
                labelEn = "Shifo — Aoede (Warm Neural)",
                dialectAr = "Gemini TTS • أردني وعربي دافئ",
                dialectEn = "Gemini TTS • Warm & expressive",
                pitch = 1.03f,
                speechRate = 0.94f,
                localeTag = "ar-JO",
                geminiVoiceName = "Aoede",
                styleInstructionAr = "اقرأ النص بصوت أنثوي دافئ وطبيعي وبنبرة ودودة مريحة مناسبة لمساعد طبخ ذكي",
                styleInstructionEn = "Read warmly, gently, and naturally like a helpful culinary coach"
            ),
            ShifoVoiceOption(
                id = "shifo_ar_calm",
                labelAr = "شيفو — Kore (فصيح وهادئ)",
                labelEn = "Shifo — Kore (Calm Studio)",
                dialectAr = "Gemini TTS • واضح ومرتب للوصفات",
                dialectEn = "Gemini TTS • Calm & clear for recipes",
                pitch = 0.99f,
                speechRate = 0.90f,
                localeTag = "ar",
                geminiVoiceName = "Kore",
                styleInstructionAr = "اقرأ النص بالعربية الفصحى الواضحة وبإيقاع هادئ ومرتب يسهل متابعة خطوات الوصفة",
                styleInstructionEn = "Read calmly and clearly at a steady pace suitable for cooking steps"
            ),
            ShifoVoiceOption(
                id = "shifo_ar_energetic",
                labelAr = "شيفو — Puck (نشيط ومشجع)",
                labelEn = "Shifo — Puck (Upbeat Coach)",
                dialectAr = "Gemini TTS • حيوي وحماسي للمطبخ",
                dialectEn = "Gemini TTS • Energetic & upbeat",
                pitch = 1.06f,
                speechRate = 1.02f,
                localeTag = "ar-JO",
                geminiVoiceName = "Puck",
                styleInstructionAr = "اقرأ النص بصوت نشيط ومشجع ومبتسم كشيف محفز في المطبخ",
                styleInstructionEn = "Read with upbeat, cheerful energy like an encouraging chef"
            ),
            ShifoVoiceOption(
                id = "shifo_en_warm",
                labelAr = "شيفو — Zephyr (إنجليزي مشرق)",
                labelEn = "Shifo — Zephyr (Bright English)",
                dialectAr = "Gemini TTS • إنجليزي طبيعي",
                dialectEn = "Gemini TTS • Bright natural English",
                pitch = 1.02f,
                speechRate = 0.98f,
                localeTag = "en-US",
                geminiVoiceName = "Zephyr",
                styleInstructionAr = "Read clearly and brightly in natural English",
                styleInstructionEn = "Read warmly, brightly, and naturally in clear English"
            )
        )
    }

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(VoiceSessionState.READY)
    val state: StateFlow<VoiceSessionState> = _state.asStateFlow()

    private val _connectionState = MutableStateFlow(VoiceConnectionState.IDLE)
    val connectionState: StateFlow<VoiceConnectionState> = _connectionState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _availableVoices = MutableStateFlow(defaultPresets)
    val availableVoices: StateFlow<List<ShifoVoiceOption>> = _availableVoices.asStateFlow()

    private val _selectedVoiceId = MutableStateFlow(
        prefs.getString(KEY_SELECTED_VOICE, DEFAULT_VOICE_ID) ?: DEFAULT_VOICE_ID
    )
    val selectedVoiceId: StateFlow<String> = _selectedVoiceId.asStateFlow()

    private val _allowDeviceFallback = MutableStateFlow(
        prefs.getBoolean(KEY_ALLOW_DEVICE_FALLBACK, false)
    )
    val allowDeviceFallback: StateFlow<Boolean> = _allowDeviceFallback.asStateFlow()

    fun setAllowDeviceFallback(enabled: Boolean) {
        _allowDeviceFallback.value = enabled
        prefs.edit().putBoolean(KEY_ALLOW_DEVICE_FALLBACK, enabled).apply()
    }

    private val _capabilities = MutableStateFlow(
        VoiceCapabilities(
            speechRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(appContext),
            isOnline = checkNetworkOnline(),
            selectedVoiceId = _selectedVoiceId.value,
            remainingDailyTurns = remainingDailyTurnsInternal()
        )
    )
    val capabilities: StateFlow<VoiceCapabilities> = _capabilities.asStateFlow()

    private val voiceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeCloudTtsJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsInitialized: Boolean = false
    private var lastIsArabic: Boolean = true
    private var lastSpokenText: String? = null

    @Volatile
    private var released: Boolean = false

    init {
        mainHandler.post {
            if (released) return@post
            try {
                tts = TextToSpeech(appContext) { status ->
                    if (released) return@TextToSpeech
                    ttsInitialized = (status == TextToSpeech.SUCCESS)
                    if (ttsInitialized) {
                        configureTtsListener()
                        refreshTtsCapabilities(lastIsArabic)
                    } else {
                        _capabilities.value = _capabilities.value.copy(
                            ttsReady = false,
                            activeVoiceDescription = "On-device TTS unavailable"
                        )
                    }
                }
            } catch (_: Exception) {
                ttsInitialized = false
                _capabilities.value = _capabilities.value.copy(ttsReady = false)
            }
        }
    }

    private fun checkNetworkOnline(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
        } catch (_: Exception) {
            // Do not falsely mark offline if connectivity inspection throws in test/restricted environments
            true
        }
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun usedTurnsToday(): Int {
        val storedDay = prefs.getString(KEY_QUOTA_DAY, null)
        return if (storedDay == todayKey()) prefs.getInt(KEY_QUOTA_USED, 0) else 0
    }

    private fun remainingDailyTurnsInternal(): Int =
        (MAX_DAILY_VOICE_TURNS - usedTurnsToday()).coerceAtLeast(0)

    private fun recordVoiceTurn(): Boolean {
        val today = todayKey()
        val used = usedTurnsToday()
        if (used >= MAX_DAILY_VOICE_TURNS) return false
        prefs.edit()
            .putString(KEY_QUOTA_DAY, today)
            .putInt(KEY_QUOTA_USED, used + 1)
            .apply()
        _capabilities.value = _capabilities.value.copy(remainingDailyTurns = remainingDailyTurnsInternal())
        return true
    }

    fun canStartVoiceTurn(): Boolean = remainingDailyTurnsInternal() > 0

    fun setPermissionRequesting() {
        _connectionState.value = VoiceConnectionState.REQUESTING_PERMISSION
    }

    fun setPermissionDenied(isArabic: Boolean) {
        _state.value = VoiceSessionState.ERROR
        _connectionState.value = VoiceConnectionState.ERROR
        _errorMessage.value = if (isArabic) {
            "تم رفض إذن الميكروفون. يمكنك الدردشة نصياً أو منح الإذن من الإعدادات."
        } else {
            "Microphone permission denied. You can continue via text chat."
        }
    }

    fun selectVoice(voiceId: String, isArabic: Boolean = lastIsArabic) {
        val chosen = _availableVoices.value.firstOrNull { it.id == voiceId } ?: return
        _selectedVoiceId.value = chosen.id
        prefs.edit().putString(KEY_SELECTED_VOICE, chosen.id).apply()
        refreshTtsCapabilities(isArabic)
    }

    fun previewVoice(option: ShifoVoiceOption, isArabic: Boolean) {
        if (_isMuted.value) {
            setMuted(false)
        }
        interruptAndReset()
        val isEnglishPreset = option.localeTag.startsWith("en", ignoreCase = true)
        val sampleText = if (isEnglishPreset) option.sampleEn else option.sampleAr
        speakWithGeminiOrFallback(
            rawText = sampleText,
            option = option,
            isArabic = !isEnglishPreset,
            utterancePrefix = "preview_${option.id}"
        )
    }

    /**
     * Explicit user action to leave fallback mode and attempt Gemini Cloud Voice again.
     */
    fun retryCloudVoice(isArabic: Boolean) {
        lastIsArabic = isArabic
        val online = checkNetworkOnline()
        if (!online) {
            _connectionState.value = VoiceConnectionState.DISCONNECTED
            _capabilities.value = _capabilities.value.copy(
                isOnline = false,
                isUsingFallback = true,
                lastErrorKind = TtsErrorKind.OFFLINE,
                ttsEngineLabel = if (isArabic) "صوت الجهاز (غير متصل)" else "Device TTS (Offline)",
                activeEngineLabel = if (isArabic) {
                    "وضع غير متصل • صوت الجهاز الاحتياطي"
                } else {
                    "Offline • On-Device Voice Fallback"
                }
            )
            _errorMessage.value = GeminiTtsAudioEngine.userFacingMessage(TtsErrorKind.OFFLINE, isArabic)
            return
        }
        _errorMessage.value = null
        _capabilities.value = _capabilities.value.copy(
            isOnline = true,
            isUsingFallback = false,
            lastErrorKind = null
        )
        _connectionState.value = VoiceConnectionState.CONNECTING
        val activePreset = _availableVoices.value.firstOrNull { it.id == _selectedVoiceId.value }
            ?: defaultPresets.first()
        val textToRetry = lastSpokenText?.takeIf { it.isNotBlank() }
            ?: if (isArabic) activePreset.sampleAr else activePreset.sampleEn
        speakWithGeminiOrFallback(
            rawText = textToRetry,
            option = activePreset,
            isArabic = isArabic,
            utterancePrefix = "retry"
        )
    }

    private fun configureTtsListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    _state.value = VoiceSessionState.SPEAKING
                    if (!_capabilities.value.isUsingFallback) {
                        _connectionState.value = VoiceConnectionState.SPEAKING
                    } else {
                        _connectionState.value = VoiceConnectionState.FALLBACK
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    if (_state.value == VoiceSessionState.SPEAKING) {
                        _state.value = VoiceSessionState.READY
                    }
                    _connectionState.value = when {
                        _capabilities.value.isUsingFallback -> VoiceConnectionState.FALLBACK
                        !_capabilities.value.isOnline -> VoiceConnectionState.DISCONNECTED
                        else -> VoiceConnectionState.CONNECTED
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    _state.value = VoiceSessionState.READY
                    _connectionState.value = VoiceConnectionState.ERROR
                }
            }
        })
    }

    private fun activeDialect(isArabic: Boolean): ShifoDialectProfile =
        ShifoDialectResolver.resolve(ShifoDialectResolver.detectCountryCode(appContext), isArabic)

    private fun pickBestVoice(
        voices: Set<Voice>?,
        targetLang: String,
        preferredCountry: String = "",
        preferredName: String? = null
    ): Voice? {
        if (voices.isNullOrEmpty()) return null
        if (!preferredName.isNullOrBlank()) {
            voices.firstOrNull { it.name == preferredName }?.let { return it }
        }
        val langVoices = voices.filter { v ->
            v.locale?.language.equals(targetLang, ignoreCase = true)
        }
        if (langVoices.isEmpty()) return null

        val countryPreferred = if (targetLang == "ar" && preferredCountry.isNotBlank()) {
            langVoices.firstOrNull { it.locale?.country.equals(preferredCountry, ignoreCase = true) }
        } else null
        if (countryPreferred != null) return countryPreferred

        val naturalHints = listOf(
            "neural", "female", "woman", "samantha", "aria", "jenny",
            "leila", "salma", "rana", "laila", "hoda", "amira", "zara",
            "-ar-xa-x-arc", "-ar-xa-x-arz", "-en-us-x-sfg", "-en-us-x-tpf", "-f-"
        )
        return langVoices.firstOrNull { v ->
            val n = v.name.lowercase(Locale.US)
            naturalHints.any { it in n } && !v.isNetworkConnectionRequired
        } ?: langVoices.firstOrNull { v ->
            val n = v.name.lowercase(Locale.US)
            naturalHints.any { it in n }
        } ?: langVoices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: langVoices.firstOrNull()
    }

    private fun applyVoiceToEngine(option: ShifoVoiceOption, targetArabic: Boolean): String {
        val engine = tts ?: return "system-default"
        val dialect = activeDialect(targetArabic)
        val targetLang = if (targetArabic) "ar" else "en"
        val voices = try { engine.voices } catch (_: Exception) { null }
        val chosenVoice = pickBestVoice(voices, targetLang, dialect.countryCode, option.systemVoiceName)
        val fallbackLocale = Locale.forLanguageTag(if (targetArabic) dialect.localeTag else "en-US")
        if (chosenVoice != null) {
            try {
                engine.voice = chosenVoice
            } catch (_: Exception) {
                engine.language = fallbackLocale
            }
        } else {
            try {
                engine.language = fallbackLocale
            } catch (_: Exception) {
            }
        }
        engine.setPitch(option.pitch)
        engine.setSpeechRate(option.speechRate)
        return chosenVoice?.name ?: option.id
    }

    fun refreshTtsCapabilities(isArabic: Boolean) {
        lastIsArabic = isArabic
        val online = checkNetworkOnline()
        val engine = tts
        val arAvail = if (ttsInitialized && engine != null) {
            try {
                engine.isLanguageAvailable(Locale.forLanguageTag("ar")) >= TextToSpeech.LANG_AVAILABLE
            } catch (_: Exception) {
                false
            }
        } else false
        val enAvail = if (ttsInitialized && engine != null) {
            try {
                engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE
            } catch (_: Exception) {
                false
            }
        } else false

        val activePreset = _availableVoices.value.firstOrNull { it.id == _selectedVoiceId.value }
            ?: defaultPresets.first()
        val chosenDesc = if (ttsInitialized && engine != null) {
            applyVoiceToEngine(activePreset, targetArabic = isArabic)
        } else "uninitialized"
        val matchedFemale = listOf("female", "woman", "samantha", "aria", "leila", "salma", "sfg", "tpf", "arc", "arz")
            .any { it in chosenDesc.lowercase(Locale.US) }

        val currentlyFallback = _capabilities.value.isUsingFallback
        val sttLabel = if (isArabic) "التعرف الصوتي: Android STT" else "Input: Android STT"
        val ttsLabel = when {
            !online -> if (isArabic) "النطق: صوت الجهاز (غير متصل)" else "Voice: Device TTS (Offline)"
            currentlyFallback -> if (isArabic) "النطق: صوت الجهاز (بديل مؤقت)" else "Voice: Device TTS (Fallback)"
            else -> if (isArabic) "النطق: Gemini Cloud (${activePreset.geminiVoiceName})" else "Voice: Gemini Cloud (${activePreset.geminiVoiceName})"
        }
        val label = when {
            !online -> if (isArabic) {
                "غير متصل بالإنترنت • بديل صوت الجهاز | $sttLabel"
            } else {
                "Offline • On-Device Fallback | $sttLabel"
            }
            currentlyFallback -> if (isArabic) {
                "وضع احتياطي على الجهاز (تعذر Gemini) | $sttLabel"
            } else {
                "On-Device Fallback (Gemini unavailable) | $sttLabel"
            }
            else -> if (isArabic) {
                "صوت Gemini السحابي (${activePreset.geminiVoiceName}) • $GEMINI_CLOUD_TTS_MODEL_ID"
            } else {
                "Gemini Cloud Voice (${activePreset.geminiVoiceName}) • $GEMINI_CLOUD_TTS_MODEL_ID"
            }
        }

        _capabilities.value = _capabilities.value.copy(
            speechRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(appContext),
            ttsReady = ttsInitialized,
            arabicTtsSupported = arAvail,
            englishTtsSupported = enAvail,
            matchedFemaleVoice = matchedFemale,
            isOnline = online,
            activeVoiceDescription = chosenDesc,
            activeEngineLabel = label,
            sttEngineLabel = sttLabel,
            ttsEngineLabel = ttsLabel,
            selectedVoiceId = activePreset.id,
            remainingDailyTurns = remainingDailyTurnsInternal()
        )
        if (!online && _state.value == VoiceSessionState.READY) {
            _connectionState.value = VoiceConnectionState.DISCONNECTED
        }
    }

    fun startListening(isArabic: Boolean) {
        lastIsArabic = isArabic
        _errorMessage.value = null
        // Interrupt ongoing speech immediately so user can talk over Shifo naturally
        stopSpeakingOnly()

        // Check device STT availability BEFORE consuming daily quota
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = VoiceSessionState.ERROR
            _connectionState.value = VoiceConnectionState.ERROR
            _errorMessage.value = if (isArabic) {
                "خدمة التعرف على الصوت غير متوفرة على هذا الجهاز. فعّل Google Speech أو استخدم الدردشة النصية."
            } else {
                "Speech recognition service is not installed on this device. Use text chat or enable Google Speech services."
            }
            return
        }

        if (!recordVoiceTurn()) {
            _state.value = VoiceSessionState.ERROR
            _connectionState.value = VoiceConnectionState.ERROR
            _errorMessage.value = if (isArabic) {
                "وصلت للحد اليومي للمحادثة الصوتية ($MAX_DAILY_VOICE_TURNS رسالة) لحماية التكلفة. يمكنك المتابعة نصياً."
            } else {
                "Daily voice limit reached ($MAX_DAILY_VOICE_TURNS turns) to manage usage. Continue via text chat."
            }
            return
        }

        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer
                _partialTranscript.value = ""
                _rmsLevel.value = 0f

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = VoiceSessionState.LISTENING
                        _connectionState.value = VoiceConnectionState.LISTENING
                    }
                    override fun onBeginningOfSpeech() {
                        _state.value = VoiceSessionState.LISTENING
                        _connectionState.value = VoiceConnectionState.LISTENING
                    }
                    override fun onRmsChanged(rmsdB: Float) {
                        _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                    }
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        _rmsLevel.value = 0f
                        if (_state.value == VoiceSessionState.LISTENING) {
                            _state.value = VoiceSessionState.PROCESSING
                            _connectionState.value = VoiceConnectionState.PROCESSING
                        }
                    }
                    override fun onError(error: Int) {
                        _rmsLevel.value = 0f
                        val msg = mapSpeechError(error, isArabic)
                        if (msg != null) {
                            _state.value = VoiceSessionState.ERROR
                            _connectionState.value = VoiceConnectionState.ERROR
                            _errorMessage.value = msg
                        } else {
                            _state.value = VoiceSessionState.READY
                            _connectionState.value = VoiceConnectionState.IDLE
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        _rmsLevel.value = 0f
                        val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = list?.firstOrNull()?.trim().orEmpty()
                        _partialTranscript.value = ""
                        if (text.isNotBlank()) {
                            _state.value = VoiceSessionState.PROCESSING
                            _connectionState.value = VoiceConnectionState.PROCESSING
                            onTranscriptReady(text)
                        } else {
                            _state.value = VoiceSessionState.READY
                            _connectionState.value = VoiceConnectionState.IDLE
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotBlank()) _partialTranscript.value = partial
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val dialect = activeDialect(isArabic)
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isArabic) dialect.localeTag else "en-US")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, if (isArabic) "ar" else "en")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _state.value = VoiceSessionState.LISTENING
                _connectionState.value = VoiceConnectionState.LISTENING
                recognizer.startListening(intent)
            } catch (_: Exception) {
                _state.value = VoiceSessionState.ERROR
                _connectionState.value = VoiceConnectionState.ERROR
                _errorMessage.value = if (isArabic) {
                    "تعذر بدء الاستماع الصوتي على هذا الجهاز."
                } else {
                    "Voice capture failed to start on this device."
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            _rmsLevel.value = 0f
            try { speechRecognizer?.stopListening() } catch (_: Exception) {}
            if (_state.value == VoiceSessionState.LISTENING) {
                _state.value = VoiceSessionState.READY
                _connectionState.value = VoiceConnectionState.IDLE
            }
        }
    }

    fun speak(text: String, isArabic: Boolean) {
        if (_isMuted.value) {
            _state.value = VoiceSessionState.READY
            _connectionState.value = VoiceConnectionState.IDLE
            return
        }
        val clean = NawashefHelpers.cleanTextForSpeech(text)
        if (clean.isBlank()) {
            _state.value = VoiceSessionState.READY
            _connectionState.value = VoiceConnectionState.IDLE
            return
        }
        lastSpokenText = clean
        val activePreset = _availableVoices.value.firstOrNull { it.id == _selectedVoiceId.value }
            ?: defaultPresets.first()
        speakWithGeminiOrFallback(
            rawText = clean,
            option = activePreset,
            isArabic = isArabic,
            utterancePrefix = "reply"
        )
    }

    private fun speakWithGeminiOrFallback(
        rawText: String,
        option: ShifoVoiceOption,
        isArabic: Boolean,
        utterancePrefix: String
    ) {
        stopSpeakingOnly()
        _errorMessage.value = null
        lastSpokenText = rawText
        val online = checkNetworkOnline()
        if (!online) {
            enterFallbackMode(
                kind = TtsErrorKind.OFFLINE,
                isArabic = isArabic,
                rawText = rawText,
                option = option,
                utterancePrefix = utterancePrefix,
                isOffline = true
            )
            return
        }

        val dialect = activeDialect(isArabic)
        val styleInstruction = when {
            !isArabic || option.id == "shifo_en_warm" -> option.styleInstructionEn
            option.id == "shifo_ar_calm" -> option.styleInstructionAr
            else -> dialect.voiceStyleAr
        }
        val speechChunks = GeminiTtsAudioEngine.splitIntoSpeechChunks(rawText)
        if (speechChunks.isEmpty()) {
            _state.value = VoiceSessionState.READY
            _connectionState.value = VoiceConnectionState.IDLE
            return
        }

        activeCloudTtsJob = voiceScope.launch {
            _state.value = VoiceSessionState.PROCESSING
            _connectionState.value = VoiceConnectionState.CONNECTING

            // Synthesize first chunk immediately so playback begins quickly on long replies.
            var currentSynth = GeminiTtsAudioEngine.synthesize(
                text = speechChunks.first(),
                geminiVoiceName = option.geminiVoiceName,
                styleInstruction = styleInstruction
            )
            if (_isMuted.value) {
                _state.value = VoiceSessionState.READY
                _connectionState.value = VoiceConnectionState.IDLE
                return@launch
            }
            if (currentSynth.isFailure) {
                val synthErr = currentSynth.exceptionOrNull()
                val kind = if (synthErr != null) GeminiTtsAudioEngine.classifyError(synthErr) else TtsErrorKind.UNKNOWN
                enterFallbackMode(
                    kind = kind,
                    isArabic = isArabic,
                    rawText = rawText,
                    option = option,
                    utterancePrefix = utterancePrefix,
                    isOffline = (kind == TtsErrorKind.OFFLINE)
                )
                return@launch
            }

            _capabilities.value = _capabilities.value.copy(
                geminiTtsEnabled = true,
                isUsingFallback = false,
                isOnline = true,
                lastErrorKind = null,
                ttsEngineLabel = if (isArabic) {
                    "النطق: Gemini Cloud (${option.geminiVoiceName})"
                } else {
                    "Voice: Gemini Cloud (${option.geminiVoiceName})"
                },
                activeEngineLabel = if (isArabic) {
                    "صوت Gemini السحابي (${option.geminiVoiceName})"
                } else {
                    "Gemini Cloud Voice (${option.geminiVoiceName})"
                }
            )
            _state.value = VoiceSessionState.SPEAKING
            _connectionState.value = VoiceConnectionState.SPEAKING

            for (index in speechChunks.indices) {
                val audio = currentSynth.getOrNull() ?: break
                // Prefetch the next chunk while the current chunk is playing.
                val nextDeferred = if (index + 1 < speechChunks.size) {
                    async {
                        GeminiTtsAudioEngine.synthesize(
                            text = speechChunks[index + 1],
                            geminiVoiceName = option.geminiVoiceName,
                            styleInstruction = styleInstruction
                        )
                    }
                } else null

                val playResult = GeminiTtsAudioEngine.playAudio(
                    context = appContext,
                    audio = audio,
                    onRmsLevel = { level ->
                        mainHandler.post { _rmsLevel.value = level }
                    }
                )
                if (playResult.isFailure) {
                    nextDeferred?.cancel()
                    val playErr = playResult.exceptionOrNull()
                    val playKind = if (playErr != null) GeminiTtsAudioEngine.classifyError(playErr) else TtsErrorKind.PLAYBACK_FAILED
                    if (index == 0) {
                        enterFallbackMode(
                            kind = playKind,
                            isArabic = isArabic,
                            rawText = rawText,
                            option = option,
                            utterancePrefix = utterancePrefix,
                            isOffline = false
                        )
                        return@launch
                    }
                    break
                }
                if (_isMuted.value) {
                    nextDeferred?.cancel()
                    _state.value = VoiceSessionState.READY
                    _connectionState.value = VoiceConnectionState.IDLE
                    return@launch
                }
                if (nextDeferred != null) {
                    currentSynth = nextDeferred.await()
                    if (currentSynth.isFailure) break
                }
            }

            if (_state.value == VoiceSessionState.SPEAKING) {
                _state.value = VoiceSessionState.READY
            }
            _connectionState.value = VoiceConnectionState.CONNECTED
        }
    }

    private fun enterFallbackMode(
        kind: TtsErrorKind,
        isArabic: Boolean,
        rawText: String,
        option: ShifoVoiceOption,
        utterancePrefix: String,
        isOffline: Boolean
    ) {
        val useDeviceTts = _allowDeviceFallback.value
        if (!useDeviceTts) {
            _state.value = VoiceSessionState.READY
            _connectionState.value = if (isOffline) VoiceConnectionState.DISCONNECTED else VoiceConnectionState.ERROR
            _errorMessage.value = when {
                isOffline && isArabic -> "لا يوجد اتصال بالإنترنت — تم الحفاظ على صوت Gemini (اضغط لإعادة المحاولة)."
                isOffline -> "No internet connection — keeping Gemini voice locked (tap Retry when online)."
                isArabic -> "تعذر تشغيل صوت Gemini مؤقتاً — لم يتم التحويل للصوت البدائي. اضغط لإعادة المحاولة."
                else -> "Gemini cloud voice temporarily failed — device fallback disabled. Tap to retry."
            }
            _capabilities.value = _capabilities.value.copy(
                isUsingFallback = false,
                isOnline = !isOffline,
                lastErrorKind = kind,
                ttsEngineLabel = if (isArabic) {
                    "النطق: Gemini Cloud (${option.geminiVoiceName})"
                } else {
                    "Voice: Gemini Cloud (${option.geminiVoiceName})"
                },
                activeEngineLabel = if (isArabic) {
                    "صوت Gemini متوقف مؤقتاً • اضغط لإعادة المحاولة"
                } else {
                    "Gemini voice paused • Tap to retry"
                }
            )
            return
        }
        _errorMessage.value = GeminiTtsAudioEngine.userFacingMessage(kind, isArabic)
        _connectionState.value = if (isOffline) VoiceConnectionState.DISCONNECTED else VoiceConnectionState.FALLBACK
        _capabilities.value = _capabilities.value.copy(
            isUsingFallback = true,
            isOnline = !isOffline,
            lastErrorKind = kind,
            ttsEngineLabel = if (isOffline) {
                if (isArabic) "النطق: صوت الجهاز (غير متصل)" else "Voice: Device TTS (Offline)"
            } else {
                if (isArabic) "النطق: صوت الجهاز (بديل مؤقت)" else "Voice: Device TTS (Fallback)"
            },
            activeEngineLabel = if (isOffline) {
                if (isArabic) "غير متصل بالإنترنت • صوت الجهاز الاحتياطي" else "Offline • On-Device Voice Fallback"
            } else {
                if (isArabic) "وضع احتياطي على الجهاز (تعذر Gemini)" else "On-Device Fallback (Gemini unavailable)"
            }
        )
        speakOnDeviceFallback(rawText, option, isArabic, utterancePrefix)
    }

    private fun speakOnDeviceFallback(
        text: String,
        option: ShifoVoiceOption,
        isArabic: Boolean,
        utterancePrefix: String
    ) {
        if (!ttsInitialized) {
            _state.value = VoiceSessionState.READY
            return
        }
        applyVoiceToEngine(option, targetArabic = isArabic)
        val engine = tts ?: run {
            _state.value = VoiceSessionState.READY
            return
        }
        mainHandler.post {
            try {
                _state.value = VoiceSessionState.SPEAKING
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "${utterancePrefix}_${UUID.randomUUID()}")
            } catch (_: Exception) {
                _state.value = VoiceSessionState.READY
            }
        }
    }

    fun interruptAndReset() {
        stopSpeakingOnly()
        stopListening()
        _errorMessage.value = null
        _state.value = VoiceSessionState.READY
        _connectionState.value = when {
            _capabilities.value.isUsingFallback -> VoiceConnectionState.FALLBACK
            !_capabilities.value.isOnline -> VoiceConnectionState.DISCONNECTED
            else -> VoiceConnectionState.IDLE
        }
    }

    private fun stopSpeakingOnly() {
        activeCloudTtsJob?.cancel()
        activeCloudTtsJob = null
        GeminiTtsAudioEngine.stopPlayback()
        _rmsLevel.value = 0f
        try { tts?.stop() } catch (_: Exception) {}
    }

    fun pauseOrStopSpeaking() {
        stopSpeakingOnly()
        _state.value = VoiceSessionState.PAUSED
        _connectionState.value = if (_capabilities.value.isUsingFallback) {
            VoiceConnectionState.FALLBACK
        } else {
            VoiceConnectionState.IDLE
        }
    }

    fun resumeReadyState() {
        _errorMessage.value = null
        _state.value = VoiceSessionState.READY
        _connectionState.value = when {
            _capabilities.value.isUsingFallback -> VoiceConnectionState.FALLBACK
            !_capabilities.value.isOnline -> VoiceConnectionState.DISCONNECTED
            else -> VoiceConnectionState.IDLE
        }
    }

    fun setProcessing() {
        _state.value = VoiceSessionState.PROCESSING
        _connectionState.value = VoiceConnectionState.PROCESSING
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        if (muted && (_state.value == VoiceSessionState.SPEAKING || _state.value == VoiceSessionState.PROCESSING)) {
            stopSpeakingOnly()
            _state.value = VoiceSessionState.READY
            _connectionState.value = VoiceConnectionState.IDLE
        }
    }

    fun release() {
        released = true
        stopSpeakingOnly()
        voiceScope.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {}
            try {
                tts?.stop()
                tts?.shutdown()
                tts = null
                ttsInitialized = false
            } catch (_: Exception) {}
        }
    }

    private fun mapSpeechError(code: Int, isArabic: Boolean): String? = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH ->
            if (isArabic) "لم يتم سماع كلام واضح. اضغط المايك وجرب مجدداً." else "Didn't catch that. Tap mic and try again."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            if (isArabic) "انتهى وقت الاستماع دون صوت." else "Listening timed out."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            if (isArabic) "يلزم منح إذن الميكروفون للمحادثة الصوتية." else "Microphone permission is required for voice chat."
        SpeechRecognizer.ERROR_AUDIO ->
            if (isArabic) "تعذر الوصول إلى الميكروفون." else "Microphone audio error."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            if (isArabic) "يلزم اتصال إنترنت للتعرف الصوتي." else "Internet connection required for speech recognition."
        else ->
            if (isArabic) "حدث خطأ في المحادثة الصوتية ($code)" else "Speech error ($code)"
    }
}
