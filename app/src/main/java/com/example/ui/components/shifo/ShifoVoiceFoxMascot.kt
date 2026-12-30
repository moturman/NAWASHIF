package com.example.ui.components.shifo

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp

/**
 * Interactive mood states for the dark-navy voice-first Shifo chef fox mascot.
 */
enum class ShifoVoiceMood {
    IDLE,
    LISTEN,
    THINK,
    SPEAK,
    JOY,
    BYE
}

private val FoxStrokeColor = Color(0xFF0B2A5B)
private val FoxCoatColor = Color(0xFF2F6FD0)
private val FoxWhiteColor = Color(0xFFFFFFFF)
private val FoxTealAccent = Color(0xFF1F7A8C)
private val FoxInnerEarColor = Color(0xFF9CCBFF)
private val FoxCheekColor = Color(0xFFFF9DB0)
private val FoxMouthColor = Color(0xFF8C2F45)
private val FoxShadowColor = Color(0x4D000000)

/**
 * Faithful Jetpack Compose Canvas vector mascot matching the new Shifo voice design.
 * Coordinates are defined in a 240x260 logical space and scaled responsively to container bounds.
 */
@Composable
fun ShifoVoiceFoxMascot(
    mood: ShifoVoiceMood,
    isTalking: Boolean,
    rmsLevel: Float = 0f,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "shifoVoiceFox")

    val bobY by if (reducedMotion) {
        rememberStaticFloat(0f)
    } else if (mood == ShifoVoiceMood.JOY) {
        inf.animateFloat(
            initialValue = 0f,
            targetValue = -18f,
            animationSpec = infiniteRepeatable(
                animation = tween(450, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "joyJump"
        )
    } else {
        inf.animateFloat(
            initialValue = 0f,
            targetValue = -7f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "idleBob"
        )
    }

    val tailAngle by if (reducedMotion) {
        rememberStaticFloat(0f)
    } else {
        inf.animateFloat(
            initialValue = -9f,
            targetValue = 12f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == ShifoVoiceMood.JOY) 250 else 1300,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tailWag"
        )
    }

    val earLeftAngle by if (reducedMotion) {
        rememberStaticFloat(0f)
    } else {
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3400
                    0f at 0
                    0f at 2990
                    -9f at 3160
                    0f at 3400
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "earLeftTwitch"
        )
    }

    val earRightAngle by if (reducedMotion) {
        rememberStaticFloat(0f)
    } else {
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3600
                    0f at 0
                    0f at 3190
                    -9f at 3360
                    0f at 3600
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "earRightTwitch"
        )
    }

    val blinkScaleY by if (reducedMotion) {
        rememberStaticFloat(1f)
    } else {
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3800
                    1f at 0
                    1f at 3530
                    0.1f at 3650
                    1f at 3800
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "eyeBlink"
        )
    }

    val waving = mood == ShifoVoiceMood.SPEAK || mood == ShifoVoiceMood.JOY || mood == ShifoVoiceMood.BYE
    val armWaveAngle by if (reducedMotion || !waving) {
        rememberStaticFloat(0f)
    } else {
        inf.animateFloat(
            initialValue = 0f,
            targetValue = -55f,
            animationSpec = infiniteRepeatable(
                animation = tween(500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "armWave"
        )
    }

    val mouthPulse by if (reducedMotion || !isTalking) {
        rememberStaticFloat(1f)
    } else {
        inf.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(220, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mouthTalk"
        )
    }

    val targetHeadTilt = when (mood) {
        ShifoVoiceMood.LISTEN -> -7f
        ShifoVoiceMood.THINK -> 9f
        else -> 0f
    }
    val headTilt by animateFloatAsState(
        targetValue = targetHeadTilt,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "headTilt"
    )

    val targetEyeShiftX = if (mood == ShifoVoiceMood.THINK) 4f else 0f
    val targetEyeShiftY = if (mood == ShifoVoiceMood.THINK) -6f else 0f
    val eyeShiftX by animateFloatAsState(targetValue = targetEyeShiftX, animationSpec = tween(260), label = "eyeX")
    val eyeShiftY by animateFloatAsState(targetValue = targetEyeShiftY, animationSpec = tween(260), label = "eyeY")

    val isHappyEyes = mood == ShifoVoiceMood.JOY || mood == ShifoVoiceMood.BYE
    val effectiveMouthScaleY = if (isTalking) {
        (mouthPulse * (0.68f + rmsLevel.coerceIn(0f, 1f) * 0.42f)).coerceIn(0.28f, 1.1f)
    } else 1f

    val geometry = remember { ShifoFoxVectorGeometry() }

    Canvas(modifier = modifier) {
        val sx = size.width / 240f
        val sy = size.height / 260f
        val uniformScale = minOf(sx, sy)
        val offsetX = (size.width - 240f * uniformScale) / 2f
        val offsetY = (size.height - 260f * uniformScale) / 2f

        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero)
        }) {
            // Ground shadow
            drawOval(
                color = FoxShadowColor,
                topLeft = Offset(58f, 240f),
                size = Size(124f, 16f)
            )

            translate(left = 0f, top = bobY) {
                // Tail (pivots at 150, 196)
                rotate(degrees = tailAngle, pivot = Offset(150f, 196f)) {
                    drawPath(geometry.tailPath, color = FoxCoatColor)
                    drawPath(geometry.tailPath, color = FoxStrokeColor, style = geometry.strokeMain)
                    drawPath(geometry.tailTipPath, color = FoxWhiteColor)
                    drawPath(geometry.tailTipPath, color = FoxStrokeColor, style = geometry.strokeMain)
                }

                // Feet
                drawPath(geometry.feetPath, color = FoxWhiteColor)
                drawPath(geometry.feetPath, color = FoxStrokeColor, style = geometry.strokeMain)

                // Body coat
                drawPath(geometry.bodyPath, color = FoxCoatColor)
                drawPath(geometry.bodyPath, color = FoxStrokeColor, style = geometry.strokeMain)

                // White belly apron
                drawPath(geometry.bellyPath, color = FoxWhiteColor)
                drawPath(geometry.bellyPath, color = FoxStrokeColor, style = geometry.strokeMain)

                // Teal bowtie
                drawPath(geometry.bowtiePath, color = FoxTealAccent)

                // Left resting arm
                drawPath(geometry.leftArmPath, color = FoxCoatColor)
                drawPath(geometry.leftArmPath, color = FoxStrokeColor, style = geometry.strokeMain)

                // Right waving arm with white paw
                rotate(degrees = armWaveAngle, pivot = Offset(154f, 176f)) {
                    drawPath(geometry.rightArmPath, color = FoxCoatColor)
                    drawPath(geometry.rightArmPath, color = FoxStrokeColor, style = geometry.strokeMain)

                    drawCircle(color = FoxWhiteColor, radius = 11f, center = Offset(172f, 204f))
                    drawCircle(color = FoxStrokeColor, radius = 11f, center = Offset(172f, 204f), style = geometry.strokeMain)
                }

                // Head group (pivots at 120, 160)
                rotate(degrees = headTilt, pivot = Offset(120f, 160f)) {
                    // Left ear
                    rotate(degrees = earLeftAngle, pivot = Offset(80f, 76f)) {
                        drawPath(geometry.leftEarOuter, color = FoxCoatColor)
                        drawPath(geometry.leftEarOuter, color = FoxStrokeColor, style = geometry.strokeMain)
                        drawPath(geometry.leftEarInner, color = FoxInnerEarColor)
                    }

                    // Right ear
                    rotate(degrees = earRightAngle, pivot = Offset(160f, 76f)) {
                        drawPath(geometry.rightEarOuter, color = FoxCoatColor)
                        drawPath(geometry.rightEarOuter, color = FoxStrokeColor, style = geometry.strokeMain)
                        drawPath(geometry.rightEarInner, color = FoxInnerEarColor)
                    }

                    // Main head shape
                    drawPath(geometry.headPath, color = FoxCoatColor)
                    drawPath(geometry.headPath, color = FoxStrokeColor, style = geometry.strokeMain)

                    // White face muzzle mask
                    drawPath(geometry.maskPath, color = FoxWhiteColor)

                    // Rosy blush cheeks
                    val cheekColor = FoxCheekColor.copy(alpha = 0.65f)
                    drawOval(
                        color = cheekColor,
                        topLeft = Offset(70f, 132f),
                        size = Size(20f, 12f)
                    )
                    drawOval(
                        color = cheekColor,
                        topLeft = Offset(150f, 132f),
                        size = Size(20f, 12f)
                    )

                    // Eyes
                    if (isHappyEyes) {
                        drawPath(geometry.happyEyesPath, color = FoxStrokeColor, style = geometry.strokeHappy)
                    } else {
                        withTransform({
                            translate(left = eyeShiftX, top = eyeShiftY)
                            scale(scaleX = 1f, scaleY = blinkScaleY, pivot = Offset(120f, 116f))
                        }) {
                            drawOval(
                                color = FoxStrokeColor,
                                topLeft = Offset(85f, 103f),
                                size = Size(20f, 26f)
                            )
                            drawOval(
                                color = FoxStrokeColor,
                                topLeft = Offset(135f, 103f),
                                size = Size(20f, 26f)
                            )
                            drawCircle(color = FoxWhiteColor, radius = 4f, center = Offset(99f, 110f))
                            drawCircle(color = FoxWhiteColor, radius = 4f, center = Offset(149f, 110f))
                        }
                    }

                    // Nose
                    drawPath(geometry.nosePath, color = FoxStrokeColor)

                    // Mouth
                    if (isTalking) {
                        scale(scaleX = 1f, scaleY = effectiveMouthScaleY, pivot = Offset(120f, 148f)) {
                            drawOval(
                                color = FoxMouthColor,
                                topLeft = Offset(108f, 144f),
                                size = Size(24f, 18f)
                            )
                            drawOval(
                                color = FoxStrokeColor,
                                topLeft = Offset(108f, 144f),
                                size = Size(24f, 18f),
                                style = geometry.strokeMain
                            )
                        }
                    } else {
                        drawPath(geometry.smilePath, color = FoxStrokeColor, style = geometry.strokeMain)
                    }

                    // Chef Hat
                    drawPath(geometry.hatPath, color = FoxWhiteColor)
                    drawPath(geometry.hatPath, color = FoxStrokeColor, style = geometry.strokeMain)

                    // Hat teal flame/leaf emblem
                    drawPath(geometry.emblemPath, color = FoxTealAccent)
                }
            }
        }
    }
}

private class ShifoFoxVectorGeometry {
    val strokeMain = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val strokeHappy = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val tailPath = Path().apply {
        moveTo(150f, 208f)
        cubicTo(196f, 220f, 232f, 188f, 224f, 134f)
        cubicTo(206f, 150f, 190f, 146f, 182f, 166f)
        cubicTo(176f, 182f, 164f, 188f, 148f, 184f)
        close()
    }
    val tailTipPath = Path().apply {
        moveTo(224f, 134f)
        cubicTo(206f, 150f, 190f, 146f, 184f, 163f)
        cubicTo(202f, 172f, 222f, 164f, 224f, 134f)
        close()
    }
    val feetPath = Path().apply {
        moveTo(90f, 222f)
        lineTo(90f, 240f)
        quadraticTo(74f, 250f, 98f, 250f)
        lineTo(110f, 250f)
        lineTo(114f, 226f)
        moveTo(150f, 222f)
        lineTo(150f, 240f)
        quadraticTo(166f, 250f, 142f, 250f)
        lineTo(130f, 250f)
        lineTo(126f, 226f)
    }
    val bodyPath = Path().apply {
        moveTo(82f, 160f)
        quadraticTo(70f, 226f, 90f, 232f)
        lineTo(150f, 232f)
        quadraticTo(170f, 226f, 158f, 160f)
        close()
    }
    val bellyPath = Path().apply {
        moveTo(96f, 164f)
        lineTo(144f, 164f)
        lineTo(154f, 226f)
        quadraticTo(120f, 240f, 86f, 226f)
        close()
    }
    val bowtiePath = Path().apply {
        moveTo(120f, 208f)
        cubicTo(104f, 200f, 104f, 186f, 106f, 180f)
        quadraticTo(120f, 186f, 120f, 208f)
        quadraticTo(120f, 186f, 134f, 180f)
        cubicTo(136f, 186f, 136f, 200f, 120f, 208f)
        close()
    }
    val leftArmPath = Path().apply {
        moveTo(86f, 172f)
        quadraticTo(58f, 186f, 66f, 206f)
        quadraticTo(78f, 212f, 90f, 190f)
    }
    val rightArmPath = Path().apply {
        moveTo(154f, 172f)
        quadraticTo(182f, 186f, 174f, 206f)
        quadraticTo(162f, 212f, 150f, 190f)
    }
    val leftEarOuter = Path().apply {
        moveTo(68f, 92f)
        lineTo(38f, 34f)
        quadraticTo(80f, 42f, 100f, 66f)
        close()
    }
    val leftEarInner = Path().apply {
        moveTo(66f, 76f)
        lineTo(52f, 48f)
        lineTo(84f, 62f)
        close()
    }
    val rightEarOuter = Path().apply {
        moveTo(172f, 92f)
        lineTo(202f, 34f)
        quadraticTo(160f, 42f, 140f, 66f)
        close()
    }
    val rightEarInner = Path().apply {
        moveTo(174f, 76f)
        lineTo(188f, 48f)
        lineTo(156f, 62f)
        close()
    }
    val headPath = Path().apply {
        moveTo(120f, 58f)
        cubicTo(76f, 58f, 56f, 88f, 58f, 116f)
        lineTo(40f, 134f)
        lineTo(66f, 140f)
        quadraticTo(82f, 172f, 120f, 172f)
        quadraticTo(158f, 172f, 174f, 140f)
        lineTo(200f, 134f)
        lineTo(182f, 116f)
        cubicTo(184f, 88f, 164f, 58f, 120f, 58f)
        close()
    }
    val maskPath = Path().apply {
        moveTo(120f, 102f)
        quadraticTo(104f, 80f, 82f, 94f)
        quadraticTo(60f, 116f, 70f, 138f)
        quadraticTo(88f, 166f, 120f, 166f)
        quadraticTo(152f, 166f, 170f, 138f)
        quadraticTo(180f, 116f, 158f, 94f)
        quadraticTo(136f, 80f, 120f, 102f)
        close()
    }
    val happyEyesPath = Path().apply {
        moveTo(84f, 118f)
        quadraticTo(95f, 104f, 106f, 118f)
        moveTo(134f, 118f)
        quadraticTo(145f, 104f, 156f, 118f)
    }
    val nosePath = Path().apply {
        moveTo(111f, 131f)
        quadraticTo(120f, 125f, 129f, 131f)
        quadraticTo(126f, 140f, 120f, 140f)
        quadraticTo(114f, 140f, 111f, 131f)
        close()
    }
    val smilePath = Path().apply {
        moveTo(106f, 147f)
        quadraticTo(120f, 161f, 134f, 147f)
    }
    val hatPath = Path().apply {
        moveTo(88f, 62f)
        cubicTo(54f, 56f, 60f, 14f, 96f, 24f)
        cubicTo(102f, 0f, 140f, 0f, 146f, 24f)
        cubicTo(182f, 14f, 186f, 56f, 152f, 62f)
        lineTo(152f, 76f)
        lineTo(88f, 76f)
        close()
    }
    val emblemPath = Path().apply {
        moveTo(120f, 72f)
        quadraticTo(108f, 67f, 110f, 56f)
        quadraticTo(120f, 60f, 120f, 72f)
        quadraticTo(120f, 60f, 130f, 56f)
        quadraticTo(132f, 67f, 120f, 72f)
        close()
    }
}

/**
 * 13-bar centered audio waveform matching the HTML design heights & staggered rhythm.
 */
@Composable
fun ShifoVoiceWaveformBars(
    activeColor: Color,
    isLive: Boolean,
    rmsLevel: Float = 0f,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val heights = listOf(14f, 26f, 40f, 22f, 52f, 34f, 56f, 30f, 48f, 20f, 38f, 24f, 12f)
    val inf = rememberInfiniteTransition(label = "shifoWaveform13")

    Row(
        modifier = modifier.height(56.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEachIndexed { idx, baseHeight ->
            val factor by if (reducedMotion || !isLive) {
                rememberStaticFloat(1f)
            } else {
                val delayMs = (idx % 5) * 120
                inf.animateFloat(
                    initialValue = 0.3f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 700, delayMillis = delayMs, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "waveBar_$idx"
                )
            }
            val rmsBoost = if (isLive && rmsLevel > 0.05f) {
                0.72f + rmsLevel.coerceIn(0f, 1f) * 0.45f
            } else 1f
            val h = if (isLive) {
                (baseHeight * factor * rmsBoost).coerceIn(6f, 56f).dp
            } else {
                6.dp
            }
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(3.dp))
                    .background(activeColor)
            )
        }
    }
}

@Composable
private fun rememberStaticFloat(value: Float): androidx.compose.runtime.State<Float> =
    androidx.compose.runtime.remember(value) { androidx.compose.runtime.mutableFloatStateOf(value) }
