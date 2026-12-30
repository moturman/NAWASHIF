package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ThemeMode

/**
 * Backward-compatible alias routed to the centralized IBM Plex Sans Arabic font family in `Type.kt`.
 */
val PrototypeCairoFontFamily: FontFamily = IBMPlexSansArabicFontFamily

/**
 * Exact CSS variable palette from nawashef-prototype.html.
 */
@Immutable
data class PrototypePalette(
    val isDarkGlass: Boolean,
    val bg1: Color,
    val bg2: Color,
    val ink: Color,
    val mut: Color,
    val ac: Color,
    val gr: Color,
    val card: Color,
    val bd: Color,
    val b1: Color,
    val b2: Color,
    val page: Color,
    val pt: Color
)

/** Official Nawashef 3.0 Dark Glass Palette */
val PrototypeDarkGlassPalette = PrototypePalette(
    isDarkGlass = true,
    bg1 = DeepNavy,
    bg2 = NavyBlue,
    ink = PureWhite,
    mut = SecondaryTextDark,
    ac = SkyBlue,
    gr = SuccessMint,
    card = DarkGlassSurface,
    bd = DarkGlassBorderTop.copy(alpha = 0.60f),
    b1 = PrimaryBlue,
    b2 = SkyBlue,
    page = DeepNavy,
    pt = PureWhite
)

/** Official Nawashef 3.0 Arctic Blue Daylight Palette */
val PrototypeFreshOrganicPalette = PrototypePalette(
    isDarkGlass = false,
    bg1 = AppBackgroundLight,
    bg2 = Color(0xFFE0EFF6),
    ink = DarkText,
    mut = SecondaryText,
    ac = PrimaryBlue,
    gr = SuccessGreen,
    card = ArcticSurfaceSoft,
    bd = ArcticBorder,
    b1 = NavyBlue,
    b2 = PrimaryBlue,
    page = AppBackgroundLight,
    pt = DarkText
)

/** Fixed illustration colors from nawashef-prototype.html */
object PrototypeIllustrationColors {
    val HeartPink = Color(0xFFFF5D7A)
    val LidTint = Color.White.copy(alpha = 0.18f)
    val PlateBaseLight = Color(0xFFEEF2F7)
    val PlateBaseRim = Color(0xFFC5D0DE)

    // Plate 1: سلطة دجاج
    val SaladC1 = Color(0xFFE5533D)
    val SaladC2 = Color(0xFF7AC043)
    val SaladC3 = Color(0xFFF2C14E)

    // Plate 2: مجدرة
    val MujadaraC1 = Color(0xFFFF9F43)
    val MujadaraC2 = Color(0xFFF2C14E)
    val MujadaraC3 = Color(0xFFE5533D)

    // Plate 3: طبق الشيف
    val ChefC1 = Color(0xFF7AC043)
    val ChefC2 = Color(0xFFE5533D)
    val ChefC3 = Color(0xFFFF9F43)

    // Shifo mascot SVG
    val ShifoBlue = Color(0xFF2A7BE4)
    val ShifoSnout = Color(0xFFF4F8FF)
    val ShifoDark = Color(0xFF0B1F3A)
    val ShifoHatWhite = Color(0xFFFFFFFF)
}

/**
 * Exact animated palette mirroring `transition: background .5s` in CSS.
 */
@Composable
fun rememberAnimatedPrototypePalette(
    themeMode: ThemeMode,
    reducedMotion: Boolean
): PrototypePalette {
    val isDark = LocalGlassColors.current.isDark
    val target = if (!isDark) {
        PrototypeFreshOrganicPalette
    } else {
        PrototypeDarkGlassPalette
    }
    val spec = tween<Color>(durationMillis = if (reducedMotion) 10 else PrototypeMotion.THEME_TRANSITION_MS)
    val bg1 by animateColorAsState(target.bg1, spec, label = "proto_bg1")
    val bg2 by animateColorAsState(target.bg2, spec, label = "proto_bg2")
    val ink by animateColorAsState(target.ink, spec, label = "proto_ink")
    val mut by animateColorAsState(target.mut, spec, label = "proto_mut")
    val ac by animateColorAsState(target.ac, spec, label = "proto_ac")
    val gr by animateColorAsState(target.gr, spec, label = "proto_gr")
    val card by animateColorAsState(target.card, spec, label = "proto_card")
    val bd by animateColorAsState(target.bd, spec, label = "proto_bd")
    val b1 by animateColorAsState(target.b1, spec, label = "proto_b1")
    val b2 by animateColorAsState(target.b2, spec, label = "proto_b2")
    val page by animateColorAsState(target.page, spec, label = "proto_page")
    val pt by animateColorAsState(target.pt, spec, label = "proto_pt")
    return PrototypePalette(
        isDarkGlass = target.isDarkGlass,
        bg1 = bg1,
        bg2 = bg2,
        ink = ink,
        mut = mut,
        ac = ac,
        gr = gr,
        card = card,
        bd = bd,
        b1 = b1,
        b2 = b2,
        page = page,
        pt = pt
    )
}

/**
 * Exact CSS timing, duration, delay, and cubic-bezier curves from nawashef-prototype.html.
 */
object PrototypeMotion {
    const val THEME_TRANSITION_MS = 500
    const val VIEW_FADE_MS = 500

    // Splash (2.3s target inside 2.0-2.5s window)
    const val SPLASH_HOLD_MS = 2300L
    const val FIRST_SLIDE_ACTIVATE_DELAY_MS = 320L
    const val GLOW_CYCLE_MS = 9000
    const val LOGO_POP_MS = 900
    const val WORDMARK_UP_MS = 700
    const val WORDMARK_DELAY_MS = 600L
    const val TAGLINE_UP_MS = 700
    const val TAGLINE_DELAY_MS = 850L

    // Onboarding pager
    const val SLIDE_MOVE_MS = 550
    const val TEXT_ENTER_MS = 600
    const val TEXT_H2_DELAY_MS = 200L
    const val TEXT_P_DELAY_MS = 320L
    const val DOT_WIDTH_MS = 450
    const val DOT_COLOR_MS = 300
    const val BUTTON_PRESS_MS = 150
    const val BUTTON_LABEL_FADE_MS = 160

    // Slide 1: Calories
    const val RING_DURATION_MS = 1400
    const val RING_DELAY_MS = 250L
    const val COUNTER_DURATION_MS = 1400
    const val BAR_DURATION_MS = 700
    const val BAR_BASE_DELAY_MS = 500L
    const val BAR_STAGGER_MS = 90L

    // Slide 2: Food cards
    const val CARD_TRANSFORM_MS = 800
    const val CARD_OPACITY_MS = 500
    const val CARD_BASE_DELAY_MS = 150L
    const val CARD_STAGGER_MS = 120L

    // Slide 3: Community
    const val BUBBLE_MS = 600
    const val BUBBLE_DELAY_MS = 100L
    const val AVATAR_MS = 600
    const val AVATAR_BASE_DELAY_MS = 350L
    const val AVATAR_STAGGER_MS = 150L
    const val HEART_CYCLE_MS = 2600
    const val HEART_SECOND_DELAY_MS = 1100

    // Slide 4: Shifo mascot
    const val MASCOT_BOB_MS = 2600
    const val MASCOT_BLINK_MS = 4000

    // Login
    const val LOGIN_CARD_MS = 800
    const val LOGIN_CARD_DELAY_MS = 150L
    const val LOGIN_LID_MS = 1000
    const val LOGIN_LID_DELAY_MS = 900L
    const val LOGIN_KEY_MS = 1000
    const val LOGIN_KEY_DELAY_MS = 1100L
    const val LOGIN_ROW_MS = 500
    const val LOGIN_ROW_BASE_DELAY_MS = 600L
    const val LOGIN_ROW_STAGGER_MS = 120L

    // Exact CubicBezierEasing curves from CSS
    val PopEasing: Easing = CubicBezierEasing(0.2f, 1.2f, 0.3f, 1f)
    val SlideEasing: Easing = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f)
    val DotEasing: Easing = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)
    val RingEasing: Easing = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)
    val BarEasing: Easing = CubicBezierEasing(0.3f, 1.3f, 0.5f, 1f)
    val FanEasing: Easing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.15f)
    val BubbleEasing: Easing = CubicBezierEasing(0.3f, 1.4f, 0.5f, 1f)
    val AvatarEasing: Easing = CubicBezierEasing(0.3f, 1.7f, 0.5f, 1f)
    val LidEasing: Easing = CubicBezierEasing(0.3f, 1f, 0.4f, 1f)
    val KeyEasing: Easing = CubicBezierEasing(0.3f, 1.4f, 0.5f, 1f)
    val CardUpEasing: Easing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)
    val EaseInOut: Easing = FastOutSlowInEasing
    val DefaultCssEase: Easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
    val EaseIn: Easing = CubicBezierEasing(0.42f, 0f, 1f, 1f)
    val EaseOutCubic: Easing = Easing { k -> 1f - (1f - k) * (1f - k) * (1f - k) }
    val LinearOutSlow: Easing = LinearOutSlowInEasing

    fun <T> cssTween(
        durationMs: Int,
        delayMs: Int = 0,
        easing: Easing = DefaultCssEase,
        reducedMotion: Boolean = false
    ): TweenSpec<T> = tween(
        durationMillis = if (reducedMotion) 10 else durationMs,
        delayMillis = if (reducedMotion) 0 else delayMs,
        easing = easing
    )
}

/**
 * Reference viewport metrics matching `.phone { width: min(100%, 340px); aspect-ratio: 9/17.5; }`.
 */
object PrototypeMetrics {
    const val REF_WIDTH_PX = 340f
    const val ASPECT_RATIO = 9f / 17.5f
    const val REF_HEIGHT_PX = REF_WIDTH_PX / ASPECT_RATIO // ~661.11f
    const val SWIPE_THRESHOLD_PX = 40f

    fun px(value: Float, scale: Float): Dp = (value * scale).dp
    fun fpx(value: Float, scale: Float): TextUnit = (value * scale).sp
}
