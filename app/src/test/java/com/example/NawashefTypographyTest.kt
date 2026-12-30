package com.example

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlexandriaFontFamily
import com.example.ui.theme.IBMPlexSansArabicFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrototypeCairoFontFamily
import com.example.ui.theme.buildNawashefTypography
import com.example.ui.theme.buildNawashefUnifiedTypography
import com.example.ui.theme.nawashefFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NawashefTypographyTest {

    @Test
    fun arabicTypographyUsesIbmPlexSansArabicWithZeroTrackingAndGenerousLineHeight() {
        val ar = buildNawashefTypography(isArabic = true)
        val en = buildNawashefTypography(isArabic = false)

        val arStyles = listOf(
            ar.displayLarge, ar.displayMedium, ar.displaySmall,
            ar.headlineLarge, ar.headlineMedium, ar.headlineSmall,
            ar.titleLarge, ar.titleMedium, ar.titleSmall,
            ar.bodyLarge, ar.bodyMedium, ar.bodySmall,
            ar.labelLarge, ar.labelMedium, ar.labelSmall
        )
        val enStyles = listOf(
            en.displayLarge, en.displayMedium, en.displaySmall,
            en.headlineLarge, en.headlineMedium, en.headlineSmall,
            en.titleLarge, en.titleMedium, en.titleSmall,
            en.bodyLarge, en.bodyMedium, en.bodySmall,
            en.labelLarge, en.labelMedium, en.labelSmall
        )

        arStyles.forEachIndexed { idx, style ->
            assertEquals("AR style $idx fontFamily", IBMPlexSansArabicFontFamily, style.fontFamily)
            assertEquals("AR style $idx letterSpacing", 0.sp, style.letterSpacing)
            assertTrue(
                "AR style $idx lineHeight (${style.lineHeight}) should exceed or equal EN (${enStyles[idx].lineHeight})",
                style.lineHeight.value >= enStyles[idx].lineHeight.value
            )
            assertTrue(
                "AR style $idx lineHeight (${style.lineHeight}) should exceed fontSize (${style.fontSize})",
                style.lineHeight.value > style.fontSize.value
            )
        }

        enStyles.forEachIndexed { idx, style ->
            assertEquals("EN style $idx fontFamily", InterFontFamily, style.fontFamily)
        }
    }

    @Test
    fun typographyWeightsFollowMaterial3HierarchySpec() {
        for (isArabic in listOf(true, false)) {
            val t = buildNawashefTypography(isArabic)
            // Display & Headlines: SemiBold (600)
            assertEquals(FontWeight.SemiBold, t.displayLarge.fontWeight)
            assertEquals(FontWeight.SemiBold, t.displayMedium.fontWeight)
            assertEquals(FontWeight.SemiBold, t.displaySmall.fontWeight)
            assertEquals(FontWeight.SemiBold, t.headlineLarge.fontWeight)
            assertEquals(FontWeight.SemiBold, t.headlineMedium.fontWeight)
            assertEquals(FontWeight.SemiBold, t.headlineSmall.fontWeight)

            // Titles: Medium (500)
            assertEquals(FontWeight.Medium, t.titleLarge.fontWeight)
            assertEquals(FontWeight.Medium, t.titleMedium.fontWeight)
            assertEquals(FontWeight.Medium, t.titleSmall.fontWeight)

            // Body: Regular / Normal (400)
            assertEquals(FontWeight.Normal, t.bodyLarge.fontWeight)
            assertEquals(FontWeight.Normal, t.bodyMedium.fontWeight)
            assertEquals(FontWeight.Normal, t.bodySmall.fontWeight)

            // Buttons & Labels: Medium (500)
            assertEquals(FontWeight.Medium, t.labelLarge.fontWeight)
            assertEquals(FontWeight.Medium, t.labelMedium.fontWeight)
            assertEquals(FontWeight.Medium, t.labelSmall.fontWeight)
        }
    }

    @Test
    fun localeHelperAndLegacyAliasesRouteToUpgradedFamilies() {
        assertEquals(IBMPlexSansArabicFontFamily, nawashefFontFamily(isArabic = true))
        assertEquals(InterFontFamily, nawashefFontFamily(isArabic = false))
        assertEquals(IBMPlexSansArabicFontFamily, AlexandriaFontFamily)
        assertEquals(IBMPlexSansArabicFontFamily, PrototypeCairoFontFamily)
        assertEquals(InterFontFamily, PlusJakartaFontFamily)
        assertEquals(buildNawashefTypography(true), buildNawashefUnifiedTypography(true))
        assertEquals(buildNawashefTypography(false), buildNawashefUnifiedTypography(false))
    }
}
