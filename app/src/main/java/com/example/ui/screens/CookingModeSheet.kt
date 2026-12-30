package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import android.os.SystemClock
import com.example.data.ai.VoiceConversationManager
import com.example.data.ai.VoiceSessionState
import com.example.data.model.CookingHelpers
import com.example.data.model.CookingSessionState
import com.example.data.model.NawashefFoodCatalog
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.shifo.CookingVoiceCommand
import com.example.ui.components.shifo.ShifoController
import com.example.ui.components.shifo.ShifoRigCanvas
import com.example.ui.components.shifo.ShifoState
import com.example.ui.components.shifo.parseCookingVoiceCommand
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefMotion
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CookingModeSheet(
    session: CookingSessionState,
    userAllergies: List<String> = emptyList(),
    isArabic: Boolean,
    initialTabPrep: Boolean = false,
    onAskShifoStep: (String) -> Unit,
    onProgressChanged: (stepIndex: Int, remainingSeconds: Int, servings: Int, checkedIngredients: Set<Int>) -> Unit = { _, _, _, _ -> },
    onMarkCookedAndLogMeal: (servings: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalGlassColors.current
    val shifoController = remember { ShifoController(ShifoState.COOKING_GUIDANCE) }
    val shifoState by shifoController.currentState.collectAsStateWithLifecycle()
    val shifoEyeOverride by shifoController.eyeOverride.collectAsStateWithLifecycle()
    val shifoMouthOpen by shifoController.mouthOpenFraction.collectAsStateWithLifecycle()
    val shifoTailBoost by shifoController.tailBoost.collectAsStateWithLifecycle()
    val shifoJumpNonce by shifoController.jumpNonce.collectAsStateWithLifecycle()
    var servings by remember(session.recipeId) { mutableIntStateOf(session.servings.coerceIn(1, 4)) }
    var currentStep by remember(session.recipeId) { mutableIntStateOf(session.currentStepIndex.coerceAtLeast(0)) }
    val checkedIngredients = remember(session.recipeId) {
        mutableStateListOf<Int>().apply { addAll(session.checkedIngredients) }
    }
    var showingPrepTab by remember(session.recipeId, initialTabPrep) { mutableStateOf(initialTabPrep) }

    val hasRealSteps = session.steps.isNotEmpty()
    val steps = remember(session.steps) { session.steps }
    val safeStepCount = steps.size.coerceAtLeast(1)
    if (currentStep > (safeStepCount - 1)) {
        currentStep = (safeStepCount - 1).coerceAtLeast(0)
    }

    val defaultStepSeconds = remember(session.prepMinutes, safeStepCount) {
        ((session.prepMinutes.coerceAtLeast(6) * 60) / safeStepCount).coerceIn(60, 1200)
    }
    val stepDurationSeconds = remember(steps, defaultStepSeconds) {
        steps.map { stepText ->
            CookingHelpers.extractStepDurationSeconds(stepText) ?: defaultStepSeconds
        }
    }
    val currentStepBaseSeconds = stepDurationSeconds.getOrElse(currentStep) { defaultStepSeconds }
    val stepRemainingMap = remember(session.recipeId) {
        mutableStateMapOf<Int, Int>().apply {
            if (session.timerSecondsRemaining > 0) {
                put(session.currentStepIndex.coerceAtLeast(0), session.timerSecondsRemaining)
            }
        }
    }
    var timerSeconds by remember(currentStep, session.recipeId) {
        mutableIntStateOf(stepRemainingMap[currentStep] ?: currentStepBaseSeconds)
    }
    var timerRunning by remember(currentStep, session.recipeId) { mutableStateOf(false) }
    var timerEndElapsedMs by remember(currentStep, session.recipeId) { mutableLongStateOf(0L) }
    var timerFinishedAlert by remember(currentStep, session.recipeId) { mutableStateOf(false) }
    var showIncompleteConfirmDialog by remember(session.recipeId) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, currentStep) {
        if (!timerRunning) return@LaunchedEffect
        timerFinishedAlert = false
        if (timerEndElapsedMs <= 0L) {
            timerEndElapsedMs = SystemClock.elapsedRealtime() + timerSeconds.coerceAtLeast(0) * 1000L
        }
        while (timerRunning) {
            val remainingMs = timerEndElapsedMs - SystemClock.elapsedRealtime()
            val remainingSec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
            timerSeconds = remainingSec
            stepRemainingMap[currentStep] = remainingSec
            if (remainingSec <= 0) {
                timerRunning = false
                timerEndElapsedMs = 0L
                timerFinishedAlert = true
                shifoController.onRecipeSuccess()
                break
            }
            delay(500L)
        }
    }

    val formattedTimer = remember(timerSeconds) {
        val mins = timerSeconds / 60
        val secs = timerSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val ingredientAllergyMatches = remember(session.ingredients, userAllergies) {
        if (userAllergies.isEmpty()) emptyList()
        else session.ingredients.filter { ing ->
            NawashefFoodCatalog.isAllergyConflict(listOf(ing), userAllergies)
        }
    }

    var lastCommandFeedback by remember { mutableStateOf<String?>(null) }

    val voiceManagerRef = remember { mutableStateOf<VoiceConversationManager?>(null) }

    fun speakStep(stepIdx: Int) {
        if (steps.isEmpty() || stepIdx !in steps.indices) return
        val text = if (isArabic) "الخطوة ${stepIdx + 1}: ${steps[stepIdx]}" else "Step ${stepIdx + 1}: ${steps[stepIdx]}"
        voiceManagerRef.value?.speak(text, isArabic)
    }

    fun speakTimeRemaining() {
        val mins = timerSeconds / 60
        val secs = timerSeconds % 60
        val text = if (isArabic) {
            when {
                mins > 0 && secs > 0 -> "بقي $mins دقيقة و$secs ثانية."
                mins > 0 -> "بقي $mins دقيقة."
                else -> "بقي $secs ثانية."
            }
        } else {
            "$mins minutes and $secs seconds remaining."
        }
        lastCommandFeedback = text
        voiceManagerRef.value?.speak(text, isArabic)
    }

    fun handleCommand(cmd: CookingVoiceCommand) {
        when (cmd) {
            CookingVoiceCommand.NEXT_STEP -> {
                if (currentStep < steps.lastIndex) {
                    currentStep += 1
                    showingPrepTab = false
                    lastCommandFeedback = if (isArabic) "انتقلنا إلى الخطوة ${currentStep + 1}" else "Moved to step ${currentStep + 1}"
                    speakStep(currentStep)
                } else {
                    lastCommandFeedback = if (isArabic) "هذه هي الخطوة الأخيرة!" else "This is the final step!"
                    shifoController.onRecipeSuccess()
                }
            }
            CookingVoiceCommand.PREVIOUS_STEP -> {
                if (currentStep > 0) {
                    currentStep -= 1
                    showingPrepTab = false
                    lastCommandFeedback = if (isArabic) "رجعنا إلى الخطوة ${currentStep + 1}" else "Returned to step ${currentStep + 1}"
                    speakStep(currentStep)
                }
            }
            CookingVoiceCommand.REPEAT_EXPLANATION -> {
                showingPrepTab = false
                lastCommandFeedback = if (isArabic) "أعيد قراءة الخطوة الحالية..." else "Repeating current step..."
                speakStep(currentStep)
            }
            CookingVoiceCommand.TIME_REMAINING -> speakTimeRemaining()
            CookingVoiceCommand.PAUSE_TIMER -> {
                timerRunning = false
                timerEndElapsedMs = 0L
                stepRemainingMap[currentStep] = timerSeconds
                lastCommandFeedback = if (isArabic) "تم إيقاف المؤقت" else "Timer paused"
            }
            CookingVoiceCommand.RESUME_TIMER -> {
                if (timerSeconds > 0) {
                    timerEndElapsedMs = SystemClock.elapsedRealtime() + timerSeconds * 1000L
                    timerFinishedAlert = false
                    timerRunning = true
                }
                lastCommandFeedback = if (isArabic) "تم تشغيل المؤقت" else "Timer resumed"
            }
            CookingVoiceCommand.UNKNOWN -> {
                shifoController.onUnclearQuestion()
                lastCommandFeedback = if (isArabic) {
                    "جرب قول: التالي، السابق، أعد الشرح، أو كم بقي؟"
                } else {
                    "Try: next, previous, repeat, or time left."
                }
            }
        }
    }

    val voiceManager = remember(context) {
        VoiceConversationManager(context) { spoken ->
            handleCommand(parseCookingVoiceCommand(spoken))
        }.also { voiceManagerRef.value = it }
    }
    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }
    val voiceState by voiceManager.state.collectAsStateWithLifecycle()
    val rmsLevel by voiceManager.rmsLevel.collectAsStateWithLifecycle()

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voiceManager.startListening(isArabic)
    }

    // Persist cooking session progress whenever step, timer, servings, or exact checked set changes
    val checkedSnapshot = checkedIngredients.toList()
    LaunchedEffect(currentStep, timerSeconds, servings, checkedSnapshot) {
        stepRemainingMap[currentStep] = timerSeconds
        onProgressChanged(currentStep, timerSeconds, servings, checkedSnapshot.toSet())
    }

    // Sync Shifo mouth & pose with voice state / cooking status
    LaunchedEffect(voiceState, rmsLevel, ingredientAllergyMatches.size, timerRunning) {
        when {
            voiceState == VoiceSessionState.LISTENING -> shifoController.syncVoiceState(true, false, false, rmsLevel)
            voiceState == VoiceSessionState.SPEAKING -> shifoController.syncVoiceState(false, false, true, rmsLevel.coerceAtLeast(0.45f))
            ingredientAllergyMatches.isNotEmpty() && showingPrepTab -> shifoController.onWarning()
            else -> {
                shifoController.setBaseState(ShifoState.COOKING_GUIDANCE)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("cooking_mode_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val reducedMotion = LocalReducedMotion.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShifoRigCanvas(
                    state = shifoState,
                    size = 64.dp,
                    eyeStyleOverride = shifoEyeOverride,
                    mouthOpenFraction = shifoMouthOpen,
                    tailSpeedMultiplier = shifoTailBoost,
                    jumpNonce = shifoJumpNonce,
                    showAura = true,
                    onTapHead = { shifoController.onTapHead() },
                    onTapTail = { shifoController.onTapTail() },
                    modifier = Modifier.padding(end = 6.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "وضع الطهي التفاعلي" else "Interactive Cooking Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = session.recipeTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cooking_mode_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = if (isArabic) "إغلاق" else "Close", tint = glass.textSecondary)
                }
            }

            // Servings Multiplier 1x .. 4x
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isArabic) "عدد الحصص:" else "Servings:",
                    style = MaterialTheme.typography.labelLarge,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..4).forEach { mult ->
                        GlassChip(
                            label = "${mult}x",
                            selected = servings == mult,
                            onClick = { servings = mult },
                            modifier = Modifier.testTag("cooking_servings_${mult}x")
                        )
                    }
                }
            }

            // Dual mode tabs: Ingredients Checklist vs Step-by-step Cooking
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassChip(
                    label = if (isArabic) "المكونات (${checkedIngredients.size}/${session.ingredients.size})" else "Ingredients (${checkedIngredients.size}/${session.ingredients.size})",
                    selected = showingPrepTab,
                    onClick = { showingPrepTab = true },
                    modifier = Modifier.weight(1f).testTag("cooking_tab_ingredients")
                )
                GlassChip(
                    label = if (isArabic) {
                        "الخطوات (${if (steps.isEmpty()) 0 else currentStep + 1}/${steps.size})"
                    } else {
                        "Steps (${if (steps.isEmpty()) 0 else currentStep + 1}/${steps.size})"
                    },
                    selected = !showingPrepTab,
                    onClick = { showingPrepTab = false },
                    modifier = Modifier.weight(1f).testTag("cooking_tab_steps")
                )
            }

            if (ingredientAllergyMatches.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WarningAmber.copy(alpha = 0.16f))
                        .border(1.dp, WarningAmber.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber)
                        Column {
                            Text(
                                text = if (isArabic) "بديل آمن لمسببات الحساسية:" else "Allergy-Safe Swap Suggested:",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) {
                                    "تجنّب ${ingredientAllergyMatches.joinToString("، ")} واستبدله بخيار نباتي أو خالٍ من الحساسية."
                                } else {
                                    "Swap ${ingredientAllergyMatches.joinToString(", ")} with an allergy-safe alternative."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                    }
                }
            }

            if (showingPrepTab) {
                GlassCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (session.ingredients.isEmpty()) {
                            Text(
                                text = if (isArabic) "لا توجد قائمة مكونات محددة — تابع مع شيفو للتحضير." else "No itemized ingredient list — ask Shifo or jump to Steps.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        } else {
                            session.ingredients.forEachIndexed { idx, ing ->
                                val isChecked = idx in checkedIngredients
                                val scaledLabel = CookingHelpers.scaleIngredientLine(ing, servings)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (isChecked) checkedIngredients.remove(idx) else checkedIngredients.add(idx)
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                        .testTag("cooking_ingredient_$idx"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                if (idx !in checkedIngredients) checkedIngredients.add(idx)
                                            } else {
                                                checkedIngredients.remove(idx)
                                            }
                                        }
                                    )
                                    Text(
                                        text = scaledLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isChecked) glass.textSecondary else glass.textPrimary,
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                GlassActionButton(
                    text = if (isArabic) "الانتقال إلى خطوات الطهي" else "Start Cooking Steps",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = { showingPrepTab = false },
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (!hasRealSteps) {
                GlassCard(
                    elevated = false,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cooking_missing_steps_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isArabic) {
                                "خطوات التحضير التفصيلية غير متوفرة في هذا السجل بعد."
                            } else {
                                "Detailed cooking steps are not yet available for this record."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) {
                                "لا نعرض خطوات عامة مختلقة. يمكنك سؤال شيفو لإرشادك خطوة بخطوة أثناء تحضير هذا الطبق."
                            } else {
                                "We do not display generic placeholder steps. Ask Shifo for step-by-step guidance for this dish."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                        GlassActionButton(
                            text = if (isArabic) "اطلب خطوات الطهي من شيفو" else "Ask Shifo for Cooking Steps",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                val prompt = if (isArabic) {
                                    "أعطني خطوات طهي عملية وواضحة لتحضير «${session.recipeTitle}» لعدد $servings حصص."
                                } else {
                                    "Give me clear step-by-step cooking instructions for \"${session.recipeTitle}\" ($servings servings)."
                                }
                                onAskShifoStep(prompt)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                // Progress + Animated Step Card + Countdown Timer
                val animatedStepProgress by animateFloatAsState(
                    targetValue = (currentStep + 1) / steps.size.toFloat(),
                    animationSpec = NawashefMotion.liquidMorphSpec(reducedMotion),
                    label = "cookingStepProgress"
                )
                LinearProgressIndicator(
                    progress = { animatedStepProgress },
                    color = SuccessMint,
                    trackColor = glass.accentSoft,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                )

                val currentStepText = steps[currentStep]
                val stepTempHint = remember(currentStepText) {
                    CookingHelpers.extractStepTemperatureHint(currentStepText)
                }
                val stepLinkedIngredients = remember(currentStepText, session.ingredients, servings) {
                    CookingHelpers.findIngredientsForStep(currentStepText, session.ingredients)
                        .map { CookingHelpers.scaleIngredientLine(it, servings) }
                }

                GlassCard(
                    elevated = true,
                    selectedGlow = true,
                    modifier = Modifier.fillMaxWidth().testTag("cooking_step_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnimatedContent(
                            targetState = currentStep,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    val dir = if (targetState >= initialState) 1 else -1
                                    val rtlFlip = if (isArabic) -1 else 1
                                    (fadeIn(tween(NawashefMotion.NAV_MS, easing = NawashefMotion.CinematicEaseOut)) +
                                        slideInHorizontally(tween(NawashefMotion.NAV_MS, easing = NawashefMotion.CinematicEaseOut)) {
                                            (it * 0.22f * dir * rtlFlip).toInt()
                                        }) togetherWith
                                        (fadeOut(tween(NawashefMotion.MICRO_MS)) +
                                            slideOutHorizontally(tween(NawashefMotion.MICRO_MS)) {
                                                (-it * 0.14f * dir * rtlFlip).toInt()
                                            })
                                }
                            },
                            label = "cookingStepContent"
                        ) { stepIdx ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) "الخطوة ${stepIdx + 1} من ${steps.size}" else "Step ${stepIdx + 1} of ${steps.size}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = glass.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (stepTempHint != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(WarningAmber.copy(alpha = 0.16f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Thermostat,
                                                contentDescription = null,
                                                tint = WarningAmber,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stepTempHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarningAmber,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = CookingHelpers.scaleStepInstruction(steps[stepIdx], servings),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (stepLinkedIngredients.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isArabic) "مكونات هذه الخطوة:" else "Ingredients for this step:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    stepLinkedIngredients.take(6).forEach { ingLabel ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = glass.accentSoft.copy(alpha = 0.6f)
                                        ) {
                                            Text(
                                                text = ingLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.textPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (timerFinishedAlert) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SuccessGreen.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("cooking_timer_finished_banner")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isArabic) "انتهى وقت هذه الخطوة!" else "Time is up for this step!",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.5f))

                        // Per-step Timer Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = SkyBlue)
                                Text(
                                    text = formattedTimer,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("cooking_timer_text")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = {
                                        if (timerRunning) {
                                            timerRunning = false
                                            timerEndElapsedMs = 0L
                                            stepRemainingMap[currentStep] = timerSeconds
                                        } else {
                                            if (timerSeconds <= 0) timerSeconds = currentStepBaseSeconds
                                            timerEndElapsedMs = SystemClock.elapsedRealtime() + timerSeconds * 1000L
                                            timerFinishedAlert = false
                                            timerRunning = true
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (timerRunning) WarningAmber else PrimaryBlue,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("cooking_timer_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = PureWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (timerRunning) (if (isArabic) "إيقاف" else "Pause") else (if (isArabic) "ابدأ المؤقت" else "Start Timer"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        timerRunning = false
                                        timerEndElapsedMs = 0L
                                        timerFinishedAlert = false
                                        timerSeconds = currentStepBaseSeconds
                                        stepRemainingMap[currentStep] = currentStepBaseSeconds
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = if (isArabic) "إعادة ضبط" else "Reset", tint = glass.textSecondary)
                                }
                            }
                        }
                    }
                }

                // Step indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassOutlinedButton(
                        text = if (isArabic) "السابق" else "Previous",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        enabled = currentStep > 0,
                        onClick = { if (currentStep > 0) currentStep -= 1 },
                        modifier = Modifier.weight(1f),
                        testTag = "cooking_prev_step"
                    )
                    GlassOutlinedButton(
                        text = if (isArabic) "التالي" else "Next Step",
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        enabled = currentStep < steps.lastIndex,
                        onClick = { if (currentStep < steps.lastIndex) currentStep += 1 },
                        modifier = Modifier.weight(1f),
                        testTag = "cooking_next_step"
                    )
                }

                // Live Cooking Voice & Read-Aloud Controls ("التالي" / "السابق" / "أعد الشرح" / "كم بقي؟")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassChip(
                        label = if (voiceState == VoiceSessionState.SPEAKING) (if (isArabic) "إيقاف" else "Stop") else (if (isArabic) "أعد الشرح" else "Repeat"),
                        selected = voiceState == VoiceSessionState.SPEAKING,
                        onClick = {
                            if (voiceState == VoiceSessionState.SPEAKING) voiceManager.pauseOrStopSpeaking()
                            else handleCommand(CookingVoiceCommand.REPEAT_EXPLANATION)
                        },
                        modifier = Modifier.weight(1f).testTag("cooking_repeat_step_btn")
                    )
                    GlassChip(
                        label = if (isArabic) "كم بقي؟" else "Time left?",
                        selected = false,
                        onClick = { handleCommand(CookingVoiceCommand.TIME_REMAINING) },
                        modifier = Modifier.weight(1f).testTag("cooking_time_left_btn")
                    )
                    IconButton(
                        onClick = {
                            if (voiceState == VoiceSessionState.LISTENING) {
                                voiceManager.stopListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) voiceManager.startListening(isArabic)
                                else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (voiceState == VoiceSessionState.LISTENING) WarningAmber else glass.accentSoft)
                            .testTag("cooking_voice_cmd_btn")
                    ) {
                        Icon(
                            imageVector = if (voiceState == VoiceSessionState.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isArabic) "أمر صوتي للطهي" else "Voice cooking command",
                            tint = if (voiceState == VoiceSessionState.LISTENING) PureWhite else glass.accent
                        )
                    }
                }
                lastCommandFeedback?.takeIf { it.isNotBlank() }?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("cooking_command_feedback")
                    )
                }

                Surface(
                    onClick = {
                        val stepText = steps[currentStep]
                        val prompt = if (isArabic) {
                            "أثناء تحضير «${session.recipeTitle}» (${servings} حصص)، في هذه الخطوة: \"$stepText\" — متى تنضج أو كيف أتحقق من النتيجة؟"
                        } else {
                            "While cooking \"${session.recipeTitle}\" ($servings servings), on step: \"$stepText\" — how do I check doneness or customize?"
                        }
                        onAskShifoStep(prompt)
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = glass.accentSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("cooking_ask_shifo_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "اسأل شيفو عن هذه الخطوة" else "Ask Shifo about this step",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val completionStatus = remember(currentStep, steps.size, checkedIngredients.toList(), session.ingredients.size) {
                CookingHelpers.evaluateCompletion(
                    currentStepIndex = currentStep,
                    totalSteps = steps.size,
                    checkedIndices = checkedIngredients.toSet(),
                    totalIngredients = session.ingredients.size
                )
            }

            GlassActionButton(
                text = if (isArabic) "تم الطهي • تسجيل كوجبة" else "Mark Cooked & Log Meal",
                icon = Icons.Rounded.Restaurant,
                containerColor = SuccessGreen,
                onClick = {
                    if (completionStatus.isFullyComplete) {
                        onMarkCookedAndLogMeal(servings)
                    } else {
                        showIncompleteConfirmDialog = true
                    }
                },
                testTag = "cooking_mark_cooked_btn",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showIncompleteConfirmDialog) {
        val status = CookingHelpers.evaluateCompletion(
            currentStepIndex = currentStep,
            totalSteps = steps.size,
            checkedIndices = checkedIngredients.toSet(),
            totalIngredients = session.ingredients.size
        )
        AlertDialog(
            onDismissRequest = { showIncompleteConfirmDialog = false },
            title = {
                Text(
                    text = if (isArabic) "تأكيد تسجيل الوجبة قبل الإكمال" else "Log Meal Before Finishing?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isArabic) {
                        buildString {
                            append("لم تكمل جميع خطوات التحضير بعد:")
                            if (!status.onFinalStep && hasRealSteps) {
                                append("\n• الخطوة الحالية: ${status.currentStepNumber} من ${status.totalStepsCount}")
                            }
                            if (!status.allIngredientsChecked) {
                                append("\n• المكونات المحددة: ${status.checkedIngredientsCount} من ${status.totalIngredientsCount}")
                            }
                            append("\nهل تريد تسجيل الوجبة الآن على أي حال؟")
                        }
                    } else {
                        buildString {
                            append("You haven't finished everything yet:")
                            if (!status.onFinalStep && hasRealSteps) {
                                append("\n• Current step: ${status.currentStepNumber} of ${status.totalStepsCount}")
                            }
                            if (!status.allIngredientsChecked) {
                                append("\n• Checked ingredients: ${status.checkedIngredientsCount} of ${status.totalIngredientsCount}")
                            }
                            append("\nLog this meal anyway?")
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showIncompleteConfirmDialog = false
                        onMarkCookedAndLogMeal(servings)
                    }
                ) {
                    Text(if (isArabic) "نعم، سجّل الوجبة" else "Log Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { showIncompleteConfirmDialog = false }) {
                    Text(if (isArabic) "متابعة الطهي" else "Keep Cooking")
                }
            }
        )
    }
}
