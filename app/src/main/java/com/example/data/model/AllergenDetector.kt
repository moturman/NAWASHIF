package com.example.data.model

/**
 * Infers common food allergens from Arabic and English recipe titles and ingredients.
 * Empty allergen lists on imported or unverified dishes MUST never be treated as allergen-free.
 */
object AllergenDetector {

    private val allergenKeywords: Map<String, List<String>> = linkedMapOf(
        "Dairy" to listOf(
            "حليب", "لبن", "زبادي", "جبن", "جبنة", "زبدة", "سمن", "قشطة", "كريمة", "جميد",
            "شيدر", "موزاريلا", "فيتا", "لبنة", "بارميزان",
            "milk", "yogurt", "cheese", "butter", "ghee", "cream", "jameed",
            "dairy", "whey", "parmesan", "feta", "labneh", "ricotta", "mozzarella"
        ),
        "Eggs" to listOf(
            "بيض", "بيضة", "صفار", "بياض", "مايونيز",
            "egg", "eggs", "mayo", "mayonnaise"
        ),
        "Wheat/Gluten" to listOf(
            "قمح", "دقيق", "طحين", "خبز", "مكرونة", "باستا", "شعرية", "برغل", "فريكة",
            "سميد", "نودلز", "شعير", "كسكس", "تورتيلا", "بيتا", "بقسماط", "كاتشب", "صوص صويا", "صلصة صويا",
            "wheat", "flour", "bread", "pasta", "bulgur", "freekeh", "semolina",
            "noodle", "noodles", "gluten", "pita", "tortilla", "couscous", "barley",
            "breadcrumbs", "soy sauce", "spaghetti", "lasagna"
        ),
        "Fish" to listOf(
            "سمك", "أسماك", "تونة", "سلمون", "سردين", "ماكريل", "فيليه سمك", "فيليه سلمون", "أنشوجة",
            "fish", "tuna", "salmon", "sardine", "anchovy", "mackerel", "cod", "tilapia", "trout"
        ),
        "Shellfish" to listOf(
            "روبيان", "جمبري", "قريدس", "محار", "سلطعون", "كابوريا", "حبار", "كاليماري",
            "shrimp", "prawn", "crab", "lobster", "shellfish", "squid", "calamari", "clam", "mussel"
        ),
        "Peanuts" to listOf(
            "فول سوداني", "زبدة الفول السوداني", "فستق عبيد",
            "peanut", "peanuts", "peanut butter"
        ),
        "Tree Nuts" to listOf(
            "لوز", "جوز", "فستق", "صنوبر", "كاجو", "بندق", "مكسرات", "جوز هند",
            "almond", "walnut", "pistachio", "pine nut", "cashew", "hazelnut", "pecan", "tree nut"
        ),
        "Sesame" to listOf(
            "سمسم", "طحينة", "طحينية", "حلاوة",
            "sesame", "tahini", "halva"
        ),
        "Soy" to listOf(
            "صويا", "توفو", "إدامامي", "إداماميه", "ميسو", "تمبيه",
            "soy", "soya", "tofu", "edamame", "miso", "tempeh"
        )
    )

    private val arabicAliasToCanonical: Map<String, String> = mapOf(
        "ألبان" to "Dairy",
        "الألبان" to "Dairy",
        "حليب" to "Dairy",
        "لاكتوز" to "Dairy",
        "dairy" to "Dairy",
        "milk" to "Dairy",
        "lactose" to "Dairy",
        "بيض" to "Eggs",
        "البيض" to "Eggs",
        "egg" to "Eggs",
        "eggs" to "Eggs",
        "جلوتين" to "Wheat/Gluten",
        "غلوتين" to "Wheat/Gluten",
        "قمح" to "Wheat/Gluten",
        "gluten" to "Wheat/Gluten",
        "wheat" to "Wheat/Gluten",
        "سمك" to "Fish",
        "أسماك" to "Fish",
        "fish" to "Fish",
        "مأكولات بحرية" to "Shellfish",
        "جمبري" to "Shellfish",
        "روبيان" to "Shellfish",
        "قشريات" to "Shellfish",
        "shellfish" to "Shellfish",
        "shrimp" to "Shellfish",
        "فول سوداني" to "Peanuts",
        "peanut" to "Peanuts",
        "peanuts" to "Peanuts",
        "مكسرات" to "Tree Nuts",
        "tree nuts" to "Tree Nuts",
        "nuts" to "Tree Nuts",
        "سمسم" to "Sesame",
        "طحينة" to "Sesame",
        "sesame" to "Sesame",
        "صويا" to "Soy",
        "soy" to "Soy"
    )

    fun inferFromText(
        titleAr: String = "",
        titleEn: String = "",
        ingredients: List<String> = emptyList()
    ): List<String> {
        val haystack = buildString {
            append(titleAr).append(' ')
            append(titleEn).append(' ')
            ingredients.forEach { append(it).append(' ') }
        }.lowercase()
        if (haystack.isBlank()) return emptyList()
        return allergenKeywords.entries
            .filter { (_, keywords) -> keywords.any { kw -> haystack.contains(kw) } }
            .map { it.key }
    }

    /**
     * Returns the union of declared allergens AND allergens inferred from recipe title & ingredients.
     */
    fun effectiveAllergens(recipe: DiscoveryRecipe): List<String> {
        val combined = LinkedHashSet<String>()
        recipe.allergens.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty()) {
                combined.add(canonicalizeAllergen(trimmed))
            }
        }
        val inferred = inferFromText(
            titleAr = recipe.titleAr,
            titleEn = recipe.titleEn,
            ingredients = recipe.ingredientsAr + recipe.ingredientsEn
        )
        combined.addAll(inferred)
        return combined.toList()
    }

    fun canonicalizeAllergen(raw: String): String {
        val key = raw.trim().lowercase()
        arabicAliasToCanonical[key]?.let { return it }
        return arabicAliasToCanonical.entries.firstOrNull { key.contains(it.key) }?.value ?: raw.trim()
    }

    /**
     * Zero-tolerance allergen check across declared + inferred allergens.
     */
    fun isSafeForUser(recipe: DiscoveryRecipe, userAllergies: List<String>): Boolean {
        if (userAllergies.isEmpty()) return true
        val effective = effectiveAllergens(recipe)
        if (NawashefFoodCatalog.isAllergyConflict(effective, userAllergies)) return false
        val normalizedUser = userAllergies
            .map { canonicalizeAllergen(it).lowercase() }
            .filter { it.isNotBlank() && it != "none" && it != "لا يوجد" }
            .toSet()
        if (normalizedUser.isEmpty()) return true
        val normalizedEffective = effective.map { it.lowercase() }.toSet()
        return normalizedUser.none { ua ->
            normalizedEffective.any { eff -> eff == ua || eff.contains(ua) || ua.contains(eff) }
        }
    }
}
