package com.example.data.model

import com.example.R

enum class FoodCategoryFilter(val arLabel: String, val enLabel: String) {
    ALL("الكل", "All"),
    BREAKFAST("فطور", "Breakfast"),
    LUNCH("غداء", "Lunch"),
    DINNER("عشاء", "Dinner"),
    DESSERTS("حلويات صحية", "Healthy Desserts"),
    DRINKS("مشروبات", "Drinks"),
    SNACKS("سناكات", "Snacks")
}

enum class DiscoverGoalFilter(val arLabel: String, val enLabel: String) {
    ALL("جميع الأهداف", "All Goals"),
    LOSE_WEIGHT("إنقاص الوزن", "Lose Weight"),
    GAIN_MUSCLE("بناء العضلات", "Build Muscle"),
    MAINTAIN("الحفاظ على الوزن", "Maintain Weight"),
    EAT_HEALTHY("تغذية صحية", "Eat Healthy"),
    QUICK_HEALTHY("وجبات سريعة صحية", "Quick Healthy Meals"),
    HIGH_PROTEIN("عالي البروتين", "High Protein")
}

enum class RecipeCuisineRegion(val arLabel: String, val enLabel: String) {
    ALL("الكل", "All"),
    EASTERN("شرقي", "Eastern"),
    WESTERN("غربي", "Western")
}

enum class RecipeDifficulty(val arLabel: String, val enLabel: String) {
    EASY("سهل", "Easy"),
    MEDIUM("متوسط", "Medium")
}

enum class DietaryStyleOption(
    val code: String,
    val arLabel: String,
    val enLabel: String,
    val arDesc: String,
    val enDesc: String
) {
    SEAFOOD("SEAFOOD", "بحري", "Seafood", "غني بأوميغا 3 والأسماك الطازجة", "Rich in omega-3 & fresh seafood"),
    HIGH_PROTEIN("HIGH_PROTEIN", "لحوم", "High Protein", "دعم مثالي لبناء العضلات والشبع", "Optimized for lean meat, protein & satiety"),
    VEGAN("VEGAN", "نباتي", "Vegan", "مكونات نباتية 100% خالية من المنتجات الحيوانية", "100% plant-based, zero animal ingredients"),
    KETO("KETO", "كيتو", "Keto", "كربوهيدرات منخفضة جداً ودهون صحية", "Very low carb & healthy fats"),
    LOW_CARB("LOW_CARB", "صحي", "Healthy Low Carb", "تركيز على البروتين والخضار والدهون الصحية", "Clean eating with veggies & healthy fats"),
    BALANCED("BALANCED", "متوازن", "Balanced", "توزيع متوازن للبروتين والكربوهيدرات والدهون", "Balanced protein, carbs, and healthy fats"),
    VEGETARIAN("VEGETARIAN", "نباتي مرن", "Vegetarian", "خيارات نباتية غنية بالبيض والألبان والبقوليات", "Plant-forward with eggs, dairy & legumes"),
    NO_PREFERENCE("NO_PREFERENCE", "لا يوجد تفضيل", "No Preference", "مفتوح لجميع الخيارات الغذائية الصحية", "Open to all healthy nutrition options");

    companion object {
        val onboardingGridOptions: List<DietaryStyleOption> = listOf(
            SEAFOOD, HIGH_PROTEIN, VEGAN, KETO, LOW_CARB, BALANCED
        )

        fun fromRaw(raw: String?): DietaryStyleOption =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

data class DetailedGoalOption(
    val code: String,
    val arLabel: String,
    val enLabel: String,
    val mappedGoal: NutritionGoal
)

data class PreferenceChoice(
    val id: String,
    val arLabel: String,
    val enLabel: String,
    val emoji: String,
    val imageResId: Int = R.drawable.img_hero_meal
)

data class DiscoveryRecipe(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val summaryAr: String,
    val summaryEn: String,
    val cuisineAr: String,
    val cuisineEn: String,
    val category: FoodCategoryFilter,
    val goalTags: List<DiscoverGoalFilter>,
    val difficulty: RecipeDifficulty,
    val prepMinutes: Int,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val imageResId: Int,
    val publishedAtEpochMs: Long,
    val ingredientsAr: List<String>,
    val ingredientsEn: List<String>,
    val stepsAr: List<String>,
    val stepsEn: List<String>,
    val allergens: List<String> = emptyList(),
    val isFeaturedDayRecipe: Boolean = false,
    val cuisineRegion: RecipeCuisineRegion = RecipeCuisineRegion.WESTERN,
    val nativeName: String = "",
    val countryCode: String = "",
    val countryAr: String = cuisineAr,
    val countryEn: String = cuisineEn,
    val worldRegion: WorldRegion = if (cuisineRegion == RecipeCuisineRegion.EASTERN) WorldRegion.ARAB else WorldRegion.OTHER,
    val cuisineId: String = "",
    val originHistoryAr: String = "",
    val originHistoryEn: String = "",
    val cookMinutes: Int = 0,
    val servings: Int = 1,
    val fiberG: Double = 4.0,
    val toolsAr: List<String> = emptyList(),
    val toolsEn: List<String> = emptyList(),
    val cookingMethods: List<CookingMethod> = emptyList(),
    val dietaryTags: List<String> = emptyList(),
    val substitutionsAr: String = "",
    val substitutionsEn: String = "",
    val veganOptionAr: String = "",
    val veganOptionEn: String = "",
    val glutenFreeOptionAr: String = "",
    val glutenFreeOptionEn: String = "",
    val recipeSource: String = "Nawashef Culinary Editorial",
    val nutritionSource: String = "USDA FoodData Central & Regional Tables",
    val reliabilityGrade: ReliabilityGrade = ReliabilityGrade.CALCULATED,
    val verificationStatus: VerificationStatus = VerificationStatus.REVIEWED,
    val structuredIngredients: List<StructuredIngredient> = emptyList(),
    val imageUrl: String = "",
    val imageSource: String = "Nawashef Bundled Studio Asset",
    val imageLicense: String = "Original Nawashef Asset",
    val imageAttribution: String = "Nawashef",
    val imageStatus: RecipeImageStatus = RecipeImageStatus.PENDING_VERIFICATION,
    val imageLastVerified: String = "",
    val imageSearchQuery: String = "",
    val hasVerifiedFiber: Boolean = false,
    val sugarG: Double? = null,
    val saturatedFatG: Double? = null,
    val sodiumMg: Double? = null,
    val nutritionMethodNote: String = "",
    val nutritionCalcVersion: String = "",
    val isImageAiGenerated: Boolean = false,
    val publicationStatus: RecipePublicationStatus = RecipePublicationStatus.NEEDS_REVIEW,
    val auditIssues: List<String> = emptyList(),
    val isQuarantinedSource: Boolean = false,
    val isCoreCuratedKotlin: Boolean = false,
    val libraryVersion: String = RECIPE_LIBRARY_VERSION
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun summary(isArabic: Boolean): String = if (isArabic) summaryAr else summaryEn
    fun cuisine(isArabic: Boolean): String = if (isArabic) cuisineAr else cuisineEn
    fun ingredients(isArabic: Boolean): List<String> = if (isArabic) ingredientsAr else ingredientsEn
    fun steps(isArabic: Boolean): List<String> = if (isArabic) stepsAr else stepsEn
    fun originHistory(isArabic: Boolean): String = if (isArabic) originHistoryAr else originHistoryEn
    fun tools(isArabic: Boolean): List<String> = if (isArabic) toolsAr else toolsEn
    fun substitutions(isArabic: Boolean): String = if (isArabic) substitutionsAr else substitutionsEn
    fun veganOption(isArabic: Boolean): String = if (isArabic) veganOptionAr else veganOptionEn
    fun glutenFreeOption(isArabic: Boolean): String = if (isArabic) glutenFreeOptionAr else glutenFreeOptionEn
    val hasKnownNutrition: Boolean
        get() = calories > 0

    fun formattedCaloriesLabel(isArabic: Boolean): String =
        if (hasKnownNutrition) "$calories kcal" else if (isArabic) "قيمة غير محددة" else "Nutrition N/A"

    fun resolvedCuisineId(): String =
        cuisineId.ifBlank { GlobalCuisinesCatalog.findByIdOrName(cuisineEn)?.id ?: GlobalCuisinesCatalog.findByIdOrName(cuisineAr)?.id ?: "" }
    fun resolvedImageSearchQuery(): String =
        imageSearchQuery.ifBlank { RecipeImageMatcher.buildDishSearchQuery(titleAr, titleEn, cuisineEn, category, ingredientsAr) }

    fun toSavedRecipe(isArabic: Boolean): SavedRecipe = SavedRecipe(
        id = id,
        title = title(isArabic),
        cuisine = cuisine(isArabic),
        calories = calories,
        proteinG = proteinG,
        carbsG = carbsG,
        fatG = fatG,
        fiberG = fiberG,
        prepMinutes = prepMinutes,
        ingredients = ingredients(isArabic),
        steps = steps(isArabic),
        tags = goalTags.map { if (isArabic) it.arLabel else it.enLabel },
        source = "DISCOVERY",
        imageUrl = imageUrl,
        imageSource = imageSource,
        imageLicense = imageLicense,
        imageAttribution = imageAttribution,
        imageStatus = imageStatus.name,
        imageLastVerified = imageLastVerified
    )
}

object NawashefDiscoveryCatalog {
    val detailedGoalChoices: List<DetailedGoalOption> = listOf(
        DetailedGoalOption("LOSE_WEIGHT", "خسارة الوزن", "Lose weight", NutritionGoal.LOSE_WEIGHT),
        DetailedGoalOption("GAIN_WEIGHT", "زيادة الوزن", "Gain weight healthily", NutritionGoal.GAIN_MUSCLE),
        DetailedGoalOption("GAIN_MUSCLE", "بناء العضلات", "Build muscle", NutritionGoal.GAIN_MUSCLE),
        DetailedGoalOption("MAINTAIN", "المحافظة على الوزن", "Maintain my weight", NutritionGoal.MAINTAIN),
        DetailedGoalOption("IMPROVE_HEALTH", "تحسين الصحة العامة", "Improve overall health", NutritionGoal.EAT_HEALTHY),
        DetailedGoalOption("ORGANIZE_NUTRITION", "تنظيم التغذية", "Organize nutrition & daily meals", NutritionGoal.EAT_HEALTHY),
        DetailedGoalOption("LIVE_HEALTHIER", "أعيش حياة صحية أكثر", "Live a healthier lifestyle", NutritionGoal.EAT_HEALTHY),
        DetailedGoalOption("BOOST_ENERGY", "زيادة الطاقة والنشاط", "Boost daily energy", NutritionGoal.EAT_HEALTHY)
    )

    val allergyChoices: List<PreferenceChoice> = listOf(
        PreferenceChoice("Dairy", "الحليب ومشتقاته", "Dairy / Milk", "🥛", R.drawable.img_pref_dairy_1798029307155),
        PreferenceChoice("Wheat/Gluten", "الغلوتين والقمح", "Gluten / Wheat", "🌾", R.drawable.food_avocado_labneh_1796849255502),
        PreferenceChoice("Tree Nuts", "المكسرات", "Tree Nuts", "🌰", R.drawable.food_berry_parfait_1796849255564),
        PreferenceChoice("Peanuts", "الفول السوداني", "Peanuts", "🥜", R.drawable.food_berry_parfait_1796849255564),
        PreferenceChoice("Eggs", "البيض", "Eggs", "🥚", R.drawable.img_hero_meal),
        PreferenceChoice("Fish", "الأسماك", "Fish", "🐟", R.drawable.img_recipe_salmon),
        PreferenceChoice("Shellfish", "المأكولات البحرية", "Shellfish", "🦐", R.drawable.img_recipe_salmon),
        PreferenceChoice("Soy", "الصويا", "Soy", "🫘", R.drawable.img_pref_legumes_1798029305857),
        PreferenceChoice("Sesame", "السمسم", "Sesame", "⚪", R.drawable.food_avocado_labneh_1796849255502)
    )

    val favoriteFoodChoices: List<PreferenceChoice> = listOf(
        PreferenceChoice("Vegetables", "الخضروات", "Vegetables", "🥗", R.drawable.img_pref_vegetables_1798029305801),
        PreferenceChoice("Fruits", "الفواكه", "Fruits", "🍓", R.drawable.food_berry_parfait_1796849255564),
        PreferenceChoice("Grains", "الحبوب الكاملة", "Whole Grains", "🌾", R.drawable.food_avocado_labneh_1796849255502),
        PreferenceChoice("Meat", "اللحوم", "Lean Meat", "🥩", R.drawable.img_pref_meat_1798029305563),
        PreferenceChoice("Chicken", "الدجاج", "Chicken", "🍗", R.drawable.img_pref_poultry_1798029308105),
        PreferenceChoice("Fish", "الأسماك", "Fish & Seafood", "🐟", R.drawable.img_recipe_salmon),
        PreferenceChoice("Dairy", "منتجات الألبان", "Dairy", "🧀", R.drawable.img_pref_dairy_1798029307155),
        PreferenceChoice("Legumes", "البقوليات", "Legumes", "🫘", R.drawable.img_pref_legumes_1798029305857),
        PreferenceChoice("Nuts", "المكسرات", "Nuts & Seeds", "🥜", R.drawable.food_berry_parfait_1796849255564)
    )

    val dislikedFoodChoices: List<PreferenceChoice> = listOf(
        PreferenceChoice("Fried Food", "الأطعمة المقلية", "Fried Foods", "🍟", R.drawable.img_pref_poultry_1798029308105),
        PreferenceChoice("Added Sugar", "السكريات المضافة", "Added Sugars", "🧁", R.drawable.food_berry_parfait_1796849255564),
        PreferenceChoice("Spicy Food", "الأطعمة الحارة", "Spicy Foods", "🌶️", R.drawable.img_pref_vegetables_1798029305801),
        PreferenceChoice("Red Meat", "اللحوم الحمراء", "Red Meat", "🥩", R.drawable.img_pref_meat_1798029305563),
        PreferenceChoice("Seafood", "المأكولات البحرية", "Seafood", "🦐", R.drawable.img_recipe_salmon),
        PreferenceChoice("Heavy Dairy", "الألبان كاملة الدسم", "Heavy Dairy", "🧀", R.drawable.img_pref_dairy_1798029307155),
        PreferenceChoice("Legumes", "البقوليات", "Legumes", "🫘", R.drawable.img_pref_legumes_1798029305857),
        PreferenceChoice("Raw Onion", "البصل والثوم النيء", "Raw Onion & Garlic", "🧅", R.drawable.img_pref_vegetables_1798029305801)
    )

    val cuisineChoices: List<PreferenceChoice> = listOf(
        PreferenceChoice("Jordanian", "الأردني", "Jordanian", "🇯🇴", R.drawable.food_grilled_bowl_1796849263737),
        PreferenceChoice("Arabic", "العربي", "Arabic / Levantine", "🫒", R.drawable.img_pref_dairy_1798029307155),
        PreferenceChoice("Mediterranean", "المتوسطي", "Mediterranean", "🍋", R.drawable.img_pref_vegetables_1798029305801),
        PreferenceChoice("Italian", "الإيطالي", "Italian", "🍝", R.drawable.img_recipe_salmon),
        PreferenceChoice("Asian", "الآسيوي", "Asian", "🥢", R.drawable.img_pref_poultry_1798029308105),
        PreferenceChoice("Indian", "الهندي", "Indian", "🍛", R.drawable.img_pref_legumes_1798029305857),
        PreferenceChoice("Mexican", "المكسيكي", "Mexican", "🥑", R.drawable.food_avocado_labneh_1796849255502),
        PreferenceChoice("ALL_CUISINES", "جميع المطابخ", "All Cuisines", "🌍", R.drawable.img_hero_meal)
    )

    fun foodImageForId(idOrLabel: String): Int {
        val key = idOrLabel.trim()
        return favoriteFoodChoices.firstOrNull {
            it.id.equals(key, true) || it.arLabel.equals(key, true) || it.enLabel.equals(key, true)
        }?.imageResId ?: R.drawable.img_hero_meal
    }

    fun foodLabelForId(idOrLabel: String, isArabic: Boolean): String {
        val key = idOrLabel.trim()
        val match = (favoriteFoodChoices + dislikedFoodChoices + allergyChoices + cuisineChoices).firstOrNull {
            it.id.equals(key, true) || it.arLabel.equals(key, true) || it.enLabel.equals(key, true)
        }
        return if (match != null) (if (isArabic) match.arLabel else match.enLabel) else key
    }

    private val coreBuiltInRecipes: List<DiscoveryRecipe> = listOf(
        DiscoveryRecipe(
            id = "disc_salmon_quinoa",
            titleAr = "فيليه سلمون مشوي مع كينوا وأفوكادو",
            titleEn = "Grilled Salmon, Sweet Potato & Quinoa Bowl",
            summaryAr = "وجبة غنية بأوميغا 3 وبروتين عالي وتوازن مثالي للأحماض الدهنية الصحية.",
            summaryEn = "Omega-3 rich grilled salmon over herb quinoa, sweet potato, and fresh arugula.",
            cuisineAr = "متوسطي",
            cuisineEn = "Mediterranean",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(
                DiscoverGoalFilter.GAIN_MUSCLE,
                DiscoverGoalFilter.HIGH_PROTEIN,
                DiscoverGoalFilter.EAT_HEALTHY
            ),
            difficulty = RecipeDifficulty.MEDIUM,
            prepMinutes = 25,
            calories = 540,
            proteinG = 42.0,
            carbsG = 44.0,
            fatG = 21.0,
            imageResId = R.drawable.img_recipe_salmon,
            publishedAtEpochMs = 1796750000000L,
            ingredientsAr = listOf("160 غ فيليه سلمون", "كوب كينوا مطبوخة", "100 غ بطاطا حلوة مشوية", "نصف أفوكادو", "جرجير وليمون"),
            ingredientsEn = listOf("160g salmon fillet", "1 cup cooked quinoa", "100g roasted sweet potato", "1/2 avocado", "Arugula & lemon"),
            stepsAr = listOf(
                "تبّل السلمون بالليمون والثوم والأعشاب واشوِه 10 دقائق على حرارة متوسطة.",
                "اشوِ مكعبات البطاطا الحلوة بملعقة صغيرة زيت زيتون حتى تنضج.",
                "رتّب الكينوا والجرجير في الوعاء ثم ضع السلمون والأفوكادو وعصرة ليمون."
            ),
            stepsEn = listOf(
                "Season salmon fillet with lemon, garlic, and herbs, then grill 10 minutes.",
                "Roast sweet potato cubes lightly brushed with olive oil until tender.",
                "Layer quinoa and arugula in a bowl, top with salmon, sliced avocado, and fresh lemon."
            ),
            allergens = listOf("Fish"),
            isFeaturedDayRecipe = true,
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_chicken_quinoa",
            titleAr = "سلطة دجاج مشوي مع الحمص والكينوا",
            titleEn = "Mediterranean Grilled Chicken & Chickpea Bowl",
            summaryAr = "مزيج شامي متوسطي عالي البروتين قليل الدهون المشبعة ومثالي للغداء.",
            summaryEn = "Lean herb-grilled chicken breast paired with roasted chickpeas, greens, and lemon dressing.",
            cuisineAr = "متوسطي",
            cuisineEn = "Mediterranean",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(
                DiscoverGoalFilter.LOSE_WEIGHT,
                DiscoverGoalFilter.HIGH_PROTEIN,
                DiscoverGoalFilter.EAT_HEALTHY
            ),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 15,
            calories = 395,
            proteinG = 35.0,
            carbsG = 33.0,
            fatG = 12.0,
            imageResId = R.drawable.food_grilled_bowl_1796849263737,
            publishedAtEpochMs = 1796740000000L,
            ingredientsAr = listOf("150 غ صدر دجاج مشوي", "نصف كوب حمص مسلوق", "نصف كوب كينوا", "طماطم كرزية وخيار", "ليمون وزيت زيتون"),
            ingredientsEn = listOf("150g grilled chicken breast", "1/2 cup boiled chickpeas", "1/2 cup quinoa", "Cherry tomatoes & cucumber", "Lemon & olive oil"),
            stepsAr = listOf(
                "اشوِ شرائح الدجاج المتبلة بالأوريغانو والليمون.",
                "اخلط الكينوا مع الخضروات المقطعة والحمص.",
                "أضف تتبيلة الليمون وزيت الزيتون وقدّمها طازجة."
            ),
            stepsEn = listOf(
                "Grill chicken breast seasoned with oregano and lemon.",
                "Toss cooked quinoa with chopped tomatoes, cucumber, and chickpeas.",
                "Finish with lemon-olive oil dressing and serve fresh."
            ),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_jordanian_zaatar_labneh",
            titleAr = "فطور لبنة وزعتر أردني مع أفوكادو وخبز حبوب كاملة",
            titleEn = "Jordanian Za'atar & Labneh Avocado Flatbread",
            summaryAr = "فطور أردني أصيل بمغذيات متكاملة وبروبيوتيك طبيعي وبداية يوم مشبعة.",
            summaryEn = "Authentic Jordanian strained labneh and wild za'atar topped with avocado on whole-grain bread.",
            cuisineAr = "أردني",
            cuisineEn = "Jordanian",
            category = FoodCategoryFilter.BREAKFAST,
            goalTags = listOf(
                DiscoverGoalFilter.MAINTAIN,
                DiscoverGoalFilter.EAT_HEALTHY,
                DiscoverGoalFilter.QUICK_HEALTHY
            ),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 7,
            calories = 340,
            proteinG = 16.0,
            carbsG = 34.0,
            fatG = 15.0,
            imageResId = R.drawable.food_avocado_labneh_1796849255502,
            publishedAtEpochMs = 1796730000000L,
            ingredientsAr = listOf("ملعقتان كبيرتان لبنة لايت", "ملعقة زعتر أردني بالسمسم", "رغيف خبز قمح كامل صغير", "شرائح أفوكادو وخيار", "نعناع طازج"),
            ingredientsEn = listOf("2 tbsp light labneh", "1 tbsp Jordanian za'atar", "1 small whole-wheat flatbread", "Sliced avocado & cucumber", "Fresh mint"),
            stepsAr = listOf(
                "حمّص خبز القمح الكامل لمدة دقيقتين.",
                "افرد اللبنة وأضف شرائح الأفوكادو ورشة الزعتر.",
                "قدّمه مع الخيار والنعناع الطازج."
            ),
            stepsEn = listOf(
                "Toast whole-wheat flatbread lightly for 2 minutes.",
                "Spread strained labneh, layer avocado slices, and sprinkle za'atar.",
                "Serve alongside crisp cucumber and fresh mint."
            ),
            allergens = listOf("Dairy", "Wheat/Gluten", "Sesame"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_berry_yogurt_parfait",
            titleAr = "بارفيه الزبادي اليوناني بالتوت وبذور الشيا",
            titleEn = "Greek Yogurt, Berry & Chia Energy Parfait",
            summaryAr = "فطور أو تحلية صحية عالية البروتين غنية بمضادات الأكسدة والألياف.",
            summaryEn = "Protein-packed creamy yogurt layered with antioxidant berries, rolled oats, and chia seeds.",
            cuisineAr = "عالمي صحي",
            cuisineEn = "Healthy Classic",
            category = FoodCategoryFilter.DESSERTS,
            goalTags = listOf(
                DiscoverGoalFilter.LOSE_WEIGHT,
                DiscoverGoalFilter.QUICK_HEALTHY,
                DiscoverGoalFilter.HIGH_PROTEIN
            ),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 6,
            calories = 285,
            proteinG = 22.0,
            carbsG = 31.0,
            fatG = 7.0,
            imageResId = R.drawable.food_berry_parfait_1796849255564,
            publishedAtEpochMs = 1796720000000L,
            ingredientsAr = listOf("كوب زبادي يوناني قليل الدسم", "نصف كوب توت مشكل", "ملعقتان شوفان محمص", "ملعقة بذور شيا", "ملعقة عسل طبيعي صغيرة"),
            ingredientsEn = listOf("1 cup low-fat Greek yogurt", "1/2 cup mixed berries", "2 tbsp toasted oats", "1 tbsp chia seeds", "1 tsp raw honey"),
            stepsAr = listOf(
                "رتّب الزبادي اليوناني والشوفان والتوت على طبقات في كوب التقديم.",
                "رش بذور الشيا وقطرة عسل طبيعي وقدّمها باردة."
            ),
            stepsEn = listOf(
                "Layer Greek yogurt, toasted oats, and berries in a tall glass.",
                "Top with chia seeds and a light drizzle of honey."
            ),
            allergens = listOf("Dairy")
        ),
        DiscoveryRecipe(
            id = "disc_green_chia_smoothie",
            titleAr = "سموذي السبانخ الأخضر بالنعناع والشيا",
            titleEn = "Emerald Spinach, Mint & Chia Smoothie",
            summaryAr = "مشروب منعش يرفع الترطيب والفيتامينات في 5 دقائق فقط.",
            summaryEn = "Refreshing green hydration booster packed with leafy greens, mint, banana, and chia.",
            cuisineAr = "عصائر صحية",
            cuisineEn = "Fresh Drinks",
            category = FoodCategoryFilter.DRINKS,
            goalTags = listOf(
                DiscoverGoalFilter.EAT_HEALTHY,
                DiscoverGoalFilter.LOSE_WEIGHT,
                DiscoverGoalFilter.QUICK_HEALTHY
            ),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 5,
            calories = 190,
            proteinG = 6.0,
            carbsG = 32.0,
            fatG = 4.5,
            imageResId = R.drawable.food_avocado_labneh_1796849255502,
            publishedAtEpochMs = 1796710000000L,
            ingredientsAr = listOf("كوب أوراق سبانخ", "نصف موزة مجمدة", "أوراق نعناع طازجة", "كوب ماء جوز الهند أو ماء بارد", "ملعقة صغيرة بذور شيا"),
            ingredientsEn = listOf("1 cup baby spinach", "1/2 frozen banana", "Fresh mint leaves", "1 cup cold water or coconut water", "1 tsp chia seeds"),
            stepsAr = listOf(
                "ضع جميع المكونات في الخلاط لمدة 45 ثانية حتى يصبح القوام ناعماً.",
                "اسكبه في كوب وقدّمه مع بذور الشيا على الوجه."
            ),
            stepsEn = listOf(
                "Blend spinach, frozen banana, mint, and water for 45 seconds until silky.",
                "Pour chilled and sprinkle chia seeds on top."
            )
        ),
        DiscoveryRecipe(
            id = "disc_hummus_veggie_snack",
            titleAr = "طبق حمص بالطحينة وخضار مقرمشة",
            titleEn = "Levantine Hummus & Crisp Garden Veggies",
            summaryAr = "سناك نباتي صرف غني بالألياف والبروتين النباتي مناسب لأي وقت.",
            summaryEn = "100% plant-based snack pairing velvety chickpea hummus with crisp vegetable sticks.",
            cuisineAr = "شامي",
            cuisineEn = "Levantine",
            category = FoodCategoryFilter.SNACKS,
            goalTags = listOf(
                DiscoverGoalFilter.EAT_HEALTHY,
                DiscoverGoalFilter.MAINTAIN,
                DiscoverGoalFilter.QUICK_HEALTHY
            ),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 8,
            calories = 245,
            proteinG = 9.0,
            carbsG = 28.0,
            fatG = 10.5,
            imageResId = R.drawable.img_slide_community,
            publishedAtEpochMs = 1796700000000L,
            ingredientsAr = listOf("نصف كوب حمص مطحون", "ملعقة طحينة وعصير ليمون", "أصابع جزر وخيار وفلفل ملون", "رشة سماق وبابريكا", "ملعقة صغيرة زيت زيتون"),
            ingredientsEn = listOf("1/2 cup whipped hummus", "1 tsp tahini & lemon juice", "Carrot, cucumber & pepper sticks", "Pinch of sumac & paprika", "1 tsp olive oil"),
            stepsAr = listOf(
                "ضع الحمص في طبق التقديم وزينه بالسماق وزيت الزيتون.",
                "قدّمه مع أصابع الخضار الطازجة المقطعة."
            ),
            stepsEn = listOf(
                "Swirl hummus onto a small plate and garnish with sumac and olive oil.",
                "Serve alongside fresh crunchy vegetable sticks."
            ),
            allergens = listOf("Sesame"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_light_herb_steak_dinner",
            titleAr = "شرائح ديك رومي مشوية مع خضار سوتيه",
            titleEn = "Herb-Grilled Turkey Fillet & Steamed Greens",
            summaryAr = "عشاء خفيف عالي البروتين ومنخفض الكربوهيدرات لاستشفاء العضلات ليلاً.",
            summaryEn = "Light low-carb evening meal rich in lean protein and crisp steamed broccoli.",
            cuisineAr = "غربي صحي",
            cuisineEn = "Western Lean Kitchen",
            category = FoodCategoryFilter.DINNER,
            goalTags = listOf(
                DiscoverGoalFilter.GAIN_MUSCLE,
                DiscoverGoalFilter.LOSE_WEIGHT,
                DiscoverGoalFilter.HIGH_PROTEIN
            ),
            difficulty = RecipeDifficulty.MEDIUM,
            prepMinutes = 20,
            calories = 350,
            proteinG = 39.0,
            carbsG = 14.0,
            fatG = 13.0,
            imageResId = R.drawable.img_slide_scanner,
            publishedAtEpochMs = 1796690000000L,
            ingredientsAr = listOf("160 غ فيليه ديك رومي أو دجاج", "كوب بروكلي وفاصولياء خضراء", "ثوم وإكليل الجبل", "ملعقة صغيرة زيت زيتون", "ملح بحري وفلفل أسود"),
            ingredientsEn = listOf("160g turkey or chicken fillet", "1 cup broccoli & green beans", "Garlic & rosemary", "1 tsp olive oil", "Sea salt & black pepper"),
            stepsAr = listOf(
                "اشوِ الفيليه المتبل بالثوم وإكليل الجبل على مقلاة غير لاصقة.",
                "اطهِ الخضروات على البخار 5 دقائق وقدّمها دافئة."
            ),
            stepsEn = listOf(
                "Sear marinated fillet with garlic and rosemary until golden and cooked through.",
                "Steam greens for 5 minutes and plate together warm."
            ),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        // --- EASTERN EXPANSION ---
        DiscoveryRecipe(
            id = "disc_foul_mudammas",
            titleAr = "فول مدمس شامي بالكمون والليمون وزيت الزيتون",
            titleEn = "Levantine Foul Mudammas with Lemon & Olive Oil",
            summaryAr = "فطور شرقي غني بالألياف والبروتين النباتي يمنح شبعاً طويلاً وطاقة متوازنة.",
            summaryEn = "Hearty Eastern fava bean breakfast dressed with cumin, garlic, parsley, and cold-pressed olive oil.",
            cuisineAr = "شرقي شامي",
            cuisineEn = "Levantine Eastern",
            category = FoodCategoryFilter.BREAKFAST,
            goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.MAINTAIN, DiscoverGoalFilter.LOSE_WEIGHT),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 10,
            cookMinutes = 6,
            servings = 1,
            calories = 369,
            proteinG = 18.6,
            carbsG = 51.6,
            fatG = 11.5,
            fiberG = 14.0,
            hasVerifiedFiber = true,
            sugarG = 6.6,
            saturatedFatG = 1.7,
            sodiumMg = 259.1,
            imageResId = R.drawable.img_dish_foul_1798208450445,
            imageSource = "Nawashef Generated Culinary Asset",
            imageLicense = "Original Generated Asset — Nawashef",
            imageAttribution = "Nawashef",
            imageStatus = RecipeImageStatus.VERIFIED,
            imageLastVerified = "2026-12-25",
            isImageAiGenerated = true,
            publishedAtEpochMs = 1796688000000L,
            ingredientsAr = listOf(
                "220 جم فول مدمس مطبوخ",
                "70 جم طماطم مفرومة",
                "15 جم بقدونس طازج مفروم",
                "20 مل عصير ليمون طازج",
                "10 مل زيت زيتون بكر ممتاز",
                "5 جم ثوم مهروس (فص واحد)",
                "3 جم كمون مطحون وفلفل",
                "0.6 جم ملح بحري"
            ),
            ingredientsEn = listOf(
                "220g cooked fava beans",
                "70g diced ripe tomato",
                "15g fresh chopped parsley",
                "20ml fresh lemon juice",
                "10ml extra-virgin olive oil",
                "5g minced garlic (1 clove)",
                "3g ground cumin & pepper",
                "0.6g sea salt"
            ),
            stepsAr = listOf(
                "اغسل 220 جم فول مدمس مطبوخ وصفّهِ قليلاً مع الاحتفاظ بملعقتين كبيرتين من ماء السلق لتطرية القوام.",
                "سخّن الفول في قدر صغير على نار هادئة لمدة 5 إلى 6 دقائق حتى يصبح دافئاً تماماً وتلين القشرة الخارجية.",
                "اهرس نصف كمية الفول بالشوكة داخل القدر مع إبقاء النصف الآخر حبات كاملة للحصول على قوام شامي أصيل.",
                "امزج 5 جم ثوم مهروس مع 20 مل عصير ليمون طازج و3 جم كمون وفلفل و0.6 جم ملح بحري في طبق التقديم.",
                "اسكب الفول الدافئ فوق التتبيلة وقلّبه برفق حتى تتوزع نكهة الثوم والكمون والليمون بالتساوي.",
                "وزّع 70 جم طماطم مفرومة و15 جم بقدونس طازج على الوجه واسكب 10 مل زيت زيتون بكر ممتاز ثم قدّمه دافئاً فوراً."
            ),
            stepsEn = listOf(
                "Rinse 220g cooked fava beans lightly while reserving two tablespoons of cooking liquid for creaminess.",
                "Warm the fava beans in a small pot over low heat for 5 to 6 minutes until heated through and tender.",
                "Mash half of the beans with a fork while leaving the rest whole for an authentic Levantine texture.",
                "Combine 5g minced garlic, 20ml fresh lemon juice, 3g cumin and pepper, and 0.6g sea salt in a serving bowl.",
                "Spoon the warm fava beans over the dressing and fold gently so the citrus and cumin coat every bite.",
                "Top with 70g diced ripe tomato, 15g fresh parsley, and drizzle with 10ml extra-virgin olive oil before serving warm."
            ),
            cuisineRegion = RecipeCuisineRegion.EASTERN,
            reliabilityGrade = ReliabilityGrade.VERIFIED,
            verificationStatus = VerificationStatus.REVIEWED,
            nutritionSource = "USDA FoodData Central SR Legacy (2026.12.25-fdc1)",
            nutritionMethodNote = "FDC IDs: 174243, 170457, 170416, 167747, 171413, 169230, 170923, 173468",
            nutritionCalcVersion = "2026.12.25-fdc1",
            publicationStatus = RecipePublicationStatus.VERIFIED,
            isCoreCuratedKotlin = true
        ),
        DiscoveryRecipe(
            id = "disc_shakshuka_spinach",
            titleAr = "شكشوكة عربية بالبيض والسبانخ والفلفل المشوي",
            titleEn = "Spiced Arabic Shakshuka with Spinach & Roasted Peppers",
            summaryAr = "فطور شرقي دافئ غني بالبروتين والليكوبين والحديد في مقلاة واحدة.",
            summaryEn = "Warm single-pan Eastern spiced tomato and spinach shakshuka with poached eggs.",
            cuisineAr = "شرقي أردني",
            cuisineEn = "Arabic Eastern",
            category = FoodCategoryFilter.BREAKFAST,
            goalTags = listOf(DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.LOSE_WEIGHT),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 14,
            cookMinutes = 12,
            servings = 1,
            calories = 439,
            proteinG = 27.2,
            carbsG = 23.9,
            fatG = 26.9,
            fiberG = 7.3,
            hasVerifiedFiber = true,
            sugarG = 12.9,
            saturatedFatG = 8.7,
            sodiumMg = 772.8,
            imageResId = R.drawable.img_dish_shakshuka_1798208447939,
            imageSource = "Nawashef Generated Culinary Asset",
            imageLicense = "Original Generated Asset — Nawashef",
            imageAttribution = "Nawashef",
            imageStatus = RecipeImageStatus.VERIFIED,
            imageLastVerified = "2026-12-25",
            isImageAiGenerated = true,
            publishedAtEpochMs = 1796686000000L,
            ingredientsAr = listOf(
                "150 جم بيض كامل طازج (3 بيضات)",
                "200 جم طماطم ناضجة مفرومة",
                "90 جم فلفل أحمر حلو شرائح",
                "60 جم سبانخ طازجة",
                "50 جم بصل مفروم",
                "7 مل زيت زيتون بكر ممتاز",
                "20 جم جبنة فيتا مفتتة",
                "4 جم كمون وبابريكا وفلفل أسود",
                "0.8 جم ملح بحري"
            ),
            ingredientsEn = listOf(
                "150g whole fresh eggs (3 eggs)",
                "200g chopped ripe tomatoes",
                "90g sliced red bell pepper",
                "60g baby spinach",
                "50g diced onion",
                "7ml extra-virgin olive oil",
                "20g crumbled feta cheese",
                "4g cumin, paprika & black pepper",
                "0.8g sea salt"
            ),
            stepsAr = listOf(
                "قطّع 50 جم بصل إلى مكعبات صغيرة و90 جم فلفل أحمر حلو إلى شرائح رفيعة، واغسل 60 جم سبانخ طازجة وجفّفها.",
                "سخّن 7 مل زيت زيتون بكر في مقلاة واسعة على نار متوسطة وأضف البصل والفلفل مع رشة ملح خفيفة.",
                "شوّح الخضار 4 إلى 5 دقائق مع التحريك حتى تذبل وتبدأ حواف الفلفل بالتحمير الخفيف.",
                "أضف 4 جم كمون وبابريكا وفلفل أسود وقلّب دقيقة واحدة حتى تتصاعد الرائحة العطرية للتوابل.",
                "أضف 200 جم طماطم مفرومة و0.8 جم ملح واترك الصلصة تتسبك على نار متوسطة هادئة 6 إلى 8 دقائق حتى تثقل.",
                "أضف 60 جم سبانخ طازجة وقلّب دقيقتين حتى تذبل تماماً وتندمج داخل صلصة الطماطم.",
                "اصنع 3 فجوات صغيرة داخل الصلصة واكسر فيها 150 جم بيض، رش 20 جم فيتا مفتتة وغطِّ المقلاة 5 إلى 6 دقائق على نار هادئة حتى يتماسك البياض ويبقى الصفار طرياً، ثم قدّمها دافئة."
            ),
            stepsEn = listOf(
                "Dice 50g onion finely, slice 90g red bell pepper into thin strips, and wash and dry 60g baby spinach.",
                "Warm 7ml extra-virgin olive oil in a wide skillet over medium heat and add the onion and bell pepper.",
                "Sauté 4 to 5 minutes, stirring occasionally, until softened with lightly caramelized edges.",
                "Stir in 4g cumin, paprika, and black pepper for 1 minute until deeply fragrant.",
                "Add 200g chopped tomatoes and 0.8g sea salt; simmer over medium-low heat for 6 to 8 minutes until thickened.",
                "Fold in 60g baby spinach and cook 2 minutes until wilted smoothly into the spiced tomato base.",
                "Create 3 small wells, crack in 150g eggs, scatter 20g crumbled feta, cover, and poach on low heat 5 to 6 minutes until whites set with tender yolks."
            ),
            allergens = listOf("Eggs", "Dairy"),
            cuisineRegion = RecipeCuisineRegion.EASTERN,
            reliabilityGrade = ReliabilityGrade.VERIFIED,
            verificationStatus = VerificationStatus.REVIEWED,
            nutritionSource = "USDA FoodData Central SR Legacy (2026.12.25-fdc1)",
            nutritionMethodNote = "FDC IDs: 171287, 170457, 170108, 168462, 170000, 171413, 173420, 170923, 173468",
            nutritionCalcVersion = "2026.12.25-fdc1",
            publicationStatus = RecipePublicationStatus.VERIFIED,
            isCoreCuratedKotlin = true
        ),
        DiscoveryRecipe(
            id = "disc_healthy_maqluba",
            titleAr = "مقلوبة دجاج وخضار مشوية بالفرن صحية",
            titleEn = "Oven-Roasted Healthy Chicken & Eggplant Maqluba",
            summaryAr = "نسخة خفيفة وشهية من المقلوبة الأردنية بشوي الخضار بدل القلي مع الأرز البسمتي.",
            summaryEn = "Beloved Jordanian classic lightened by oven-roasting eggplant and cauliflower with spiced chicken.",
            cuisineAr = "أردني شرقي",
            cuisineEn = "Jordanian Eastern",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.MAINTAIN, DiscoverGoalFilter.HIGH_PROTEIN),
            difficulty = RecipeDifficulty.MEDIUM,
            prepMinutes = 20,
            cookMinutes = 28,
            servings = 1,
            calories = 619,
            proteinG = 54.8,
            carbsG = 54.0,
            fatG = 20.3,
            fiberG = 7.1,
            hasVerifiedFiber = true,
            sugarG = 6.1,
            saturatedFatG = 3.3,
            sodiumMg = 456.0,
            imageResId = R.drawable.img_dish_maqluba_1798208449996,
            imageSource = "Nawashef Generated Culinary Asset",
            imageLicense = "Original Generated Asset — Nawashef",
            imageAttribution = "Nawashef",
            imageStatus = RecipeImageStatus.VERIFIED,
            imageLastVerified = "2026-12-25",
            isImageAiGenerated = true,
            publishedAtEpochMs = 1796684000000L,
            ingredientsAr = listOf(
                "150 جم صدر دجاج مطهو ومتبل",
                "140 جم أرز بسمتي مطبوخ",
                "110 جم شرائح باذنجان",
                "90 جم زهور قرنبيط",
                "8 مل زيت زيتون بكر ممتاز",
                "8 جم صنوبر محمص",
                "5 جم بهارات مقلوبة وهيل وقرفة",
                "0.8 جم ملح بحري"
            ),
            ingredientsEn = listOf(
                "150g cooked spiced chicken breast",
                "140g cooked basmati rice",
                "110g sliced eggplant",
                "90g cauliflower florets",
                "8ml extra-virgin olive oil",
                "8g toasted pine nuts",
                "5g maqluba spices, cardamom & cinnamon",
                "0.8g sea salt"
            ),
            stepsAr = listOf(
                "سخّن الفرن مسبقاً على 200 درجة مئوية وبطّن صينية الخبز بورق زبدة لمنع التصاق الخضار.",
                "قطّع 110 جم باذنجان شرائح متوسطة و90 جم قرنبيط زهور متقاربة الحجم وادهنها بـ 8 مل زيت زيتون ورشة ملح خفيفة.",
                "اشوِ الباذنجان والقرنبيط في الفرن لمدة 18 إلى 20 دقيقة مع تقليبها في منتصف الوقت حتى تصبح ذهبية وطرية بدون قلي عميق.",
                "تبّل 150 جم الدجاج المطهو و140 جم الأرز البسمتي بنصف كمية 5 جم بهارات المقلوبة والهيل والقرفة و0.8 جم ملح.",
                "في قدر صغير غير لاصق، رصّ طبقة الدجاج أولاً في القاع، ثم وزّع شرائح الباذنجان والقرنبيط المشوي فوقها بالتساوي.",
                "اسكب الأرز البسمتي المتبل فوق الخضار واضغطه برفق بظهر ملعقة لتتماسك الطبقات عند القلب.",
                "أضف 3 ملاعق ماء ساخن وغطّ القدر على نار هادئة جداً لمدة 10 دقائق لتتحد النكهات، ثم اتركه يرتاح 5 دقائق مغطى.",
                "اقلب القدر بحذر فوق طبق تقديم واسع وارفع القدر ببطء، ثم زيّن الوجه بـ 8 جم صنوبر محمص وقدّمه ساخناً."
            ),
            stepsEn = listOf(
                "Preheat the oven to 200°C and line a baking sheet with parchment paper to prevent sticking.",
                "Slice 110g eggplant evenly and cut 90g cauliflower into uniform florets; brush with 8ml extra-virgin olive oil.",
                "Roast for 18 to 20 minutes, flipping halfway through, until golden and tender without deep frying.",
                "Season 150g cooked chicken and 140g cooked basmati rice with 5g maqluba spices, cardamom, cinnamon, and 0.8g sea salt.",
                "Arrange the spiced chicken across the bottom of a small non-stick pot, then layer roasted eggplant and cauliflower evenly on top.",
                "Pack the seasoned basmati rice over the vegetables and press down gently with the back of a spoon so the layers hold together.",
                "Add 3 tablespoons hot water, cover, and steam on very low heat for 10 minutes; rest covered off-heat for 5 minutes.",
                "Carefully invert onto a wide serving platter, lift the pot slowly, garnish with 8g toasted pine nuts, and serve hot."
            ),
            allergens = listOf("Tree Nuts"),
            cuisineRegion = RecipeCuisineRegion.EASTERN,
            reliabilityGrade = ReliabilityGrade.VERIFIED,
            verificationStatus = VerificationStatus.REVIEWED,
            nutritionSource = "USDA FoodData Central SR Legacy (2026.12.25-fdc1)",
            nutritionMethodNote = "FDC IDs: 171477, 168878, 169228, 169986, 171413, 170591, 170923, 173468",
            nutritionCalcVersion = "2026.12.25-fdc1",
            publicationStatus = RecipePublicationStatus.VERIFIED,
            isCoreCuratedKotlin = true
        ),
        DiscoveryRecipe(
            id = "disc_healthy_kabsa",
            titleAr = "كبسة دجاج خليجية صحية بالأرز البسمتي الكامل",
            titleEn = "Lean Gulf Chicken Kabsa with Brown Basmati",
            summaryAr = "غداء خليجي أصيل بتوابل اللومي والقرنفل وبسعرات مضبوطة وبروتين مرتفع.",
            summaryEn = "Fragrant Gulf-style lean chicken kabsa infused with dried lime, saffron, and whole basmati rice.",
            cuisineAr = "خليجي شرقي",
            cuisineEn = "Gulf Eastern",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(DiscoverGoalFilter.GAIN_MUSCLE, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.MAINTAIN),
            difficulty = RecipeDifficulty.MEDIUM,
            prepMinutes = 15,
            cookMinutes = 25,
            servings = 1,
            calories = 616,
            proteinG = 54.8,
            carbsG = 57.5,
            fatG = 17.6,
            fiberG = 4.8,
            hasVerifiedFiber = true,
            sugarG = 4.9,
            saturatedFatG = 2.9,
            sodiumMg = 432.9,
            imageResId = R.drawable.img_dish_kabsa_1798208449173,
            imageSource = "Nawashef Generated Culinary Asset",
            imageLicense = "Original Generated Asset — Nawashef",
            imageAttribution = "Nawashef",
            imageStatus = RecipeImageStatus.VERIFIED,
            imageLastVerified = "2026-12-25",
            isImageAiGenerated = true,
            publishedAtEpochMs = 1796682000000L,
            ingredientsAr = listOf(
                "150 جم صدر دجاج منزوع الجلد مطهو",
                "160 جم أرز بسمتي مطبوخ",
                "80 جم طماطم مبشورة",
                "50 جم بصل مفروم",
                "6 مل زيت زيتون بكر",
                "10 جم لوز محمص شرائح",
                "5 جم بهارات كبسة ولومي وهيل",
                "0.8 جم ملح بحري"
            ),
            ingredientsEn = listOf(
                "150g cooked skinless chicken breast",
                "160g cooked basmati rice",
                "80g grated ripe tomato",
                "50g diced onion",
                "6ml extra-virgin olive oil",
                "10g toasted slivered almonds",
                "5g kabsa spice, dried lime & cardamom",
                "0.8g sea salt"
            ),
            stepsAr = listOf(
                "افرم 50 جم بصل ناعماً وابشر 80 جم طماطم ناضجة وجهّز 5 جم بهارات كبسة ولومي وهيل.",
                "سخّن 6 مل زيت زيتون بكر في قدر متوسط على نار متوسطة وأضف البصل مع التحريك 4 دقائق حتى يشفّ ويبدأ بالاصفرار.",
                "أضف بهارات الكبسة واللومي والهيل وقلّب دقيقة واحدة حتى تتصاعد الرائحة الخليجية العطرية.",
                "أضف 80 جم طماطم مبشورة و0.8 جم ملح بحري واترك الخليط يتسبك 5 دقائق مع التحريك حتى تتركز الصلصة.",
                "أضف 150 جم صدر دجاج منزوع الجلد وقلّبه جيداً في الصلصة المتبّلة واتركه يتشرب النكهة 6 إلى 8 دقائق على نار هادئة.",
                "وزّع 160 جم أرز بسمتي مطبوخ فوق الدجاج مع ملعقتين كبيرتين ماء دافئ، ثم غطّ القدر بإحكام واطهِ 8 دقائق على نار هادئة جداً.",
                "أطفئ النار واترك الكبسة ترتاح مغطاة 4 دقائق ثم قلّبها برفق وقدّمها ساخنة مزيّنة بـ 10 جم لوز محمص شرائح."
            ),
            stepsEn = listOf(
                "Finely dice 50g onion, grate 80g ripe tomato, and measure 5g kabsa spice, dried lime, and cardamom.",
                "Warm 6ml extra-virgin olive oil in a medium pot over medium heat and sauté onion 4 minutes until translucent.",
                "Add kabsa spices, dried lime, and cardamom; stir 1 minute until warmly aromatic.",
                "Stir in 80g grated tomato and 0.8g sea salt; simmer 5 minutes until the sauce thickens and deepens in color.",
                "Fold in 150g cooked chicken breast, coat thoroughly in the spiced tomato base, and simmer gently 6 to 8 minutes.",
                "Top with 160g cooked basmati rice and two tablespoons warm water; cover tightly and steam 8 minutes on lowest heat.",
                "Rest covered off-heat for 4 minutes, fluff gently, and serve hot topped with 10g toasted slivered almonds."
            ),
            allergens = listOf("Tree Nuts"),
            cuisineRegion = RecipeCuisineRegion.EASTERN,
            reliabilityGrade = ReliabilityGrade.VERIFIED,
            verificationStatus = VerificationStatus.REVIEWED,
            nutritionSource = "USDA FoodData Central SR Legacy (2026.12.25-fdc1)",
            nutritionMethodNote = "FDC IDs: 171477, 168878, 170457, 170000, 171413, 170567, 170923, 173468",
            nutritionCalcVersion = "2026.12.25-fdc1",
            publicationStatus = RecipePublicationStatus.VERIFIED,
            isCoreCuratedKotlin = true
        ),
        DiscoveryRecipe(
            id = "disc_shish_tawook_tabbouleh",
            titleAr = "شيش طاووق مشوي مع تبولة الكينوا",
            titleEn = "Grilled Shish Tawook Skewers & Quinoa Tabbouleh",
            summaryAr = "أسياخ دجاج متبلة بالزبادي والليمون مع تبولة عالية البروتين خفيفة السعرات.",
            summaryEn = "Yogurt-lemon marinated chicken skewers paired with vibrant parsley and quinoa tabbouleh.",
            cuisineAr = "شامي شرقي",
            cuisineEn = "Levantine Eastern",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(DiscoverGoalFilter.LOSE_WEIGHT, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.EAT_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 22,
            calories = 410,
            proteinG = 40.0,
            carbsG = 31.0,
            fatG = 13.0,
            imageResId = R.drawable.food_grilled_bowl_1796849263737,
            publishedAtEpochMs = 1796680000000L,
            ingredientsAr = listOf("160 غ مكعبات صدر دجاج", "ملعقتان زبادي وثوم وليمون وبابريكا", "حزمة بقدونس مفروم ونعناع", "نصف كوب كينوا مطبوخة", "طماطم وبصل أخضر"),
            ingredientsEn = listOf("160g cubed chicken breast", "2 tbsp yogurt, garlic, lemon & paprika", "Finely chopped parsley & mint", "1/2 cup cooked quinoa", "Diced tomato & scallions"),
            stepsAr = listOf(
                "تبّل مكعبات الدجاج بالزبادي والثوم والليمون واشوِها في الأسياخ 12 دقيقة.",
                "اخلط البقدونس والطماطم والنعناع مع الكينوا وعصير الليمون وقدّمها مع الأسياخ."
            ),
            stepsEn = listOf(
                "Marinate chicken cubes in yogurt, garlic, lemon, and paprika, then grill 12 minutes.",
                "Toss fresh parsley, mint, tomato, and quinoa with lemon juice and olive oil."
            ),
            allergens = listOf("Dairy"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_mujadara_lentils",
            titleAr = "مجدرة برغل بالعدس البني والبصل المكرمل",
            titleEn = "Levantine Bulgur & Brown Lentil Mujadara",
            summaryAr = "طبق شرقي نباتي غني بالألياف والحديد والبروتين الكامل من الحبوب والبقوليات.",
            summaryEn = "Comforting plant-protein classic combining slow-simmered lentils, coarse bulgur, and caramelized onions.",
            cuisineAr = "شرقي شامي",
            cuisineEn = "Levantine Eastern",
            category = FoodCategoryFilter.DINNER,
            goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.MAINTAIN, DiscoverGoalFilter.LOSE_WEIGHT),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 25,
            calories = 370,
            proteinG = 16.5,
            carbsG = 54.0,
            fatG = 9.0,
            imageResId = R.drawable.img_slide_community,
            publishedAtEpochMs = 1796678000000L,
            ingredientsAr = listOf("نصف كوب عدس بني", "نصف كوب برغل خشن", "بصلة كبيرة مقطعة شرائح", "ملعقة زيت زيتون وكمون", "سلطة خيار ولبن اختيارية"),
            ingredientsEn = listOf("1/2 cup brown lentils", "1/2 cup coarse bulgur", "1 large sliced onion", "1 tbsp olive oil & cumin", "Optional cucumber yogurt side"),
            stepsAr = listOf(
                "اسلق العدس نصف سلقة ثم أضف البرغل والكمون والملح واطهِهم على نار هادئة.",
                "كرمل شرائح البصل في مقلاة مع زيت الزيتون حتى تصبح ذهبية وزيّن بها الطبق."
            ),
            stepsEn = listOf(
                "Simmer lentils until half-tender, stir in bulgur and cumin, and cook covered until fluffy.",
                "Slow-caramelize sliced onions in olive oil and scatter generously over the dish."
            ),
            allergens = listOf("Wheat/Gluten"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_kofta_tahini_salad",
            titleAr = "كفتة دجاج ولحم مشوية بالطحينة الخفيفة",
            titleEn = "Baked Herb Kofta with Light Lemon Tahini",
            summaryAr = "عشاء شرقي عالي البروتين مخبوز بالفرن دون دهون زائدة.",
            summaryEn = "Lean parsley-onion spiced kofta baked crisp and finished with light lemon-tahini sauce.",
            cuisineAr = "شرقي عربي",
            cuisineEn = "Arabic Eastern",
            category = FoodCategoryFilter.DINNER,
            goalTags = listOf(DiscoverGoalFilter.GAIN_MUSCLE, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.EAT_HEALTHY),
            difficulty = RecipeDifficulty.MEDIUM,
            prepMinutes = 25,
            calories = 390,
            proteinG = 34.0,
            carbsG = 15.0,
            fatG = 20.0,
            imageResId = R.drawable.img_slide_scanner,
            publishedAtEpochMs = 1796676000000L,
            ingredientsAr = listOf("150 غ لحم عجل قليل الدهن أو دجاج مفروم", "بقدونس وبصل وبهارات سبعة", "ملعقة طحينة ممزوجة بليمون وماء", "شرائح طماطم وفلفل أخضر"),
            ingredientsEn = listOf("150g lean minced beef or chicken", "Parsley, onion & seven-spice", "1 tbsp tahini whisked with lemon & water", "Sliced tomato & green pepper"),
            stepsAr = listOf(
                "شكّل الكفتة المتبلة في صينية فرن واخبزها 15 دقيقة على حرارة 200 مئوية.",
                "اسكب صوص الطحينة والليمون الخفيف واتركها بالفرن 5 دقائق إضافية."
            ),
            stepsEn = listOf(
                "Shape herb-spiced kofta patties and bake 15 minutes at 200C.",
                "Drizzle with whisked lemon-tahini sauce and roast 5 more minutes until bubbling."
            ),
            allergens = listOf("Sesame"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_arabic_lentil_soup",
            titleAr = "شوربة عدس أصفر بالكمون والليمون",
            titleEn = "Golden Cumin Arabic Lentil Soup",
            summaryAr = "عشاء خفيف دافئ ومريح للمعدة غني بالألياف والبروتين النباتي.",
            summaryEn = "Silky golden yellow lentil soup brightened with roasted cumin, carrots, and fresh lemon.",
            cuisineAr = "شرقي تقليدي",
            cuisineEn = "Traditional Eastern",
            category = FoodCategoryFilter.DINNER,
            goalTags = listOf(DiscoverGoalFilter.LOSE_WEIGHT, DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 8,
            cookMinutes = 18,
            servings = 1,
            calories = 429,
            proteinG = 20.6,
            carbsG = 71.8,
            fatG = 8.3,
            fiberG = 12.6,
            hasVerifiedFiber = true,
            sugarG = 7.8,
            saturatedFatG = 1.1,
            sodiumMg = 364.6,
            imageResId = R.drawable.img_dish_lentil_soup_1798208449999,
            imageSource = "Nawashef Generated Culinary Asset",
            imageLicense = "Original Generated Asset — Nawashef",
            imageAttribution = "Nawashef",
            imageStatus = RecipeImageStatus.VERIFIED,
            imageLastVerified = "2026-12-25",
            isImageAiGenerated = true,
            publishedAtEpochMs = 1796674000000L,
            ingredientsAr = listOf(
                "75 جم عدس أصفر أو أحمر مجروش جاف",
                "60 جم جزر مقطع شرائح",
                "60 جم بصل مفروم",
                "50 جم بطاطا مكعبات",
                "6 مل زيت زيتون بكر",
                "15 مل عصير ليمون طازج",
                "4 جم كمون وكركم مطحون",
                "0.8 جم ملح بحري"
            ),
            ingredientsEn = listOf(
                "75g dry split red/yellow lentils",
                "60g sliced carrot",
                "60g diced onion",
                "50g diced potato",
                "6ml extra-virgin olive oil",
                "15ml fresh lemon juice",
                "4g ground cumin & turmeric",
                "0.8g sea salt"
            ),
            stepsAr = listOf(
                "اغسل 75 جم عدس أصفر أو أحمر مجروش جيداً عدة مرات بالماء البارد حتى يصبح صافياً ثم صفّهِ.",
                "قطّع 60 جم جزر شرائح رفيعة و60 جم بصل مفروم و50 جم بطاطا مكعبات صغيرة لتنضج جميعها في الوقت نفسه.",
                "سخّن 6 مل زيت زيتون بكر في قدر عميق على نار متوسطة وشوّح البصل والجزر 4 دقائق حتى يطرى البصل ويصبح شفافاً.",
                "أضف 4 جم كمون وكركم مطحون وحرّك 30 ثانية لتتحمص التوابل برفق وتُطلق لونها ورائحتها العطرية.",
                "أضف العدس المغسول ومكعبات البطاطا و0.8 جم ملح بحري ثم اسكب 500 مل ماء ساخن وحرّك جيداً.",
                "اترك الشوربة تصل للغليان وأزل أي رغوة سطحية، ثم خفّض النار واطهها مغطاة جزئياً 15 إلى 18 دقيقة حتى ينهرس العدس وتطرى البطاطا تماماً.",
                "ارفع القدر عن النار واهرس الشوربة بالخلاط اليدوي حتى تصبح مخملية ناعمة، ثم قدّمها ساخنة مع 15 مل عصير ليمون طازج."
            ),
            stepsEn = listOf(
                "Rinse 75g dry split red or yellow lentils repeatedly under cold water until it runs clear, then drain well.",
                "Slice 60g carrot thinly, dice 60g onion, and cube 50g potato small so everything softens evenly.",
                "Warm 6ml extra-virgin olive oil in a pot over medium heat and sauté onion and carrot for 4 minutes until softened.",
                "Add 4g ground cumin and turmeric; stir 30 seconds until fragrant and vividly golden.",
                "Stir in rinsed lentils, diced potato, 0.8g sea salt, and 500ml hot water.",
                "Bring to a gentle boil, skim any foam, reduce heat, and simmer partially covered 15 to 18 minutes until lentils break down and potato is fork-tender.",
                "Blend with an immersion blender until velvety smooth, ladle hot, and finish with 15ml fresh lemon juice."
            ),
            cuisineRegion = RecipeCuisineRegion.EASTERN,
            reliabilityGrade = ReliabilityGrade.VERIFIED,
            verificationStatus = VerificationStatus.REVIEWED,
            nutritionSource = "USDA FoodData Central SR Legacy (2026.12.25-fdc1)",
            nutritionMethodNote = "FDC IDs: 172420, 170393, 170000, 170030, 171413, 167747, 170923, 173468",
            nutritionCalcVersion = "2026.12.25-fdc1",
            publicationStatus = RecipePublicationStatus.VERIFIED,
            isCoreCuratedKotlin = true
        ),
        DiscoveryRecipe(
            id = "disc_pistachio_chia_mahalabia",
            titleAr = "مهلبية شوفان وبذور شيا بالفستق وماء الزهر",
            titleEn = "Light Orange-Blossom Mahalabia with Chia & Pistachio",
            summaryAr = "تحلية شرقية صحية خالية من السكر المكرر غنية بالكالسيوم والألياف.",
            summaryEn = "Classic Eastern milk pudding lightened with chia seeds, orange blossom water, and crushed pistachios.",
            cuisineAr = "حلويات شرقية صحية",
            cuisineEn = "Eastern Healthy Sweets",
            category = FoodCategoryFilter.DESSERTS,
            goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.MAINTAIN, DiscoverGoalFilter.LOSE_WEIGHT),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 10,
            calories = 235,
            proteinG = 11.0,
            carbsG = 26.0,
            fatG = 9.0,
            imageResId = R.drawable.food_berry_parfait_1796849255564,
            publishedAtEpochMs = 1796672000000L,
            ingredientsAr = listOf("كوب حليب قليل الدسم أو حليب لوز", "ملعقة نشا وملعقة بذور شيا", "نصف ملعقة صغيرة ماء زهر", "ملعقة عسل طبيعي صغيرة", "فستق حلبي مجروش"),
            ingredientsEn = listOf("1 cup low-fat or almond milk", "1 tbsp cornstarch & 1 tbsp chia seeds", "1/2 tsp orange blossom water", "1 tsp raw honey", "Crushed pistachios"),
            stepsAr = listOf(
                "حرّك الحليب والنشا على نار هادئة حتى يثقل القوام ثم أضف ماء الزهر والعسل.",
                "بردها ساعتين وقدّمها مع بذور الشيا والفستق الحلبي."
            ),
            stepsEn = listOf(
                "Whisk milk and starch over low heat until thick, then stir in orange blossom water and honey.",
                "Chill and garnish with chia seeds and crushed pistachios."
            ),
            allergens = listOf("Dairy", "Tree Nuts"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_stuffed_dates_walnut",
            titleAr = "تمر مجدول محشي بالجوز والقرفة والسمسم",
            titleEn = "Cinnamon Walnut-Stuffed Medjool Dates",
            summaryAr = "حلى شرقي طبيعي سريع قبل التمرين غني بالبوتاسيوم والأوميغا 3 النباتية.",
            summaryEn = "Quick pre-workout natural Eastern sweet made from Medjool dates, crisp walnuts, and tahini drizzle.",
            cuisineAr = "حلويات شرقية",
            cuisineEn = "Eastern Classic",
            category = FoodCategoryFilter.DESSERTS,
            goalTags = listOf(DiscoverGoalFilter.QUICK_HEALTHY, DiscoverGoalFilter.GAIN_MUSCLE, DiscoverGoalFilter.EAT_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 5,
            calories = 220,
            proteinG = 4.5,
            carbsG = 34.0,
            fatG = 8.5,
            imageResId = R.drawable.food_berry_parfait_1796849255564,
            publishedAtEpochMs = 1796670000000L,
            ingredientsAr = listOf("3 حبات تمر مجدول منزوع النوى", "6 أنصاف جوز نيء", "رشة قرفة وسمسم محمص"),
            ingredientsEn = listOf("3 pitted Medjool dates", "6 raw walnut halves", "Pinch of cinnamon & toasted sesame"),
            stepsAr = listOf(
                "احشُ كل تمرة بأنصاف الجوز ورش فوقها القرفة والسمسم."
            ),
            stepsEn = listOf(
                "Stuff pitted Medjool dates with walnut halves and dust with cinnamon and sesame."
            ),
            allergens = listOf("Tree Nuts", "Sesame"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_hibiscus_berry_cooler",
            titleAr = "كركديه مثلج بالتوت والنعناع بدون سكر",
            titleEn = "Iced Hibiscus Berry & Mint Refresher",
            summaryAr = "مشروب شرقي منعش مضاد للأكسدة وخالٍ تماماً من السكر المضاف.",
            summaryEn = "Zero-added-sugar chilled ruby hibiscus infusion muddled with berries and fresh mint.",
            cuisineAr = "مشروبات شرقية",
            cuisineEn = "Eastern Drinks",
            category = FoodCategoryFilter.DRINKS,
            goalTags = listOf(DiscoverGoalFilter.LOSE_WEIGHT, DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 6,
            calories = 55,
            proteinG = 0.8,
            carbsG = 12.5,
            fatG = 0.2,
            imageResId = R.drawable.food_berry_parfait_1796849255564,
            publishedAtEpochMs = 1796668000000L,
            ingredientsAr = listOf("كوب منقوع كركديه بارد", "نصف كوب توت طازج أو فراولة", "أوراق نعناع وقطعة ثلج", "عصرة ليمون"),
            ingredientsEn = listOf("1 cup chilled brewed hibiscus tea", "1/2 cup fresh berries", "Fresh mint leaves & ice", "Squeeze of lime"),
            stepsAr = listOf(
                "اهرس التوت والنعناع برفق في الكوب وأضف الثلج ثم اسكب الكركديه البارد."
            ),
            stepsEn = listOf(
                "Lightly muddle berries and mint over ice, pour chilled hibiscus tea, and finish with lime."
            ),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_mint_ayran_kefir",
            titleAr = "شنينة عيران بالخيار والنعناع البارد",
            titleEn = "Chilled Cucumber & Mint Probiotic Ayran",
            summaryAr = "مشروب شرقي مرطب يعوض الأملاح ويدعم صحة الهضم في أيام الحر.",
            summaryEn = "Classic salted yogurt cooler blended with crisp cucumber and garden mint for instant hydration.",
            cuisineAr = "مشروبات شرقية",
            cuisineEn = "Eastern Drinks",
            category = FoodCategoryFilter.DRINKS,
            goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.MAINTAIN, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 4,
            calories = 115,
            proteinG = 7.5,
            carbsG = 9.0,
            fatG = 5.0,
            imageResId = R.drawable.food_avocado_labneh_1796849255502,
            publishedAtEpochMs = 1796666000000L,
            ingredientsAr = listOf("نصف كوب لبن زبادي طازج", "نصف كوب ماء بارد وثلج", "أوراق نعناع وخيار مفروم ناعم", "رشة ملح بحري"),
            ingredientsEn = listOf("1/2 cup fresh natural yogurt", "1/2 cup cold water & ice", "Fresh mint & finely diced cucumber", "Pinch of sea salt"),
            stepsAr = listOf(
                "اخفق الزبادي والماء والنعناع والملح في الخلاط 20 ثانية وقدّمه مع الخيار المبشور."
            ),
            stepsEn = listOf(
                "Blend yogurt, cold water, mint, and sea salt for 20 seconds and pour over diced cucumber."
            ),
            allergens = listOf("Dairy"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        DiscoveryRecipe(
            id = "disc_grilled_halloumi_mint",
            titleAr = "شرائح جبن حلومي لايت مشوية بالطماطم والزعتر",
            titleEn = "Grilled Light Halloumi, Tomato & Mint Skewers",
            summaryAr = "سناك شرقي دافئ عالي البروتين والكالسيوم في أقل من 8 دقائق.",
            summaryEn = "Savory Mediterranean-Eastern snack pairing golden grilled light halloumi with cherry tomatoes and mint.",
            cuisineAr = "شرقي شامي",
            cuisineEn = "Levantine Eastern",
            category = FoodCategoryFilter.SNACKS,
            goalTags = listOf(DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.QUICK_HEALTHY, DiscoverGoalFilter.MAINTAIN),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 8,
            calories = 230,
            proteinG = 16.0,
            carbsG = 5.0,
            fatG = 16.0,
            imageResId = R.drawable.food_avocado_labneh_1796849255502,
            publishedAtEpochMs = 1796664000000L,
            ingredientsAr = listOf("70 غ جبن حلومي قليل الدسم", "طماطم كرزية وأوراق نعناع", "رشة زعتر بري وأوريغانو"),
            ingredientsEn = listOf("70g light halloumi cheese", "Cherry tomatoes & fresh mint", "Pinch of wild za'atar & oregano"),
            stepsAr = listOf(
                "اشوِ شرائح الحلومي على مقلاة ساخنة دقيقتين لكل جهة وقدّمها مع الطماطم والنعناع."
            ),
            stepsEn = listOf(
                "Sear sliced light halloumi 2 minutes per side until golden and pair with tomatoes and mint."
            ),
            allergens = listOf("Dairy"),
            cuisineRegion = RecipeCuisineRegion.EASTERN
        ),
        // --- WESTERN EXPANSION ---
        DiscoveryRecipe(
            id = "disc_eggwhite_mushroom_omelette",
            titleAr = "أومليت بياض البيض والفطر والسبانخ على الطريقة الغربية",
            titleEn = "Western Spinach, Mushroom & Herb Egg White Omelette",
            summaryAr = "فطور غربي فائق البروتين وقليل السعرات مثالي للتنشيف وبناء العضل.",
            summaryEn = "Fluffy cafe-style egg white omelette folded around sauteed mushrooms, spinach, and fresh chives.",
            cuisineAr = "غربي أوروبي",
            cuisineEn = "Western Cafe",
            category = FoodCategoryFilter.BREAKFAST,
            goalTags = listOf(DiscoverGoalFilter.LOSE_WEIGHT, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 10,
            calories = 225,
            proteinG = 28.0,
            carbsG = 7.0,
            fatG = 9.0,
            imageResId = R.drawable.img_hero_meal,
            publishedAtEpochMs = 1796662000000L,
            ingredientsAr = listOf("4 بياض بيض + بيضة كاملة", "نصف كوب فطر طازج مقطع", "كوب سبانخ صغيرة", "ملعقة صغيرة زيت زيتون", "فلفل أسود وأعشاب"),
            ingredientsEn = listOf("4 egg whites + 1 whole egg", "1/2 cup sliced mushrooms", "1 cup baby spinach", "1 tsp olive oil", "Black pepper & chives"),
            stepsAr = listOf(
                "شوّح الفطر والسبانخ دقيقتين ثم اسكب مزيج البيض المخفوق فوقها.",
                "اطهِ الأومليت على نار متوسطة حتى يتماسك واطوِه برفق عند التقديم."
            ),
            stepsEn = listOf(
                "Saute mushrooms and spinach for 2 minutes, then pour whisked eggs evenly into the skillet.",
                "Cook gently until edges set, fold cleanly, and season with black pepper."
            ),
            allergens = listOf("Eggs"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_banana_oat_pancakes",
            titleAr = "بانكيك الشوفان والموز الأمريكي عالي البروتين",
            titleEn = "American High-Protein Banana Oat Pancakes",
            summaryAr = "فطور غربي كلاسيكي خالٍ من الدقيق الأبيض والسكر المضاف.",
            summaryEn = "Golden blender oat pancakes naturally sweetened with ripe banana and boosted with Greek yogurt.",
            cuisineAr = "غربي أمريكي",
            cuisineEn = "American Healthy",
            category = FoodCategoryFilter.BREAKFAST,
            goalTags = listOf(DiscoverGoalFilter.GAIN_MUSCLE, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.EAT_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 12,
            calories = 360,
            proteinG = 24.0,
            carbsG = 46.0,
            fatG = 8.5,
            imageResId = R.drawable.food_berry_parfait_1796849255564,
            publishedAtEpochMs = 1796660000000L,
            ingredientsAr = listOf("نصف كوب شوفان مطحون", "موزة ناضجة وبيضة", "ملعقتان زبادي يوناني", "رشة قرفة وفانيليا", "توت طازج للتزيين"),
            ingredientsEn = listOf("1/2 cup rolled oats", "1 ripe banana & 1 egg", "2 tbsp Greek yogurt", "Cinnamon & vanilla dash", "Fresh berries on top"),
            stepsAr = listOf(
                "اخلط الشوفان والموز والبيض والزبادي في الخلاط حتى يصبح الخليط متجانساً.",
                "اسكب دوائر صغيرة على مقلاة ساخنة دقيقتين لكل وجه وقدّمها مع التوت."
            ),
            stepsEn = listOf(
                "Blend oats, banana, egg, yogurt, and cinnamon until smooth.",
                "Cook small pancakes 2 minutes per side on a non-stick griddle and top with berries."
            ),
            allergens = listOf("Eggs", "Dairy"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_caesar_chicken_wrap",
            titleAr = "راب سيزر الدجاج المشوي بصوص الزبادي اليوناني",
            titleEn = "Western Grilled Chicken Greek-Yogurt Caesar Wrap",
            summaryAr = "غداء غربي سريع وخفيف يستبدل المايونيز بصوص زبادي وليمون صحي.",
            summaryEn = "Crisp romaine and juicy herb chicken rolled in a whole-wheat wrap with light yogurt-garlic dressing.",
            cuisineAr = "غربي كلاسيكي",
            cuisineEn = "Western Classic",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(DiscoverGoalFilter.QUICK_HEALTHY, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.LOSE_WEIGHT),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 12,
            calories = 385,
            proteinG = 37.0,
            carbsG = 32.0,
            fatG = 11.0,
            imageResId = R.drawable.food_grilled_bowl_1796849263737,
            publishedAtEpochMs = 1796658000000L,
            ingredientsAr = listOf("140 غ شرائح دجاج مشوي", "خبز تورتيلا حبوب كاملة", "خس روماني مقرمش", "ملعقتان زبادي يوناني بالثوم والليمون والبارميزان"),
            ingredientsEn = listOf("140g sliced grilled chicken", "1 whole-wheat tortilla wrap", "Crisp romaine lettuce", "2 tbsp Greek yogurt-garlic-lemon dressing & parmesan"),
            stepsAr = listOf(
                "قلّب الخس والدجاج المشوي مع تتبيلة الزبادي والليمون والبارميزان.",
                "افرد المزيج على خبز التورتيلا ولفّه بإحكام ثم قطّعه من المنتصف."
            ),
            stepsEn = listOf(
                "Toss chopped romaine and sliced chicken with light yogurt-garlic Caesar dressing.",
                "Roll tightly in a warm whole-wheat wrap and slice diagonally."
            ),
            allergens = listOf("Dairy", "Wheat/Gluten"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_caprese_quinoa_salad",
            titleAr = "وعاء كابريزي الإيطالي بالكينوا والموزاريلا اللايت",
            titleEn = "Italian Caprese Quinoa & Mozzarella Bowl",
            summaryAr = "غداء إيطالي منعش غني بالريحان والطماطم الكرزية والبروتين المتوازن.",
            summaryEn = "Sun-ripened cherry tomatoes, basil, light mozzarella pearls, and fluffy quinoa dressed in balsamic glaze.",
            cuisineAr = "إيطالي غربي",
            cuisineEn = "Italian Western",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(DiscoverGoalFilter.MAINTAIN, DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 12,
            calories = 390,
            proteinG = 21.0,
            carbsG = 40.0,
            fatG = 15.0,
            imageResId = R.drawable.food_avocado_labneh_1796849255502,
            publishedAtEpochMs = 1796656000000L,
            ingredientsAr = listOf("كوب كينوا مطبوخة باردة", "كوب طماطم كرزية مقطعة", "60 غ كرات موزاريلا لايت", "أوراق ريحان طازج وخل بلسميك", "ملعقة زيت زيتون بكر"),
            ingredientsEn = listOf("1 cup chilled cooked quinoa", "1 cup halved cherry tomatoes", "60g light mozzarella pearls", "Fresh basil leaves & balsamic vinegar", "1 tbsp extra-virgin olive oil"),
            stepsAr = listOf(
                "اخلط الكينوا مع الطماطم الكرزية والريحان الطازج وكرات الموزاريلا.",
                "تبّلها بخل البلسميك وزيت الزيتون البكر وقدّمها طازجة."
            ),
            stepsEn = listOf(
                "Combine cooled quinoa, cherry tomatoes, basil ribbons, and mozzarella pearls.",
                "Drizzle with balsamic vinegar and olive oil before serving."
            ),
            allergens = listOf("Dairy"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_mexican_turkey_bowl",
            titleAr = "وعاء التاكو المكسيكي بالديك الرومي والفاصولياء السوداء",
            titleEn = "Mexican Spiced Turkey & Black Bean Taco Bowl",
            summaryAr = "غداء غربي مشبع وعالي البروتين والألياف بنكهة الكمون والأفوكادو.",
            summaryEn = "Zesty lean ground turkey simmered with cumin and paprika over black beans, sweet corn, and avocado.",
            cuisineAr = "مكسيكي غربي",
            cuisineEn = "Mexican Western",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(DiscoverGoalFilter.GAIN_MUSCLE, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.EAT_HEALTHY),
            difficulty = RecipeDifficulty.MEDIUM,
            prepMinutes = 20,
            calories = 455,
            proteinG = 38.0,
            carbsG = 41.0,
            fatG = 15.0,
            imageResId = R.drawable.food_grilled_bowl_1796849263737,
            publishedAtEpochMs = 1796654000000L,
            ingredientsAr = listOf("150 غ لحم ديك رومي مفروم قليل الدهن", "نصف كوب فاصولياء سوداء مسلوقة", "ملعقتان ذرة حلوة ونصف أفوكادو", "بابريكا وكمون وعصرة لايم"),
            ingredientsEn = listOf("150g lean ground turkey", "1/2 cup black beans", "2 tbsp sweet corn & 1/2 avocado", "Paprika, cumin & fresh lime juice"),
            stepsAr = listOf(
                "اطهِ الديك الرومي المفروم مع البابريكا والكمون حتى ينضج تماماً.",
                "رتّب الفاصولياء والذرة والأفوكادو والديك الرومي في الوعاء مع عصرة الليمون."
            ),
            stepsEn = listOf(
                "Brown lean ground turkey with cumin, smoked paprika, and garlic until cooked through.",
                "Assemble over black beans and corn, then finish with sliced avocado and fresh lime."
            ),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_mediterranean_cod_asparagus",
            titleAr = "فيليه سمك أبيض مشوي بالليمون والهليون",
            titleEn = "Lemon-Herb Baked Cod & Roasted Asparagus",
            summaryAr = "عشاء غربي خفيف للغاية غني باليود والبروتين وسريع الهضم ليلاً.",
            summaryEn = "Flaky oven-baked white cod fillet infused with garlic lemon zest alongside crisp roasted asparagus.",
            cuisineAr = "غربي أوروبي",
            cuisineEn = "European Coastal",
            category = FoodCategoryFilter.DINNER,
            goalTags = listOf(DiscoverGoalFilter.LOSE_WEIGHT, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.EAT_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 16,
            calories = 285,
            proteinG = 36.0,
            carbsG = 8.0,
            fatG = 11.0,
            imageResId = R.drawable.img_recipe_salmon,
            publishedAtEpochMs = 1796652000000L,
            ingredientsAr = listOf("170 غ فيليه سمك قد أو هامور", "8 أعواد هليون طازج", "برش وعصير ليمون وثوم", "ملعقة زيت زيتون وبقدونس"),
            ingredientsEn = listOf("170g white cod or sea bass fillet", "8 fresh asparagus spears", "Lemon zest, juice & garlic", "1 tbsp olive oil & parsley"),
            stepsAr = listOf(
                "ضع السمك والهليون في صينية مدهونة بزيت الزيتون وتبّلها بالثوم والليمون.",
                "اخبزها 12-14 دقيقة على حرارة 200 مئوية حتى يتقشر السمك بسهولة."
            ),
            stepsEn = listOf(
                "Arrange cod and trimmed asparagus on a baking sheet brushed with olive oil, garlic, and lemon.",
                "Bake at 200C for 12-14 minutes until the fish flakes effortlessly."
            ),
            allergens = listOf("Fish"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_zoodles_walnut_pesto",
            titleAr = "نودلز الكوسا الإيطالية ببيستو الريحان والجوز",
            titleEn = "Zucchini Noodles with Walnut Basil Pesto & Chicken",
            summaryAr = "عشاء غربي منخفض الكربوهيدرات يحاكي الباستا الإيطالية بسعرات خفيفة.",
            summaryEn = "Low-carb spiralized zucchini tossed in fresh walnut-basil pesto and topped with grilled chicken strips.",
            cuisineAr = "إيطالي غربي",
            cuisineEn = "Italian Western",
            category = FoodCategoryFilter.DINNER,
            goalTags = listOf(DiscoverGoalFilter.LOSE_WEIGHT, DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 15,
            calories = 345,
            proteinG = 31.0,
            carbsG = 11.0,
            fatG = 19.0,
            imageResId = R.drawable.food_avocado_labneh_1796849255502,
            publishedAtEpochMs = 1796650000000L,
            ingredientsAr = listOf("حبتان كوسا مبشورة شرائط طويلة", "120 غ شرائح دجاج مشوية", "ملعقتان بيستو ريحان وجوز", "طماطم كرزية"),
            ingredientsEn = listOf("2 spiralized medium zucchinis", "120g grilled chicken strips", "2 tbsp basil walnut pesto", "Cherry tomatoes"),
            stepsAr = listOf(
                "سخّن نودلز الكوسا في مقلاة ساخنة دقيقتين فقط دون إضافة ماء حتى لا تذبل.",
                "ارفعها عن النار واخلطها مع البيستو وشرائح الدجاج المشوي والطماطم."
            ),
            stepsEn = listOf(
                "Flash-toss zucchini noodles in a warm dry pan for 2 minutes so they stay crisp-tender.",
                "Remove from heat and fold in basil walnut pesto, grilled chicken, and cherry tomatoes."
            ),
            allergens = listOf("Tree Nuts", "Dairy"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_dark_choco_almond_bites",
            titleAr = "كرات الشوكولاتة الداكنة واللوز البروتينية",
            titleEn = "Dark Chocolate 70% & Almond Oat Energy Bites",
            summaryAr = "حلى غربي صحي خالي من الخبز يرضي رغبة الحلويات بسعرات محسوبة.",
            summaryEn = "No-bake protein-rich dark cacao, oat, and almond butter truffles ideal for clean sweet cravings.",
            cuisineAr = "حلويات غربية صحية",
            cuisineEn = "Western Healthy Treats",
            category = FoodCategoryFilter.DESSERTS,
            goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.GAIN_MUSCLE, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 10,
            calories = 210,
            proteinG = 7.5,
            carbsG = 21.0,
            fatG = 11.0,
            imageResId = R.drawable.food_berry_parfait_1796849255564,
            publishedAtEpochMs = 1796648000000L,
            ingredientsAr = listOf("نصف كوب شوفان ناعم", "ملعقتان زبدة لوز طبيعية", "ملعقة كاكاو خام داكن", "ملعقة عسل طبيعي أو شراب تمر"),
            ingredientsEn = listOf("1/2 cup quick oats", "2 tbsp natural almond butter", "1 tbsp unsweetened dark cacao", "1 tbsp raw honey"),
            stepsAr = listOf(
                "اخلط جميع المكونات حتى تتكون عجينة متماسكة ثم شكّلها إلى 4 كرات متساوية وضعها بالثلاجة 15 دقيقة."
            ),
            stepsEn = listOf(
                "Mix oats, almond butter, dark cacao, and honey until firm, roll into 4 bites, and chill 15 minutes."
            ),
            allergens = listOf("Tree Nuts"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_matcha_almond_latte",
            titleAr = "ماتشا لاتيه بارد بحليب اللوز الطبيعي",
            titleEn = "Iced Ceremonial Matcha Almond Latte",
            summaryAr = "مشروب غربي يمنح تركيزاً هادئاً ومضادات أكسدة قوية دون ارتفاع السكر.",
            summaryEn = "Smooth antioxidant matcha whisked over chilled unsweetened almond milk for clean steady focus.",
            cuisineAr = "مشروبات غربية",
            cuisineEn = "Western Drinks",
            category = FoodCategoryFilter.DRINKS,
            goalTags = listOf(DiscoverGoalFilter.LOSE_WEIGHT, DiscoverGoalFilter.EAT_HEALTHY, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 4,
            calories = 85,
            proteinG = 2.5,
            carbsG = 6.0,
            fatG = 5.0,
            imageResId = R.drawable.food_avocado_labneh_1796849255502,
            publishedAtEpochMs = 1796646000000L,
            ingredientsAr = listOf("ملعقة صغيرة بودرة ماتشا يابانية", "ربع كوب ماء دافئ للخفق", "كوب حليب لوز غير محلى", "مكعبات ثلج ورشة فانيليا"),
            ingredientsEn = listOf("1 tsp matcha green tea powder", "1/4 cup warm water", "1 cup unsweetened almond milk", "Ice cubes & dash of vanilla"),
            stepsAr = listOf(
                "اخفق بودرة الماتشا مع الماء الدافئ جيداً ثم اسكبها فوق كوب ثلج وحليب اللوز البارد."
            ),
            stepsEn = listOf(
                "Whisk matcha with warm water until frothy, then pour over iced unsweetened almond milk."
            ),
            allergens = listOf("Tree Nuts"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        ),
        DiscoveryRecipe(
            id = "disc_roasted_edamame_almonds",
            titleAr = "إدامامي محمص بالثوم مع لوز نيء مقرمش",
            titleEn = "Garlic-Roasted Edamame & Raw Almonds",
            summaryAr = "سناك غربي غني بالبروتين النباتي والألياف والدهون المفيدة.",
            summaryEn = "Crunchy high-protein snack combining sea-salted roasted edamame beans with raw whole almonds.",
            cuisineAr = "سناكات غربية",
            cuisineEn = "Western Snacks",
            category = FoodCategoryFilter.SNACKS,
            goalTags = listOf(DiscoverGoalFilter.HIGH_PROTEIN, DiscoverGoalFilter.GAIN_MUSCLE, DiscoverGoalFilter.QUICK_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 8,
            calories = 225,
            proteinG = 17.0,
            carbsG = 12.0,
            fatG = 12.5,
            imageResId = R.drawable.img_slide_community,
            publishedAtEpochMs = 1796644000000L,
            ingredientsAr = listOf("نصف كوب حبوب إدامامي مقشرة", "15 حبة لوز نيء", "رشة بودرة ثوم وملح بحري"),
            ingredientsEn = listOf("1/2 cup shelled edamame beans", "15 whole raw almonds", "Pinch of garlic powder & sea salt"),
            stepsAr = listOf(
                "حمّص حبوب الإدامامي في المقلاة الهوائية أو الفرن 7 دقائق مع رشة ثوم وقدّمها مع اللوز."
            ),
            stepsEn = listOf(
                "Air-fry or roast seasoned edamame for 7 minutes until lightly crisp, then toss with raw almonds."
            ),
            allergens = listOf("Soy", "Tree Nuts"),
            cuisineRegion = RecipeCuisineRegion.WESTERN
        )
    )

    @Volatile
    private var remoteOverlayRecipes: List<DiscoveryRecipe> = emptyList()

    fun updateRemoteRecipes(remoteDocs: List<GlobalRecipeDoc>) {
        remoteOverlayRecipes = remoteDocs.map { it.toDiscoveryRecipe() }
    }

    private fun applyPhase3Patch(recipe: DiscoveryRecipe): DiscoveryRecipe {
        val patch = Phase3DiscoveryEnrichment.patches[recipe.id]
            ?: Phase3GlobalEnrichment.patches[recipe.id]
            ?: return recipe
        return recipe.copy(
            ingredientsAr = patch.ingredientsAr ?: recipe.ingredientsAr,
            ingredientsEn = patch.ingredientsEn ?: recipe.ingredientsEn,
            stepsAr = patch.stepsAr,
            stepsEn = patch.stepsEn,
            calories = patch.calories,
            proteinG = patch.proteinG,
            carbsG = patch.carbsG,
            fatG = patch.fatG,
            fiberG = patch.fiberG,
            hasVerifiedFiber = true,
            sugarG = patch.sugarG,
            saturatedFatG = patch.saturatedFatG,
            sodiumMg = patch.sodiumMg,
            cookMinutes = if (patch.cookMinutes > 0) patch.cookMinutes else recipe.cookMinutes,
            nutritionSource = Phase3DiscoveryEnrichment.SOURCE_PREFIX + patch.fdcIds,
            nutritionCalcVersion = Phase3DiscoveryEnrichment.CALC_VERSION,
            reliabilityGrade = ReliabilityGrade.CALCULATED,
            imageStatus = if (recipe.imageStatus == RecipeImageStatus.VERIFIED) RecipeImageStatus.VERIFIED else RecipeImageStatus.PENDING_VERIFICATION
        )
    }

    val allRecipes: List<DiscoveryRecipe>
        get() {
            val base = (coreBuiltInRecipes +
                GlobalRecipesArabCatalog.recipes +
                GlobalRecipesAsiaEuropeCatalog.recipes +
                GlobalRecipesAmericasAfricaCatalog.recipes +
                GlobalRecipesExpansion2026Catalog.recipes +
                GlobalRecipesExpansion2026Part2Catalog.recipes)
                .map(::applyPhase3Patch)
            if (remoteOverlayRecipes.isEmpty()) {
                return base.sortedByDescending { it.publishedAtEpochMs }
            }
            val merged = linkedMapOf<String, DiscoveryRecipe>()
            base.forEach { merged[it.id] = it }
            remoteOverlayRecipes.forEach { if (it.id.isNotBlank()) merged[it.id] = it }
            return merged.values.sortedByDescending { it.publishedAtEpochMs }
        }

    fun recipeOfTheDay(): DiscoveryRecipe =
        allRecipes.firstOrNull { it.isFeaturedDayRecipe } ?: allRecipes.first()

    fun filterRecipes(
        goalFilter: DiscoverGoalFilter,
        categoryFilter: FoodCategoryFilter,
        userAllergies: List<String> = emptyList(),
        cuisineRegion: RecipeCuisineRegion = RecipeCuisineRegion.ALL
    ): List<DiscoveryRecipe> {
        return allRecipes.filter { recipe ->
            val matchesGoal = goalFilter == DiscoverGoalFilter.ALL || recipe.goalTags.contains(goalFilter)
            val matchesCat = categoryFilter == FoodCategoryFilter.ALL || recipe.category == categoryFilter
            val matchesRegion = cuisineRegion == RecipeCuisineRegion.ALL || recipe.cuisineRegion == cuisineRegion
            matchesGoal && matchesCat && matchesRegion
        }.sortedBy { recipe ->
            val hasConflict = recipe.allergens.any { allergen ->
                userAllergies.any { it.contains(allergen, ignoreCase = true) || allergen.contains(it, ignoreCase = true) }
            }
            if (hasConflict) 1 else 0
        }
    }

    fun personalizedSuggestions(
        account: UserAccount?,
        savedRecipes: List<SavedRecipe>,
        isArabic: Boolean
    ): List<DiscoveryRecipe> {
        val goal = NutritionGoal.fromRaw(account?.nutritionGoal)
        val targetDiscoverGoal = when (goal) {
            NutritionGoal.LOSE_WEIGHT -> DiscoverGoalFilter.LOSE_WEIGHT
            NutritionGoal.GAIN_MUSCLE -> DiscoverGoalFilter.GAIN_MUSCLE
            NutritionGoal.MAINTAIN -> DiscoverGoalFilter.MAINTAIN
            NutritionGoal.EAT_HEALTHY -> DiscoverGoalFilter.EAT_HEALTHY
        }
        val allergies = account?.allergies.orEmpty()
        val cuisines = account?.preferredCuisines.orEmpty()
        val favorites = account?.favoriteFoods.orEmpty()
        val savedTitles = savedRecipes.map { it.title.lowercase() }.toSet()

        return allRecipes
            .filter { recipe -> AllergenDetector.isSafeForUser(recipe, allergies) }
            .sortedByDescending { recipe ->
                var score = 0
                if (recipe.goalTags.contains(targetDiscoverGoal)) score += 4
                if (cuisines.any { c ->
                        c.equals("ALL_CUISINES", ignoreCase = true) ||
                            recipe.cuisine(isArabic).contains(c, ignoreCase = true) ||
                            recipe.cuisineEn.contains(c, ignoreCase = true) ||
                            (c.equals("Arabic", true) && (recipe.cuisineEn.contains("Levantine", true) || recipe.cuisineEn.contains("Jordanian", true)))
                    }
                ) score += 3
                val ingJoined = recipe.ingredients(isArabic).joinToString(" ").lowercase()
                if (favorites.any { f -> ingJoined.contains(f.lowercase()) || ingJoined.contains(foodLabelForId(f, isArabic).lowercase()) }) score += 2
                val avoided = account?.avoidedFoods.orEmpty()
                if (avoided.any { av -> ingJoined.contains(av.lowercase()) || recipe.title(isArabic).lowercase().contains(av.lowercase()) }) score -= 5
                if (recipe.title(isArabic).lowercase() !in savedTitles) score += 1
                score
            }
            .take(4)
    }

    fun searchRecipes(
        query: String,
        account: UserAccount?,
        isArabic: Boolean
    ): List<DiscoveryRecipe> {
        val clean = query.trim().lowercase()
        if (clean.isBlank()) return allRecipes
        val allergies = account?.allergies.orEmpty()
        return allRecipes.filter { recipe ->
            recipe.titleAr.lowercase().contains(clean) ||
                recipe.titleEn.lowercase().contains(clean) ||
                recipe.nativeName.lowercase().contains(clean) ||
                recipe.cuisineAr.lowercase().contains(clean) ||
                recipe.cuisineEn.lowercase().contains(clean) ||
                recipe.countryAr.lowercase().contains(clean) ||
                recipe.countryEn.lowercase().contains(clean) ||
                recipe.worldRegion.arLabel.lowercase().contains(clean) ||
                recipe.worldRegion.enLabel.lowercase().contains(clean) ||
                recipe.summaryAr.lowercase().contains(clean) ||
                recipe.summaryEn.lowercase().contains(clean) ||
                recipe.dietaryTags.any { it.lowercase().contains(clean) } ||
                recipe.ingredientsAr.any { it.lowercase().contains(clean) } ||
                recipe.ingredientsEn.any { it.lowercase().contains(clean) } ||
                recipe.category.arLabel.lowercase().contains(clean) ||
                recipe.category.enLabel.lowercase().contains(clean)
        }.sortedBy { recipe ->
            val hasConflict = recipe.allergens.any { allergen ->
                allergies.any { it.contains(allergen, ignoreCase = true) || allergen.contains(it, ignoreCase = true) }
            }
            if (hasConflict) 1 else 0
        }
    }
}

fun SavedRecipe.toDiscoveryRecipe(isArabic: Boolean): DiscoveryRecipe {
    val matched = NawashefDiscoveryCatalog.allRecipes.firstOrNull {
        it.id == id || it.titleAr.equals(title, ignoreCase = true) || it.titleEn.equals(title, ignoreCase = true)
    }
    if (matched != null) return matched
    val lower = "$title $cuisine ${ingredients.joinToString(" ")}".lowercase()
    val thumb = when {
        lower.contains("salmon") || lower.contains("سلمون") || lower.contains("سمك") -> R.drawable.img_recipe_salmon
        lower.contains("labneh") || lower.contains("لبنة") || lower.contains("avocado") || lower.contains("أفوكادو") ->
            R.drawable.food_avocado_labneh_1796849255502
        lower.contains("berry") || lower.contains("توت") || lower.contains("oat") || lower.contains("شوفان") || lower.contains("parfait") ->
            R.drawable.food_berry_parfait_1796849255564
        else -> R.drawable.food_grilled_bowl_1796849263737
    }
    val isEastern = lower.contains("أردن") || lower.contains("شام") || lower.contains("شرق") ||
        lower.contains("خليج") || lower.contains("عرب") || lower.contains("jordan") ||
        lower.contains("levant") || lower.contains("middle east") || lower.contains("arabic")
    return DiscoveryRecipe(
        id = id.ifBlank { "saved_${title.hashCode()}" },
        titleAr = title,
        titleEn = title,
        summaryAr = if (cuisine.isNotBlank()) "وصفة محفوظة • $cuisine" else "وصفة صحية محفوظة من مفضلاتك",
        summaryEn = if (cuisine.isNotBlank()) "Saved Recipe • $cuisine" else "Saved healthy recipe from your library",
        cuisineAr = cuisine.ifBlank { if (isArabic) "وصفة محفوظة" else "Saved Recipe" },
        cuisineEn = cuisine.ifBlank { "Saved Recipe" },
        category = FoodCategoryFilter.ALL,
        goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY),
        difficulty = RecipeDifficulty.EASY,
        prepMinutes = prepMinutes.coerceAtLeast(5),
        calories = calories,
        proteinG = proteinG,
        carbsG = carbsG,
        fatG = fatG,
        imageResId = thumb,
        publishedAtEpochMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        ingredientsAr = ingredients.ifEmpty { listOf(title) },
        ingredientsEn = ingredients.ifEmpty { listOf(title) },
        stepsAr = steps.ifEmpty { listOf("تُجهز المكونات الطازجة وتُطهى حسب تفضيلاتك.") },
        stepsEn = steps.ifEmpty { listOf("Prepare fresh ingredients and cook according to your taste.") },
        cuisineRegion = if (isEastern) RecipeCuisineRegion.EASTERN else RecipeCuisineRegion.WESTERN
    )
}

