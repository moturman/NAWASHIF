package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Large 188.dp calorie ring matching the approved Performance mockup:
 * - #4FAE98 progress arc over theme border track
 * - Subtle rotating cyan sweep overlay (disabled under reduced motion)
 * - Inner circle displaying Remaining / Target / Intake clearly
 */
@Composable
internal fun PerformanceHeroCalorieRing(
    consumedCalories: Int,
    targetCalories: Int,
    hasCalorieTarget: Boolean,
    hasTodayMealLogs: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current
    val reducedMotion = LocalReducedMotion.current

    val rawProgress = when {
        hasCalorieTarget && targetCalories > 0 ->
            (consumedCalories.toFloat() / targetCalories.toFloat()).coerceIn(0f, 1f)
        hasTodayMealLogs -> 1f
        else -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = NawashefMotion.progressSpec(reducedMotion),
        label = "perfHeroRingProgress"
    )

    val sweepAngle by if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "perfHeroRingSweep")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "perfRingSweepAngle"
        )
    }

    val isOver = hasCalorieTarget && targetCalories > 0 && consumedCalories > targetCalories
    val progressColor = if (isOver) glass.gold else glass.chartGreen
    val remainingCalories = if (hasCalorieTarget && targetCalories > 0) {
        (targetCalories - consumedCalories).coerceAtLeast(0)
    } else 0

    val centerLabel = when {
        isOver -> if (isArabic) "تجاوز الهدف" else "Over target"
        hasCalorieTarget -> if (isArabic) "المتبقي" else "Remaining"
        hasTodayMealLogs -> if (isArabic) "المتناول" else "Intake"
        else -> if (isArabic) "اليوم" else "Today"
    }
    val centerValue = when {
        isOver -> "+%,d".format(consumedCalories - targetCalories)
        hasCalorieTarget -> "%,d".format(remainingCalories)
        hasTodayMealLogs -> "%,d".format(consumedCalories)
        else -> "—"
    }

    Box(
        modifier = modifier.size(188.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Base ring track
            drawArc(
                color = glass.border.copy(alpha = if (glass.isDark) 0.85f else 0.7f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            // Progress arc (#4FAE98 green, gold when over target)
            if (animatedProgress > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Subtle rotating accent sweep sheen (matches HTML ring-sweep)
            if (!reducedMotion) {
                rotate(degrees = sweepAngle) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.0f to glass.accent.copy(alpha = 0.0f),
                                0.06f to glass.accent.copy(alpha = if (glass.isDark) 0.38f else 0.25f),
                                0.14f to Color.Transparent,
                                1.0f to Color.Transparent
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Inner circular well
        Box(
            modifier = Modifier
                .size(144.dp)
                .clip(CircleShape)
                .background(glass.card.copy(alpha = if (glass.isDark) 0.92f else 0.98f))
                .border(1.dp, glass.border.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 12.sp,
                    color = glass.textSecondary,
                    maxLines = 1
                )
                Text(
                    text = centerValue,
                    style = MaterialTheme.typography.headlineLarge,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
                Text(
                    text = if (isArabic) "سعرة" else "kcal",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 12.sp,
                    color = glass.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Compact stat pill shown inside the Hero Calorie card (Goal | Consumed | Burned).
 * Keeps intake and burned calories strictly separated.
 */
@Composable
internal fun PerformanceHeroStatPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(glass.bgTop.copy(alpha = if (glass.isDark) 0.55f else 0.65f))
            .border(1.dp, glass.border.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = glass.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Animated glass water cup matching the approved Performance mockup:
 * 64.dp × 84.dp vessel, rounded bottom, theme accent border, #2A8DB5 water fill,
 * and smooth sinusoidal wave crest (respecting reduced motion).
 */
@Composable
internal fun AnimatedWaterGlassCup(
    currentCups: Int,
    targetCups: Int,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current

    val safeTarget = targetCups.coerceAtLeast(1)
    val rawRatio = (currentCups.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val fillRatio by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "waterFillRatio"
    )

    val wavePhase by if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "waterWave")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waterWavePhase"
        )
    }

    val waterColor = glass.plateBlue
    val waveHighlight = glass.accent.copy(alpha = 0.72f)
    val borderColor = glass.accent

    Canvas(
        modifier = modifier
            .width(64.dp)
            .height(84.dp)
    ) {
        val w = size.width
        val h = size.height
        val strokePx = 2.dp.toPx()
        val topInset = strokePx / 2f
        val rBottom = 22.dp.toPx()
        val rTop = 5.dp.toPx()

        val cupPath = Path().apply {
            moveTo(topInset + rTop, topInset)
            lineTo(w - topInset - rTop, topInset)
            quadraticTo(w - topInset, topInset, w - topInset, topInset + rTop)
            lineTo(w - topInset, h - topInset - rBottom)
            quadraticTo(w - topInset, h - topInset, w - topInset - rBottom, h - topInset)
            lineTo(topInset + rBottom, h - topInset)
            quadraticTo(topInset, h - topInset, topInset, h - topInset - rBottom)
            lineTo(topInset, topInset + rTop)
            quadraticTo(topInset, topInset, topInset + rTop, topInset)
            close()
        }

        // Subtle inner backdrop
        drawPath(
            path = cupPath,
            color = glass.bgTop.copy(alpha = if (glass.isDark) 0.55f else 0.70f)
        )

        // Clipped water fill with moving wave crest
        if (fillRatio > 0.01f) {
            clipPath(cupPath) {
                val baseWaterY = h - (h - 6.dp.toPx()) * fillRatio
                val amp = if (reducedMotion) 1.5.dp.toPx() else 3.5.dp.toPx()
                val wavePath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseWaterY)
                    val steps = 28
                    for (i in 0..steps) {
                        val x = (i.toFloat() / steps) * w
                        val angle = (i.toFloat() / steps) * (2.0 * PI).toFloat() + wavePhase
                        val y = baseWaterY + sin(angle) * amp
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path = wavePath, color = waterColor)

                // Soft translucent top highlight ripple
                val crestPath = Path().apply {
                    val steps = 28
                    for (i in 0..steps) {
                        val x = (i.toFloat() / steps) * w
                        val angle = (i.toFloat() / steps) * (2.0 * PI).toFloat() + wavePhase + 1.1f
                        val y = baseWaterY + sin(angle) * (amp * 0.8f) + 1.dp.toPx()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = crestPath, color = waveHighlight.copy(alpha = 0.28f))
            }
        }

        // Crisp vessel border
        drawPath(
            path = cupPath,
            color = borderColor,
            style = Stroke(width = strokePx)
        )

        // Glass specular vertical highlight streak
        drawLine(
            color = Color.White.copy(alpha = if (glass.isDark) 0.18f else 0.45f),
            start = Offset(w * 0.22f, h * 0.18f),
            end = Offset(w * 0.22f, h * 0.68f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
