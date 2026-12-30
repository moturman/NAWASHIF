package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode

/**
 * Nawashef Unified Design System Theme.
 * Single source of truth for Dark/Light palette, IBM Plex Sans Arabic / Inter typography,
 * shapes (24.dp cards), minimum button dimensions (44.dp visual / 48.dp touch target),
 * RTL/LTR layout direction, and reduced-motion accessibility.
 */
object NawashefPalette {
    // Dark Mode Tokens
    val DarkBackground = Color(0xFF0A1E33)
    val DarkCard = Color(0xFF12314D)
    val DarkTextPrimary = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFFA9C6DA)
    val DarkBorder = Color(0xFF2B587A)
    val DarkAccent = Color(0xFF6CC4DF)
    val DarkGold = Color(0xFFE8C46A)

    // Light Mode Tokens (Soft, glare-free light turquoise palette comfortable on the eyes)
    val LightBackground = Color(0xFFD5E6E9)
    val LightCard = Color(0xFFE6F1F3)
    val LightTextPrimary = Color(0xFF0C2A36)
    val LightTextSecondary = Color(0xFF3C5F6D)
    val LightBorder = Color(0xFFA2C4CB)
    val LightAccent = Color(0xFF0C6B7C)
    val LightGold = Color(0xFF846010)

    // Shared Brand, Actions & Charts
    val ButtonPrimary = Color(0xFF0F7699)
    val OnButtonPrimary = Color(0xFFFFFFFF)
    val ChartGreen = Color(0xFF4FAE98)
    val PlateBlue = Color(0xFF2A8DB5)
    val SuccessDark = Color(0xFF4FAE98)
    val SuccessLight = Color(0xFF25865B)
    val WarningDark = Color(0xFFE8C46A)
    val WarningLight = Color(0xFFC58B35)
    val ErrorDark = Color(0xFFFF7582)
    val ErrorLight = Color(0xFFC65353)
}

object NawashefDimensions {
    val CardCornerRadius: Dp = 24.dp
    val PlanCardCornerRadius: Dp = 24.dp
    val HeroPlateCornerRadius: Dp = 40.dp
    val CtaCornerRadius: Dp = 28.dp
    val ButtonMinHeight: Dp = 44.dp
    val PrimaryCtaHeight: Dp = 56.dp
    val TouchTargetMin: Dp = 48.dp
    val ScreenHorizontalPadding: Dp = 20.dp
    val SectionSpacing: Dp = 14.dp
    val CardBorderWidth: Dp = 1.dp
    val SelectedCardBorderWidth: Dp = 2.dp
}

/**
 * Backward-compatible delegate to the centralized Material 3 typography system in `Type.kt`.
 */
fun buildNawashefUnifiedTypography(isArabic: Boolean): Typography =
    buildNawashefTypography(isArabic)

val NawashefShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(NawashefDimensions.CardCornerRadius),
    extraLarge = RoundedCornerShape(NawashefDimensions.CtaCornerRadius)
)

/**
 * Semantic theme tokens consumed across all Nawashef screens.
 * Keeps legacy surface field names mapped strictly to the new unified palette
 * so existing screens seamlessly stay compatible without breaking compilation.
 */
@Immutable
data class NawashefGlassColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val navBarBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val accent: Color,
    val accentSoft: Color,
    val gold: Color,
    val buttonPrimary: Color,
    val onButtonPrimary: Color,
    val chartGreen: Color,
    val plateBlue: Color,
    val border: Color,
    val card: Color
)

private val LightGlassPalette = NawashefGlassColors(
    isDark = false,
    bgTop = NawashefPalette.LightBackground,
    bgMid = NawashefPalette.LightBackground,
    bgBottom = NawashefPalette.LightBackground,
    orbPrimary = NawashefPalette.LightAccent.copy(alpha = 0.06f),
    orbSecondary = NawashefPalette.ChartGreen.copy(alpha = 0.05f),
    glassSurface = NawashefPalette.LightCard,
    glassSurfaceElevated = Color(0xFFEEF6F7),
    glassBorderTop = NawashefPalette.LightBorder,
    glassBorderBottom = NawashefPalette.LightBorder,
    navBarBackground = Color(0xFFDFEEEF).copy(alpha = 0.96f),
    textPrimary = NawashefPalette.LightTextPrimary,
    textSecondary = NawashefPalette.LightTextSecondary,
    success = NawashefPalette.SuccessLight,
    warning = NawashefPalette.WarningLight,
    error = NawashefPalette.ErrorLight,
    accent = NawashefPalette.LightAccent,
    accentSoft = Color(0xFFC4DEE2),
    gold = NawashefPalette.LightGold,
    buttonPrimary = NawashefPalette.ButtonPrimary,
    onButtonPrimary = NawashefPalette.OnButtonPrimary,
    chartGreen = NawashefPalette.ChartGreen,
    plateBlue = NawashefPalette.PlateBlue,
    border = NawashefPalette.LightBorder,
    card = NawashefPalette.LightCard
)

private val DarkGlassPalette = NawashefGlassColors(
    isDark = true,
    bgTop = NawashefPalette.DarkBackground,
    bgMid = NawashefPalette.DarkBackground,
    bgBottom = NawashefPalette.DarkBackground,
    orbPrimary = NawashefPalette.DarkAccent.copy(alpha = 0.06f),
    orbSecondary = NawashefPalette.ChartGreen.copy(alpha = 0.04f),
    glassSurface = NawashefPalette.DarkCard,
    glassSurfaceElevated = NawashefPalette.DarkCard,
    glassBorderTop = NawashefPalette.DarkBorder,
    glassBorderBottom = NawashefPalette.DarkBorder,
    navBarBackground = NawashefPalette.DarkBackground.copy(alpha = 0.96f),
    textPrimary = NawashefPalette.DarkTextPrimary,
    textSecondary = NawashefPalette.DarkTextSecondary,
    success = NawashefPalette.SuccessDark,
    warning = NawashefPalette.WarningDark,
    error = NawashefPalette.ErrorDark,
    accent = NawashefPalette.DarkAccent,
    accentSoft = Color(0xFF173D5E),
    gold = NawashefPalette.DarkGold,
    buttonPrimary = NawashefPalette.ButtonPrimary,
    onButtonPrimary = NawashefPalette.OnButtonPrimary,
    chartGreen = NawashefPalette.ChartGreen,
    plateBlue = NawashefPalette.PlateBlue,
    border = NawashefPalette.DarkBorder,
    card = NawashefPalette.DarkCard
)

private val NawashefLightScheme = lightColorScheme(
    primary = NawashefPalette.ButtonPrimary,
    onPrimary = NawashefPalette.OnButtonPrimary,
    primaryContainer = Color(0xFFC4DEE2),
    onPrimaryContainer = NawashefPalette.LightTextPrimary,
    secondary = NawashefPalette.LightAccent,
    onSecondary = NawashefPalette.OnButtonPrimary,
    secondaryContainer = Color(0xFFBBD7DC),
    onSecondaryContainer = NawashefPalette.LightTextPrimary,
    tertiary = NawashefPalette.ChartGreen,
    onTertiary = NawashefPalette.OnButtonPrimary,
    background = NawashefPalette.LightBackground,
    onBackground = NawashefPalette.LightTextPrimary,
    surface = NawashefPalette.LightCard,
    onSurface = NawashefPalette.LightTextPrimary,
    surfaceVariant = Color(0xFFCAE0E4),
    onSurfaceVariant = NawashefPalette.LightTextSecondary,
    outline = NawashefPalette.LightBorder,
    error = NawashefPalette.ErrorLight,
    onError = NawashefPalette.OnButtonPrimary
)

private val NawashefDarkScheme = darkColorScheme(
    primary = NawashefPalette.DarkAccent,
    onPrimary = NawashefPalette.DarkBackground,
    primaryContainer = NawashefPalette.DarkCard,
    onPrimaryContainer = NawashefPalette.DarkTextPrimary,
    secondary = NawashefPalette.ButtonPrimary,
    onSecondary = NawashefPalette.OnButtonPrimary,
    secondaryContainer = Color(0xFF194163),
    onSecondaryContainer = NawashefPalette.DarkTextPrimary,
    tertiary = NawashefPalette.ChartGreen,
    onTertiary = NawashefPalette.DarkBackground,
    background = NawashefPalette.DarkBackground,
    onBackground = NawashefPalette.DarkTextPrimary,
    surface = NawashefPalette.DarkCard,
    onSurface = NawashefPalette.DarkTextPrimary,
    surfaceVariant = NawashefPalette.DarkCard,
    onSurfaceVariant = NawashefPalette.DarkTextSecondary,
    outline = NawashefPalette.DarkBorder,
    error = NawashefPalette.ErrorDark,
    onError = NawashefPalette.DarkBackground
)

val LocalGlassColors = staticCompositionLocalOf { LightGlassPalette }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalIsArabic = staticCompositionLocalOf { true }

@Composable
fun NawashefTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ARABIC,
    userReducedMotion: Boolean = false,
    animateThemeChanges: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val systemReduced = try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
    val reducedMotion = userReducedMotion || systemReduced

    val targetGlass = if (useDark) DarkGlassPalette else LightGlassPalette
    val animatedGlass = if (reducedMotion || !animateThemeChanges) {
        targetGlass
    } else {
        val animDuration = NawashefMotion.SCREEN_TRANSITION_MS
        val bgTop = animateColorAsState(targetGlass.bgTop, tween(animDuration), label = "bgTop").value
        val bgMid = animateColorAsState(targetGlass.bgMid, tween(animDuration), label = "bgMid").value
        val bgBottom = animateColorAsState(targetGlass.bgBottom, tween(animDuration), label = "bgBottom").value
        val orbPrimary = animateColorAsState(targetGlass.orbPrimary, tween(animDuration), label = "orbPrimary").value
        val orbSecondary = animateColorAsState(targetGlass.orbSecondary, tween(animDuration), label = "orbSecondary").value
        val glassSurface = animateColorAsState(targetGlass.glassSurface, tween(animDuration), label = "glassSurface").value
        val glassSurfaceElevated = animateColorAsState(targetGlass.glassSurfaceElevated, tween(animDuration), label = "glassSurfaceElevated").value
        val glassBorderTop = animateColorAsState(targetGlass.glassBorderTop, tween(animDuration), label = "glassBorderTop").value
        val glassBorderBottom = animateColorAsState(targetGlass.glassBorderBottom, tween(animDuration), label = "glassBorderBottom").value
        val navBarBackground = animateColorAsState(targetGlass.navBarBackground, tween(animDuration), label = "navBarBackground").value
        val textPrimary = animateColorAsState(targetGlass.textPrimary, tween(animDuration), label = "textPrimary").value
        val textSecondary = animateColorAsState(targetGlass.textSecondary, tween(animDuration), label = "textSecondary").value
        val success = animateColorAsState(targetGlass.success, tween(animDuration), label = "success").value
        val warning = animateColorAsState(targetGlass.warning, tween(animDuration), label = "warning").value
        val error = animateColorAsState(targetGlass.error, tween(animDuration), label = "error").value
        val accent = animateColorAsState(targetGlass.accent, tween(animDuration), label = "accent").value
        val accentSoft = animateColorAsState(targetGlass.accentSoft, tween(animDuration), label = "accentSoft").value
        val gold = animateColorAsState(targetGlass.gold, tween(animDuration), label = "gold").value
        val border = animateColorAsState(targetGlass.border, tween(animDuration), label = "border").value
        val card = animateColorAsState(targetGlass.card, tween(animDuration), label = "card").value

        targetGlass.copy(
            bgTop = bgTop,
            bgMid = bgMid,
            bgBottom = bgBottom,
            orbPrimary = orbPrimary,
            orbSecondary = orbSecondary,
            glassSurface = glassSurface,
            glassSurfaceElevated = glassSurfaceElevated,
            glassBorderTop = glassBorderTop,
            glassBorderBottom = glassBorderBottom,
            navBarBackground = navBarBackground,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            success = success,
            warning = warning,
            error = error,
            accent = accent,
            accentSoft = accentSoft,
            gold = gold,
            border = border,
            card = card
        )
    }

    val isArabic = when (language) {
        AppLanguage.ARABIC -> true
        AppLanguage.ENGLISH -> false
        AppLanguage.SYSTEM -> context.resources.configuration.locales[0]?.language == "ar"
    }

    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val colorScheme: ColorScheme = if (useDark) NawashefDarkScheme else NawashefLightScheme

    CompositionLocalProvider(
        LocalGlassColors provides animatedGlass,
        LocalReducedMotion provides reducedMotion,
        LocalIsArabic provides isArabic,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildNawashefTypography(isArabic),
            shapes = NawashefShapes,
            content = content
        )
    }
}
