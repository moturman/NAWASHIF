package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.ui.ActionState
import com.example.ui.components.PrototypeViewportFrame
import com.example.ui.components.ThemeCircleToggle
import com.example.ui.components.shifo.ShifoRigCanvas
import com.example.ui.components.shifo.ShifoState
import com.example.ui.theme.ArcticBorder
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.rememberAnimatedPrototypePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Clean, calm, trustworthy Arctic Blue Login screen for Nawashef 3.0.
 * Features balanced official logo, brief Shifo greeting wave, Google Sign-In primary button,
 * Continue as Guest secondary action, and Privacy & Terms link with zero marketing clutter.
 * Preserves Firebase Authentication & Google Sign-In flow verbatim.
 */
@Composable
fun LoginGateScreen(
    themeMode: ThemeMode,
    language: AppLanguage,
    actionState: ActionState = ActionState.Idle,
    onBack: (() -> Unit)? = null,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    showDebugReplay: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val isArabic = LocalIsArabic.current
    val palette = rememberAnimatedPrototypePalette(themeMode = themeMode, reducedMotion = reducedMotion)
    var showLegalSheet by remember { mutableStateOf(false) }

    var shifoState by remember { mutableStateOf(ShifoState.GREETING) }
    val logoAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val shifoAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val textAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val ctaAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            logoAnim.snapTo(1f)
            shifoAnim.snapTo(1f)
            textAnim.snapTo(1f)
            ctaAnim.snapTo(1f)
            shifoState = ShifoState.IDLE
        } else {
            launch { logoAnim.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
            launch { shifoAnim.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
            launch {
                delay(120L)
                textAnim.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            }
            launch {
                delay(220L)
                ctaAnim.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
            }
            // Brief welcoming wave then calm idle so animations never distract sign-in
            delay(2100L)
            shifoState = ShifoState.IDLE
        }
    }

    LaunchedEffect(actionState) {
        when (actionState) {
            is ActionState.Error -> shifoState = ShifoState.WARNING
            is ActionState.Success -> shifoState = ShifoState.SUCCESS
            else -> Unit
        }
    }

    PrototypeViewportFrame(
        palette = palette,
        themeMode = themeMode,
        onThemeChange = onThemeChange,
        showDebugReplay = showDebugReplay
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("login_gate_screen")
        ) {
            // Top bar: Back button (if nested) or spacer, plus Language & Theme toggles (48dp safe touch targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(1.dp, palette.bd, CircleShape)
                            .testTag("login_gate_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = palette.ink
                        )
                    }
                } else {
                    Surface(
                        onClick = {
                            onLanguageChange(
                                if (isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                            )
                        },
                        shape = RoundedCornerShape(22.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.bd),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .testTag("login_lang_toggle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = if (isArabic) "EN" else "AR",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink
                            )
                        }
                    }
                }

                ThemeCircleToggle(
                    themeMode = themeMode,
                    onToggle = {
                        onThemeChange(if (palette.isDarkGlass) ThemeMode.LIGHT else ThemeMode.DARK)
                    },
                    compact = true
                )
            }

            // Centered scrollable login content (safe on small screens & large font scales)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 24.dp, start = 24.dp, end = 24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    // Balanced official Nawashef logo
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .graphicsLayer {
                                val s = 0.84f + 0.16f * logoAnim.value
                                scaleX = s
                                scaleY = s
                                alpha = logoAnim.value.coerceIn(0f, 1f)
                            }
                            .size(72.dp)
                            .shadow(
                                elevation = if (palette.isDarkGlass) 12.dp else 6.dp,
                                shape = RoundedCornerShape(22.dp),
                                ambientColor = NavyBlue.copy(alpha = 0.18f),
                                spotColor = PrimaryBlue.copy(alpha = 0.18f)
                            )
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.5.dp, palette.bd, RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_launcher_logo),
                            contentDescription = if (isArabic) "شعار نواشف الرسمي" else "Official Nawashef Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Brief Shifo greeting animation (tap head/tail interactive too!)
                    Box(
                        modifier = Modifier.graphicsLayer {
                            translationY = (14.dp * (1f - shifoAnim.value)).toPx()
                            alpha = shifoAnim.value.coerceIn(0f, 1f)
                        }
                    ) {
                        ShifoRigCanvas(
                            state = shifoState,
                            size = 136.dp,
                            showAura = true,
                            onTapHead = { shifoState = ShifoState.HAPPY },
                            onTapTail = { shifoState = ShifoState.SUCCESS }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Title + concise subtitle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer {
                            translationY = (12.dp * (1f - textAnim.value)).toPx()
                            alpha = textAnim.value.coerceIn(0f, 1f)
                        }
                    ) {
                        Text(
                            text = if (isArabic) "أهلاً بك في نواشف" else "Welcome to Nawashef",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isArabic) {
                                "رفيقك الذكي للأكل الصحي والوصفات المتوازنة."
                            } else {
                                "Your smart companion for healthy eating."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mut,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(26.dp))

                    // Action Card (Google Sign-In + Continue as Guest)
                    val isLoading = actionState is ActionState.Loading
                    val googleInteraction = remember { MutableInteractionSource() }
                    val googlePressed by googleInteraction.collectIsPressedAsState()
                    val googleScale by animateFloatAsState(
                        targetValue = if (googlePressed && !reducedMotion && !isLoading) 0.97f else 1f,
                        animationSpec = tween(120),
                        label = "googleBtnScale"
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY = (16.dp * (1f - ctaAnim.value)).toPx()
                                alpha = ctaAnim.value.coerceIn(0f, 1f)
                            }
                    ) {
                        if (actionState is ActionState.Error) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ErrorCoral.copy(alpha = if (palette.isDarkGlass) 0.18f else 0.10f),
                                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (palette.isDarkGlass) Color(0xFFFF8A8A) else ErrorCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = actionState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (palette.isDarkGlass) Color(0xFFFFB4B4) else ErrorCoral,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Primary Google Sign-In Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .height(54.dp)
                                .graphicsLayer {
                                    scaleX = googleScale
                                    scaleY = googleScale
                                }
                                .shadow(
                                    elevation = 4.dp,
                                    shape = RoundedCornerShape(27.dp),
                                    ambientColor = NavyBlue.copy(alpha = 0.16f),
                                    spotColor = PrimaryBlue.copy(alpha = 0.22f)
                                )
                                .clip(RoundedCornerShape(27.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (palette.isDarkGlass) listOf(PrimaryBlue, SkyBlue)
                                        else listOf(NavyBlue, PrimaryBlue)
                                    )
                                )
                                .clickable(
                                    enabled = !isLoading,
                                    interactionSource = googleInteraction,
                                    indication = androidx.compose.material3.ripple(color = PureWhite),
                                    onClick = onGoogleSignIn
                                )
                                .testTag("login_google_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "المتابعة باستخدام Google" else "Continue with Google",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite
                                    )
                                }
                            }
                        }

                        // Secondary Guest Button
                        Surface(
                            onClick = onContinueAsGuest,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(27.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, if (palette.isDarkGlass) palette.bd else ArcticBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .height(52.dp)
                                .testTag("login_continue_guest_button")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = if (isArabic) "المتابعة كضيف" else "Continue as Guest",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.ink
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    // Subtle privacy reassurance + clickable Terms & Privacy link
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLegalSheet = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("login_legal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.mut,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isArabic) "الخصوصية والشروط" else "Privacy & Terms",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.mut,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showLegalSheet) {
        LegalAndPrivacyBottomSheet(isArabic = isArabic, onDismiss = { showLegalSheet = false })
    }
}
