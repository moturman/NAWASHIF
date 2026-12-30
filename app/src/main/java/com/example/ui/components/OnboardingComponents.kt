package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.OnboardingMotionTokens
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable onboarding slide layout enforcing an identical visual skeleton on every page:
 * Illustration (~42% of available height) -> Title (24.sp bold) -> Description (15.5.sp high contrast).
 * Keeps spacing on the 8.dp grid and respects RTL/LTR + compact viewports.
 */
@Composable
fun OnboardingPage(
    title: String,
    description: String,
    isActive: Boolean,
    pageKey: Any,
    modifier: Modifier = Modifier,
    illustrationFraction: Float = OnboardingMotionTokens.ILLUSTRATION_HEIGHT_FRACTION,
    illustration: @Composable BoxScope.(stageHeight: Dp) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = OnboardingMotionTokens.Spacing.md)
    ) {
        // Reserve ~42% of full onboarding viewport for the illustration stage
        val stageHeight = (maxHeight * illustrationFraction).coerceIn(200.dp, 360.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stageHeight),
                contentAlignment = Alignment.Center
            ) {
                illustration(stageHeight)
            }

            Spacer(Modifier.height(OnboardingMotionTokens.Spacing.md))

            StaggeredText(
                title = title,
                description = description,
                isActive = isActive,
                key = pageKey
            )
        }
    }
}

/**
 * GPU-only horizontal parallax wrapper moving child artwork at ~0.6x of the pager offset.
 */
@Composable
fun ParallaxIllustration(
    pageOffset: Float,
    modifier: Modifier = Modifier,
    parallaxFactor: Float = OnboardingMotionTokens.ILLUSTRATION_PARALLAX_FACTOR,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    Box(
        modifier = modifier.graphicsLayer {
            if (!reducedMotion) {
                // Moves opposite the swipe slightly behind the page at ~0.6x of page offset
                translationX = -pageOffset * size.width * (1f - parallaxFactor) * 0.45f
                val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                val s = 1f - absOffset * 0.04f
                scaleX = s
                scaleY = s
            }
        },
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Title (24.sp Bold) + Description (15.5.sp, high contrast >= 4.5:1) with
 * fade + translateY(16.dp) and 80ms stagger between title and description.
 */
@Composable
fun StaggeredText(
    title: String,
    description: String,
    isActive: Boolean,
    key: Any,
    modifier: Modifier = Modifier,
    titleColor: Color = LocalGlassColors.current.textPrimary,
    descriptionColor: Color = if (LocalGlassColors.current.isDark) {
        Color(0xFFD6E6F2)
    } else {
        Color(0xFF284154)
    }
) {
    val reducedMotion = LocalReducedMotion.current
    val titleProgress = remember(key) { Animatable(if (reducedMotion) 1f else 0f) }
    val descProgress = remember(key) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(isActive, key, reducedMotion) {
        if (reducedMotion) {
            titleProgress.snapTo(1f)
            descProgress.snapTo(1f)
        } else if (isActive) {
            titleProgress.snapTo(0f)
            descProgress.snapTo(0f)
            launch {
                titleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = OnboardingMotionTokens.standardTween(
                        durationMs = OnboardingMotionTokens.Durations.TEXT_ENTER_MS,
                        reducedMotion = false
                    )
                )
            }
            launch {
                delay(OnboardingMotionTokens.Durations.TEXT_STAGGER_MS)
                descProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = OnboardingMotionTokens.standardTween(
                        durationMs = OnboardingMotionTokens.Durations.TEXT_ENTER_MS,
                        reducedMotion = false
                    )
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .padding(horizontal = OnboardingMotionTokens.Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 24.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold
            ),
            color = titleColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                alpha = titleProgress.value
                translationY = (1f - titleProgress.value) * 16.dp.toPx()
            }
        )

        Spacer(Modifier.height(OnboardingMotionTokens.Spacing.xs))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Normal
            ),
            color = descriptionColor,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                alpha = descProgress.value
                translationY = (1f - descProgress.value) * 16.dp.toPx()
            }
        )
    }
}

/**
 * Animates an integer counter from [initialValue] to [targetValue] (e.g. 0 -> 750)
 * when [triggerKey] changes or becomes active. Respects reduced motion.
 */
@Composable
fun AnimatedCounter(
    targetValue: Int,
    triggerKey: Any? = targetValue,
    initialValue: Int = 0,
    isActive: Boolean = true,
    durationMs: Int = OnboardingMotionTokens.Durations.CALORIE_COUNTER_MS,
    formatter: (Int) -> String = { it.toString() },
    content: @Composable (formattedValue: String, rawValue: Int) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val resolvedTarget = if (isActive || reducedMotion) targetValue else initialValue
    val animated by animateIntAsState(
        targetValue = resolvedTarget,
        animationSpec = OnboardingMotionTokens.standardTween(
            durationMs = durationMs,
            reducedMotion = reducedMotion
        ),
        label = "animatedCounter_$triggerKey"
    )
    content(formatter(animated), animated)
}

/**
 * Fixed-count page indicator matching the slide count exactly.
 * The active dot morphs smoothly into a pill using spring physics.
 */
@Composable
fun PillPageIndicator(
    pageCount: Int,
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dotTestTagPrefix: String = "auth_slide_dot_",
    activeColor: Color = if (LocalGlassColors.current.isDark) SuccessMint else PrimaryBlue,
    inactiveColor: Color = LocalGlassColors.current.textSecondary.copy(alpha = 0.34f)
) {
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(OnboardingMotionTokens.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val dotWidth by animateDpAsState(
                targetValue = if (isSelected) 28.dp else 8.dp,
                animationSpec = OnboardingMotionTokens.pillSpring(reducedMotion),
                label = "pillDotWidth_$index"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onSelectPage(index) }
                    .padding(horizontal = 4.dp, vertical = 12.dp)
                    .testTag("$dotTestTagPrefix$index"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(if (isSelected) activeColor else inactiveColor)
                )
            }
        }
    }
}

/**
 * Consistent primary dark-blue glass button used identically across Splash and all
 * onboarding slides (no white variant). Crossfades label changes and scales to 0.97 on press.
 */
@Composable
fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    showArrow: Boolean = true,
    testTag: String = "start_journey_button"
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) OnboardingMotionTokens.BUTTON_PRESSED_SCALE else 1f,
        animationSpec = OnboardingMotionTokens.standardTween(
            durationMs = OnboardingMotionTokens.Durations.BUTTON_PRESS_MS,
            reducedMotion = reducedMotion
        ),
        label = "onboardingBtnScale"
    )

    val buttonBrush = Brush.horizontalGradient(listOf(PrimaryBlue, NavyBlue))
    Surface(
        onClick = { if (!isLoading) onClick() },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(OnboardingMotionTokens.Radii.large),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(OnboardingMotionTokens.Radii.large))
            .background(buttonBrush)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = OnboardingMotionTokens.Spacing.md)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = PureWhite,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                AnimatedContent(
                    targetState = text,
                    transitionSpec = {
                        fadeIn(
                            OnboardingMotionTokens.standardTween(
                                durationMs = OnboardingMotionTokens.Durations.BUTTON_LABEL_CROSSFADE_MS,
                                reducedMotion = reducedMotion
                            )
                        ) togetherWith fadeOut(
                            OnboardingMotionTokens.standardTween(
                                durationMs = OnboardingMotionTokens.Durations.BUTTON_LABEL_CROSSFADE_MS,
                                reducedMotion = reducedMotion
                            )
                        )
                    },
                    label = "onboardingBtnLabel"
                ) { label ->
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = PureWhite,
                            maxLines = 1
                        )
                        if (showArrow) {
                            Spacer(Modifier.width(OnboardingMotionTokens.Spacing.xs))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Drop-in slot for a real Lottie or Rive Shifo mascot animation asset.
 *
 * To upgrade to a real animated mascot later:
 * 1. Add your Lottie file to `app/src/main/res/raw/shifo_idle.json` (with `lottie-compose`)
 *    OR your Rive file to `app/src/main/res/raw/shifo_idle.riv` (with `rive-android`).
 * 2. Replace the placeholder [Image] inside the bobbing [Box] below with your
 *    `LottieAnimation(...)` or `RiveAnimation(...)` composable.
 *
 * Until then, displays `R.drawable.shifo_mascot_logo` with a gentle idle bobbing motion
 * and soft glass halo that pauses automatically when reduced motion is enabled.
 */
@Composable
fun ShifoMascotAnimationSlot(
    size: Dp,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val bobOffsetY = if (reducedMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "shifoSlotBob")
        infinite.animateFloat(
            initialValue = -6f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = OnboardingMotionTokens.Durations.MASCOT_BOB_LOOP_MS,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shifoBobY"
        ).value
    }

    Box(
        modifier = modifier
            .size(size + 32.dp)
            .testTag("shifo_animation_slot"),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient glass ring (subdued glow)
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            SkyBlue.copy(alpha = 0.20f),
                            PrimaryBlue.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .border(1.dp, SkyBlue.copy(alpha = 0.28f), CircleShape)
        )

        // Placeholder mascot artwork with gentle idle bobbing (swap for Lottie/Rive here)
        Image(
            painter = painterResource(id = R.drawable.shifo_mascot_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationY = bobOffsetY.dp.toPx() * 0.55f
                }
        )
    }
}

/**
 * Shared footer chrome wrapping bottom navigation bar insets for onboarding controls.
 */
@Composable
fun OnboardingBottomChrome(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                horizontal = OnboardingMotionTokens.Spacing.md,
                vertical = OnboardingMotionTokens.Spacing.sm
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}
