package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.BundledAsyncImage
import com.example.ui.components.shifo.ShifoRigCanvas
import com.example.ui.components.shifo.ShifoState
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefGlassColors
import com.example.ui.theme.NawashefPalette
import kotlinx.coroutines.delay

/**
 * Shared frosted glass surface styled strictly from the unified Nawashef theme palette.
 */
internal fun Modifier.startGlassSurface(
    glass: NawashefGlassColors,
    shape: Shape,
    elevation: Dp = 14.dp
): Modifier {
    val bgBrush = if (glass.isDark) {
        Brush.linearGradient(
            listOf(
                glass.card.copy(alpha = 0.86f),
                glass.card.copy(alpha = 0.56f),
                glass.bgTop.copy(alpha = 0.62f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                glass.card.copy(alpha = 0.96f),
                glass.card.copy(alpha = 0.82f),
                glass.accentSoft.copy(alpha = 0.62f)
            )
        )
    }
    val shadowColor = if (glass.isDark) {
        Color.Black.copy(alpha = 0.40f)
    } else {
        NawashefPalette.LightTextPrimary.copy(alpha = 0.14f)
    }
    return this
        .shadow(elevation = elevation, shape = shape, ambientColor = shadowColor, spotColor = shadowColor)
        .clip(shape)
        .background(bgBrush)
        .border(width = 1.dp, color = glass.border.copy(alpha = if (glass.isDark) 0.78f else 0.92f), shape = shape)
}

@Composable
internal fun StartFloatingBadge(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    entranceDelayMs: Long,
    bobDelayMs: Int,
    slideKey: Int,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current
    val popAnim = remember(slideKey) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(slideKey, reducedMotion) {
        if (reducedMotion) {
            popAnim.snapTo(1f)
        } else {
            delay(entranceDelayMs)
            popAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    val bobOffsetState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "badge_bob_$label")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = -8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, delayMillis = bobDelayMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bobY"
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .graphicsLayer {
                val p = popAnim.value
                alpha = p.coerceIn(0f, 1f)
                scaleX = 0.8f + 0.2f * p
                scaleY = 0.8f + 0.2f * p
                translationY = bobOffsetState.value
            }
            .startGlassSurface(glass = glass, shape = RoundedCornerShape(18.dp), elevation = 10.dp)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = glass.textPrimary
        )
    }
}

@Composable
internal fun StartSlide0PlateStage(
    isArabic: Boolean,
    stageSize: Dp
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current
    val haloSpinState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "plate_halo").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin"
        )
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(stageSize)) {
        Canvas(modifier = Modifier.size(stageSize * 0.90f)) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        glass.accent.copy(alpha = 0.72f),
                        NawashefPalette.ChartGreen.copy(alpha = 0.55f),
                        Color.Transparent,
                        glass.accent.copy(alpha = 0.72f)
                    )
                ),
                startAngle = haloSpinState.value,
                sweepAngle = 290f,
                useCenter = false,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(stageSize * 0.74f)
                .startGlassSurface(glass = glass, shape = CircleShape, elevation = 18.dp)
                .padding(8.dp)
        ) {
            BundledAsyncImage(
                resId = R.drawable.img_hero_meal,
                contentDescription = if (isArabic) "طبق نواشف الصحي" else "Nawashef healthy bowl",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }

        StartFloatingBadge(
            label = if (isArabic) "متوازن" else "Balanced",
            icon = Icons.Rounded.Eco,
            iconTint = NawashefPalette.ChartGreen,
            entranceDelayMs = 180L,
            bobDelayMs = 0,
            slideKey = 0,
            modifier = Modifier.align(Alignment.TopStart).offset(x = 6.dp, y = 16.dp)
        )
        StartFloatingBadge(
            label = if (isArabic) "بروتين عالي" else "High Protein",
            icon = Icons.Rounded.Star,
            iconTint = glass.gold,
            entranceDelayMs = 300L,
            bobDelayMs = 450,
            slideKey = 0,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-16).dp)
        )
    }
}

@Composable
internal fun StartSlide1CaloriesStage(
    isArabic: Boolean,
    stageSize: Dp
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current
    val scanLineState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0.5f) }
    } else {
        rememberInfiniteTransition(label = "scan_line").animateFloat(
            initialValue = 0.14f,
            targetValue = 0.86f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lineY"
        )
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(stageSize)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(stageSize * 0.72f)
                .startGlassSurface(glass = glass, shape = CircleShape, elevation = 18.dp)
                .padding(8.dp)
        ) {
            BundledAsyncImage(
                resId = R.drawable.img_slide_scanner,
                contentDescription = if (isArabic) "الماسح الذكي للوجبات" else "Smart meal scanner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
            Canvas(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                val y = size.height * scanLineState.value
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, glass.accent, Color.Transparent)
                    ),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }

        StartFloatingBadge(
            label = if (isArabic) "٤٢٠ سعرة" else "420 kcal",
            icon = Icons.Rounded.LocalFireDepartment,
            iconTint = glass.gold,
            entranceDelayMs = 150L,
            bobDelayMs = 100,
            slideKey = 1,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 20.dp)
        )
        StartFloatingBadge(
            label = if (isArabic) "صوّر وجبتك" else "Scan Meal",
            icon = Icons.Rounded.CameraAlt,
            iconTint = glass.accent,
            entranceDelayMs = 280L,
            bobDelayMs = 500,
            slideKey = 1,
            modifier = Modifier.align(Alignment.BottomStart).offset(x = 6.dp, y = (-16).dp)
        )
    }
}

@Composable
internal fun StartSlide2RecipesStage(
    isArabic: Boolean,
    stageSize: Dp
) {
    val glass = LocalGlassColors.current
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(stageSize)) {
        Box(
            modifier = Modifier
                .size(stageSize * 0.56f)
                .offset(x = (-42).dp, y = 12.dp)
                .graphicsLayer { rotationZ = -9f }
                .startGlassSurface(glass = glass, shape = RoundedCornerShape(26.dp), elevation = 12.dp)
                .padding(5.dp)
        ) {
            BundledAsyncImage(
                resId = R.drawable.img_slide_recipes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
            )
        }
        Box(
            modifier = Modifier
                .size(stageSize * 0.56f)
                .offset(x = 42.dp, y = 12.dp)
                .graphicsLayer { rotationZ = 9f }
                .startGlassSurface(glass = glass, shape = RoundedCornerShape(26.dp), elevation = 12.dp)
                .padding(5.dp)
        ) {
            BundledAsyncImage(
                resId = R.drawable.img_recipe_salmon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
            )
        }
        Box(
            modifier = Modifier
                .size(stageSize * 0.62f)
                .startGlassSurface(glass = glass, shape = CircleShape, elevation = 20.dp)
                .padding(7.dp)
        ) {
            BundledAsyncImage(
                resId = R.drawable.img_hero_meal,
                contentDescription = if (isArabic) "وصفات صحية متنوعة" else "Varied healthy recipes",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }

        StartFloatingBadge(
            label = if (isArabic) "شرقية وعالمية" else "Global & Local",
            icon = Icons.Rounded.Grain,
            iconTint = NawashefPalette.ChartGreen,
            entranceDelayMs = 200L,
            bobDelayMs = 200,
            slideKey = 2,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-4).dp)
        )
    }
}

@Composable
internal fun StartSlide3CommunityStage(
    isArabic: Boolean,
    stageSize: Dp
) {
    val glass = LocalGlassColors.current
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(stageSize)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(stageSize * 0.72f)
                .startGlassSurface(glass = glass, shape = CircleShape, elevation = 18.dp)
                .padding(8.dp)
        ) {
            BundledAsyncImage(
                resId = R.drawable.img_slide_community,
                contentDescription = if (isArabic) "مجتمع نواشف الصحي" else "Nawashef healthy community",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }

        StartFloatingBadge(
            label = if (isArabic) "شارك وصفاتك" else "Share Meals",
            icon = Icons.Rounded.Groups,
            iconTint = glass.accent,
            entranceDelayMs = 180L,
            bobDelayMs = 150,
            slideKey = 3,
            modifier = Modifier.align(Alignment.TopStart).offset(x = 6.dp, y = 18.dp)
        )
        StartFloatingBadge(
            label = if (isArabic) "إلهام يومي" else "Daily Inspo",
            icon = Icons.Rounded.Favorite,
            iconTint = Color(0xFFFF6B81),
            entranceDelayMs = 300L,
            bobDelayMs = 450,
            slideKey = 3,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-16).dp)
        )
    }
}

@Composable
internal fun StartSlide4ShifoStage(
    isArabic: Boolean,
    stageSize: Dp
) {
    val glass = LocalGlassColors.current
    var shifoState by remember { mutableStateOf(ShifoState.GREETING) }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(stageSize)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(stageSize * 0.78f)
                .startGlassSurface(glass = glass, shape = CircleShape, elevation = 18.dp)
                .clickable { shifoState = if (shifoState == ShifoState.HAPPY) ShifoState.GREETING else ShifoState.HAPPY }
        ) {
            ShifoRigCanvas(
                state = shifoState,
                size = stageSize * 0.62f,
                showAura = true,
                onTapHead = { shifoState = ShifoState.HAPPY },
                onTapTail = { shifoState = ShifoState.SUCCESS }
            )
        }

        StartFloatingBadge(
            label = if (isArabic) "اسأل شيفو" else "Ask Shifo",
            icon = Icons.Rounded.ChatBubbleOutline,
            iconTint = glass.accent,
            entranceDelayMs = 200L,
            bobDelayMs = 100,
            slideKey = 4,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 18.dp)
        )
        StartFloatingBadge(
            label = if (isArabic) "خطة مخصصة" else "Custom Plan",
            icon = Icons.Rounded.Star,
            iconTint = glass.gold,
            entranceDelayMs = 320L,
            bobDelayMs = 480,
            slideKey = 4,
            modifier = Modifier.align(Alignment.BottomStart).offset(x = 6.dp, y = (-16).dp)
        )
    }
}
