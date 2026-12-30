package com.example

import com.example.data.ai.ShifoDialectFamily
import com.example.data.ai.ShifoDialectResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShifoDialectTest {

    @Test
    fun mapsLevantineCountriesToExpectedDialects() {
        val jo = ShifoDialectResolver.resolve("jo", isArabic = true)
        assertEquals("JO", jo.countryCode)
        assertEquals(ShifoDialectFamily.LEVANTINE, jo.family)
        assertEquals("ar-JO", jo.localeTag)
        assertTrue(jo.promptInstruction.contains("Jordanian"))
        assertTrue(jo.voiceStyleAr.contains("أردنية"))

        assertEquals(ShifoDialectFamily.LEVANTINE, ShifoDialectResolver.resolve("PS", isArabic = true).family)
        assertEquals(ShifoDialectFamily.LEVANTINE, ShifoDialectResolver.resolve("SY", isArabic = true).family)
        assertEquals(ShifoDialectFamily.LEVANTINE, ShifoDialectResolver.resolve("LB", isArabic = true).family)
    }

    @Test
    fun mapsGulfEgyptianIraqiMaghrebiSudaneseAndYemeni() {
        val sa = ShifoDialectResolver.resolve("SA", isArabic = true)
        assertEquals(ShifoDialectFamily.GULF, sa.family)
        assertEquals("ar-SA", sa.localeTag)

        val ae = ShifoDialectResolver.resolve("AE", isArabic = true)
        assertEquals(ShifoDialectFamily.GULF, ae.family)
        assertEquals("ar-AE", ae.localeTag)

        val eg = ShifoDialectResolver.resolve("eg", isArabic = true)
        assertEquals(ShifoDialectFamily.EGYPTIAN, eg.family)
        assertEquals("ar-EG", eg.localeTag)
        assertTrue(eg.voiceStyleAr.contains("مصرية"))

        val iq = ShifoDialectResolver.resolve("IQ", isArabic = true)
        assertEquals(ShifoDialectFamily.IRAQI, iq.family)

        val ma = ShifoDialectResolver.resolve("MA", isArabic = true)
        assertEquals(ShifoDialectFamily.MAGHREBI, ma.family)
        assertEquals("ar-MA", ma.localeTag)

        assertEquals(ShifoDialectFamily.MAGHREBI, ShifoDialectResolver.resolve("DZ", isArabic = true).family)
        assertEquals(ShifoDialectFamily.MAGHREBI, ShifoDialectResolver.resolve("TN", isArabic = true).family)
        assertEquals(ShifoDialectFamily.SUDANESE, ShifoDialectResolver.resolve("SD", isArabic = true).family)
        assertEquals(ShifoDialectFamily.YEMENI, ShifoDialectResolver.resolve("YE", isArabic = true).family)
    }

    @Test
    fun fallsBackToModernStandardArabicForUnknownOrInvalidCountry() {
        listOf(null, "", "  ", "USA", "12", "DE", "JP").forEach { code ->
            val profile = ShifoDialectResolver.resolve(code, isArabic = true)
            assertEquals(ShifoDialectFamily.MODERN_STANDARD_ARABIC, profile.family)
            assertEquals("ar", profile.localeTag)
            assertTrue(profile.promptInstruction.contains("Modern Standard Arabic"))
            assertTrue(profile.promptInstruction.contains("allergen warnings"))
        }
    }

    @Test
    fun englishModeUsesNaturalEnglishRegardlessOfArabicCountry() {
        val profile = ShifoDialectResolver.resolve("EG", isArabic = false)
        assertEquals(ShifoDialectFamily.ENGLISH, profile.family)
        assertEquals("en-US", profile.localeTag)
        assertEquals("EG", profile.countryCode)
        assertTrue(profile.promptInstruction.contains("English"))
        assertTrue(profile.promptInstruction.contains("EG"))
        assertTrue(profile.promptInstruction.contains("allergen warnings"))
    }
}
