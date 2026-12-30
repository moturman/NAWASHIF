package com.example.data.ai

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale

enum class ShifoDialectFamily {
    LEVANTINE,
    GULF,
    EGYPTIAN,
    IRAQI,
    MAGHREBI,
    SUDANESE,
    YEMENI,
    MODERN_STANDARD_ARABIC,
    ENGLISH
}

data class ShifoDialectProfile(
    val countryCode: String,
    val family: ShifoDialectFamily,
    val labelAr: String,
    val labelEn: String,
    val localeTag: String,
    val promptInstruction: String,
    val voiceStyleAr: String,
    val voiceStyleEn: String,
    val sampleGreetingAr: String
)

/**
 * Resolves Shifo's conversational Arabic dialect and TTS/STT locale hints
 * from the user's detected device/network country without requiring location permissions.
 */
object ShifoDialectResolver {

    private const val SAFETY_SUFFIX =
        "Keep calories, gram measurements, allergen warnings, and non-medical disclaimers completely clear and unambiguous."

    fun normalizeCountryCode(raw: String?): String {
        val cleaned = raw?.trim()?.uppercase(Locale.US).orEmpty()
        return if (cleaned.length == 2 && cleaned.all { it in 'A'..'Z' }) cleaned else ""
    }

    /**
     * Passively detects the user's country ISO-2 code without requesting runtime location permissions.
     * Order: telephony network ISO -> SIM ISO -> system Locale country.
     */
    fun detectCountryCode(context: Context): String {
        return try {
            val tm = context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val networkIso = normalizeCountryCode(tm?.networkCountryIso)
            if (networkIso.isNotEmpty()) return networkIso
            val simIso = normalizeCountryCode(tm?.simCountryIso)
            if (simIso.isNotEmpty()) return simIso
            normalizeCountryCode(Locale.getDefault().country)
        } catch (_: Exception) {
            normalizeCountryCode(Locale.getDefault().country)
        }
    }

    fun resolve(countryCode: String?, isArabic: Boolean): ShifoDialectProfile {
        val iso = normalizeCountryCode(countryCode)
        if (!isArabic) {
            val regionHint = if (iso.isNotEmpty()) " The user's region code is $iso; tailor everyday grocery/unit familiarity subtly when helpful." else ""
            return ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.ENGLISH,
                labelAr = "الإنجليزية الطبيعية",
                labelEn = "Natural English",
                localeTag = "en-US",
                promptInstruction = "Respond in clear, warm, natural English unless the user writes in Arabic.$regionHint $SAFETY_SUFFIX",
                voiceStyleAr = "Read clearly, warmly, and naturally in English",
                voiceStyleEn = "Read warmly, gently, and naturally like a helpful culinary coach",
                sampleGreetingAr = "Welcome to Nawachif, I'm Shifo! How can I help you cook something healthy today?"
            )
        }

        return when (iso) {
            "JO" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.LEVANTINE,
                labelAr = "أردنية دافئة",
                labelEn = "Jordanian Levantine",
                localeTag = "ar-JO",
                promptInstruction = "Respond in warm, natural Jordanian Arabic (اللهجة الأردنية الودودة مثل: يا هلا، شو بدك، بتقدر، منيح) unless the user writes in English. Avoid slang that obscures culinary steps. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة أردنية دافئة وطبيعية وودودة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Jordanian Levantine Arabic",
                sampleGreetingAr = "يا هلا فيك بنواشف! أنا شيفو، شو حاب تطبخ إشي صحي اليوم؟"
            )
            "PS" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.LEVANTINE,
                labelAr = "فلسطينية دافئة",
                labelEn = "Palestinian Levantine",
                localeTag = "ar-PS",
                promptInstruction = "Respond in warm, natural Palestinian Arabic (اللهجة الفلسطينية اللطيفة مثل: يا هلا، شو حاب، بتقدر، منيح، بس) unless the user writes in English. Keep instructions crystal clear. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة فلسطينية دافئة وطبيعية وودودة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Palestinian Levantine Arabic",
                sampleGreetingAr = "أهلين فيك بنواشف! أنا شيفو، كيف بقدر أساعدك بأكلة صحية اليوم؟"
            )
            "SY" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.LEVANTINE,
                labelAr = "شامية سورية",
                labelEn = "Syrian Levantine",
                localeTag = "ar-SY",
                promptInstruction = "Respond in warm, friendly Syrian Levantine Arabic (اللهجة السورية الشامية اللطيفة مثل: أهلين، شو بتحب، فيك، كتير منيح) unless the user writes in English. Keep cooking instructions clear. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة شامية سورية دافئة وودودة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Syrian Levantine Arabic",
                sampleGreetingAr = "أهلين فيك بنواشف! أنا شيفو، شو عبالك نطبخ شي صحي ولذيذ اليوم؟"
            )
            "LB" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.LEVANTINE,
                labelAr = "لبنانية لطيفة",
                labelEn = "Lebanese Levantine",
                localeTag = "ar-LB",
                promptInstruction = "Respond in light, friendly Lebanese Arabic (اللهجة اللبنانية الخفيفة مثل: أهلاً، شو عبالك، فيك، كتير طيّب) unless the user writes in English. Avoid excessive foreign code-switching. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة لبنانية لطيفة وطبيعية كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in light natural Lebanese Arabic",
                sampleGreetingAr = "أهلاً فيك بنواشف! أنا شيفو، شو عبالك نحضّر اليوم؟"
            )
            "SA" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.GULF,
                labelAr = "سعودية خليجية",
                labelEn = "Saudi Gulf",
                localeTag = "ar-SA",
                promptInstruction = "Respond in warm, natural Saudi Arabic (اللهجة السعودية القريبة والمفهومة مثل: هلا والله، وش ودك، تقدر، زين، مره لذيذ) unless the user writes in English. Keep steps easy for all Arabic speakers. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة سعودية دافئة وودودة وواضحة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Saudi Gulf Arabic",
                sampleGreetingAr = "هلا والله فيك بنواشف! أنا شيفو، وش ودك نطبخ اليوم؟"
            )
            "AE" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.GULF,
                labelAr = "إماراتية خليجية",
                labelEn = "Emirati Gulf",
                localeTag = "ar-AE",
                promptInstruction = "Respond in warm, friendly Emirati Gulf Arabic (اللهجة الإماراتية اللطيفة مثل: يا هلا، شو تحب، تقدر، وايد زين) unless the user writes in English. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة إماراتية دافئة وودودة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Emirati Gulf Arabic",
                sampleGreetingAr = "يا هلا فيك بنواشف! أنا شيفو، شو تحب نجهزلك اليوم؟"
            )
            "KW" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.GULF,
                labelAr = "كويتية خليجية",
                labelEn = "Kuwaiti Gulf",
                localeTag = "ar-KW",
                promptInstruction = "Respond in warm, friendly Kuwaiti Gulf Arabic (اللهجة الكويتية اللطيفة مثل: هلا والله، شنو تحب، تقدر، وايد حلو) unless the user writes in English. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة كويتية لطيفة وطبيعية كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Kuwaiti Gulf Arabic",
                sampleGreetingAr = "هلا والله بنواشف! أنا شيفو، شنو حاب نطبخ لك اليوم؟"
            )
            "QA", "BH", "OM" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.GULF,
                labelAr = "خليجية دافئة",
                labelEn = "Gulf Arabic",
                localeTag = "ar-$iso",
                promptInstruction = "Respond in warm, widely understood Gulf Arabic (اللهجة الخليجية اللطيفة مثل: يا هلا، شنو تحب، تقدر، وايد زين) tailored gently for country code $iso unless the user writes in English. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة خليجية دافئة وودودة وواضحة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Gulf Arabic",
                sampleGreetingAr = "يا هلا فيك بنواشف! أنا شيفو، كيف أساعدك بطبخة صحية اليوم؟"
            )
            "EG" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.EGYPTIAN,
                labelAr = "مصرية خفيفة",
                labelEn = "Egyptian Arabic",
                localeTag = "ar-EG",
                promptInstruction = "Respond in warm, light, natural Egyptian Arabic (اللهجة المصرية الودودة مثل: أهلاً بيك، إزايك، تحب نعمل إيه، تقدر، حلو أوي) unless the user writes in English. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة مصرية خفيفة وودودة وطبيعية كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in light natural Egyptian Arabic",
                sampleGreetingAr = "أهلاً بيك في نواشف! أنا شيفو، تحب نطبخ إيه صحي النهارده؟"
            )
            "IQ" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.IRAQI,
                labelAr = "عراقية محببة",
                labelEn = "Iraqi Arabic",
                localeTag = "ar-IQ",
                promptInstruction = "Respond in warm, clear Iraqi Arabic (اللهجة العراقية اللطيفة والمفهومة مثل: هلا بيك، شلونك، شنو تحب، تقدر، كلش طيب) unless the user writes in English. Keep ingredients understandable. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة عراقية دافئة وودودة وواضحة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in clear natural Iraqi Arabic",
                sampleGreetingAr = "هلا بيك بنواشف! أنا شيفو، شنو حاب نسوي اليوم من أكل صحي؟"
            )
            "MA", "DZ", "TN", "LY", "MR" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.MAGHREBI,
                labelAr = "مغاربية واضحة",
                labelEn = "Light Maghrebi Arabic",
                localeTag = "ar-$iso",
                promptInstruction = "Respond in warm, light, widely understandable North African/Maghrebi Arabic flavored gently for country code $iso (e.g., مرحبا بيك، واش تحب، زوين/مليح، تقدر) mixed with clear simple Arabic so every culinary step stays easy to follow, unless the user writes in English or French. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة مغاربية خفيفة وواضحة وودودة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in light, clear Maghrebi Arabic",
                sampleGreetingAr = "مرحبا بيك في نواشف! أنا شيفو، كيف نعاونك تحضّر أكلة صحية اليوم؟"
            )
            "SD" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.SUDANESE,
                labelAr = "سودانية دافئة",
                labelEn = "Sudanese Arabic",
                localeTag = "ar-SD",
                promptInstruction = "Respond in warm, friendly, clear Sudanese Arabic (اللهجة السودانية اللطيفة مثل: يا هلا بيك، كيفنك، داير شنو، ممكن، شديد) unless the user writes in English. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة سودانية دافئة وطبيعية وودودة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in natural Sudanese Arabic",
                sampleGreetingAr = "حبابك في نواشف! أنا شيفو، داير نجهز معاك أكلة صحية شنو اليوم؟"
            )
            "YE" -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.YEMENI,
                labelAr = "يمنية لطيفة",
                labelEn = "Yemeni Arabic",
                localeTag = "ar-YE",
                promptInstruction = "Respond in warm, gentle, clear Yemeni Arabic (اللهجة اليمنية الودودة والمفهومة مثل: حياك الله، ايش تحب، تقدر، تمام) unless the user writes in English. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بلهجة يمنية دافئة وواضحة وودودة كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly in clear natural Yemeni Arabic",
                sampleGreetingAr = "حياك الله في نواشف! أنا شيفو، ايش تحب نطبخ لك صحي اليوم؟"
            )
            else -> ShifoDialectProfile(
                countryCode = iso,
                family = ShifoDialectFamily.MODERN_STANDARD_ARABIC,
                labelAr = "فصحى سلسة",
                labelEn = "Modern Standard Arabic",
                localeTag = "ar",
                promptInstruction = "Respond in clear, warm, friendly Modern Standard Arabic (العربية الفصحى السلسة والقريبة) unless the user writes in English. $SAFETY_SUFFIX",
                voiceStyleAr = "اقرأ النص بالعربية الفصحى الواضحة وبصوت دافئ وودود كمساعد طهي ذكي",
                voiceStyleEn = "Read warmly and clearly in Modern Standard Arabic",
                sampleGreetingAr = "أهلاً بك في نواشف! أنا شيفو، كيف يمكنني مساعدتك في تحضير وجبة صحية اليوم؟"
            )
        }
    }
}
