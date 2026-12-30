package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for Nawashef Splash, Onboarding Pager, and Login
 * spacing, corner radius, duration, easing, and spring physics tokens.
 * Tweak values here to tune the feel of the entire pre-entry flow.
 */
object OnboardingMotionTokens {

    /** Strict 8.dp layout spacing grid. */
    object Spacing {
        val xs = 8.dp
        val sm = 16.dp
        val md = 24.dp
        val lg = 32.dp
        val xl = 40.dp
    }

    /** Unified corner radius tokens (12 / 20 / 28). */
    object Radii {
        val small = 12.dp
        val medium = 20.dp
        val large = 28.dp
    }

    /** Fixed durations (200–450ms for transitions; ambient loops longer). */
    object Durations {
        const val SPLASH_LOGO_MS = 380
        const val SPLASH_WORDMARK_MS = 340
        const val SPLASH_WORDMARK_DELAY_MS = 180L
        const val SPLASH_KEN_BURNS_MS = 6500

        const val BG_HUE_SHIFT_MS = 420
        const val TEXT_ENTER_MS = 320
        const val TEXT_STAGGER_MS = 80L

        const val CALORIE_COUNTER_MS = 420
        const val CALORIE_RING_MS = 450
        const val BAR_GROW_MS = 320
        const val BAR_STAGGER_MS = 60L

        const val CARD_FAN_MS = 420
        const val HEART_FLOAT_LOOP_MS = 2800
        const val MASCOT_BOB_LOOP_MS = 2400

        const val BUTTON_PRESS_MS = 160
        const val BUTTON_LABEL_CROSSFADE_MS = 220

        const val LOGIN_CARD_ENTER_MS = 380
        const val LOGIN_KEY_ROTATE_MS = 420
        const val LOGIN_LID_OPEN_MS = 420
        const val LOGIN_ROW_ENTER_MS = 280
        const val LOGIN_ROW_STAGGER_MS = 75L
    }

    /** Shared easing curves. */
    object Easings {
        val Standard = FastOutSlowInEasing
        val Emphasized = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    }

    /** Parallax factor relative to page offset (~0.6x as specified). */
    const val ILLUSTRATION_PARALLAX_FACTOR = 0.6f

    /** Illustration vertical share of screen height (~42%). */
    const val ILLUSTRATION_HEIGHT_FRACTION = 0.42f

    /** Tactile button press scale target. */
    const val BUTTON_PRESSED_SCALE = 0.97f

    /** Spring for active indicator pill morphing. */
    fun <T> pillSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)

    /** Spring for community avatar pop-in. */
    fun <T> avatarPopSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium)

    /** Calm non-bouncy settle spring for fanned recipe cards and UI panels. */
    fun <T> settleSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)

    /** Standard tween matching 200–450ms motion rules. */
    fun <T> standardTween(
        durationMs: Int,
        reducedMotion: Boolean,
        delayMs: Int = 0
    ): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else tween(
            durationMillis = durationMs,
            delayMillis = delayMs,
            easing = Easings.Standard
        )
}
