package com.example.ui.components.shifo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SkyBlue
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Faithful palette sampled from the official Shifo preview video frames (00:00-00:27)
private object ShifoRigColors {
    val Outline = Color(0xFF0A1E33)
    val FurRoyalBlue = Color(0xFF145DA0)
    val FurDeepNavy = Color(0xFF0D3E72)
    val FurHighlight = Color(0xFF287BC4)
    val CreamFur = Color(0xFFFDFBF6)
    val CreamShadow = Color(0xFFE7E2D6)
    val ChefHatWhite = Color(0xFFFFFFFF)
    val ChefHatShade = Color(0xFFE8F1F8)
    val ApronWhite = Color(0xFFFBFEFF)
    val BandanaBlue = Color(0xFF0F4C8C)
    val EyeDark = Color(0xFF2E1A12)
    val EyeIris = Color(0xFF593524)
    val NoseDark = Color(0xFF2D1910)
    val MouthInside = Color(0xFF6B242B)
    val TonguePink = Color(0xFFEC7A86)
    val CheekBlush = Color(0xFFFFB0B8)
    val SparkleGold = Color(0xFFF6C244)
    val HeartRed = Color(0xFFFF5E7E)
    val WarningAmber = Color(0xFFC58B35)
    val ErrorRed = Color(0xFFC65353)
}

/**
 * Articulated 2D Jetpack Compose rig for the Shifo fox-chef mascot.
 * Because `res/drawable/shifo_mascot_logo.png` is a single flattened raster asset without
 * separate body-part layers, this procedural Compose Canvas rig provides genuinely articulated
 * layers (tail, legs, torso/apron, waving & thumbs-up arms, rotating head/ears, chef hat with
 * leaf emblem, blinking/winking/happy eyes, and amplitude-synced mouth) matching the official
 * Shifo preview video design and colors.
 */
@Composable
fun ShifoRigCanvas(
    state: ShifoState = ShifoState.IDLE,
    size: Dp = 180.dp,
    eyeStyleOverride: ShifoEyeStyle? = null,
    mouthOpenFraction: Float = 0f,
    tailSpeedMultiplier: Float = 1f,
    jumpNonce: Int = 0,
    showAura: Boolean = true,
    onTapHead: (() -> Unit)? = null,
    onTapTail: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val reducedMotion = LocalReducedMotion.current
    val spec = remember(state) { shifoReactionFor(state) }
    val activeEyeStyle = eyeStyleOverride ?: spec.eyeStyle
    val safeMouthOpen = mouthOpenFraction.coerceIn(0f, 1f)

    val auraColor by animateColorAsState(
        targetValue = spec.auraColor,
        animationSpec = tween(if (reducedMotion) 0 else 320),
        label = "shifoRigAuraColor"
    )
    val targetTilt by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else spec.headTiltDeg,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "shifoRigTilt"
    )

    // Jump impulse triggered on SUCCESS, tail-tap, or onboarding finale
    val jumpOffsetY = remember { Animatable(0f) }
    LaunchedEffect(jumpNonce, state, reducedMotion) {
        if (!reducedMotion && (jumpNonce > 0 || state == ShifoState.SUCCESS)) {
            jumpOffsetY.snapTo(0f)
            jumpOffsetY.animateTo(-16f, tween(170, easing = FastOutSlowInEasing))
            jumpOffsetY.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
        } else {
            jumpOffsetY.snapTo(0f)
        }
    }

    // Continuous motion channels (disabled gracefully under reducedMotion)
    val breathVal: Float
    val tailAngle: Float
    val waveAngle: Float
    val blinkScaleY: Float
    val pulsePhase: Float
    val speakOsc: Float

    if (reducedMotion) {
        breathVal = 0f
        tailAngle = 0f
        waveAngle = 0f
        blinkScaleY = 1f
        pulsePhase = 0.25f
        speakOsc = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "shifoRigLoops")
        breathVal = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (state == ShifoState.SPEAKING) 900 else 2300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shifoBreath"
        ).value

        val wagDuration = (920f / (spec.tailWagSpeed * tailSpeedMultiplier).coerceIn(0.35f, 3.6f)).toInt()
        tailAngle = infinite.animateFloat(
            initialValue = -11f,
            targetValue = 13f,
            animationSpec = infiniteRepeatable(
                animation = tween(wagDuration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shifoTailWag"
        ).value

        waveAngle = infinite.animateFloat(
            initialValue = -16f,
            targetValue = 16f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (spec.gesture == ShifoGesture.STIRRING) 640 else 440, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shifoWaveArm"
        ).value

        blinkScaleY = infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 4100
                    1f at 0
                    1f at 3680
                    0.08f at 3800
                    1f at 3960
                    1f at 4100
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "shifoNaturalBlink"
        ).value

        pulsePhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shifoPulse"
        ).value

        speakOsc = if (state == ShifoState.SPEAKING) {
            infinite.animateFloat(
                initialValue = 0.2f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(240, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shifoSpeakMouth"
            ).value
        } else 0f
    }

    val effectiveMouthOpen = if (state == ShifoState.SPEAKING) {
        if (safeMouthOpen > 0.05f) (safeMouthOpen * 0.65f + speakOsc * 0.35f).coerceIn(0.18f, 1f)
        else speakOsc
    } else 0f

    val interactionModifier = if (onTapHead != null || onTapTail != null) {
        Modifier.pointerInput(onTapHead, onTapTail) {
            detectTapGestures { offset ->
                val ny = offset.y / this.size.height.coerceAtLeast(1)
                val nx = offset.x / this.size.width.coerceAtLeast(1)
                if (ny > 0.50f && nx > 0.56f && onTapTail != null) {
                    onTapTail()
                } else if (onTapHead != null) {
                    onTapHead()
                } else {
                    onTapTail?.invoke()
                }
            }
        }
    } else Modifier

    val desc = if (isArabic) "شيفو - ${spec.arLabel}" else "Shifo - ${spec.enLabel}"

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = desc }
            .then(interactionModifier)
            .testTag("shifo_rig_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleFactor = minOf(this.size.width, this.size.height) / 240f
            val tx = (this.size.width - 240f * scaleFactor) / 2f
            val ty = (this.size.height - 240f * scaleFactor) / 2f

            // Layer 0: Ambient Aura & state rings
            if (showAura) {
                val center = Offset(this.size.width / 2f, this.size.height * 0.55f)
                val r = minOf(this.size.width, this.size.height) * 0.46f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(auraColor.copy(alpha = if (state == ShifoState.IDLE) 0.16f else 0.28f), Color.Transparent),
                        center = center,
                        radius = r * 1.12f
                    ),
                    center = center,
                    radius = r * 1.12f
                )
                if (!reducedMotion && (state == ShifoState.LISTENING || state == ShifoState.SPEAKING || state == ShifoState.SUCCESS)) {
                    val ringR = r * (0.86f + pulsePhase * 0.26f)
                    drawCircle(
                        color = auraColor.copy(alpha = (1f - pulsePhase) * 0.48f),
                        radius = ringR,
                        center = center,
                        style = Stroke(width = 2.4.dp.toPx())
                    )
                }
            }

            withTransform({
                translate(left = tx, top = ty)
                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero)
            }) {
                val bobY = (-3.6f * breathVal) + jumpOffsetY.value
                val bodyScaleY = 1f + breathVal * spec.bounceAmp
                val bodyScaleX = 1f - breathVal * (spec.bounceAmp * 0.4f)

                // Soft grounded shadow
                val shadowScale = (1f - (-jumpOffsetY.value / 42f)).coerceIn(0.62f, 1f)
                drawOval(
                    color = NavyBlue.copy(alpha = 0.14f * shadowScale),
                    topLeft = Offset(115f - 44f * shadowScale, 214f),
                    size = Size(88f * shadowScale, 13f * shadowScale)
                )

                // Layer 1: Fluffy Wagging Tail (pivoted behind right hip)
                withTransform({
                    translate(left = 0f, top = bobY)
                    rotate(degrees = tailAngle, pivot = Offset(138f, 178f))
                }) {
                    drawShifoTail()
                }

                // Layer 2: Articulated Body Group
                withTransform({
                    translate(left = 0f, top = bobY)
                    scale(scaleX = bodyScaleX, scaleY = bodyScaleY, pivot = Offset(114f, 214f))
                }) {
                    // Legs & Cream Paws
                    drawShifoLegsAndPaws()

                    // Left arm behind or on hip
                    drawShifoLeftArm(spec.gesture, waveAngle)

                    // Torso, Bandana & White Apron "Nawashef"
                    drawShifoTorsoAndApron()

                    // Right arm (articulated: hands on hips, waving, thumbs up, presenting, stirring, caution)
                    drawShifoRightArm(spec.gesture, waveAngle)
                }

                // Layer 3: Head, Ears, Chef Hat & Animated Face (rotates gently around neck)
                val headSway = if (reducedMotion) 0f else when (state) {
                    ShifoState.THINKING -> sin(pulsePhase * 2 * PI).toFloat() * 2.5f
                    ShifoState.SPEAKING -> sin(pulsePhase * 4 * PI).toFloat() * 1.8f
                    else -> sin(breathVal * PI).toFloat() * 1.2f
                }
                withTransform({
                    translate(left = 0f, top = bobY * 1.1f)
                    rotate(degrees = targetTilt + headSway, pivot = Offset(114f, 146f))
                }) {
                    drawShifoHeadAndEars()
                    drawShifoChefHat()
                    drawShifoEyesAndBrows(activeEyeStyle, blinkScaleY)
                    drawShifoMouthAndNose(spec.mouthStyle, effectiveMouthOpen)
                }

                // Layer 4: Expressive Reaction Badges
                drawShifoBadge(spec.badge, auraColor, pulsePhase, bobY)
            }
        }
    }
}

private fun DrawScope.drawShifoTail() {
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val tailPath = Path().apply {
        moveTo(136f, 184f)
        cubicTo(168f, 186f, 194f, 166f, 190f, 134f)
        cubicTo(188f, 120f, 178f, 114f, 172f, 122f)
        cubicTo(160f, 138f, 148f, 148f, 132f, 164f)
        close()
    }
    drawPath(tailPath, ShifoRigColors.FurRoyalBlue)
    val tailTip = Path().apply {
        moveTo(156f, 152f)
        cubicTo(166f, 140f, 172f, 128f, 176f, 120f)
        cubicTo(184f, 116f, 190f, 126f, 190f, 138f)
        cubicTo(188f, 154f, 176f, 164f, 162f, 164f)
        cubicTo(162f, 158f, 159f, 155f, 156f, 152f)
        close()
    }
    drawPath(tailTip, ShifoRigColors.CreamFur)
    drawPath(tailPath, ShifoRigColors.Outline, style = stroke)
}

private fun DrawScope.drawShifoLegsAndPaws() {
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Back blue leg connectors
    drawRoundRect(
        color = ShifoRigColors.FurDeepNavy,
        topLeft = Offset(82f, 178f),
        size = Size(28f, 26f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = ShifoRigColors.FurDeepNavy,
        topLeft = Offset(118f, 178f),
        size = Size(28f, 26f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Left paw
    drawOval(ShifoRigColors.CreamFur, Offset(70f, 192f), Size(42f, 23f))
    drawOval(ShifoRigColors.Outline, Offset(70f, 192f), Size(42f, 23f), style = stroke)
    drawLine(ShifoRigColors.Outline, Offset(82f, 206f), Offset(82f, 214f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    drawLine(ShifoRigColors.Outline, Offset(94f, 206f), Offset(94f, 215f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    // Right paw
    drawOval(ShifoRigColors.CreamFur, Offset(118f, 192f), Size(42f, 23f))
    drawOval(ShifoRigColors.Outline, Offset(118f, 192f), Size(42f, 23f), style = stroke)
    drawLine(ShifoRigColors.Outline, Offset(134f, 206f), Offset(134f, 215f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    drawLine(ShifoRigColors.Outline, Offset(146f, 206f), Offset(146f, 214f), strokeWidth = 2.4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawShifoTorsoAndApron() {
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Blue torso
    val torso = Path().apply {
        moveTo(86f, 138f)
        cubicTo(80f, 162f, 78f, 182f, 86f, 196f)
        lineTo(142f, 196f)
        cubicTo(150f, 182f, 148f, 162f, 142f, 138f)
        close()
    }
    drawPath(torso, ShifoRigColors.FurRoyalBlue)
    drawPath(torso, ShifoRigColors.Outline, style = stroke)

    // Crisp white chef apron
    val apron = Path().apply {
        moveTo(96f, 148f)
        lineTo(132f, 148f)
        cubicTo(138f, 164f, 142f, 182f, 142f, 195f)
        cubicTo(124f, 199f, 104f, 199f, 86f, 195f)
        cubicTo(86f, 182f, 90f, 164f, 96f, 148f)
        close()
    }
    drawPath(apron, ShifoRigColors.ApronWhite)
    drawPath(apron, ShifoRigColors.BandanaBlue, style = Stroke(width = 2.6f, join = StrokeJoin.Round))

    // Signature Nawashef double-leaf emblem centered on apron
    val leafLeft = Path().apply {
        moveTo(114f, 180f)
        cubicTo(106f, 178f, 104f, 168f, 108f, 163f)
        cubicTo(112f, 165f, 114f, 173f, 114f, 180f)
        close()
    }
    val leafRight = Path().apply {
        moveTo(114f, 180f)
        cubicTo(122f, 178f, 124f, 168f, 120f, 163f)
        cubicTo(116f, 165f, 114f, 173f, 114f, 180f)
        close()
    }
    drawPath(leafLeft, NavyBlue)
    drawPath(leafRight, PrimaryBlue)
    // Apron tiny stripe line representing wordmark
    drawLine(NavyBlue.copy(alpha = 0.8f), Offset(99f, 187f), Offset(129f, 187f), strokeWidth = 2.4f, cap = StrokeCap.Round)

    // Blue bandana knot
    val leftKnot = Path().apply {
        moveTo(114f, 146f)
        cubicTo(98f, 138f, 92f, 144f, 96f, 152f)
        cubicTo(102f, 156f, 110f, 152f, 114f, 148f)
        close()
    }
    val rightKnot = Path().apply {
        moveTo(114f, 146f)
        cubicTo(130f, 138f, 136f, 144f, 132f, 152f)
        cubicTo(126f, 156f, 118f, 152f, 114f, 148f)
        close()
    }
    drawPath(leftKnot, ShifoRigColors.BandanaBlue)
    drawPath(leftKnot, ShifoRigColors.Outline, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
    drawPath(rightKnot, ShifoRigColors.BandanaBlue)
    drawPath(rightKnot, ShifoRigColors.Outline, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
    drawCircle(ShifoRigColors.FurHighlight, radius = 6.5f, center = Offset(114f, 148f))
    drawCircle(ShifoRigColors.Outline, radius = 6.5f, center = Offset(114f, 148f), style = Stroke(width = 2.6f))
}

private fun DrawScope.drawShifoLeftArm(gesture: ShifoGesture, waveAngle: Float) {
    val stroke = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val pivot = Offset(90f, 148f)
    val extraRot = if (gesture == ShifoGesture.STIRRING) waveAngle * 0.45f else 0f
    rotate(extraRot, pivot) {
        val arm = Path().apply {
            moveTo(92f, 146f)
            cubicTo(72f, 152f, 64f, 166f, 76f, 178f)
            lineTo(86f, 174f)
            cubicTo(78f, 166f, 80f, 158f, 94f, 154f)
            close()
        }
        drawPath(arm, ShifoRigColors.FurRoyalBlue)
        drawPath(arm, ShifoRigColors.Outline, style = stroke)
        drawCircle(ShifoRigColors.CreamFur, radius = 9.5f, center = Offset(82f, 176f))
        drawCircle(ShifoRigColors.Outline, radius = 9.5f, center = Offset(82f, 176f), style = stroke)
    }
}

private fun DrawScope.drawShifoRightArm(gesture: ShifoGesture, waveAngle: Float) {
    val stroke = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val shoulder = Offset(138f, 148f)

    when (gesture) {
        ShifoGesture.WAVE_RIGHT -> {
            rotate(degrees = -18f + waveAngle, pivot = shoulder) {
                val arm = Path().apply {
                    moveTo(136f, 148f)
                    cubicTo(158f, 140f, 170f, 128f, 170f, 114f)
                    lineTo(159f, 114f)
                    cubicTo(158f, 124f, 150f, 134f, 134f, 140f)
                    close()
                }
                drawPath(arm, ShifoRigColors.FurRoyalBlue)
                drawPath(arm, ShifoRigColors.Outline, style = stroke)
                // Open waving paw
                drawCircle(ShifoRigColors.CreamFur, radius = 11f, center = Offset(165f, 110f))
                drawCircle(ShifoRigColors.Outline, radius = 11f, center = Offset(165f, 110f), style = stroke)
                // Subtle wave motion ticks
                drawArc(
                    color = SkyBlue.copy(alpha = 0.85f),
                    startAngle = -70f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = Offset(154f, 90f),
                    size = Size(30f, 30f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
            }
        }
        ShifoGesture.THUMBS_UP -> {
            rotate(degrees = -6f + waveAngle * 0.25f, pivot = shoulder) {
                val arm = Path().apply {
                    moveTo(136f, 148f)
                    cubicTo(158f, 148f, 168f, 140f, 168f, 128f)
                    lineTo(158f, 128f)
                    cubicTo(156f, 136f, 148f, 142f, 134f, 142f)
                    close()
                }
                drawPath(arm, ShifoRigColors.FurRoyalBlue)
                drawPath(arm, ShifoRigColors.Outline, style = stroke)
                // Paw fist + upright thumb ("Like" gesture)
                drawOval(ShifoRigColors.CreamFur, Offset(155f, 118f), Size(20f, 18f))
                drawOval(ShifoRigColors.Outline, Offset(155f, 118f), Size(20f, 18f), style = stroke)
                // Thumb sticking up
                drawRoundRect(
                    color = ShifoRigColors.CreamFur,
                    topLeft = Offset(160f, 102f),
                    size = Size(9f, 18f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRoundRect(
                    color = ShifoRigColors.Outline,
                    topLeft = Offset(160f, 102f),
                    size = Size(9f, 18f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = stroke
                )
            }
        }
        ShifoGesture.PRESENTING -> {
            rotate(degrees = waveAngle * 0.25f, pivot = shoulder) {
                val arm = Path().apply {
                    moveTo(136f, 148f)
                    cubicTo(158f, 152f, 170f, 146f, 172f, 136f)
                    lineTo(162f, 134f)
                    cubicTo(158f, 140f, 148f, 144f, 134f, 142f)
                    close()
                }
                drawPath(arm, ShifoRigColors.FurRoyalBlue)
                drawPath(arm, ShifoRigColors.Outline, style = stroke)
                drawOval(ShifoRigColors.CreamFur, Offset(160f, 126f), Size(22f, 14f))
                drawOval(ShifoRigColors.Outline, Offset(160f, 126f), Size(22f, 14f), style = stroke)
            }
        }
        ShifoGesture.STIRRING -> {
            rotate(degrees = waveAngle * 0.55f, pivot = shoulder) {
                // Wooden spoon held by Shifo while cooking
                drawLine(
                    color = Color(0xFF9C6644),
                    start = Offset(158f, 158f),
                    end = Offset(182f, 122f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawOval(Color(0xFFB07A56), Offset(175f, 108f), Size(14f, 19f))
                val arm = Path().apply {
                    moveTo(136f, 148f)
                    cubicTo(156f, 152f, 166f, 158f, 162f, 166f)
                    lineTo(152f, 166f)
                    cubicTo(154f, 160f, 146f, 156f, 134f, 154f)
                    close()
                }
                drawPath(arm, ShifoRigColors.FurRoyalBlue)
                drawPath(arm, ShifoRigColors.Outline, style = stroke)
                drawCircle(ShifoRigColors.CreamFur, radius = 9.5f, center = Offset(159f, 160f))
                drawCircle(ShifoRigColors.Outline, radius = 9.5f, center = Offset(159f, 160f), style = stroke)
            }
        }
        ShifoGesture.CAUTION, ShifoGesture.HANDS_ON_HIPS -> {
            val arm = Path().apply {
                moveTo(136f, 146f)
                cubicTo(156f, 152f, 164f, 166f, 152f, 178f)
                lineTo(142f, 174f)
                cubicTo(150f, 166f, 148f, 158f, 134f, 154f)
                close()
            }
            drawPath(arm, ShifoRigColors.FurRoyalBlue)
            drawPath(arm, ShifoRigColors.Outline, style = stroke)
            drawCircle(ShifoRigColors.CreamFur, radius = 9.5f, center = Offset(146f, 176f))
            drawCircle(ShifoRigColors.Outline, radius = 9.5f, center = Offset(146f, 176f), style = stroke)
        }
    }
}

private fun DrawScope.drawShifoHeadAndEars() {
    val stroke = Stroke(width = 3.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Left fox ear
    val leftEar = Path().apply {
        moveTo(74f, 94f)
        lineTo(54f, 54f)
        cubicTo(68f, 58f, 84f, 66f, 92f, 78f)
        close()
    }
    drawPath(leftEar, ShifoRigColors.FurDeepNavy)
    val leftInner = Path().apply {
        moveTo(76f, 88f)
        lineTo(63f, 64f)
        cubicTo(72f, 68f, 80f, 74f, 84f, 82f)
        close()
    }
    drawPath(leftInner, ShifoRigColors.CreamFur)
    drawPath(leftEar, ShifoRigColors.Outline, style = stroke)

    // Right fox ear
    val rightEar = Path().apply {
        moveTo(154f, 94f)
        lineTo(174f, 54f)
        cubicTo(160f, 58f, 144f, 66f, 136f, 78f)
        close()
    }
    drawPath(rightEar, ShifoRigColors.FurDeepNavy)
    val rightInner = Path().apply {
        moveTo(152f, 88f)
        lineTo(165f, 64f)
        cubicTo(156f, 68f, 148f, 74f, 144f, 82f)
        close()
    }
    drawPath(rightInner, ShifoRigColors.CreamFur)
    drawPath(rightEar, ShifoRigColors.Outline, style = stroke)

    // Main rounded fox head with soft cheek tufts
    val headPath = Path().apply {
        moveTo(114f, 68f)
        cubicTo(148f, 68f, 166f, 90f, 162f, 114f)
        lineTo(170f, 120f)
        lineTo(158f, 126f)
        cubicTo(154f, 144f, 136f, 152f, 114f, 152f)
        cubicTo(92f, 152f, 74f, 144f, 70f, 126f)
        lineTo(58f, 120f)
        lineTo(66f, 114f)
        cubicTo(62f, 90f, 80f, 68f, 114f, 68f)
        close()
    }
    drawPath(headPath, ShifoRigColors.FurRoyalBlue)

    // Cream face mask / muzzle
    val muzzle = Path().apply {
        moveTo(114f, 100f)
        cubicTo(122f, 88f, 148f, 88f, 154f, 110f)
        cubicTo(158f, 126f, 142f, 148f, 114f, 149f)
        cubicTo(86f, 148f, 70f, 126f, 74f, 110f)
        cubicTo(80f, 88f, 106f, 88f, 114f, 100f)
        close()
    }
    drawPath(muzzle, ShifoRigColors.CreamFur)
    drawPath(headPath, ShifoRigColors.Outline, style = stroke)

    // Subtle rosy cheeks
    drawOval(ShifoRigColors.CheekBlush.copy(alpha = 0.35f), Offset(76f, 120f), Size(16f, 10f))
    drawOval(ShifoRigColors.CheekBlush.copy(alpha = 0.35f), Offset(136f, 120f), Size(16f, 10f))
}

private fun DrawScope.drawShifoChefHat() {
    val stroke = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Hat puffs
    val hatPuffs = Path().apply {
        moveTo(86f, 62f)
        cubicTo(68f, 52f, 72f, 30f, 92f, 30f)
        cubicTo(98f, 14f, 128f, 14f, 134f, 30f)
        cubicTo(154f, 30f, 158f, 52f, 140f, 62f)
        close()
    }
    drawPath(hatPuffs, ShifoRigColors.ChefHatWhite)
    drawPath(hatPuffs, ShifoRigColors.Outline, style = stroke)

    // Hat band
    drawRoundRect(
        color = ShifoRigColors.ChefHatShade,
        topLeft = Offset(86f, 54f),
        size = Size(54f, 24f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = ShifoRigColors.ChefHatWhite,
        topLeft = Offset(88f, 56f),
        size = Size(50f, 18f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawRoundRect(
        color = ShifoRigColors.Outline,
        topLeft = Offset(86f, 54f),
        size = Size(54f, 24f),
        cornerRadius = CornerRadius(6f, 6f),
        style = stroke
    )

    // Nawashef navy leaf emblem on hat band
    val hatLeafL = Path().apply {
        moveTo(113f, 72f)
        cubicTo(106f, 70f, 105f, 62f, 108f, 59f)
        cubicTo(111f, 61f, 113f, 66f, 113f, 72f)
        close()
    }
    val hatLeafR = Path().apply {
        moveTo(113f, 72f)
        cubicTo(120f, 70f, 121f, 62f, 118f, 59f)
        cubicTo(115f, 61f, 113f, 66f, 113f, 72f)
        close()
    }
    drawPath(hatLeafL, NavyBlue)
    drawPath(hatLeafR, PrimaryBlue)
}

private fun DrawScope.drawShifoEyesAndBrows(style: ShifoEyeStyle, blinkScaleY: Float) {
    val leftCenter = Offset(94f, 110f)
    val rightCenter = Offset(134f, 110f)
    val arcStroke = Stroke(width = 3.8f, cap = StrokeCap.Round)

    when (style) {
        ShifoEyeStyle.HAPPY_ARC -> {
            drawArc(ShifoRigColors.EyeDark, 195f, 150f, false, Offset(82f, 104f), Size(24f, 18f), style = arcStroke)
            drawArc(ShifoRigColors.EyeDark, 195f, 150f, false, Offset(122f, 104f), Size(24f, 18f), style = arcStroke)
        }
        ShifoEyeStyle.WINK_RIGHT -> {
            drawOpenEye(leftCenter, blinkScaleY, lookOffset = Offset.Zero)
            drawArc(ShifoRigColors.EyeDark, 195f, 150f, false, Offset(122f, 104f), Size(24f, 18f), style = arcStroke)
        }
        ShifoEyeStyle.THINKING -> {
            drawOpenEye(leftCenter, blinkScaleY, lookOffset = Offset(2.5f, -3f))
            drawOpenEye(rightCenter, blinkScaleY, lookOffset = Offset(2.5f, -3f))
            // Curious brow tilt
            drawLine(ShifoRigColors.Outline, Offset(84f, 92f), Offset(102f, 95f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            drawLine(ShifoRigColors.Outline, Offset(126f, 90f), Offset(144f, 88f), strokeWidth = 2.8f, cap = StrokeCap.Round)
        }
        ShifoEyeStyle.CONCERNED -> {
            drawOpenEye(leftCenter, blinkScaleY, lookOffset = Offset(0f, 1f))
            drawOpenEye(rightCenter, blinkScaleY, lookOffset = Offset(0f, 1f))
            drawLine(ShifoRigColors.Outline, Offset(84f, 96f), Offset(102f, 90f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            drawLine(ShifoRigColors.Outline, Offset(126f, 90f), Offset(144f, 96f), strokeWidth = 2.8f, cap = StrokeCap.Round)
        }
        ShifoEyeStyle.OPEN -> {
            drawOpenEye(leftCenter, blinkScaleY, lookOffset = Offset.Zero)
            drawOpenEye(rightCenter, blinkScaleY, lookOffset = Offset.Zero)
        }
    }
}

private fun DrawScope.drawOpenEye(center: Offset, blinkScaleY: Float, lookOffset: Offset) {
    if (blinkScaleY <= 0.2f) {
        drawArc(
            color = ShifoRigColors.EyeDark,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(center.x - 12f, center.y - 4f),
            size = Size(24f, 12f),
            style = Stroke(width = 3.6f, cap = StrokeCap.Round)
        )
        return
    }
    withTransform({
        scale(scaleX = 1f, scaleY = blinkScaleY, pivot = center)
    }) {
        drawOval(ShifoRigColors.EyeDark, Offset(center.x - 11.5f, center.y - 13.5f), Size(23f, 27f))
        drawOval(
            ShifoRigColors.EyeIris,
            Offset(center.x - 8f + lookOffset.x, center.y - 6f + lookOffset.y),
            Size(16f, 17f)
        )
        // Glossy highlights
        drawCircle(Color.White, radius = 4.6f, center = Offset(center.x - 3.5f + lookOffset.x * 0.5f, center.y - 5.5f + lookOffset.y * 0.5f))
        drawCircle(Color.White.copy(alpha = 0.8f), radius = 2.2f, center = Offset(center.x + 4.5f + lookOffset.x * 0.5f, center.y + 5f + lookOffset.y * 0.5f))
    }
}

private fun DrawScope.drawShifoMouthAndNose(style: ShifoMouthStyle, mouthOpenFraction: Float) {
    // Nose
    drawOval(ShifoRigColors.NoseDark, Offset(108f, 118f), Size(12f, 8.5f))
    drawOval(Color.White.copy(alpha = 0.55f), Offset(110f, 119.5f), Size(4.5f, 2.5f))

    val mouthStroke = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when {
        style == ShifoMouthStyle.SPEAKING_O && mouthOpenFraction > 0.08f -> {
            val h = 7f + 13f * mouthOpenFraction
            val w = 13f + 8f * mouthOpenFraction
            val top = 131f - h * 0.25f
            drawOval(ShifoRigColors.MouthInside, Offset(114f - w / 2f, top), Size(w, h))
            drawOval(
                ShifoRigColors.TonguePink,
                Offset(114f - w * 0.34f, top + h * 0.45f),
                Size(w * 0.68f, h * 0.45f)
            )
            drawOval(ShifoRigColors.Outline, Offset(114f - w / 2f, top), Size(w, h), style = mouthStroke)
        }
        style == ShifoMouthStyle.OPEN_CHEERFUL || style == ShifoMouthStyle.LAUGH -> {
            val mouthPath = Path().apply {
                moveTo(100f, 130f)
                quadraticBezierTo(114f, 133f, 128f, 130f)
                cubicTo(126f, 146f, 102f, 146f, 100f, 130f)
                close()
            }
            drawPath(mouthPath, ShifoRigColors.MouthInside)
            drawOval(ShifoRigColors.TonguePink, Offset(106f, 136f), Size(16f, 8f))
            drawPath(mouthPath, ShifoRigColors.Outline, style = mouthStroke)
        }
        style == ShifoMouthStyle.IDLE_SMILE -> {
            val mouthPath = Path().apply {
                moveTo(103f, 131f)
                quadraticBezierTo(114f, 133f, 125f, 131f)
                cubicTo(123f, 142f, 105f, 142f, 103f, 131f)
                close()
            }
            drawPath(mouthPath, ShifoRigColors.MouthInside)
            drawOval(ShifoRigColors.TonguePink, Offset(108f, 135f), Size(12f, 6f))
            drawPath(mouthPath, ShifoRigColors.Outline, style = mouthStroke)
        }
        style == ShifoMouthStyle.FROWN -> {
            drawArc(
                color = ShifoRigColors.Outline,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(102f, 132f),
                size = Size(24f, 14f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
        }
        else -> {
            // Closed warm gentle smile (used for THINKING, COOKING, GOODBYE, WARNING, and stopped speech!)
            drawArc(
                color = ShifoRigColors.Outline,
                startAngle = 18f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = Offset(102f, 126f),
                size = Size(24f, 13f),
                style = Stroke(width = 3.1f, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawShifoBadge(badge: ShifoBadge, accent: Color, pulse: Float, bobY: Float) {
    val floatY = sin(pulse * 2 * PI).toFloat() * 4f + bobY * 0.5f
    when (badge) {
        ShifoBadge.SPARKLE, ShifoBadge.LIKE -> {
            drawSparkleStar(Offset(186f, 64f + floatY), 10f, ShifoRigColors.SparkleGold)
            drawSparkleStar(Offset(44f, 92f - floatY * 0.7f), 6.5f, SkyBlue)
        }
        ShifoBadge.HEART -> {
            val c = Offset(186f, 70f + floatY)
            val heart = Path().apply {
                moveTo(c.x, c.y + 8f)
                cubicTo(c.x - 14f, c.y - 2f, c.x - 10f, c.y - 14f, c.x, c.y - 6f)
                cubicTo(c.x + 10f, c.y - 14f, c.x + 14f, c.y - 2f, c.x, c.y + 8f)
                close()
            }
            drawPath(heart, ShifoRigColors.HeartRed)
        }
        ShifoBadge.QUESTION -> {
            // Orbiting golden thinking dots
            repeat(3) { i ->
                val a = (pulse * 2f * PI + i * 0.8f)
                val x = 186f + cos(a).toFloat() * 8f
                val y = 60f - i * 11f + floatY * 0.5f
                drawCircle(accent.copy(alpha = 0.55f + i * 0.2f), radius = 3.2f + i * 1.1f, center = Offset(x, y))
            }
        }
        ShifoBadge.WARNING -> {
            val c = Offset(186f, 66f + floatY * 0.5f)
            drawCircle(accent.copy(alpha = 0.9f), radius = 12f, center = c)
            drawLine(Color.White, Offset(c.x, c.y - 5.5f), Offset(c.x, c.y + 1.5f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(Color.White, radius = 1.8f, center = Offset(c.x, c.y + 6f))
        }
        ShifoBadge.SOUND_WAVES -> {
            val alpha = 0.45f + 0.5f * sin(pulse * 2 * PI).toFloat().coerceAtLeast(0f)
            val st = Stroke(width = 3f, cap = StrokeCap.Round)
            drawArc(accent.copy(alpha = alpha), -30f, 60f, false, Offset(170f, 88f), Size(32f, 44f), style = st)
            drawArc(accent.copy(alpha = alpha), 150f, 60f, false, Offset(26f, 88f), Size(32f, 44f), style = st)
        }
        ShifoBadge.STEAM -> {
            val st = Stroke(width = 2.6f, cap = StrokeCap.Round)
            val shift = pulse * 10f
            repeat(2) { idx ->
                val sx = 178f + idx * 10f
                val p = Path().apply {
                    moveTo(sx, 96f - shift * 0.5f)
                    cubicTo(sx - 5f, 86f - shift, sx + 5f, 76f - shift, sx, 68f - shift)
                }
                drawPath(p, Color.White.copy(alpha = (1f - pulse) * 0.85f), style = st)
            }
        }
        ShifoBadge.NONE -> Unit
    }
}

private fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticBezierTo(center.x + radius * 0.18f, center.y - radius * 0.18f, center.x + radius, center.y)
        quadraticBezierTo(center.x + radius * 0.18f, center.y + radius * 0.18f, center.x, center.y + radius)
        quadraticBezierTo(center.x - radius * 0.18f, center.y + radius * 0.18f, center.x - radius, center.y)
        quadraticBezierTo(center.x - radius * 0.18f, center.y - radius * 0.18f, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}
