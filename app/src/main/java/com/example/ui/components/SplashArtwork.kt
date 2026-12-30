package com.example.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefMotion
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ShifoMascotMood {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

@Composable
fun ShifoMascotOrb(
    size: Dp,
    mood: ShifoMascotMood = ShifoMascotMood.IDLE,
    audioAmplitude: Float = 0f,
    reactiveKey: Any? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val moodTransition = updateTransition(targetState = mood, label = "shifoMoodTransition")

    // Smooth gesture nod & joyful scale bounce triggered on messages or cooking step changes
    val reactiveBounce = remember { Animatable(1f) }
    val reactiveTilt = remember { Animatable(0f) }
    LaunchedEffect(reactiveKey) {
        if (!reducedMotion && reactiveKey != null) {
            launch {
                reactiveBounce.snapTo(1.07f)
                reactiveBounce.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                reactiveTilt.animateTo(6.5f, animationSpec = tween(140, easing = NawashefMotion.CinematicEaseOut))
                reactiveTilt.animateTo(-4.5f, animationSpec = tween(160, easing = NawashefMotion.CinematicEaseOut))
                reactiveTilt.animateTo(0f, animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }

    val auraColor by moodTransition.animateColor(
        transitionSpec = { tween(if (reducedMotion) 0 else 300, easing = NawashefMotion.CinematicEaseOut) },
        label = "shifoAuraColor"
    ) { state ->
        when (state) {
            ShifoMascotMood.IDLE -> SkyBlue
            ShifoMascotMood.LISTENING -> Color(0xFF38BDF8)
            ShifoMascotMood.THINKING -> Color(0xFFF3B73F)
            ShifoMascotMood.SPEAKING -> SuccessMint
        }
    }

    val targetPostureTilt by moodTransition.animateFloat(
        transitionSpec = { NawashefMotion.calmSpring(reducedMotion) },
        label = "shifoPostureTilt"
    ) { state ->
        if (reducedMotion) 0f else when (state) {
            ShifoMascotMood.IDLE -> 0f
            ShifoMascotMood.LISTENING -> -3.8f
            ShifoMascotMood.THINKING -> 3.2f
            ShifoMascotMood.SPEAKING -> 0f
        }
    }

    // Subtle periodic lively wink/perk pulse while idle (every ~4.2s) without heavy looping
    val idleBlinkPerk = remember { Animatable(0f) }
    LaunchedEffect(mood, reducedMotion) {
        if (!reducedMotion && mood == ShifoMascotMood.IDLE) {
            while (true) {
                delay(4200L)
                idleBlinkPerk.animateTo(1f, tween(95, easing = FastOutSlowInEasing))
                idleBlinkPerk.animateTo(0f, tween(135, easing = FastOutSlowInEasing))
            }
        } else {
            idleBlinkPerk.snapTo(0f)
        }
    }

    val breathScale: Float
    val floatOffsetY: Float
    val activeTiltWave: Float
    val pulseProgress: Float
    if (reducedMotion) {
        breathScale = 1f
        floatOffsetY = 0f
        activeTiltWave = 0f
        pulseProgress = 0.25f
    } else {
        val infinite = rememberInfiniteTransition(label = "shifoOrbAnim")
        breathScale = infinite.animateFloat(
            initialValue = 0.988f,
            targetValue = when (mood) {
                ShifoMascotMood.SPEAKING -> 1.042f
                ShifoMascotMood.LISTENING -> 1.028f
                ShifoMascotMood.THINKING -> 1.02f
                ShifoMascotMood.IDLE -> 1.016f
            },
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (mood) {
                        ShifoMascotMood.SPEAKING -> 660
                        ShifoMascotMood.LISTENING -> 1050
                        ShifoMascotMood.THINKING -> 1500
                        ShifoMascotMood.IDLE -> 3200
                    },
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shifoBreath"
        ).value

        floatOffsetY = if (mood == ShifoMascotMood.IDLE) 0f else infinite.animateFloat(
            initialValue = -2.8f,
            targetValue = 2.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (mood == ShifoMascotMood.SPEAKING) 900 else 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shifoFloatY"
        ).value

        activeTiltWave = if (mood == ShifoMascotMood.THINKING) {
            infinite.animateFloat(
                initialValue = -2.2f,
                targetValue = 2.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shifoThinkSway"
            ).value
        } else if (mood == ShifoMascotMood.SPEAKING) {
            infinite.animateFloat(
                initialValue = -1.8f,
                targetValue = 1.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shifoSpeakNod"
            ).value
        } else 0f

        pulseProgress = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shifoRingPulse"
        ).value
    }

    val safeAmplitude = audioAmplitude.coerceIn(0f, 1f)
    val liveBoost by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else safeAmplitude * 0.085f,
        animationSpec = tween(90),
        label = "shifoVoiceScale"
    )

    Box(
        modifier = modifier.size(size + 36.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = (size.toPx() / 2f)

            // Soft radial glow scaled cleanly by mood
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = if (mood == ShifoMascotMood.IDLE) 0.12f else 0.28f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.42f
                ),
                center = center,
                radius = baseRadius * 1.42f
            )

            // Active state indicators around Shifo
            if (!reducedMotion && mood != ShifoMascotMood.IDLE) {
                val ringRadius = baseRadius * (1.03f + pulseProgress * 0.34f)
                val ringAlpha = (1f - pulseProgress) * 0.56f
                drawCircle(
                    color = auraColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                if (mood == ShifoMascotMood.LISTENING) {
                    // Attentive dual sound-capture arcs flanking Shifo's ears
                    val arcSize = Size(baseRadius * 2.24f, baseRadius * 2.24f)
                    val arcTopLeft = Offset(center.x - baseRadius * 1.12f, center.y - baseRadius * 1.12f)
                    val arcStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    val arcAlpha = 0.45f + 0.45f * sin(pulseProgress * PI * 2f).toFloat().coerceAtLeast(0f)
                    drawArc(
                        color = auraColor.copy(alpha = arcAlpha),
                        startAngle = 152f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = arcStroke
                    )
                    drawArc(
                        color = auraColor.copy(alpha = arcAlpha),
                        startAngle = -28f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = arcStroke
                    )
                }

                if (mood == ShifoMascotMood.THINKING) {
                    // Rotating thinking arc + 3 orbiting golden thought dots
                    drawArc(
                        color = auraColor.copy(alpha = 0.72f),
                        startAngle = pulseProgress * 360f,
                        sweepAngle = 92f,
                        useCenter = false,
                        topLeft = Offset(center.x - baseRadius * 1.12f, center.y - baseRadius * 1.12f),
                        size = Size(baseRadius * 2.24f, baseRadius * 2.24f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    repeat(3) { dotIdx ->
                        val angleRad = ((pulseProgress * 360f) + dotIdx * 28f - 60f) * PI / 180.0
                        val r = baseRadius * 1.16f
                        val dx = center.x + (cos(angleRad) * r).toFloat()
                        val dy = center.y + (sin(angleRad) * r).toFloat()
                        drawCircle(
                            color = auraColor.copy(alpha = 0.42f + dotIdx * 0.22f),
                            radius = (2.6f + dotIdx * 0.9f).dp.toPx(),
                            center = Offset(dx, dy)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val blinkSquash = idleBlinkPerk.value * 0.03f
                    val s = (breathScale + liveBoost) * reactiveBounce.value
                    scaleX = s + blinkSquash * 0.5f
                    scaleY = s - blinkSquash
                    translationY = floatOffsetY
                    rotationZ = targetPostureTilt + activeTiltWave + reactiveTilt.value
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding((size * 0.08f).coerceAtLeast(2.dp))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                auraColor.copy(alpha = 0.24f),
                                PrimaryBlue.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = if (size >= 80.dp) 1.5.dp else 1.dp,
                        color = auraColor.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
            )
            Image(
                painter = painterResource(id = R.drawable.shifo_mascot_logo),
                contentDescription = "Shifo Mascot",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )

            // Subtle chef-hat sparkle accent on idle wink/nod or active states
            if (size >= 76.dp && (mood == ShifoMascotMood.THINKING || idleBlinkPerk.value > 0.1f)) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = auraColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding((size * 0.08f).coerceAtLeast(4.dp))
                        .size((size * 0.17f).coerceAtLeast(12.dp))
                        .graphicsLayer {
                            alpha = if (mood == ShifoMascotMood.THINKING) 0.9f else idleBlinkPerk.value
                            scaleX = 0.8f + idleBlinkPerk.value * 0.35f
                            scaleY = 0.8f + idleBlinkPerk.value * 0.35f
                        }
                )
            }

            // Live amplitude-reactive speaking mouth/waveform pill badge
            if (mood == ShifoMascotMood.LISTENING || mood == ShifoMascotMood.SPEAKING) {
                val badgeHeight = (size * 0.24f).coerceAtLeast(14.dp)
                val barBase = if (mood == ShifoMascotMood.SPEAKING) 0.32f + safeAmplitude * 0.68f else 0.4f
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 1.dp)
                        .clip(RoundedCornerShape(50))
                        .background(auraColor)
                        .border(1.dp, PureWhite, RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .height(badgeHeight * 0.66f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val multipliers = listOf(0.55f, 1.0f, 0.72f, 0.9f, 0.5f)
                    multipliers.forEachIndexed { idx, mult ->
                        val wave = if (reducedMotion) {
                            mult * 0.7f
                        } else {
                            val phase = sin((pulseProgress * 2f * PI) + idx * 1.15).toFloat()
                            (0.32f + ((phase + 1f) * 0.34f) * mult * barBase).coerceIn(0.26f, 1f)
                        }
                        Box(
                            modifier = Modifier
                                .width(2.2.dp)
                                .height((badgeHeight * 0.58f) * wave)
                                .clip(RoundedCornerShape(50))
                                .background(DeepNavy)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingShifoQuickButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val reducedMotion = LocalReducedMotion.current
    val pulseScale = if (reducedMotion) 1f else {
        val inf = rememberInfiniteTransition(label = "fabShifo")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "fabScale"
        ).value
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(pulseScale)
            .size(58.dp)
            .shadow(14.dp, CircleShape, ambientColor = NavyBlue, spotColor = SkyBlue)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(PrimaryBlue, NavyBlue)))
            .border(1.8.dp, SkyBlue.copy(alpha = 0.85f), CircleShape)
            .clickable(onClick = onClick)
            .testTag("open_shifo_fab")
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = if (isArabic) "افتح مساعد شيفو" else "Open Shifo AI Assistant",
            tint = PureWhite,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun SplashFloatingAccents(modifier: Modifier = Modifier) {
    // Minimal Premium: ultra-subtle static ambient washes replace decorative leaves, rings, and sparks
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SkyBlue.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(w * 0.16f, h * 0.18f),
                radius = w * 0.62f
            ),
            center = Offset(w * 0.16f, h * 0.18f),
            radius = w * 0.62f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PrimaryBlue.copy(alpha = 0.045f), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.72f),
                radius = w * 0.56f
            ),
            center = Offset(w * 0.85f, h * 0.72f),
            radius = w * 0.56f
        )
    }
}
