package com.example.ui.components.shifo

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldPremium
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Full 12-state behavioral model for the Shifo AI chef mascot.
 * Matches all expressions seen in the official Shifo preview video (IDLE, GREETING, LISTENING,
 * THINKING, SPEAKING, HAPPY, WINKING, COOKING, SUCCESS, ERROR, GOODBYE) plus app-specific
 * EXPLAINING_RECIPE and WARNING states.
 */
enum class ShifoState {
    IDLE,
    GREETING,
    LISTENING,
    THINKING,
    SPEAKING,
    EXPLAINING_RECIPE,
    COOKING_GUIDANCE,
    HAPPY,
    SUCCESS,
    WARNING,
    ERROR,
    GOODBYE
}

enum class ShifoEyeStyle {
    OPEN,
    HAPPY_ARC,
    WINK_RIGHT,
    THINKING,
    CONCERNED
}

enum class ShifoMouthStyle {
    IDLE_SMILE,
    CLOSED_SMILE,
    OPEN_CHEERFUL,
    SPEAKING_O,
    LAUGH,
    FROWN
}

enum class ShifoGesture {
    HANDS_ON_HIPS,
    WAVE_RIGHT,
    THUMBS_UP,
    PRESENTING,
    STIRRING,
    CAUTION
}

enum class ShifoBadge {
    NONE,
    SPARKLE,
    QUESTION,
    HEART,
    WARNING,
    SOUND_WAVES,
    LIKE,
    STEAM
}

data class ShifoReactionSpec(
    val state: ShifoState,
    val eyeStyle: ShifoEyeStyle,
    val mouthStyle: ShifoMouthStyle,
    val gesture: ShifoGesture,
    val headTiltDeg: Float,
    val tailWagSpeed: Float,
    val bounceAmp: Float,
    val auraColor: Color,
    val badge: ShifoBadge,
    val arLabel: String,
    val enLabel: String,
    val autoReturnMs: Long = 0L
)

fun shifoReactionFor(state: ShifoState): ShifoReactionSpec = when (state) {
    ShifoState.IDLE -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.OPEN,
        mouthStyle = ShifoMouthStyle.IDLE_SMILE,
        gesture = ShifoGesture.HANDS_ON_HIPS,
        headTiltDeg = 0f,
        tailWagSpeed = 1.0f,
        bounceAmp = 0.015f,
        auraColor = SkyBlue,
        badge = ShifoBadge.NONE,
        arLabel = "جاهز للمساعدة",
        enLabel = "Ready to help"
    )
    ShifoState.GREETING -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.HAPPY_ARC,
        mouthStyle = ShifoMouthStyle.OPEN_CHEERFUL,
        gesture = ShifoGesture.WAVE_RIGHT,
        headTiltDeg = -4f,
        tailWagSpeed = 2.1f,
        bounceAmp = 0.045f,
        auraColor = SkyBlue,
        badge = ShifoBadge.SPARKLE,
        arLabel = "أهلاً بك يا شيف!",
        enLabel = "Welcome chef!",
        autoReturnMs = 2400L
    )
    ShifoState.LISTENING -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.OPEN,
        mouthStyle = ShifoMouthStyle.IDLE_SMILE,
        gesture = ShifoGesture.HANDS_ON_HIPS,
        headTiltDeg = -6f,
        tailWagSpeed = 1.4f,
        bounceAmp = 0.025f,
        auraColor = Color(0xFF38BDF8),
        badge = ShifoBadge.SOUND_WAVES,
        arLabel = "أستمع إليك...",
        enLabel = "Listening..."
    )
    ShifoState.THINKING -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.THINKING,
        mouthStyle = ShifoMouthStyle.CLOSED_SMILE,
        gesture = ShifoGesture.HANDS_ON_HIPS,
        headTiltDeg = 6f,
        tailWagSpeed = 0.7f,
        bounceAmp = 0.012f,
        auraColor = GoldPremium,
        badge = ShifoBadge.QUESTION,
        arLabel = "أفكر في أفضل إجابة...",
        enLabel = "Thinking..."
    )
    ShifoState.SPEAKING -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.OPEN,
        mouthStyle = ShifoMouthStyle.SPEAKING_O,
        gesture = ShifoGesture.PRESENTING,
        headTiltDeg = 1.5f,
        tailWagSpeed = 1.6f,
        bounceAmp = 0.032f,
        auraColor = SuccessMint,
        badge = ShifoBadge.SOUND_WAVES,
        arLabel = "شيفو يتحدث...",
        enLabel = "Shifo is speaking..."
    )
    ShifoState.EXPLAINING_RECIPE -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.OPEN,
        mouthStyle = ShifoMouthStyle.IDLE_SMILE,
        gesture = ShifoGesture.PRESENTING,
        headTiltDeg = -3f,
        tailWagSpeed = 1.5f,
        bounceAmp = 0.028f,
        auraColor = PrimaryBlue,
        badge = ShifoBadge.SPARKLE,
        arLabel = "أشرح لك الوصفة",
        enLabel = "Explaining recipe"
    )
    ShifoState.COOKING_GUIDANCE -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.OPEN,
        mouthStyle = ShifoMouthStyle.CLOSED_SMILE,
        gesture = ShifoGesture.STIRRING,
        headTiltDeg = 2f,
        tailWagSpeed = 1.7f,
        bounceAmp = 0.03f,
        auraColor = SuccessMint,
        badge = ShifoBadge.STEAM,
        arLabel = "نطبخ معاً خطوة بخطوة",
        enLabel = "Cooking together"
    )
    ShifoState.HAPPY -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.HAPPY_ARC,
        mouthStyle = ShifoMouthStyle.LAUGH,
        gesture = ShifoGesture.WAVE_RIGHT,
        headTiltDeg = -4f,
        tailWagSpeed = 2.6f,
        bounceAmp = 0.055f,
        auraColor = SkyBlue,
        badge = ShifoBadge.HEART,
        arLabel = "سعيد بمساعدتك!",
        enLabel = "Happy to help!",
        autoReturnMs = 2200L
    )
    ShifoState.SUCCESS -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.HAPPY_ARC,
        mouthStyle = ShifoMouthStyle.OPEN_CHEERFUL,
        gesture = ShifoGesture.THUMBS_UP,
        headTiltDeg = -3f,
        tailWagSpeed = 2.9f,
        bounceAmp = 0.075f,
        auraColor = SuccessMint,
        badge = ShifoBadge.LIKE,
        arLabel = "ممتاز! عمل رائع",
        enLabel = "Awesome job!",
        autoReturnMs = 2600L
    )
    ShifoState.WARNING -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.CONCERNED,
        mouthStyle = ShifoMouthStyle.CLOSED_SMILE,
        gesture = ShifoGesture.CAUTION,
        headTiltDeg = 4f,
        tailWagSpeed = 0.55f,
        bounceAmp = 0.01f,
        auraColor = WarningAmber,
        badge = ShifoBadge.WARNING,
        arLabel = "انتبه لهذه الملاحظة",
        enLabel = "Heads up",
        autoReturnMs = 3000L
    )
    ShifoState.ERROR -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.CONCERNED,
        mouthStyle = ShifoMouthStyle.FROWN,
        gesture = ShifoGesture.CAUTION,
        headTiltDeg = 5f,
        tailWagSpeed = 0.35f,
        bounceAmp = 0.008f,
        auraColor = ErrorCoral,
        badge = ShifoBadge.WARNING,
        arLabel = "حدث خطأ بسيط، لنحاول مجدداً",
        enLabel = "Oops, let's try again",
        autoReturnMs = 3200L
    )
    ShifoState.GOODBYE -> ShifoReactionSpec(
        state = state,
        eyeStyle = ShifoEyeStyle.HAPPY_ARC,
        mouthStyle = ShifoMouthStyle.CLOSED_SMILE,
        gesture = ShifoGesture.WAVE_RIGHT,
        headTiltDeg = -2f,
        tailWagSpeed = 1.2f,
        bounceAmp = 0.02f,
        auraColor = SkyBlue,
        badge = ShifoBadge.SPARKLE,
        arLabel = "إلى اللقاء يا شيف!",
        enLabel = "See you soon!"
    )
}

/**
 * Pure state machine & reaction controller for Shifo.
 * Decoupled from Compose/Android UI so all transitions, voice mouth sync, and touch reactions
 * are cleanly unit-testable.
 */
class ShifoController(initialState: ShifoState = ShifoState.IDLE) {
    private val _baseState = MutableStateFlow(initialState)
    private val _currentState = MutableStateFlow(initialState)
    val currentState: StateFlow<ShifoState> = _currentState.asStateFlow()

    private val _eyeOverride = MutableStateFlow<ShifoEyeStyle?>(null)
    val eyeOverride: StateFlow<ShifoEyeStyle?> = _eyeOverride.asStateFlow()

    private val _mouthOpenFraction = MutableStateFlow(0f)
    val mouthOpenFraction: StateFlow<Float> = _mouthOpenFraction.asStateFlow()

    private val _tailBoost = MutableStateFlow(1f)
    val tailBoost: StateFlow<Float> = _tailBoost.asStateFlow()

    private val _jumpNonce = MutableStateFlow(0)
    val jumpNonce: StateFlow<Int> = _jumpNonce.asStateFlow()

    private val _interactionCounter = MutableStateFlow(0)
    val interactionCounter: StateFlow<Int> = _interactionCounter.asStateFlow()

    fun setBaseState(state: ShifoState) {
        _baseState.value = state
        _currentState.value = state
        _eyeOverride.value = null
        if (state != ShifoState.SPEAKING) {
            _mouthOpenFraction.value = 0f
        }
    }

    fun triggerReaction(
        state: ShifoState,
        eyeStyleOverride: ShifoEyeStyle? = null,
        boostTail: Float = 1f,
        triggerJump: Boolean = false
    ) {
        _currentState.value = state
        _eyeOverride.value = eyeStyleOverride
        _tailBoost.value = boostTail.coerceIn(0.3f, 3.5f)
        _interactionCounter.value += 1
        if (triggerJump) {
            _jumpNonce.value += 1
        }
        if (state != ShifoState.SPEAKING) {
            _mouthOpenFraction.value = 0f
        }
    }

    fun revertToBaseState() {
        _currentState.value = _baseState.value
        _eyeOverride.value = null
        _tailBoost.value = 1f
        if (_baseState.value != ShifoState.SPEAKING) {
            _mouthOpenFraction.value = 0f
        }
    }

    /** Tap head -> playful smile + right-eye wink */
    fun onTapHead() {
        triggerReaction(
            state = ShifoState.HAPPY,
            eyeStyleOverride = ShifoEyeStyle.WINK_RIGHT,
            boostTail = 1.9f,
            triggerJump = false
        )
    }

    /** Tap tail -> playful wag burst */
    fun onTapTail() {
        triggerReaction(
            state = ShifoState.HAPPY,
            eyeStyleOverride = ShifoEyeStyle.HAPPY_ARC,
            boostTail = 3.0f,
            triggerJump = true
        )
    }

    /** Recipe success / meal cooked -> excited jump + thumbs-up Like gesture */
    fun onRecipeSuccess() {
        triggerReaction(
            state = ShifoState.SUCCESS,
            eyeStyleOverride = ShifoEyeStyle.HAPPY_ARC,
            boostTail = 2.8f,
            triggerJump = true
        )
    }

    fun onCookingFinished() = onRecipeSuccess()

    fun onChatStart() {
        triggerReaction(
            state = ShifoState.GREETING,
            eyeStyleOverride = ShifoEyeStyle.HAPPY_ARC,
            boostTail = 2.0f,
            triggerJump = false
        )
    }

    fun onUnclearQuestion() {
        triggerReaction(
            state = ShifoState.THINKING,
            eyeStyleOverride = ShifoEyeStyle.THINKING,
            boostTail = 0.7f,
            triggerJump = false
        )
    }

    fun onWarning() {
        triggerReaction(
            state = ShifoState.WARNING,
            eyeStyleOverride = ShifoEyeStyle.CONCERNED,
            boostTail = 0.55f,
            triggerJump = false
        )
    }

    fun onError() {
        triggerReaction(
            state = ShifoState.ERROR,
            eyeStyleOverride = ShifoEyeStyle.CONCERNED,
            boostTail = 0.35f,
            triggerJump = false
        )
    }

    fun onGoodbye() {
        triggerReaction(
            state = ShifoState.GOODBYE,
            eyeStyleOverride = ShifoEyeStyle.HAPPY_ARC,
            boostTail = 1.2f,
            triggerJump = false
        )
    }

    /**
     * Synchronizes Shifo's behavioral state and mouth aperture directly with voice session telemetry.
     * Mouth is guaranteed closed (0f) whenever Shifo is not actively speaking.
     */
    fun syncVoiceState(
        isListening: Boolean,
        isThinking: Boolean,
        isSpeaking: Boolean,
        rmsLevel: Float,
        hasError: Boolean = false
    ) {
        when {
            isListening -> {
                setBaseState(ShifoState.LISTENING)
                _mouthOpenFraction.value = 0f
            }
            isSpeaking -> {
                setBaseState(ShifoState.SPEAKING)
                _mouthOpenFraction.value = rmsLevel.coerceIn(0.22f, 1f)
            }
            isThinking -> {
                setBaseState(ShifoState.THINKING)
                _mouthOpenFraction.value = 0f
            }
            hasError -> {
                setBaseState(ShifoState.ERROR)
                _mouthOpenFraction.value = 0f
            }
            else -> {
                setBaseState(ShifoState.IDLE)
                _mouthOpenFraction.value = 0f
            }
        }
    }
}

/**
 * Maps Onboarding slides to expressive Shifo reactions as specified:
 * - 0: Calories / Nutrition Analysis -> THINKING
 * - 1: Recipes discovery -> EXPLAINING_RECIPE (presenting)
 * - 2: Community -> HAPPY (friendly wave)
 * - 3: AI Chef Assistant -> GREETING (welcoming + gentle jump)
 */
fun shifoStateForOnboardingSlide(slideIndex: Int): ShifoState = when (slideIndex) {
    0 -> ShifoState.THINKING
    1 -> ShifoState.EXPLAINING_RECIPE
    2 -> ShifoState.HAPPY
    3 -> ShifoState.GREETING
    else -> ShifoState.IDLE
}

/**
 * Voice & button command actions supported inside Live Cooking Mode.
 */
enum class CookingVoiceCommand {
    NEXT_STEP,
    PREVIOUS_STEP,
    REPEAT_EXPLANATION,
    TIME_REMAINING,
    PAUSE_TIMER,
    RESUME_TIMER,
    UNKNOWN
}

fun parseCookingVoiceCommand(rawText: String): CookingVoiceCommand {
    val t = rawText.trim().lowercase()
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('؟', ' ')
        .replace('?', ' ')
    return when {
        t.isBlank() -> CookingVoiceCommand.UNKNOWN
        listOf("التالي", "بعده", "الخطوه التاليه", "كمل للخطوه", "next", "forward").any { it in t } ->
            CookingVoiceCommand.NEXT_STEP
        listOf("السابق", "ارجع", "اللي قبله", "الخطوه السابقه", "prev", "previous", "back").any { it in t } ->
            CookingVoiceCommand.PREVIOUS_STEP
        listOf("اعد الشرح", "اعيد الشرح", "كرر", "عيد", "اقرا مره ثانيه", "repeat", "again", "re-read").any { it in t } ->
            CookingVoiceCommand.REPEAT_EXPLANATION
        listOf("كم بقي", "الوقت المتبقي", "كم ضل", "قديش باقي", "كم فاضل", "time left", "how much time", "remaining").any { it in t } ->
            CookingVoiceCommand.TIME_REMAINING
        listOf("اوقف المؤقت", "وقف المؤقت", "ايقاف مؤقت", "توقف", "pause", "stop timer").any { it in t } ->
            CookingVoiceCommand.PAUSE_TIMER
        listOf("اكمل المؤقت", "شغل المؤقت", "استئناف", "resume", "start timer").any { it in t } ->
            CookingVoiceCommand.RESUME_TIMER
        else -> CookingVoiceCommand.UNKNOWN
    }
}
