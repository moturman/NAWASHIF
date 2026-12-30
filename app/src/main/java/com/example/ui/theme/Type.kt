package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Primary Arabic typeface bundled locally at `app/src/main/res/font/ibm_plex_sans_arabic.ttf`.
 * Zero runtime downloads. Installed via `font-util install "IBM Plex Sans Arabic" "Inter" --target app/src/main/res/font`.
 */
val IBMPlexSansArabicFontFamily: FontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Light),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.ExtraBold)
)

/**
 * Primary Latin typeface bundled locally at `app/src/main/res/font/inter.ttf`.
 * Zero runtime downloads.
 */
val InterFontFamily: FontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Light),
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
    Font(R.font.inter, FontWeight.ExtraBold)
)

/**
 * Backward-compatible font family aliases routed to the upgraded local typefaces
 * so existing references inherit IBM Plex Sans Arabic / Inter without modifying layouts.
 */
val AlexandriaFontFamily: FontFamily = IBMPlexSansArabicFontFamily
val PlusJakartaFontFamily: FontFamily = InterFontFamily

/**
 * Selects the primary font family for the active locale while keeping RTL/LTR behavior intact.
 */
fun nawashefFontFamily(isArabic: Boolean): FontFamily =
    if (isArabic) IBMPlexSansArabicFontFamily else InterFontFamily

/**
 * Centralized Material 3 Typography system for Nawashef.
 *
 * Weights:
 * - Display / Headlines: [FontWeight.SemiBold] (600)
 * - Titles: [FontWeight.Medium] (500)
 * - Body: [FontWeight.Normal] (400)
 * - Buttons / Labels: [FontWeight.Medium] (500)
 *
 * Arabic uses `0.sp` letter spacing to preserve cursive glyph connections and generous
 * line heights (~1.45x–1.67x) for comfortable RTL readability.
 * English uses Inter with subtle optical tracking on display and headline sizes.
 */
fun buildNawashefTypography(isArabic: Boolean): Typography {
    val activeFamily = nawashefFontFamily(isArabic)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 32.sp,
            lineHeight = if (isArabic) 46.sp else 40.sp,
            letterSpacing = if (isArabic) 0.sp else (-0.4).sp
        ),
        displayMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 29.sp,
            lineHeight = if (isArabic) 42.sp else 37.sp,
            letterSpacing = if (isArabic) 0.sp else (-0.3).sp
        ),
        displaySmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = if (isArabic) 39.sp else 34.sp,
            letterSpacing = if (isArabic) 0.sp else (-0.25).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 25.sp,
            lineHeight = if (isArabic) 37.sp else 33.sp,
            letterSpacing = if (isArabic) 0.sp else (-0.2).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 23.sp,
            lineHeight = if (isArabic) 35.sp else 31.sp,
            letterSpacing = if (isArabic) 0.sp else (-0.15).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 21.sp,
            lineHeight = if (isArabic) 32.sp else 29.sp,
            letterSpacing = if (isArabic) 0.sp else (-0.1).sp
        ),
        titleLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            lineHeight = if (isArabic) 27.sp else 25.sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = if (isArabic) 25.sp else 23.sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = if (isArabic) 22.sp else 21.sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = if (isArabic) 25.sp else 23.sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = if (isArabic) 22.sp else 20.sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = if (isArabic) 20.sp else 18.sp,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = if (isArabic) 21.sp else 20.sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = if (isArabic) 19.sp else 17.sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = if (isArabic) 17.sp else 15.sp,
            letterSpacing = if (isArabic) 0.sp else 0.1.sp
        )
    )
}
