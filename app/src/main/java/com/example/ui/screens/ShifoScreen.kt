package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.VoiceConnectionState
import com.example.data.ai.VoiceConversationManager
import com.example.data.ai.VoiceSessionState
import com.example.data.model.ShifoMessage
import com.example.ui.UiState
import com.example.ui.components.shifo.ShifoVoiceFoxMascot
import com.example.ui.components.shifo.ShifoVoiceMood
import com.example.ui.components.shifo.ShifoVoiceWaveformBars
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

// Signature dark-navy voice-first palette from the Shifo redesign specification
private val ShifoBgNavy = Color(0xFF031229)
private val ShifoBtnSurface = Color(0xFF0C2443)
private val ShifoPopoverBg = Color(0xFF12305A)
private val ShifoChipBg = Color(0xFF0A203D)
private val ShifoChipBorder = Color(0xFF234873)
private val ShifoTextPrimary = Color(0xFFF2F8FF)
private val ShifoTextMuted = Color(0xFF9DB8D6)
private val ShifoListenColor = Color(0xFF5CCBF5)
private val ShifoThinkColor = Color(0xFFB7A6FF)
private val ShifoSpeakColor = Color(0xFF63E0B0)
private val ShifoEndRed = Color(0xFFB83A34)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShifoScreen(
    messagesState: UiState<List<ShifoMessage>>,
    streamingText: String?,
    isThinking: Boolean,
    shifoError: String?,
    onSendMessage: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSaveMessageAsRecipe: (String) -> Unit,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val isArabic = LocalIsArabic.current
    val reducedMotion = LocalReducedMotion.current

    var inputText by remember { mutableStateOf("") }
    var lastUserPrompt by remember { mutableStateOf<String?>(null) }
    var lastFailedPrompt by remember { mutableStateOf<String?>(null) }
    var isTyping by remember { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }
    var isEnded by remember { mutableStateOf(false) }
    var isPetJoy by remember { mutableStateOf(false) }
    var petTriggerCount by remember { mutableIntStateOf(0) }
    var showVoicePickerSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var autoSpeakReplies by remember { mutableStateOf(true) }
    var mutedReplyHighlight by remember { mutableStateOf(false) }
    var micPermissionError by remember { mutableStateOf<String?>(null) }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }
    var backDispatched by remember { mutableStateOf(false) }

    val voiceManager = remember(context) {
        VoiceConversationManager(context) { spokenText ->
            isEnded = false
            mutedReplyHighlight = false
            lastUserPrompt = spokenText
            lastFailedPrompt = spokenText
            autoSpeakReplies = true
            onSendMessage(spokenText)
        }
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    LaunchedEffect(isArabic) {
        voiceManager.refreshTtsCapabilities(isArabic)
    }

    // Petting Shifo triggers a joyful 1.4s animation burst matching the design prototype
    LaunchedEffect(petTriggerCount) {
        if (petTriggerCount > 0) {
            isPetJoy = true
            delay(1400L)
            isPetJoy = false
        }
    }

    val voiceState by voiceManager.state.collectAsStateWithLifecycle()
    val connectionState by voiceManager.connectionState.collectAsStateWithLifecycle()
    val partialTranscript by voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by voiceManager.rmsLevel.collectAsStateWithLifecycle()
    val isMuted by voiceManager.isMuted.collectAsStateWithLifecycle()
    val voiceError by voiceManager.errorMessage.collectAsStateWithLifecycle()
    val voicePresets by voiceManager.availableVoices.collectAsStateWithLifecycle()
    val selectedVoiceId by voiceManager.selectedVoiceId.collectAsStateWithLifecycle()
    val voiceCaps by voiceManager.capabilities.collectAsStateWithLifecycle()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val lastModelReply = messages.lastOrNull { it.role == "model" }?.text
    var initialLoadedCount by remember { mutableIntStateOf(-1) }

    LaunchedEffect(messages.size, streamingText, isThinking, isMuted) {
        if (initialLoadedCount < 0 && messagesState is UiState.Success) {
            initialLoadedCount = messages.size
        } else if (
            !isThinking &&
            streamingText == null &&
            messages.size > initialLoadedCount
        ) {
            initialLoadedCount = messages.size
            val last = messages.lastOrNull()
            if (last != null && last.role == "model") {
                isEnded = false
                if (isMuted) {
                    mutedReplyHighlight = true
                } else if (autoSpeakReplies) {
                    mutedReplyHighlight = false
                    voiceManager.speak(last.text, isArabic)
                }
            }
        }
    }

    LaunchedEffect(isThinking) {
        if (isThinking) {
            isEnded = false
            voiceManager.setProcessing()
        } else if (voiceState == VoiceSessionState.PROCESSING && !autoSpeakReplies) {
            voiceManager.resumeReadyState()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            isEnded = false
            isTyping = false
            isMenuOpen = false
            mutedReplyHighlight = false
            autoSpeakReplies = true
            voiceManager.startListening(isArabic)
        } else {
            voiceManager.setPermissionDenied(isArabic)
            micPermissionError = if (isArabic) {
                "تم رفض إذن الميكروفون. يمكنك الكتابة عبر زر لوحة المفاتيح أو منح الإذن من الإعدادات."
            } else {
                "Microphone permission denied. Tap the keyboard button to type instead."
            }
        }
    }

    fun startVoiceCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionError = null
            isEnded = false
            isTyping = false
            isMenuOpen = false
            mutedReplyHighlight = false
            autoSpeakReplies = true
            voiceManager.startListening(isArabic)
        } else {
            voiceManager.setPermissionRequesting()
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun submitPrompt(raw: String, closeTyping: Boolean = true) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || isThinking) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isEnded = false
        isMenuOpen = false
        if (closeTyping) isTyping = false
        mutedReplyHighlight = isMuted
        autoSpeakReplies = !isMuted
        lastUserPrompt = trimmed
        lastFailedPrompt = trimmed
        inputText = ""
        voiceManager.interruptAndReset()
        onSendMessage(trimmed)
    }

    fun endConversation() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        voiceManager.interruptAndReset()
        isMenuOpen = false
        isTyping = false
        mutedReplyHighlight = false
        isEnded = true
    }

    // Back closes active overlays before navigating away
    BackHandler(enabled = isMenuOpen || isTyping || showHistorySheet || showVoicePickerSheet) {
        when {
            showVoicePickerSheet -> showVoicePickerSheet = false
            showHistorySheet -> showHistorySheet = false
            isMenuOpen -> isMenuOpen = false
            isTyping -> isTyping = false
        }
    }

    // Derive cohesive voice-first visual state
    val isListeningNow = !isEnded && voiceState == VoiceSessionState.LISTENING
    val isThinkingNow = !isEnded && (isThinking || voiceState == VoiceSessionState.PROCESSING)
    val isSpeakingNow = !isEnded && (voiceState == VoiceSessionState.SPEAKING || (mutedReplyHighlight && !isListeningNow && !isThinkingNow && !lastModelReply.isNullOrBlank()))

    val targetAccent = when {
        isEnded -> ShifoTextMuted
        isThinkingNow -> ShifoThinkColor
        isSpeakingNow -> ShifoSpeakColor
        else -> ShifoListenColor
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(320),
        label = "shifoAccent"
    )

    val mood = when {
        isPetJoy -> ShifoVoiceMood.JOY
        isEnded -> ShifoVoiceMood.BYE
        isThinkingNow -> ShifoVoiceMood.THINK
        isSpeakingNow -> ShifoVoiceMood.SPEAK
        isListeningNow -> ShifoVoiceMood.LISTEN
        else -> ShifoVoiceMood.IDLE
    }
    val isTalkingMouth = !isPetJoy && !isEnded && voiceState == VoiceSessionState.SPEAKING && !isMuted
    val isWaveLive = !isEnded && (isListeningNow || (voiceState == VoiceSessionState.SPEAKING && !isMuted))

    val statusText = when {
        isEnded -> if (isArabic) "انتهت المحادثة" else "Conversation ended"
        connectionState == VoiceConnectionState.REQUESTING_PERMISSION ->
            if (isArabic) "بانتظار إذن الميكروفون…" else "Requesting mic permission…"
        isThinkingNow -> if (isArabic) "أفكّر…" else "Thinking…"
        isSpeakingNow && isMuted -> if (isArabic) "رد شيفو (صامت)" else "Shifo replied (muted)"
        isSpeakingNow -> if (isArabic) "شيفو يتحدث" else "Shifo is speaking"
        isListeningNow -> if (isArabic) "أستمع إليك…" else "Listening…"
        else -> if (isArabic) "جاهز للمحادثة" else "Ready to talk"
    }

    val captionText = when {
        isEnded -> if (isArabic) "صحتين! ارجع وقت ما بدك" else "Enjoy! Come back anytime"
        isListeningNow && partialTranscript.isNotBlank() -> "«$partialTranscript»"
        isListeningNow -> if (isArabic) "تفضّل، أنا أسمعك" else "Go ahead, I'm listening"
        isThinkingNow && !streamingText.isNullOrBlank() -> streamingText
        isThinkingNow && !lastUserPrompt.isNullOrBlank() -> "«$lastUserPrompt»"
        isThinkingNow -> if (isArabic) "لحظة من فضلك…" else "Just a moment…"
        !streamingText.isNullOrBlank() -> streamingText
        !lastModelReply.isNullOrBlank() -> lastModelReply
        else -> if (isArabic) {
            "اضغط المايك للتحدث، أو اختر اقتراحاً بالأسفل"
        } else {
            "Tap the mic to speak, or choose a quick suggestion below"
        }
    }

    val hintText = when {
        isEnded -> if (isArabic) "اضغط المايك للبدء من جديد" else "Tap the mic to start again"
        isListeningNow -> if (isArabic) "اضغط المايك عند الانتهاء" else "Tap mic when you finish"
        isThinkingNow -> if (isArabic) "لحظة من فضلك" else "One moment please"
        voiceState == VoiceSessionState.SPEAKING -> if (isArabic) "اضغط للمقاطعة والتحدث" else "Tap to interrupt & speak"
        else -> if (isArabic) "اضغط المايك للتحدث مع شيفو" else "Tap the mic to talk with Shifo"
    }

    val quickMealPrompt = if (isArabic) {
        "اقترح لي وجبة صحية سريعة لهدفي"
    } else {
        "Suggest a quick healthy meal for my goal"
    }
    val quickRecipePrompt = if (isArabic) {
        "اقترح لي وصفة صحية من مكونات بسيطة متوفرة في المنزل (دجاج، أرز، سبانخ)"
    } else {
        "Create a healthy recipe using simple ingredients like chicken, rice, and spinach"
    }

    val activeError = micPermissionError ?: shifoError ?: voiceError

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ShifoBgNavy,
                        Color(0xFF041734),
                        ShifoBgNavy
                    )
                )
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        event.changes.forEach { change ->
                            if (!change.isConsumed) change.consume()
                        }
                    }
                }
            }
            .testTag("shifo_screen_root")
    ) {
        // Subtle atmospheric glow tinted by active Shifo state
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 120.dp)
                .size(340.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row: Back | Title + Remaining Quota | Voice Settings Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        if (!backDispatched) {
                            backDispatched = true
                            voiceManager.interruptAndReset()
                            onBack()
                        }
                    },
                    shape = CircleShape,
                    color = ShifoBtnSurface,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("shifo_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = ShifoTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isArabic) "شيفو الذكي" else "Shifo AI",
                        color = ShifoTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "متبقي ${voiceCaps.remainingDailyTurns} من ${voiceCaps.maxDailyTurns}"
                        } else {
                            "${voiceCaps.remainingDailyTurns} of ${voiceCaps.maxDailyTurns} left"
                        },
                        color = ShifoTextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.testTag("shifo_quota_label")
                    )
                }

                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isMenuOpen = !isMenuOpen
                    },
                    shape = CircleShape,
                    color = if (isMenuOpen) ShifoPopoverBg else ShifoBtnSurface,
                    border = if (isMenuOpen) BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)) else null,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("shifo_voice_menu_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = if (isArabic) "إعدادات الصوت" else "Voice settings",
                            tint = ShifoTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Main Voice Stage (scales gracefully on compact screens)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val compactHeight = maxHeight < 460.dp
                val ringBoxSize = if (compactHeight) 220.dp else 292.dp
                val foxW = if (compactHeight) 172.dp else 224.dp
                val foxH = if (compactHeight) 186.dp else 244.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp, Alignment.CenterVertically)
                ) {
                    // Pulsing concentric rings + Interactive Fox Mascot
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(ringBoxSize)
                    ) {
                        val pulseTransition = rememberInfiniteTransition(label = "shifoRings")
                        val outerScale by if (reducedMotion || isEnded) {
                            remember { mutableStateOf(1f) }
                        } else {
                            pulseTransition.animateFloat(
                                initialValue = 0.94f,
                                targetValue = 1.04f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1800, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "outerRingScale"
                            )
                        }
                        val outerAlpha by if (reducedMotion || isEnded) {
                            remember { mutableStateOf(0.35f) }
                        } else {
                            pulseTransition.animateFloat(
                                initialValue = 0.45f,
                                targetValue = 0.95f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1800, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "outerRingAlpha"
                            )
                        }
                        val innerScale by if (reducedMotion || isEnded) {
                            remember { mutableStateOf(1f) }
                        } else {
                            pulseTransition.animateFloat(
                                initialValue = 0.94f,
                                targetValue = 1.04f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1800, delayMillis = 400, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "innerRingScale"
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(outerScale)
                                .alpha(outerAlpha)
                                .border(1.dp, accentColor, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (compactHeight) 20.dp else 28.dp)
                                .scale(innerScale)
                                .alpha(outerAlpha)
                                .border(2.dp, accentColor, CircleShape)
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = foxW, height = foxH)
                                .clip(RoundedCornerShape(48.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    petTriggerCount++
                                }
                                .semantics {
                                    contentDescription = if (isArabic) "المس شيفو" else "Tap Shifo"
                                }
                                .testTag("shifo_fox_mascot")
                        ) {
                            ShifoVoiceFoxMascot(
                                mood = mood,
                                isTalking = isTalkingMouth,
                                rmsLevel = rmsLevel,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Status Headline
                    Text(
                        text = statusText,
                        color = accentColor,
                        fontSize = if (compactHeight) 22.sp else 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag("shifo_status_headline")
                    )

                    // Caption Area (scrollable if Gemini writes a full multi-step recipe)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isLongCaption = captionText.length > 110
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .widthIn(max = 336.dp)
                                .heightIn(min = 52.dp, max = if (compactHeight) 88.dp else 132.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = captionText,
                                color = ShifoTextPrimary,
                                fontSize = if (isLongCaption) 16.sp else 19.sp,
                                lineHeight = if (isLongCaption) 26.sp else 30.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("shifo_caption_text")
                            )
                        }

                        if (messages.isNotEmpty() && !isEnded) {
                            Surface(
                                onClick = { showHistorySheet = true },
                                shape = RoundedCornerShape(20.dp),
                                color = ShifoChipBg.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, ShifoChipBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("shifo_open_history_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isLongCaption) {
                                            if (isArabic) "عرض الرد كاملاً والمحادثة (${messages.size})" else "View full chat (${messages.size})"
                                        } else {
                                            if (isArabic) "المحادثة (${messages.size})" else "Chat history (${messages.size})"
                                        },
                                        color = ShifoTextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Active Error / Fallback Banner (real diagnostics only)
                    if (!activeError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ShifoPopoverBg.copy(alpha = 0.92f),
                            border = BorderStroke(
                                1.dp,
                                if (voiceCaps.isUsingFallback) WarningAmber.copy(alpha = 0.65f) else ShifoEndRed.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 360.dp)
                                .testTag("shifo_voice_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = activeError,
                                    color = if (voiceCaps.isUsingFallback) WarningAmber else Color(0xFFFFB4AB),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                val retryPrompt = lastFailedPrompt
                                if (!shifoError.isNullOrBlank() && !retryPrompt.isNullOrBlank()) {
                                    TextButton(
                                        onClick = { submitPrompt(retryPrompt, closeTyping = false) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = ShifoListenColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isArabic) "إعادة" else "Retry",
                                            color = ShifoListenColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (voiceCaps.isUsingFallback || voiceCaps.lastErrorKind != null) {
                                    TextButton(
                                        onClick = { voiceManager.retryCloudVoice(isArabic) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = if (isArabic) "إعادة Gemini" else "Retry",
                                            color = ShifoListenColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 13-Bar Live Audio Waveform
                    ShifoVoiceWaveformBars(
                        activeColor = accentColor,
                        isLive = isWaveLive,
                        rmsLevel = rmsLevel,
                        reducedMotion = reducedMotion
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Expandable Typing Input Bar
            AnimatedVisibility(
                visible = isTyping,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(ShifoChipBg)
                            .border(1.dp, ShifoChipBorder, RoundedCornerShape(24.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = if (isArabic) "اكتب رسالتك…" else "Type your message…",
                                color = ShifoTextMuted.copy(alpha = 0.72f),
                                fontSize = 16.sp
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            textStyle = TextStyle(
                                color = ShifoTextPrimary,
                                fontSize = 16.sp
                            ),
                            singleLine = false,
                            maxLines = 3,
                            cursorBrush = SolidColor(ShifoListenColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitPrompt(inputText) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shifo_input_field")
                        )
                    }

                    val canSend = inputText.isNotBlank() && !isThinking
                    Surface(
                        onClick = { submitPrompt(inputText) },
                        enabled = canSend,
                        shape = RoundedCornerShape(24.dp),
                        color = if (canSend) ShifoListenColor else ShifoListenColor.copy(alpha = 0.35f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("shifo_send_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = if (isArabic) "إرسال" else "Send",
                                color = ShifoBgNavy,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Quick Action Chips
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { submitPrompt(quickMealPrompt) },
                    shape = RoundedCornerShape(24.dp),
                    color = ShifoChipBg,
                    border = BorderStroke(1.dp, ShifoChipBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("shifo_quick_prompt_0")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "وجبة سريعة لهدفي" else "Quick meal for my goal",
                            color = ShifoTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    onClick = { submitPrompt(quickRecipePrompt) },
                    shape = RoundedCornerShape(24.dp),
                    color = ShifoChipBg,
                    border = BorderStroke(1.dp, ShifoChipBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("shifo_quick_prompt_1")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "وصفة من مكوناتي" else "Recipe from my ingredients",
                            color = ShifoTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Bottom 3-Button Control Dock: Keyboard | Primary Mic (88.dp) | End (Red)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Keyboard toggle
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isMenuOpen = false
                        isEnded = false
                        if (voiceState == VoiceSessionState.LISTENING) {
                            voiceManager.stopListening()
                        }
                        isTyping = !isTyping
                    },
                    shape = CircleShape,
                    color = if (isTyping) ShifoPopoverBg else ShifoBtnSurface,
                    border = if (isTyping) BorderStroke(1.5.dp, ShifoListenColor) else null,
                    modifier = Modifier
                        .size(60.dp)
                        .testTag("shifo_keyboard_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = if (isArabic) "الكتابة" else "Type message",
                            tint = ShifoTextPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Center Primary Mic button (88.dp)
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        isMenuOpen = false
                        when {
                            voiceState == VoiceSessionState.LISTENING -> voiceManager.stopListening()
                            voiceState == VoiceSessionState.SPEAKING -> {
                                voiceManager.pauseOrStopSpeaking()
                                startVoiceCapture()
                            }
                            isThinkingNow -> {
                                voiceManager.interruptAndReset()
                            }
                            else -> startVoiceCapture()
                        }
                    },
                    shape = CircleShape,
                    color = accentColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(88.dp)
                        .testTag("shifo_voice_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListeningNow) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = hintText,
                            tint = ShifoBgNavy,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                // End conversation button (crimson red)
                Surface(
                    onClick = { endConversation() },
                    shape = CircleShape,
                    color = ShifoEndRed,
                    modifier = Modifier
                        .size(60.dp)
                        .testTag("shifo_voice_stop_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isArabic) "إنهاء المحادثة" else "End conversation",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Bottom Hint Line
            Text(
                text = hintText,
                color = ShifoTextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .testTag("shifo_hint_text")
            )
        }

        // Tap-outside scrim + Floating Voice Settings Popover Card
        if (isMenuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isMenuOpen = false }
            )
        }

        AnimatedVisibility(
            visible = isMenuOpen,
            enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut(tween(150)) + shrinkVertically(shrinkTowards = Alignment.Top),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 72.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ShifoPopoverBg,
                border = BorderStroke(1.dp, ShifoChipBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("shifo_voice_settings_popover")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isArabic) {
                            "النطق: ${voiceCaps.ttsEngineLabel}"
                        } else {
                            "Voice: ${voiceCaps.ttsEngineLabel}"
                        },
                        color = if (voiceCaps.isUsingFallback) WarningAmber else ShifoTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("shifo_voice_engine_label")
                    )
                    Text(
                        text = if (isArabic) {
                            "التعرف الصوتي: ${voiceCaps.sttEngineLabel}"
                        } else {
                            "Speech input: ${voiceCaps.sttEngineLabel}"
                        },
                        color = ShifoTextMuted,
                        fontSize = 14.sp
                    )

                    // Primary white pill mute toggle matching HTML design
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val newMuted = !isMuted
                            voiceManager.setMuted(newMuted)
                            autoSpeakReplies = !newMuted
                            isMenuOpen = false
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = ShifoTextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("shifo_voice_mute_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = ShifoBgNavy,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isMuted) {
                                    if (isArabic) "تشغيل صوت شيفو" else "Unmute Shifo voice"
                                } else {
                                    if (isArabic) "كتم صوت شيفو" else "Mute Shifo voice"
                                },
                                color = ShifoBgNavy,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Practical secondary real controls
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PopoverChipAction(
                            label = if (isArabic) "اختيار الصوت" else "Voices",
                            icon = Icons.Rounded.RecordVoiceOver,
                            testTag = "shifo_voice_picker_button",
                            onClick = {
                                isMenuOpen = false
                                showVoicePickerSheet = true
                            }
                        )

                        PopoverChipAction(
                            label = if (isArabic) "سجل المحادثة" else "History",
                            icon = Icons.Rounded.Forum,
                            testTag = "shifo_history_button",
                            onClick = {
                                isMenuOpen = false
                                showHistorySheet = true
                            }
                        )

                        if (voiceCaps.isUsingFallback || !voiceCaps.isOnline || connectionState == VoiceConnectionState.ERROR) {
                            PopoverChipAction(
                                label = if (isArabic) "إعادة Gemini" else "Retry Gemini",
                                icon = Icons.Rounded.Refresh,
                                testTag = "shifo_retry_cloud_voice_button",
                                onClick = {
                                    isMenuOpen = false
                                    voiceManager.retryCloudVoice(isArabic)
                                }
                            )
                        }

                        if (messages.isNotEmpty()) {
                            PopoverChipAction(
                                label = if (isArabic) "مسح السجل" else "Clear chat",
                                icon = Icons.Rounded.DeleteSweep,
                                testTag = "shifo_clear_history",
                                onClick = {
                                    isMenuOpen = false
                                    voiceManager.interruptAndReset()
                                    lastUserPrompt = null
                                    lastFailedPrompt = null
                                    mutedReplyHighlight = false
                                    isEnded = false
                                    onClearHistory()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Voice Picker Dialog (real Gemini Cloud presets: Aoede, Kore, Puck, Zephyr + Preview)
    if (showVoicePickerSheet) {
        AlertDialog(
            onDismissRequest = { showVoicePickerSheet = false },
            containerColor = ShifoPopoverBg,
            titleContentColor = ShifoTextPrimary,
            textContentColor = ShifoTextPrimary,
            title = {
                Text(
                    text = if (isArabic) "أصوات شيفو (معاينة قبل الاختيار)" else "Shifo Voices (Preview First)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) {
                            "يستخدم شيفو أصوات Gemini العصبية (${VoiceConversationManager.GEMINI_CLOUD_TTS_MODEL_ID}) عبر Firebase AI Logic مع تحويل تلقائي لصوت الجهاز عند عدم توفر الإنترنت."
                        } else {
                            "Shifo uses Gemini neural voices (${VoiceConversationManager.GEMINI_CLOUD_TTS_MODEL_ID}) via Firebase AI Logic with automatic on-device fallback when offline."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ShifoTextMuted
                    )
                    voicePresets.forEach { option ->
                        val isSelected = option.id == selectedVoiceId
                        Surface(
                            onClick = { voiceManager.selectVoice(option.id, isArabic) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) ShifoListenColor.copy(alpha = 0.18f) else ShifoChipBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) ShifoListenColor else ShifoChipBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("voice_option_${option.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) option.labelAr else option.labelEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ShifoTextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isArabic) option.dialectAr else option.dialectEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ShifoTextMuted
                                    )
                                }
                                TextButton(
                                    onClick = { voiceManager.previewVoice(option, isArabic) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_preview_${option.id}")
                                ) {
                                    Text(
                                        text = if (isArabic) "معاينة" else "Preview",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ShifoListenColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (isArabic) {
                            "المتبقي اليوم: ${voiceCaps.remainingDailyTurns}/${voiceCaps.maxDailyTurns} رسالة صوتية"
                        } else {
                            "Remaining today: ${voiceCaps.remainingDailyTurns}/${voiceCaps.maxDailyTurns} voice turns"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ShifoListenColor
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showVoicePickerSheet = false }) {
                    Text(if (isArabic) "تم" else "Done", color = ShifoListenColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        voiceManager.interruptAndReset()
                        showVoicePickerSheet = false
                    }
                ) {
                    Text(if (isArabic) "إيقاف الصوت" else "Stop Audio", color = ShifoTextMuted)
                }
            }
        )
    }

    // Full Conversation History & Save-Recipe Sheet
    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val historyListState = rememberLazyListState()
        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                historyListState.animateScrollToItem(messages.lastIndex)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = ShifoBgNavy,
            contentColor = ShifoTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "سجل المحادثة مع شيفو" else "Shifo Chat History",
                        color = ShifoTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (messages.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                voiceManager.interruptAndReset()
                                lastUserPrompt = null
                                lastFailedPrompt = null
                                mutedReplyHighlight = false
                                onClearHistory()
                                showHistorySheet = false
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = Color(0xFFFFB4AB),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "مسح" else "Clear", color = Color(0xFFFFB4AB))
                        }
                    }
                }

                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "لا توجد رسائل بعد. ابدأ التحدث مع شيفو!" else "No messages yet. Start talking with Shifo!",
                            color = ShifoTextMuted,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    LazyColumn(
                        state = historyListState,
                        modifier = Modifier.weight(1f, fill = false),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isUser = msg.role == "user"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isUser) 18.dp else 6.dp,
                                        bottomEnd = if (isUser) 6.dp else 18.dp
                                    ),
                                    color = if (isUser) ShifoListenColor.copy(alpha = 0.22f) else ShifoPopoverBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isUser) ShifoListenColor.copy(alpha = 0.45f) else ShifoChipBorder
                                    ),
                                    modifier = Modifier.widthIn(max = 320.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = if (isUser) 12.dp else 4.dp)
                                    ) {
                                        Text(
                                            text = msg.text,
                                            color = ShifoTextPrimary,
                                            fontSize = 15.sp,
                                            lineHeight = 23.sp
                                        )
                                        if (!isUser) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IconButton(
                                                    onClick = { voiceManager.speak(msg.text, isArabic) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                                        contentDescription = if (isArabic) "استماع للرد" else "Listen",
                                                        tint = ShifoSpeakColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(msg.text))
                                                        copiedMessageId = msg.id
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = if (copiedMessageId == msg.id) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                        contentDescription = if (isArabic) "نسخ" else "Copy",
                                                        tint = if (copiedMessageId == msg.id) ShifoSpeakColor else ShifoTextMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(Modifier.weight(1f))
                                                TextButton(
                                                    onClick = { onSaveMessageAsRecipe(msg.text) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.BookmarkAdd,
                                                        contentDescription = null,
                                                        tint = ShifoSpeakColor,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isArabic) "حفظ كوصفة" else "Save Recipe",
                                                        color = ShifoSpeakColor,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopoverChipAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = ShifoChipBg,
        border = BorderStroke(1.dp, ShifoChipBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ShifoListenColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                color = ShifoTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
