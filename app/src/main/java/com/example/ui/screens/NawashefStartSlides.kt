package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text as semanticsText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.NawashefSoundManager
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefDimensions
import com.example.ui.theme.NawashefPalette
import kotlinx.coroutines.delay

const val START_SLIDE_COUNT = 5

private data class StartSlideCopy(
    val titleAr: String,
    val subAr: String,
    val titleEn: String,
    val subEn: String
)

private val NawashefStartSlidesCopy = listOf(
    StartSlideCopy(
        titleAr = "Nawachif",
        subAr = "أكل صحي .. حياة أفضل",
        titleEn = "Nawachif",
        subEn = "Eat healthy, live better"
    ),
    StartSlideCopy(
        titleAr = "احسب سعراتك بذكاء",
        subAr = "صوّر وجبتك وتعرّف على قيمها",
        titleEn = "Know your calories",
        subEn = "Scan your meal and see its values"
    ),
    StartSlideCopy(
        titleAr = "وصفات شهية ومتنوعة",
        subAr = "شرقية وغربية، تناسب ذوقك وحساسياتك",
        titleEn = "Tasty, varied recipes",
        subEn = "Matched to your taste and allergies"
    ),
    StartSlideCopy(
        titleAr = "انضم لمجتمع نواشف",
        subAr = "شارك وصفاتك واحصل على إلهام يومي",
        titleEn = "Join the community",
        subEn = "Share recipes and get daily inspiration"
    ),
    StartSlideCopy(
        titleAr = "مساعدك الذكي شيفو",
        subAr = "حدّد هدفك وحساسياتك لتحصل على خطة تناسبك",
        titleEn = "Meet Shifo",
        subEn = "Your smart assistant for a plan made for you"
    )
)

/**
 * Connected 5-screen animated Start / Intro experience styled 100% with the
 * unified Nawashef Dark/Light Theme tokens & Alexandria typography.
 */
@Composable
fun NawashefStartExperience(
    currentSlide: Int,
    themeMode: ThemeMode,
    language: AppLanguage,
    onSelectSlide: (Int) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current
    val context = LocalContext.current
    val isArabic = language != AppLanguage.ENGLISH
    val layoutDirection = LocalLayoutDirection.current
    val safeIndex = currentSlide.coerceIn(0, START_SLIDE_COUNT - 1)
    val copy = NawashefStartSlidesCopy[safeIndex]

    var showLegalSheet by remember { mutableStateOf(false) }
    var dragDelta by remember { mutableFloatStateOf(0f) }
    var lastPlayedSlide by remember { mutableStateOf(safeIndex) }

    LaunchedEffect(safeIndex) {
        if (safeIndex != lastPlayedSlide) {
            lastPlayedSlide = safeIndex
            NawashefSoundManager.playSlideTransition(context)
        }
    }

    BackHandler(enabled = safeIndex > 0) {
        onSelectSlide(safeIndex - 1)
    }

    val ctaLabel = when (safeIndex) {
        0 -> if (isArabic) "اكتشف" else "Discover"
        START_SLIDE_COUNT - 1 -> if (isArabic) "لنبدأ" else "Let's start"
        else -> if (isArabic) "التالي" else "Next"
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glass.bgTop)
                .pointerInput(safeIndex, layoutDirection) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragDelta = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragDelta += dragAmount },
                        onDragEnd = {
                            val threshold = 64f
                            val isRtl = layoutDirection == LayoutDirection.Rtl
                            val forward = if (isRtl) dragDelta > threshold else dragDelta < -threshold
                            val backward = if (isRtl) dragDelta < -threshold else dragDelta > threshold
                            if (forward && safeIndex < START_SLIDE_COUNT - 1) {
                                onSelectSlide(safeIndex + 1)
                            } else if (backward && safeIndex > 0) {
                                onSelectSlide(safeIndex - 1)
                            }
                            dragDelta = 0f
                        }
                    )
                }
                .testTag("proto_onboarding_view")
        ) {
            StartAtmosphericBackdrop()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar: Skip on Start, Language & Theme toggles on End
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isLast = safeIndex == START_SLIDE_COUNT - 1
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .alpha(if (isLast) 0f else 1f)
                        .minimumInteractiveComponentSize()
                        .height(NawashefDimensions.ButtonMinHeight)
                        .startGlassSurface(glass = glass, shape = RoundedCornerShape(22.dp), elevation = 6.dp)
                        .clickable(enabled = !isLast) {
                            onFinish()
                        }
                        .padding(horizontal = 16.dp)
                        .testTag("start_skip_button")
                ) {
                    Text(
                        text = if (isArabic) "تخطي" else "Skip",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.5.sp),
                        color = glass.textPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(NawashefDimensions.ButtonMinHeight)
                            .startGlassSurface(glass = glass, shape = RoundedCornerShape(22.dp), elevation = 6.dp)
                            .clickable {
                                onLanguageChange(
                                    if (isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                                )
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("start_lang_toggle")
                    ) {
                        Text(
                            text = if (isArabic) "EN" else "AR",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = glass.textPrimary
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(NawashefDimensions.ButtonMinHeight)
                            .startGlassSurface(glass = glass, shape = CircleShape, elevation = 6.dp)
                            .clickable {
                                onThemeChange(if (glass.isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                            }
                            .testTag("start_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (glass.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isArabic) "تبديل الوضع الليلي والنهاري" else "Toggle theme mode",
                            tint = if (glass.isDark) glass.gold else glass.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Center visual stage
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val stageSize = minOf(maxWidth * 0.82f, maxHeight * 0.88f, 296.dp).coerceAtLeast(210.dp)
                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val dir = if (targetState > initialState) 1 else -1
                            val sign = if (layoutDirection == LayoutDirection.Rtl) -dir else dir
                            (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { sign * it / 2 } +
                                fadeIn(tween(380))) togetherWith
                                (slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { -sign * it / 3 } +
                                    fadeOut(tween(260)))
                        }
                    },
                    label = "start_stage_switch"
                ) { slideIdx ->
                    when (slideIdx) {
                        0 -> StartSlide0PlateStage(isArabic = isArabic, stageSize = stageSize)
                        1 -> StartSlide1CaloriesStage(isArabic = isArabic, stageSize = stageSize)
                        2 -> StartSlide2RecipesStage(isArabic = isArabic, stageSize = stageSize)
                        3 -> StartSlide3CommunityStage(isArabic = isArabic, stageSize = stageSize)
                        else -> StartSlide4ShifoStage(isArabic = isArabic, stageSize = stageSize)
                    }
                }
            }

            // Animated headline + subtitle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .padding(horizontal = 6.dp)
            ) {
                StartAnimatedHeadline(
                    text = if (isArabic) copy.titleAr else copy.titleEn,
                    slideKey = safeIndex,
                    color = glass.textPrimary
                )
                Text(
                    text = if (isArabic) copy.subAr else copy.subEn,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.5.sp,
                        lineHeight = 28.sp
                    ),
                    color = glass.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Animated pill page indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 10.dp)
            ) {
                repeat(START_SLIDE_COUNT) { idx ->
                    val isSelected = idx == safeIndex
                    val pillWidth by animateDpAsState(
                        targetValue = if (isSelected) 28.dp else 8.dp,
                        animationSpec = if (reducedMotion) tween(0) else spring(stiffness = 380f),
                        label = "dot_w_$idx"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectSlide(idx) }
                            .padding(vertical = 8.dp, horizontal = 2.dp)
                            .testTag("start_slide_dot_$idx")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isSelected) glass.accent else glass.accent.copy(alpha = 0.28f)
                                )
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Primary glowing shiny CTA button (#0F7699)
            StartShinyCtaButton(
                label = ctaLabel,
                onClick = {
                    if (safeIndex < START_SLIDE_COUNT - 1) {
                        onSelectSlide(safeIndex + 1)
                    } else {
                        onFinish()
                    }
                }
            )

            Spacer(Modifier.height(10.dp))

            // Footer: Privacy & Terms link + copyright
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showLegalSheet = true }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("start_privacy_button")
                ) {
                    Text(
                        text = if (isArabic) "الخصوصية والشروط" else "Privacy & Terms",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = glass.textSecondary
                    )
                }
                Text(
                    text = "© YANSON Technology Company",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.5.sp),
                    color = glass.textSecondary.copy(alpha = 0.78f)
                )
            }
        }
    }
    }

    if (showLegalSheet) {
        LegalAndPrivacyBottomSheet(
            isArabic = isArabic,
            onDismiss = { showLegalSheet = false }
        )
    }
}

@Composable
private fun StartAnimatedHeadline(
    text: String,
    slideKey: Int,
    color: Color
) {
    val reducedMotion = LocalReducedMotion.current
    val words = remember(text) { text.split(" ") }

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = text
                semanticsText = AnnotatedString(text)
            }
    ) {
        words.forEachIndexed { index, word ->
            val anim = remember(slideKey, index) { Animatable(if (reducedMotion) 1f else 0f) }
            LaunchedEffect(slideKey, index, reducedMotion) {
                if (reducedMotion) {
                    anim.snapTo(1f)
                } else {
                    delay(120L + index * 100L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f)
                    )
                }
            }
            Text(
                text = word,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 33.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = color,
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .graphicsLayer {
                        val p = anim.value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (20f * (1f - p)).dp.toPx()
                        val s = 0.88f + 0.12f * p
                        scaleX = s
                        scaleY = s
                    }
            )
        }
    }
}

@Composable
private fun StartShinyCtaButton(
    label: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current

    val shinePhaseState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(-1f) }
    } else {
        val inf = rememberInfiniteTransition(label = "cta_shine")
        inf.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.45f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shineX"
        )
    }

    val glowAlphaState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0.30f) }
    } else {
        val inf = rememberInfiniteTransition(label = "cta_glow")
        inf.animateFloat(
            initialValue = 0.24f,
            targetValue = 0.52f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow"
        )
    }

    val buttonBrush = remember(glass.isDark) {
        Brush.horizontalGradient(
            listOf(
                NawashefPalette.ButtonPrimary,
                if (glass.isDark) Color(0xFF145E80) else NawashefPalette.LightAccent
            )
        )
    }
    val ctaShape = RoundedCornerShape(NawashefDimensions.CtaCornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(NawashefDimensions.PrimaryCtaHeight)
            .shadow(
                elevation = 16.dp,
                shape = ctaShape,
                ambientColor = NawashefPalette.ButtonPrimary.copy(alpha = 0.36f),
                spotColor = glass.accent.copy(alpha = 0.36f)
            )
            .clip(ctaShape)
            .background(buttonBrush)
            .border(
                width = 1.dp,
                color = glass.accent.copy(alpha = if (glass.isDark) 0.55f else 0.35f),
                shape = ctaShape
            )
            .clickable(onClick = onClick)
            .testTag("start_slides_cta_button")
    ) {
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowAlpha = glowAlphaState.value
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            glass.accent.copy(alpha = (glowAlpha - 0.18f).coerceAtLeast(0f) * 0.35f),
                            Color.Transparent
                        )
                    )
                )
                val shinePhase = shinePhaseState.value
                if (shinePhase in 0f..1.35f) {
                    val stripWidth = size.width * 0.22f
                    val startX = shinePhase * size.width - stripWidth
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + stripWidth, size.height)
                        )
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            ),
            color = NawashefPalette.OnButtonPrimary
        )
    }
}

@Composable
private fun StartAtmosphericBackdrop() {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current

    val driftState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val inf = rememberInfiniteTransition(label = "bg_drift")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "drift"
        )
    }

    val particleRiseState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val inf = rememberInfiniteTransition(label = "bg_particles")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rise"
        )
    }

    val particleSeeds = remember {
        listOf(
            Triple(0.11f, 0.52f, 0.0f),
            Triple(0.28f, 0.62f, 0.22f),
            Triple(0.51f, 0.55f, 0.48f),
            Triple(0.74f, 0.64f, 0.14f),
            Triple(0.88f, 0.49f, 0.36f),
            Triple(0.41f, 0.47f, 0.72f)
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Radial ambient glow orbs strictly matched to theme tokens
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val drift = driftState.value
            val particleRise = particleRiseState.value
            val alphaMult = if (glass.isDark) 0.28f else 0.22f

            val c1 = Offset(-w * 0.08f + drift * 60f, h * 0.14f + drift * 40f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.accent.copy(alpha = alphaMult), Color.Transparent),
                    center = c1,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = c1
            )
            val c2 = Offset(w * 1.04f - drift * 48f, h * 0.44f + drift * 35f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NawashefPalette.ChartGreen.copy(alpha = alphaMult * 0.85f), Color.Transparent),
                    center = c2,
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = c2
            )
            val c3 = Offset(w * 0.28f + drift * 36f, h * 0.92f - drift * 28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NawashefPalette.ButtonPrimary.copy(alpha = alphaMult * 0.90f), Color.Transparent),
                    center = c3,
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = c3
            )

            // Subtle rising accent particles
            if (!reducedMotion) {
                val pRadius = 3.dp.toPx()
                val pTravel = 180.dp.toPx()
                particleSeeds.forEach { (fx, fy, phase) ->
                    val t = (particleRise + phase) % 1f
                    val a = kotlin.math.sin(t * Math.PI).toFloat().coerceIn(0f, 1f) * 0.60f
                    drawCircle(
                        color = glass.accent.copy(alpha = a),
                        radius = pRadius,
                        center = Offset(w * fx, h * fy - t * pTravel)
                    )
                }
            }
        }

        // Decorative side spheres & tilted glass panes (draw-phase only motion)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-32).dp, y = 150.dp)
                .graphicsLayer { translationY = (driftState.value * -14f).dp.toPx() }
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            glass.accent.copy(alpha = if (glass.isDark) 0.55f else 0.38f),
                            NawashefPalette.ButtonPrimary.copy(alpha = if (glass.isDark) 0.65f else 0.28f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 12.dp, y = 40.dp)
                .graphicsLayer { translationY = (driftState.value * 14f).dp.toPx() }
                .size(62.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            NawashefPalette.ChartGreen.copy(alpha = if (glass.isDark) 0.55f else 0.35f),
                            NawashefPalette.ButtonPrimary.copy(alpha = if (glass.isDark) 0.55f else 0.22f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-54).dp, y = 176.dp)
                .size(136.dp)
                .graphicsLayer {
                    val drift = driftState.value
                    translationY = (drift * -16f).dp.toPx()
                    rotationZ = 6f * drift
                }
                .startGlassSurface(glass = glass, shape = RoundedCornerShape(34.dp), elevation = 6.dp)
                .alpha(if (glass.isDark) 0.34f else 0.48f)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 40.dp, y = 24.dp)
                .size(112.dp)
                .graphicsLayer {
                    val drift = driftState.value
                    translationY = (drift * 14f).dp.toPx()
                    rotationZ = -6f * drift
                }
                .startGlassSurface(glass = glass, shape = RoundedCornerShape(28.dp), elevation = 6.dp)
                .alpha(if (glass.isDark) 0.32f else 0.46f)
        )
    }
}
