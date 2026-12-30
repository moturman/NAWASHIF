package com.example.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Nawashef 3.0 Cinematic Motion Engine.
 * Uses critically damped spring physics (no exaggerated bounce), subtle 3D depth layering,
 * liquid morphing, and GPU-friendly scroll-driven parallax. Respects [LocalReducedMotion] everywhere.
 */
object NawashefMotion {
    // Legacy aliases preserved for existing callers
    const val SCREEN_TRANSITION_MS = 380
    const val CARD_ENTRANCE_MS = 360
    const val BUTTON_FEEDBACK_MS = 180
    const val PROGRESS_ANIMATION_MS = 900
    const val STAGGER_STEP_MS = 45L
    const val MAX_STAGGER_INDEX = 4

    // Cinematic timing targets
    const val MICRO_MS = 160
    const val BUTTON_MS = 200
    const val NAV_MS = 380
    const val SHARED_ELEMENT_MS = 450
    const val CINEMATIC_IMAGE_MS = 750

    /** Refined deceleration curve mimicking natural camera settle. */
    val CinematicEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** Critically damped spring for smooth, natural, non-bouncy UI physics. */
    fun <T> calmSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)

    /** Fluid morphing spring for shape transforms, nav indicators, and selected pills. */
    fun <T> liquidMorphSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium)

    /** Crisp tactile spring for reaction icons (like/heart/bookmark). */
    fun <T> reactionSpringSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium)

    /** Snappy tactile response for buttons, chips, and micro-interactions. */
    fun <T> buttonFeedbackSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else tween(BUTTON_MS, easing = CinematicEaseOut)

    /** Smooth calm progress easing for nutrition rings, charts, and macro indicators. */
    fun <T> progressSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else tween(PROGRESS_ANIMATION_MS, easing = CinematicEaseOut)

    /** Controlled cinematic settle for large hero and recipe photography. */
    fun <T> cinematicImageSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else tween(CINEMATIC_IMAGE_MS, easing = CinematicEaseOut)

    /** Smooth continuity transition spec for shared recipe imagery and card reveals. */
    fun <T> sharedElementSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0)
        else tween(SHARED_ELEMENT_MS, easing = CinematicEaseOut)

    fun <T> cardSpringSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> = calmSpring(reducedMotion)

    /** Fluid depth-and-layer screen entrance (subtle scale + directional glide + soft fade). */
    fun liquidScreenEnter(reducedMotion: Boolean, slideFromEnd: Boolean = true): EnterTransition {
        if (reducedMotion) return EnterTransition.None
        val offsetSign = if (slideFromEnd) 1 else -1
        return fadeIn(tween(NAV_MS, easing = CinematicEaseOut)) +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(NAV_MS, easing = CinematicEaseOut)
            ) +
            slideInHorizontally(
                animationSpec = tween(NAV_MS, easing = CinematicEaseOut),
                initialOffsetX = { fullWidth -> (fullWidth * 0.045f * offsetSign).toInt() }
            )
    }

    /** Fluid depth-and-layer screen exit. */
    fun liquidScreenExit(reducedMotion: Boolean, slideToStart: Boolean = true): ExitTransition {
        if (reducedMotion) return ExitTransition.None
        val offsetSign = if (slideToStart) -1 else 1
        val exitMs = (NAV_MS * 0.68f).toInt()
        return fadeOut(tween(exitMs, easing = FastOutSlowInEasing)) +
            scaleOut(
                targetScale = 0.99f,
                animationSpec = tween(exitMs, easing = FastOutSlowInEasing)
            ) +
            slideOutHorizontally(
                animationSpec = tween(exitMs, easing = FastOutSlowInEasing),
                targetOffsetX = { fullWidth -> (fullWidth * 0.03f * offsetSign).toInt() }
            )
    }
}

/**
 * GPU-only scroll-driven cinematic parallax for hero imagery and featured layers.
 * Reads [scrollOffsetPx] inside the draw/layer phase to avoid triggering recompositions.
 */
fun Modifier.scrollParallax(
    scrollOffsetPx: () -> Float,
    factor: Float = 0.35f,
    maxShiftPx: Float = 90f,
    enableSubtleScale: Boolean = true
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this
    graphicsLayer {
        val raw = scrollOffsetPx()
        val clamped = (raw * factor).coerceIn(-maxShiftPx, maxShiftPx)
        translationY = clamped
        if (enableSubtleScale) {
            val scale = (1f + (raw.coerceIn(0f, 500f) / 500f) * 0.06f).coerceIn(1f, 1.06f)
            scaleX = scale
            scaleY = scale
        }
    }
}

/**
 * Cinematic camera zoom-settle reveal for featured and recipe food photography.
 * Gently settles from [initialScale] -> 1f with soft opacity lift using GPU transforms.
 */
fun Modifier.cinematicImageReveal(
    key: Any? = Unit,
    initialScale: Float = 1.06f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this

    val settleAnim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        settleAnim.snapTo(0f)
        settleAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(NawashefMotion.CINEMATIC_IMAGE_MS, easing = NawashefMotion.CinematicEaseOut)
        )
    }

    graphicsLayer {
        val p = settleAnim.value
        val s = initialScale - (initialScale - 1f) * p
        scaleX = s
        scaleY = s
        alpha = (0.35f + 0.65f * p).coerceIn(0f, 1f)
    }
}

/**
 * Subtle 3D camera depth transform for HorizontalPager slides (Liquid Swipe feel).
 * Operates exclusively in the graphicsLayer phase with zero layout passes.
 */
fun Modifier.liquidPagerDepth(
    pageOffset: Float,
    maxRotationDeg: Float = 2.6f,
    minScale: Float = 0.94f,
    minAlpha: Float = 0.68f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this
    graphicsLayer {
        val absOffset = abs(pageOffset).coerceIn(0f, 1f)
        val scale = minScale + (1f - minScale) * (1f - absOffset)
        scaleX = scale
        scaleY = scale
        alpha = minAlpha + (1f - minAlpha) * (1f - absOffset)
        rotationY = -pageOffset.coerceIn(-1f, 1f) * maxRotationDeg
        cameraDistance = 14f * density
    }
}

/**
 * Natural non-bouncy spring expansion for recipe cards, nutrition breakdowns, and sections.
 */
fun Modifier.cinematicCardExpand(): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) this
    else animateContentSize(
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
    )
}

/**
 * Subtle calm entrance for primary content blocks (fade + micro vertical settle).
 * Automatically bypassed when [LocalReducedMotion] is enabled.
 */
fun Modifier.nawashefStaggeredEntrance(
    index: Int,
    key: Any? = Unit,
    riseDp: Float = 10f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this

    val alphaAnim = remember(key) { Animatable(0f) }
    val progressAnim = remember(key) { Animatable(0f) }

    LaunchedEffect(key) {
        val clamped = index.coerceIn(0, NawashefMotion.MAX_STAGGER_INDEX)
        if (clamped > 0) delay(clamped * NawashefMotion.STAGGER_STEP_MS)
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(NawashefMotion.CARD_ENTRANCE_MS, easing = NawashefMotion.CinematicEaseOut)
            )
        }
        launch {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    graphicsLayer {
        val p = progressAnim.value
        alpha = alphaAnim.value
        val s = 0.985f + (0.015f * p)
        scaleX = s
        scaleY = s
        translationY = (1f - p) * riseDp * density
    }
}
