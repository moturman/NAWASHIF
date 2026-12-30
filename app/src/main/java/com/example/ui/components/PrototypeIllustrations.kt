package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.ThemeMode
import com.example.ui.theme.PrototypeCairoFontFamily
import com.example.ui.theme.PrototypeIllustrationColors
import com.example.ui.theme.PrototypeMetrics
import com.example.ui.theme.PrototypeMotion
import com.example.ui.theme.PrototypePalette
import kotlinx.coroutines.delay
import com.example.ui.components.shifo.ShifoRigCanvas
import com.example.ui.components.shifo.ShifoState
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt

/**
 * Full-screen edge-to-edge RTL container styled with Nawashef 3.0's official atmospheric palette
 * and safe-area handling. Hosts all prototype animations and illustrations natively without a
 * boxed phone frame or conflicting theme bar.
 */
@Composable
fun PrototypeViewportFrame(
    palette: PrototypePalette,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    showDebugReplay: Boolean = false,
    onReplay: (() -> Unit)? = null,
    content: @Composable BoxScope.(scale: Float) -> Unit
) {
    val layoutDirection = if (com.example.ui.theme.LocalIsArabic.current) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(color = palette.bg1)
                    withTransform({
                        scale(
                            scaleX = 1.25f,
                            scaleY = 0.72f * (size.height / size.width.coerceAtLeast(1f)),
                            pivot = Offset(size.width * 0.5f, 0f)
                        )
                    }) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(palette.bg2, palette.bg1),
                                center = Offset(size.width * 0.5f, 0f),
                                radius = size.width
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width
                        )
                    }
                }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                val maxW = maxWidth
                val maxH = maxHeight
                // Full width on phones; capped gracefully on wide tablets while avoiding vertical clipping
                val contentW = minOf(maxW, 460.dp)
                val scale = (minOf(contentW.value / PrototypeMetrics.REF_WIDTH_PX, maxH.value / PrototypeMetrics.REF_HEIGHT_PX))
                    .coerceIn(0.75f, 1.32f)

                Box(
                    modifier = Modifier
                        .width(contentW)
                        .fillMaxSize()
                ) {
                    content(scale)

                    if (showDebugReplay && onReplay != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                        ) {
                            PrototypeBarPill(
                                text = "إعادة التشغيل",
                                selected = false,
                                palette = palette,
                                testTag = "proto_replay_button",
                                onClick = onReplay
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Matches `.bar` from nawashef-prototype.html:
 * - `زجاجي داكن` (Dark Glass)
 * - `عضوي فاتح` (Fresh Organic)
 * - `إعادة التشغيل` (hidden from end users; visible only when `showDebugReplay = true`)
 */
@Composable
fun PrototypeThemeBar(
    palette: PrototypePalette,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    showDebugReplay: Boolean = false,
    onReplay: (() -> Unit)? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        PrototypeBarPill(
            text = "زجاجي داكن",
            selected = themeMode == ThemeMode.DARK,
            palette = palette,
            testTag = "proto_theme_dark_button",
            onClick = { onThemeChange(ThemeMode.DARK) }
        )
        PrototypeBarPill(
            text = "عضوي فاتح",
            selected = themeMode == ThemeMode.LIGHT,
            palette = palette,
            testTag = "proto_theme_fresh_button",
            onClick = { onThemeChange(ThemeMode.LIGHT) }
        )
        if (showDebugReplay && onReplay != null) {
            PrototypeBarPill(
                text = "إعادة التشغيل",
                selected = false,
                palette = palette,
                testTag = "proto_replay_button",
                onClick = onReplay
            )
        }
    }
}

@Composable
private fun PrototypeBarPill(
    text: String,
    selected: Boolean,
    palette: PrototypePalette,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) palette.pt else Color.Transparent,
        border = BorderStroke(1.dp, palette.bd),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = PrototypeCairoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (selected) palette.page else palette.pt
            ),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

/**
 * Matches `.glow` + `@keyframes kb { to { transform: scale(1.25) translateY(-20px) } }`.
 */
@Composable
fun PrototypeGlowBackground(
    palette: PrototypePalette,
    scale: Float,
    reducedMotion: Boolean
) {
    val transition = rememberInfiniteTransition(label = "splash_glow")
    val progress by if (reducedMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = PrototypeMotion.GLOW_CYCLE_MS,
                    easing = PrototypeMotion.EaseInOut
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "splash_glow_kb"
        )
    }

    val glowSize = PrototypeMetrics.px(440f, scale)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        // Primary pulsing Arctic aurora core
        Box(
            modifier = Modifier
                .requiredSize(glowSize)
                .graphicsLayer {
                    val s = 0.96f + 0.24f * progress
                    scaleX = s
                    scaleY = s
                    translationY = (-18f * scale * progress).dp.toPx()
                    alpha = if (palette.isDarkGlass) 0.26f else 0.16f
                }
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to palette.ac,
                                0.52f to palette.gr.copy(alpha = 0.35f),
                                1f to Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension / 2f
                        )
                    )
                }
        )
        // Secondary offset rim glow for cinematic depth
        Box(
            modifier = Modifier
                .requiredSize(PrototypeMetrics.px(320f, scale))
                .graphicsLayer {
                    val s = 1.15f - 0.16f * progress
                    scaleX = s
                    scaleY = s
                    translationX = (42f * scale * (progress - 0.5f)).dp.toPx()
                    translationY = (54f * scale).dp.toPx()
                    alpha = if (palette.isDarkGlass) 0.18f else 0.10f
                }
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to palette.b2,
                                0.6f to Color.Transparent,
                                1f to Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension / 2f
                        )
                    )
                }
        )
    }
}

/**
 * Official Nawashef logo emblem for the standalone Splash Screen.
 * Uses the real bundled asset `R.drawable.img_launcher_logo` (never a placeholder vector).
 */
@Composable
fun PrototypeSplashLogo(
    palette: PrototypePalette,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val outerSize = PrototypeMetrics.px(108f, scale)
    val innerSize = PrototypeMetrics.px(92f, scale)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(outerSize)
            .shadow(
                elevation = PrototypeMetrics.px(16f, scale),
                shape = CircleShape,
                ambientColor = palette.ac.copy(alpha = if (palette.isDarkGlass) 0.45f else 0.25f),
                spotColor = palette.ac.copy(alpha = if (palette.isDarkGlass) 0.45f else 0.25f)
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.ac.copy(alpha = if (palette.isDarkGlass) 0.36f else 0.26f),
                        palette.gr.copy(alpha = if (palette.isDarkGlass) 0.24f else 0.16f)
                    )
                )
            )
            .border(PrototypeMetrics.px(1.5f, scale), palette.bd, CircleShape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_launcher_logo),
            contentDescription = "شعار نواشف الرسمي",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
                .border(PrototypeMetrics.px(1f, scale), Color.White.copy(alpha = 0.28f), CircleShape)
        )
    }
}

/**
 * Slide 1 (a): Calories card `.gc`, ring `.rw`, counter `0 -> 750`, and 4 growing bars `.bars`.
 */
@Composable
fun PrototypeCaloriesIllustration(
    isActive: Boolean,
    palette: PrototypePalette,
    scale: Float,
    reducedMotion: Boolean
) {
    val ringProgress = remember { Animatable(if (reducedMotion && isActive) 1f else 0f) }
    val barProgress = remember { List(4) { Animatable(if (reducedMotion && isActive) 1f else 0f) } }
    var displayCalories by remember { mutableIntStateOf(if (reducedMotion && isActive) 750 else 0) }
    val counterProgress = remember { Animatable(if (reducedMotion && isActive) 1f else 0f) }

    LaunchedEffect(isActive, reducedMotion) {
        if (isActive) {
            if (reducedMotion) {
                ringProgress.snapTo(1f)
                counterProgress.snapTo(1f)
                displayCalories = 750
                barProgress.forEach { it.snapTo(1f) }
            } else {
                ringProgress.snapTo(0f)
                counterProgress.snapTo(0f)
                displayCalories = 0
                barProgress.forEach { it.snapTo(0f) }

                launch {
                    ringProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = PrototypeMotion.cssTween(
                            durationMs = PrototypeMotion.RING_DURATION_MS,
                            delayMs = PrototypeMotion.RING_DELAY_MS.toInt(),
                            easing = PrototypeMotion.RingEasing
                        )
                    )
                }
                launch {
                    counterProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = PrototypeMotion.COUNTER_DURATION_MS,
                            easing = PrototypeMotion.EaseOutCubic
                        )
                    ) {
                        displayCalories = (750f * value).roundToInt()
                    }
                    displayCalories = 750
                }
                barProgress.forEachIndexed { d, anim ->
                    launch {
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = PrototypeMotion.cssTween(
                                durationMs = PrototypeMotion.BAR_DURATION_MS,
                                delayMs = (PrototypeMotion.BAR_BASE_DELAY_MS + d * PrototypeMotion.BAR_STAGGER_MS).toInt(),
                                easing = PrototypeMotion.BarEasing
                            )
                        )
                    }
                }
            }
        } else {
            ringProgress.snapTo(0f)
            counterProgress.snapTo(0f)
            displayCalories = 0
            barProgress.forEach { it.snapTo(0f) }
        }
    }

    val barHeightsPx = listOf(30f, 52f, 40f, 70f)
    val cardW = PrototypeMetrics.px(176f, scale)

    // In RTL, CSS `right: calc(100% - 14px)` places `.bars` physically to the LEFT of `.gc` overlapping by 14px.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(contentAlignment = Alignment.Center) {
            // Card placed right; bars anchored left of card overlapping 14px
            Box(modifier = Modifier.width(cardW)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(PrototypeMetrics.px(5f, scale)),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(
                            x = PrototypeMetrics.px(-37f, scale), // 4*9 + 3*5 - 14 = 37px left
                            y = PrototypeMetrics.px(-28f, scale)
                        )
                        .height(PrototypeMetrics.px(80f, scale))
                ) {
                    barHeightsPx.forEachIndexed { idx, targetH ->
                        val h = PrototypeMetrics.px((targetH * barProgress[idx].value).coerceAtLeast(0f), scale)
                        Box(
                            modifier = Modifier
                                .width(PrototypeMetrics.px(9f, scale))
                                .height(h)
                                .clip(RoundedCornerShape(PrototypeMetrics.px(5f, scale)))
                                .background(palette.gr)
                        )
                    }
                }

                // Glass card `.gc`
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PrototypeMetrics.px(26f, scale)))
                        .background(palette.card)
                        .border(
                            PrototypeMetrics.px(1f, scale),
                            palette.bd,
                            RoundedCornerShape(PrototypeMetrics.px(26f, scale))
                        )
                        .padding(
                            top = PrototypeMetrics.px(18f, scale),
                            start = PrototypeMetrics.px(14f, scale),
                            end = PrototypeMetrics.px(14f, scale),
                            bottom = PrototypeMetrics.px(14f, scale)
                        )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val ringSize = PrototypeMetrics.px(124f, scale)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(ringSize)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val unit = size.width / 120f
                                val r = 48f * unit
                                val strokeW = 9f * unit
                                val topLeft = Offset(center.x - r, center.y - r)
                                val arcSize = Size(r * 2f, r * 2f)

                                drawArc(
                                    color = palette.bd,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW)
                                )
                                // dasharray: 302, dashoffset: 302 -> 84 => sweep fraction = (302 - 84)/302
                                val targetSweep = 360f * ((302f - 84f) / 302f)
                                val currentSweep = targetSweep * ringProgress.value
                                if (currentSweep > 0.5f) {
                                    drawArc(
                                        color = palette.ac,
                                        startAngle = -90f,
                                        sweepAngle = currentSweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                    )
                                }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = displayCalories.toString(),
                                        style = TextStyle(
                                            fontFamily = PrototypeCairoFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = PrototypeMetrics.fpx(30f, scale),
                                            lineHeight = PrototypeMetrics.fpx(30f, scale),
                                            color = palette.ink
                                        ),
                                        modifier = Modifier.testTag("proto_calories_counter")
                                    )
                                    Text(
                                        text = "سعرة حرارية",
                                        style = TextStyle(
                                            fontFamily = PrototypeCairoFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = PrototypeMetrics.fpx(11f, scale),
                                            color = palette.mut
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(PrototypeMetrics.px(10f, scale)))

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "بروتين 38غ • كارب 54غ",
                                style = TextStyle(
                                    fontFamily = PrototypeCairoFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = PrototypeMetrics.fpx(11f, scale),
                                    color = palette.mut
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class PrototypeFoodCardSpec(
    val label: String,
    val x: Float,
    val y: Float,
    val r: Float,
    val delayIdx: Int,
    val zIndex: Float,
    val c1: Color,
    val c2: Color,
    val c3: Color
)

/**
 * Slide 2 (b): Fanning food cards `.fan` with exact CSS radial-gradient ceramic plates `.pl`.
 */
@Composable
fun PrototypeFoodFanIllustration(
    isActive: Boolean,
    palette: PrototypePalette,
    scale: Float,
    reducedMotion: Boolean
) {
    val cards = remember {
        listOf(
            PrototypeFoodCardSpec(
                label = "سلطة دجاج",
                x = -62f, y = 8f, r = -12f, delayIdx = 0, zIndex = 0f,
                c1 = PrototypeIllustrationColors.SaladC1,
                c2 = PrototypeIllustrationColors.SaladC2,
                c3 = PrototypeIllustrationColors.SaladC3
            ),
            PrototypeFoodCardSpec(
                label = "مجدرة",
                x = 62f, y = 10f, r = 11f, delayIdx = 1, zIndex = 1f,
                c1 = PrototypeIllustrationColors.MujadaraC1,
                c2 = PrototypeIllustrationColors.MujadaraC2,
                c3 = PrototypeIllustrationColors.MujadaraC3
            ),
            PrototypeFoodCardSpec(
                label = "طبق الشيف",
                x = 0f, y = -6f, r = 0f, delayIdx = 2, zIndex = 2f,
                c1 = PrototypeIllustrationColors.ChefC1,
                c2 = PrototypeIllustrationColors.ChefC2,
                c3 = PrototypeIllustrationColors.ChefC3
            )
        )
    }

    val moveAnims = remember { List(3) { Animatable(if (reducedMotion && isActive) 1f else 0f) } }
    val alphaAnims = remember { List(3) { Animatable(if (reducedMotion && isActive) 1f else 0f) } }

    LaunchedEffect(isActive, reducedMotion) {
        if (isActive) {
            if (reducedMotion) {
                moveAnims.forEach { it.snapTo(1f) }
                alphaAnims.forEach { it.snapTo(1f) }
            } else {
                moveAnims.forEach { it.snapTo(0f) }
                alphaAnims.forEach { it.snapTo(0f) }
                cards.forEachIndexed { idx, spec ->
                    val delayMs = (PrototypeMotion.CARD_BASE_DELAY_MS + spec.delayIdx * PrototypeMotion.CARD_STAGGER_MS).toInt()
                    launch {
                        moveAnims[idx].animateTo(
                            targetValue = 1f,
                            animationSpec = PrototypeMotion.cssTween(
                                durationMs = PrototypeMotion.CARD_TRANSFORM_MS,
                                delayMs = delayMs,
                                easing = PrototypeMotion.FanEasing
                            )
                        )
                    }
                    launch {
                        alphaAnims[idx].animateTo(
                            targetValue = 1f,
                            animationSpec = PrototypeMotion.cssTween(
                                durationMs = PrototypeMotion.CARD_OPACITY_MS,
                                delayMs = delayMs
                            )
                        )
                    }
                }
            }
        } else {
            moveAnims.forEach { it.snapTo(0f) }
            alphaAnims.forEach { it.snapTo(0f) }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(
                width = PrototypeMetrics.px(250f, scale),
                height = PrototypeMetrics.px(210f, scale)
            )
        ) {
            cards.forEachIndexed { idx, spec ->
                val p = moveAnims[idx].value
                val a = alphaAnims[idx].value
                val curX = (spec.x * 3f) + (spec.x - spec.x * 3f) * p
                val curY = 30f + (spec.y - 30f) * p
                val curR = (spec.r * 3f) + (spec.r - spec.r * 3f) * p
                val curScale = 0.8f + (1f - 0.8f) * p

                Box(
                    modifier = Modifier
                        .zIndex(spec.zIndex)
                        .size(
                            width = PrototypeMetrics.px(112f, scale),
                            height = PrototypeMetrics.px(140f, scale)
                        )
                        .graphicsLayer {
                            translationX = (curX * scale).dp.toPx()
                            translationY = (curY * scale).dp.toPx()
                            rotationZ = curR
                            scaleX = curScale
                            scaleY = curScale
                            alpha = a
                        }
                        .clip(RoundedCornerShape(PrototypeMetrics.px(22f, scale)))
                        .background(palette.card)
                        .border(
                            PrototypeMetrics.px(1f, scale),
                            palette.bd,
                            RoundedCornerShape(PrototypeMetrics.px(22f, scale))
                        )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PrototypeMetrics.px(10f, scale), Alignment.CenterVertically),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Canvas(modifier = Modifier.size(PrototypeMetrics.px(78f, scale))) {
                            val unit = size.width / 78f
                            val radius = size.width / 2f
                            // Ceramic plate base: radial-gradient(circle, #eef2f7 0 62%, #c5d0de 63%)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to PrototypeIllustrationColors.PlateBaseLight,
                                        0.62f to PrototypeIllustrationColors.PlateBaseLight,
                                        0.63f to PrototypeIllustrationColors.PlateBaseRim,
                                        1f to PrototypeIllustrationColors.PlateBaseRim
                                    ),
                                    center = center,
                                    radius = radius
                                ),
                                radius = radius
                            )
                            // 3 exact food spots:
                            // (30%, 35%) r=9, (66%, 38%) r=11, (50%, 70%) r=12
                            drawCircle(
                                color = spec.c1,
                                radius = 9.5f * unit,
                                center = Offset(size.width * 0.30f, size.height * 0.35f)
                            )
                            drawCircle(
                                color = spec.c2,
                                radius = 11.5f * unit,
                                center = Offset(size.width * 0.66f, size.height * 0.38f)
                            )
                            drawCircle(
                                color = spec.c3,
                                radius = 12.5f * unit,
                                center = Offset(size.width * 0.50f, size.height * 0.70f)
                            )
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = spec.label,
                                style = TextStyle(
                                    fontFamily = PrototypeCairoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = PrototypeMetrics.fpx(11f, scale),
                                    color = palette.ink
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Slide 3 (c): Community bubble `.bb`, 3 popping avatars `.av`, and 2 looping floating hearts `.ht`.
 */
@Composable
fun PrototypeCommunityIllustration(
    isActive: Boolean,
    palette: PrototypePalette,
    scale: Float,
    reducedMotion: Boolean
) {
    val bubbleMove = remember { Animatable(if (reducedMotion && isActive) 1f else 0f) }
    val bubbleAlpha = remember { Animatable(if (reducedMotion && isActive) 1f else 0f) }
    val avAnims = remember { List(3) { Animatable(if (reducedMotion && isActive) 1f else 0f) } }

    LaunchedEffect(isActive, reducedMotion) {
        if (isActive) {
            if (reducedMotion) {
                bubbleMove.snapTo(1f)
                bubbleAlpha.snapTo(1f)
                avAnims.forEach { it.snapTo(1f) }
            } else {
                bubbleMove.snapTo(0f)
                bubbleAlpha.snapTo(0f)
                avAnims.forEach { it.snapTo(0f) }

                launch {
                    bubbleMove.animateTo(
                        1f,
                        PrototypeMotion.cssTween(
                            durationMs = PrototypeMotion.BUBBLE_MS,
                            delayMs = PrototypeMotion.BUBBLE_DELAY_MS.toInt(),
                            easing = PrototypeMotion.BubbleEasing
                        )
                    )
                }
                launch {
                    bubbleAlpha.animateTo(
                        1f,
                        PrototypeMotion.cssTween(
                            durationMs = PrototypeMotion.BUBBLE_MS,
                            delayMs = PrototypeMotion.BUBBLE_DELAY_MS.toInt(),
                            easing = PrototypeMotion.BubbleEasing
                        )
                    )
                }
                avAnims.forEachIndexed { d, anim ->
                    launch {
                        anim.animateTo(
                            1f,
                            PrototypeMotion.cssTween(
                                durationMs = PrototypeMotion.AVATAR_MS,
                                delayMs = (PrototypeMotion.AVATAR_BASE_DELAY_MS + d * PrototypeMotion.AVATAR_STAGGER_MS).toInt(),
                                easing = PrototypeMotion.AvatarEasing
                            )
                        )
                    }
                }
            }
        } else {
            bubbleMove.snapTo(0f)
            bubbleAlpha.snapTo(0f)
            avAnims.forEach { it.snapTo(0f) }
        }
    }

    val userPath = remember {
        PathParser().parsePathString("M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7z").toPath()
    }

    val heartTransition = rememberInfiniteTransition(label = "community_hearts")
    val heart1T = if (isActive && !reducedMotion) {
        heartTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(PrototypeMotion.HEART_CYCLE_MS, easing = PrototypeMotion.EaseIn),
                repeatMode = RepeatMode.Restart
            ),
            label = "heart_1"
        ).value
    } else 0f

    val heart2T = if (isActive && !reducedMotion) {
        heartTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(PrototypeMotion.HEART_CYCLE_MS, easing = PrototypeMotion.EaseIn),
                repeatMode = RepeatMode.Restart,
                initialStartOffset = androidx.compose.animation.core.StartOffset(PrototypeMotion.HEART_SECOND_DELAY_MS)
            ),
            label = "heart_2"
        ).value
    } else 0f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier.size(
                width = PrototypeMetrics.px(250f, scale),
                height = PrototypeMetrics.px(200f, scale)
            )
        ) {
            // Centered bubble `.bb` 150x74
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(
                        width = PrototypeMetrics.px(150f, scale),
                        height = PrototypeMetrics.px(74f, scale)
                    )
                    .graphicsLayer {
                        val s = 0.7f + 0.3f * bubbleMove.value
                        scaleX = s
                        scaleY = s
                        alpha = bubbleAlpha.value
                    }
                    .clip(RoundedCornerShape(PrototypeMetrics.px(20f, scale)))
                    .background(palette.card)
                    .border(
                        PrototypeMetrics.px(1f, scale),
                        palette.bd,
                        RoundedCornerShape(PrototypeMetrics.px(20f, scale))
                    )
                    .padding(PrototypeMetrics.px(16f, scale))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(PrototypeMetrics.px(9f, scale))) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PrototypeMetrics.px(8f, scale))
                            .clip(RoundedCornerShape(PrototypeMetrics.px(4f, scale)))
                            .background(palette.bd)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(PrototypeMetrics.px(8f, scale))
                            .clip(RoundedCornerShape(PrototypeMetrics.px(4f, scale)))
                            .background(palette.bd)
                    )
                }
            }

            // 3 avatars `.av`: (left:10, top:10), (right:6, top:34), (left:52, bottom:0)
            val avatarSize = PrototypeMetrics.px(58f, scale)
            val avatarIconSize = PrototypeMetrics.px(30f, scale)
            val positions = listOf(
                Alignment.TopStart to Pair(10f, 10f),
                Alignment.TopEnd to Pair(-6f, 34f),
                Alignment.BottomStart to Pair(52f, 0f)
            )
            positions.forEachIndexed { d, (align, xy) ->
                val s = avAnims[d].value
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(align)
                        .offset(
                            x = PrototypeMetrics.px(xy.first, scale),
                            y = PrototypeMetrics.px(xy.second, scale)
                        )
                        .size(avatarSize)
                        .graphicsLayer {
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(palette.b2, palette.gr),
                                start = Offset.Zero,
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.size(avatarIconSize)) {
                        val sx = size.width / 24f
                        val sy = size.height / 24f
                        scale(sx, sy, Offset.Zero) {
                            drawCircle(Color.White, radius = 4f, center = Offset(12f, 8f))
                            drawPath(userPath, Color.White)
                        }
                    }
                }
            }

            // 2 floating hearts: (left:84, top:62), (right:60, top:70, delay 1.1s)
            PrototypeFloatingHeart(
                t = heart1T,
                visible = isActive && !reducedMotion,
                scale = scale,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = PrototypeMetrics.px(84f, scale), y = PrototypeMetrics.px(62f, scale))
            )
            PrototypeFloatingHeart(
                t = heart2T,
                visible = isActive && !reducedMotion,
                scale = scale,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = PrototypeMetrics.px(-60f, scale), y = PrototypeMetrics.px(70f, scale))
            )
        }
    }
}

@Composable
private fun PrototypeFloatingHeart(
    t: Float,
    visible: Boolean,
    scale: Float,
    modifier: Modifier = Modifier
) {
    // @keyframes fl { 0%{ty:0,s:.6,o:0} 15%{o:1} 100%{ty:-70,s:1.15,o:0} }
    val alpha = if (!visible) 0f else if (t < 0.15f) t / 0.15f else (1f - (t - 0.15f) / 0.85f).coerceIn(0f, 1f)
    val s = 0.6f + (1.15f - 0.6f) * t
    val ty = -70f * scale * t

    Text(
        text = "♥",
        style = TextStyle(
            fontSize = PrototypeMetrics.fpx(18f, scale),
            color = PrototypeIllustrationColors.HeartPink
        ),
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            scaleX = s
            scaleY = s
            translationY = ty.dp.toPx()
        }
    )
}

/**
 * Slide 4 (d): Exact vector port of Shifo mascot SVG (`viewBox="0 0 200 200"`),
 * bobbing `2.6s` (`-7px`), blinking eyes `4s` (`92%->95%->100%`), plus `.chip` `"حدد هدفك وحساسياتك"`.
 */
@Composable
fun PrototypeShifoMascotIllustration(
    palette: PrototypePalette,
    scale: Float,
    reducedMotion: Boolean
) {
    val jumpNonce = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val rigState = remember { androidx.compose.runtime.mutableStateOf(ShifoState.GREETING) }
    val eyeOverride = remember { androidx.compose.runtime.mutableStateOf<com.example.ui.components.shifo.ShifoEyeStyle?>(null) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            kotlinx.coroutines.delay(900L)
            jumpNonce.intValue += 1
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { contentDescription = "شخصية المساعد الذكي شيفو" }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(PrototypeMetrics.px(192f, scale))
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.ac.copy(alpha = if (palette.isDarkGlass) 0.30f else 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                }
        ) {
            ShifoRigCanvas(
                state = rigState.value,
                size = PrototypeMetrics.px(184f, scale),
                eyeStyleOverride = eyeOverride.value,
                jumpNonce = jumpNonce.intValue,
                showAura = false,
                onTapHead = {
                    rigState.value = ShifoState.HAPPY
                    eyeOverride.value = com.example.ui.components.shifo.ShifoEyeStyle.WINK_RIGHT
                    jumpNonce.intValue += 1
                },
                onTapTail = {
                    rigState.value = ShifoState.SUCCESS
                    eyeOverride.value = com.example.ui.components.shifo.ShifoEyeStyle.HAPPY_ARC
                    jumpNonce.intValue += 1
                }
            )
        }

        Spacer(Modifier.height(PrototypeMetrics.px(8f, scale)))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(PrototypeMetrics.px(16f, scale)))
                .background(palette.card)
                .border(
                    PrototypeMetrics.px(1f, scale),
                    palette.bd,
                    RoundedCornerShape(PrototypeMetrics.px(16f, scale))
                )
                .padding(
                    horizontal = PrototypeMetrics.px(14f, scale),
                    vertical = PrototypeMetrics.px(7f, scale)
                )
        ) {
            Text(
                text = "حدد هدفك وحساسياتك",
                style = TextStyle(
                    fontFamily = PrototypeCairoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = PrototypeMetrics.fpx(12f, scale),
                    color = palette.ink
                )
            )
        }
    }
}

/**
 * Login screen `.dome` (`104x116px`) with exact SVG leaf, rotating key (`-70° -> 0°`),
 * and lifting glass dome lid (`translateY(-26px) rotate(-8deg) alpha 0.35`).
 */
@Composable
fun PrototypeLoginDomeGraphic(
    palette: PrototypePalette,
    scale: Float,
    lidProgress: Float,
    keyProgress: Float,
    contentDescription: String
) {
    val domeShape = RoundedCornerShape(
        topStart = PrototypeMetrics.px(52f, scale),
        topEnd = PrototypeMetrics.px(52f, scale),
        bottomStart = PrototypeMetrics.px(12f, scale),
        bottomEnd = PrototypeMetrics.px(12f, scale)
    )
    val leafPath = remember {
        PathParser().parsePathString("M5 19C5 9 11 4 20 4c0 9-5 15-15 15z").toPath()
    }
    val keyStemPath = remember {
        PathParser().parsePathString("M11 12h10M18 12v3M21 12v2").toPath()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .size(
                    width = PrototypeMetrics.px(104f, scale),
                    height = PrototypeMetrics.px(116f, scale)
                )
                .semantics { this.contentDescription = contentDescription }
        ) {
            // Dome container
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(domeShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.card, Color.Transparent),
                            start = Offset(0f, 0f),
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                        )
                    )
                    .border(PrototypeMetrics.px(1.5f, scale), palette.bd, domeShape)
            ) {
                // Leaf SVG (46px)
                Canvas(modifier = Modifier.size(PrototypeMetrics.px(46f, scale))) {
                    val sx = size.width / 24f
                    val sy = size.height / 24f
                    scale(sx, sy, Offset.Zero) {
                        drawPath(leafPath, color = palette.gr)
                    }
                }

                // Key SVG (34px at bottom:12, right:14)
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(
                            x = PrototypeMetrics.px(-14f, scale),
                            y = PrototypeMetrics.px(-12f, scale)
                        )
                        .size(PrototypeMetrics.px(34f, scale))
                        .graphicsLayer {
                            transformOrigin = TransformOrigin.Center
                            rotationZ = -70f + 70f * keyProgress
                        }
                ) {
                    val sx = size.width / 24f
                    val sy = size.height / 24f
                    scale(sx, sy, Offset.Zero) {
                        drawCircle(
                            color = palette.ink,
                            radius = 4f,
                            center = Offset(7f, 12f),
                            style = Stroke(width = 2f, cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = keyStemPath,
                            color = palette.ink,
                            style = Stroke(width = 2f, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Glass Lid `.lid` (`inset: -2px`, bg rgba(255,255,255,0.18), animates to ty=-26, rot=-8, alpha=0.35)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(
                        width = PrototypeMetrics.px(108f, scale),
                        height = PrototypeMetrics.px(120f, scale)
                    )
                    .graphicsLayer {
                        translationY = (-26f * scale * lidProgress).dp.toPx()
                        rotationZ = -8f * lidProgress
                        alpha = 1f - 0.65f * lidProgress
                    }
                    .clip(domeShape)
                    .background(PrototypeIllustrationColors.LidTint)
                    .border(PrototypeMetrics.px(1f, scale), palette.bd, domeShape)
            )
        }
    }
}
