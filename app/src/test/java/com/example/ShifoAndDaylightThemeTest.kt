package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.local.UserPreferencesStore
import com.example.data.model.ThemeMode
import com.example.ui.components.shifo.CookingVoiceCommand
import com.example.ui.components.shifo.ShifoController
import com.example.ui.components.shifo.ShifoEyeStyle
import com.example.ui.components.shifo.ShifoGesture
import com.example.ui.components.shifo.ShifoMouthStyle
import com.example.ui.components.shifo.ShifoState
import com.example.ui.components.shifo.parseCookingVoiceCommand
import com.example.ui.components.shifo.shifoReactionFor
import com.example.ui.components.shifo.shifoStateForOnboardingSlide
import com.example.ui.theme.AppBackgroundLight
import com.example.ui.theme.ArcticBorder
import com.example.ui.theme.DarkText
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.IceBlue
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TurquoiseAccent
import com.example.ui.theme.TurquoiseBright
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShifoAndDaylightThemeTest {

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = maxOf(relativeLuminance(fg), relativeLuminance(bg))
        val l2 = minOf(relativeLuminance(fg), relativeLuminance(bg))
        return (l1 + 0.05) / (l2 + 0.05)
    }

    @Test
    fun allTwelveShifoStatesHaveDistinctSpecsAndLabels() {
        val states = ShifoState.entries
        assertEquals(12, states.size)
        states.forEach { state ->
            val spec = shifoReactionFor(state)
            assertEquals(state, spec.state)
            assertTrue("Arabic label missing for $state", spec.arLabel.isNotBlank())
            assertTrue("English label missing for $state", spec.enLabel.isNotBlank())
        }
        assertEquals(ShifoGesture.THUMBS_UP, shifoReactionFor(ShifoState.SUCCESS).gesture)
        assertEquals(ShifoMouthStyle.SPEAKING_O, shifoReactionFor(ShifoState.SPEAKING).mouthStyle)
        assertEquals(ShifoMouthStyle.FROWN, shifoReactionFor(ShifoState.ERROR).mouthStyle)
        assertEquals(ShifoEyeStyle.HAPPY_ARC, shifoReactionFor(ShifoState.GOODBYE).eyeStyle)
    }

    @Test
    fun shifoTouchAndReactionControllerTransitionsCorrectly() {
        val controller = ShifoController(ShifoState.IDLE)

        controller.onTapHead()
        assertEquals(ShifoState.HAPPY, controller.currentState.value)
        assertEquals(ShifoEyeStyle.WINK_RIGHT, controller.eyeOverride.value)

        controller.onTapTail()
        assertEquals(ShifoState.HAPPY, controller.currentState.value)
        assertTrue(controller.tailBoost.value >= 2.5f)
        assertTrue(controller.jumpNonce.value >= 1)

        controller.onRecipeSuccess()
        assertEquals(ShifoState.SUCCESS, controller.currentState.value)
        assertEquals(ShifoGesture.THUMBS_UP, shifoReactionFor(controller.currentState.value).gesture)

        controller.onError()
        assertEquals(ShifoState.ERROR, controller.currentState.value)

        controller.onWarning()
        assertEquals(ShifoState.WARNING, controller.currentState.value)

        controller.onUnclearQuestion()
        assertEquals(ShifoState.THINKING, controller.currentState.value)

        controller.onChatStart()
        assertEquals(ShifoState.GREETING, controller.currentState.value)

        controller.onGoodbye()
        assertEquals(ShifoState.GOODBYE, controller.currentState.value)

        controller.revertToBaseState()
        assertEquals(ShifoState.IDLE, controller.currentState.value)
        assertNull(controller.eyeOverride.value)
    }

    @Test
    fun shifoVoiceSyncClampsMouthAndClosesWhenStopped() {
        val controller = ShifoController()

        controller.syncVoiceState(isListening = false, isThinking = false, isSpeaking = true, rmsLevel = 0.85f)
        assertEquals(ShifoState.SPEAKING, controller.currentState.value)
        assertEquals(0.85f, controller.mouthOpenFraction.value, 0.001f)

        controller.syncVoiceState(isListening = false, isThinking = false, isSpeaking = true, rmsLevel = 2.4f)
        assertEquals(1f, controller.mouthOpenFraction.value, 0.001f)

        // When stopped -> mouth strictly closes to 0f
        controller.syncVoiceState(isListening = false, isThinking = false, isSpeaking = false, rmsLevel = 0.9f)
        assertEquals(ShifoState.IDLE, controller.currentState.value)
        assertEquals(0f, controller.mouthOpenFraction.value, 0.001f)

        // While listening -> mouth closed
        controller.syncVoiceState(isListening = true, isThinking = false, isSpeaking = false, rmsLevel = 0.7f)
        assertEquals(ShifoState.LISTENING, controller.currentState.value)
        assertEquals(0f, controller.mouthOpenFraction.value, 0.001f)

        // Error state -> mouth closed
        controller.syncVoiceState(isListening = false, isThinking = false, isSpeaking = false, rmsLevel = 0f, hasError = true)
        assertEquals(ShifoState.ERROR, controller.currentState.value)
        assertEquals(0f, controller.mouthOpenFraction.value, 0.001f)
    }

    @Test
    fun onboardingSlidesMapToExpectedShifoStates() {
        assertEquals(ShifoState.THINKING, shifoStateForOnboardingSlide(0))
        assertEquals(ShifoState.EXPLAINING_RECIPE, shifoStateForOnboardingSlide(1))
        assertEquals(ShifoState.HAPPY, shifoStateForOnboardingSlide(2))
        assertEquals(ShifoState.GREETING, shifoStateForOnboardingSlide(3))
        assertEquals(ShifoState.IDLE, shifoStateForOnboardingSlide(99))
    }

    @Test
    fun cookingVoiceCommandsParseArabicAndEnglish() {
        assertEquals(CookingVoiceCommand.NEXT_STEP, parseCookingVoiceCommand("التالي"))
        assertEquals(CookingVoiceCommand.NEXT_STEP, parseCookingVoiceCommand("next step please"))
        assertEquals(CookingVoiceCommand.PREVIOUS_STEP, parseCookingVoiceCommand("السابق"))
        assertEquals(CookingVoiceCommand.PREVIOUS_STEP, parseCookingVoiceCommand("go back"))
        assertEquals(CookingVoiceCommand.REPEAT_EXPLANATION, parseCookingVoiceCommand("أعد الشرح"))
        assertEquals(CookingVoiceCommand.REPEAT_EXPLANATION, parseCookingVoiceCommand("repeat"))
        assertEquals(CookingVoiceCommand.TIME_REMAINING, parseCookingVoiceCommand("كم بقي؟"))
        assertEquals(CookingVoiceCommand.TIME_REMAINING, parseCookingVoiceCommand("how much time left"))
        assertEquals(CookingVoiceCommand.PAUSE_TIMER, parseCookingVoiceCommand("أوقف المؤقت"))
        assertEquals(CookingVoiceCommand.RESUME_TIMER, parseCookingVoiceCommand("أكمل المؤقت"))
        assertEquals(CookingVoiceCommand.UNKNOWN, parseCookingVoiceCommand("hello chef"))
    }

    @Test
    fun arcticBlueDaylightTokensMatchSpecAndMeetContrast() {
        assertEquals(Color(0xFFD5E6E9), AppBackgroundLight)
        assertEquals(Color(0xFFE6F1F3), PureWhite)
        assertEquals(Color(0xFFD5E6E9), IceBlue)
        assertEquals(Color(0xFF0F7699), PrimaryBlue)
        assertEquals(Color(0xFF0C2A36), NavyBlue)
        assertEquals(Color(0xFF6CC4DF), SkyBlue)
        assertEquals(Color(0xFF4FAE98), TurquoiseAccent)
        assertEquals(Color(0xFF6CC4DF), TurquoiseBright)
        assertEquals(Color(0xFF0A1E33), DeepNavy)
        assertEquals(Color(0xFF0C2A36), DarkText)
        assertEquals(Color(0xFF3C5F6D), SecondaryText)
        assertEquals(Color(0xFFA2C4CB), ArcticBorder)
        assertEquals(Color(0xFF25865B), SuccessGreen)
        assertEquals(Color(0xFFC58B35), WarningAmber)
        assertEquals(Color(0xFFC65353), ErrorCoral)

        assertTrue("Primary text on background must be >= 4.5:1", contrastRatio(DarkText, AppBackgroundLight) >= 4.5)
        assertTrue("Primary text on card must be >= 4.5:1", contrastRatio(DarkText, PureWhite) >= 4.5)
        assertTrue("Primary text on Ice Blue must be >= 4.5:1", contrastRatio(DarkText, IceBlue) >= 4.5)
        assertTrue("Secondary text on card must be >= 4.5:1", contrastRatio(SecondaryText, PureWhite) >= 4.5)
        assertTrue("Turquoise bright accent on deep navy must be >= 4.5:1", contrastRatio(TurquoiseBright, DeepNavy) >= 4.5)
    }

    @Test
    fun liveCookingProgressAndThemePersistAcrossReads() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val store = UserPreferencesStore(context)

        store.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, store.settingsFlow.first().themeMode)
        store.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, store.settingsFlow.first().themeMode)

        val saved = UserPreferencesStore.PersistedCookingProgress(
            recipeId = "recipe_shakshuka",
            recipeTitle = "شكشوكة صحية",
            stepIndex = 2,
            remainingSeconds = 185,
            servings = 3,
            checkedIngredients = setOf(0, 2, 3),
            updatedAtMs = 123456789L
        )
        store.saveCookingProgress(saved)
        val restored = store.loadCookingProgress("recipe_shakshuka")
        assertNotNull(restored)
        assertEquals(2, restored!!.stepIndex)
        assertEquals(185, restored.remainingSeconds)
        assertEquals(3, restored.servings)
        assertEquals(setOf(0, 2, 3), restored.checkedIngredients)
        assertNull(store.loadCookingProgress("different_recipe"))

        store.clearCookingProgress()
        assertNull(store.loadCookingProgress())
    }
}
