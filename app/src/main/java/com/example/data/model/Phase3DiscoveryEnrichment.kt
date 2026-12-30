package com.example.data.model

/**
 * Phase 3 curated culinary + USDA FoodData Central 8-field enrichment for the 25 remaining
 * [NawashefDiscoveryCatalog] recipes (the 5 flagship dishes are already enriched directly).
 *
 * Strictly preserves original IDs, images, cuisines, allergens, and core recipe identity.
 * Leaves imageStatus as PENDING_VERIFICATION whenever a recipe still uses a shared drawable,
 * so RecipeQualityGate truthfully classifies these 25 dishes as IMAGE_PENDING rather than VERIFIED.
 */
data class Phase3RecipePatch(
    val ingredientsAr: List<String>? = null,
    val ingredientsEn: List<String>? = null,
    val stepsAr: List<String>,
    val stepsEn: List<String>,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val sugarG: Double,
    val saturatedFatG: Double,
    val sodiumMg: Double,
    val fdcIds: String,
    val cookMinutes: Int = 0
)

internal object Phase3DiscoveryEnrichment {
    const val CALC_VERSION = "2026.12.25-fdc1"
    const val SOURCE_PREFIX = "USDA FoodData Central SR Legacy (2026.12.25-fdc1) — FDC: "

    val patches: Map<String, Phase3RecipePatch> = mapOf(
        "disc_salmon_quinoa" to Phase3RecipePatch(
            ingredientsAr = listOf("160 جم فيليه سلمون", "185 جم كينوا مطبوخة", "100 جم بطاطا حلوة مشوية", "75 جم أفوكادو طازج", "30 جم جرجير و15 مل عصير ليمون"),
            ingredientsEn = listOf("160g salmon fillet", "185g cooked quinoa", "100g roasted sweet potato", "75g fresh avocado", "30g arugula & 15ml lemon juice"),
            stepsAr = listOf(
                "تبّل 160 جم سلمون بعصير الليمون والثوم والأعشاب واشوِه 10 دقائق على حرارة متوسطة.",
                "اشوِ 100 جم مكعبات البطاطا الحلوة حتى تطرى وتتحمر أطرافها.",
                "رتّب الكينوا والجرجير في الوعاء ثم ضع السلمون وشرائح الأفوكادو وقدّمه دافئاً."
            ),
            stepsEn = listOf(
                "Season 160g salmon fillet with lemon, garlic, and herbs, then grill 10 minutes.",
                "Roast 100g sweet potato cubes until tender with lightly crisp edges.",
                "Layer quinoa and arugula in a bowl, top with salmon and avocado slices, and serve warm."
            ),
            calories = 540, proteinG = 42.0, carbsG = 44.0, fatG = 21.0,
            fiberG = 8.4, sugarG = 5.2, saturatedFatG = 3.9, sodiumMg = 240.0,
            fdcIds = "175168,168917,168483,171705,169387", cookMinutes = 15
        ),
        "disc_chicken_quinoa" to Phase3RecipePatch(
            ingredientsAr = listOf("150 جم صدر دجاج مشوي", "80 جم حمص مسلوق", "90 جم كينوا مطبوخة", "100 جم طماطم كرزية وخيار", "10 مل زيت زيتون و15 مل ليمون"),
            ingredientsEn = listOf("150g grilled chicken breast", "80g boiled chickpeas", "90g cooked quinoa", "100g cherry tomatoes & cucumber", "10ml olive oil & 15ml lemon juice"),
            stepsAr = listOf(
                "تبّل 150 جم دجاج بالأوريغانو والليمون واشوِه 6 دقائق لكل جانب.",
                "اخلط الكينوا المطبوخة مع الحمص والطماطم الكرزية والخيار المقطع.",
                "اسكب تتبيلة زيت الزيتون والليمون ووزّع شرائح الدجاج فوق الوعاء."
            ),
            stepsEn = listOf(
                "Season 150g chicken breast with oregano and lemon; grill 6 minutes per side.",
                "Toss cooked quinoa with boiled chickpeas, cherry tomatoes, and diced cucumber.",
                "Drizzle olive oil and lemon juice over the bowl and top with sliced grilled chicken."
            ),
            calories = 395, proteinG = 35.0, carbsG = 33.0, fatG = 12.0,
            fiberG = 7.1, sugarG = 4.0, saturatedFatG = 2.0, sodiumMg = 215.0,
            fdcIds = "171077,173757,168917,170457,171413", cookMinutes = 12
        ),
        "disc_jordanian_zaatar_labneh" to Phase3RecipePatch(
            ingredientsAr = listOf("60 جم لبنة قليلة الدسم", "10 جم زعتر أردني بالسمسم", "55 جم خبز قمح كامل صغير", "50 جم شرائح أفوكادو", "60 جم خيار ونعناع طازج"),
            ingredientsEn = listOf("60g light labneh", "10g Jordanian za'atar with sesame", "55g whole-wheat pita", "50g sliced avocado", "60g cucumber & fresh mint"),
            stepsAr = listOf(
                "سخّن خبز القمح الكامل دقيقة وادهنه بـ 60 جم لبنة قليلة الدسم بالتساوي.",
                "وزّع شرائح الأفوكادو والخيار وأوراق النعناع الطازج فوق اللبنة.",
                "رشّ 10 جم زعتر أردني بالسمسم مع لمسة زيت زيتون وقدّمه فوراً."
            ),
            stepsEn = listOf(
                "Warm the whole-wheat pita briefly and spread 60g light labneh evenly.",
                "Layer sliced avocado, cucumber rounds, and fresh mint leaves over the labneh.",
                "Finish with 10g sesame za'atar and serve immediately."
            ),
            calories = 340, proteinG = 16.0, carbsG = 34.0, fatG = 15.0,
            fiberG = 7.5, sugarG = 3.8, saturatedFatG = 4.4, sodiumMg = 385.0,
            fdcIds = "171284,172716,171705,168409,170148", cookMinutes = 2
        ),
        "disc_berry_yogurt_parfait" to Phase3RecipePatch(
            ingredientsAr = listOf("200 جم زبادي يوناني قليل الدسم", "75 جم توت مشكل طازج", "20 جم شوفان محمص", "12 جم بذور شيا", "7 جم عسل طبيعي"),
            ingredientsEn = listOf("200g low-fat Greek yogurt", "75g fresh mixed berries", "20g toasted rolled oats", "12g chia seeds", "7g natural honey"),
            stepsAr = listOf(
                "امزج 12 جم بذور الشيا مع نصف كمية الزبادي اليوناني واتركها 5 دقائق.",
                "ضع طبقات متناوبة من الزبادي والتوت المشكل والشوفان المحمص داخل كوب زجاجي.",
                "زيّن الوجه بـ 7 جم عسل طبيعي وقدّمه بارداً."
            ),
            stepsEn = listOf(
                "Stir 12g chia seeds into half the Greek yogurt and rest 5 minutes to thicken.",
                "Alternate layers of yogurt, mixed berries, and toasted oats inside a tall glass.",
                "Finish with a drizzle of 7g honey and serve chilled."
            ),
            calories = 285, proteinG = 22.0, carbsG = 31.0, fatG = 7.0,
            fiberG = 6.9, sugarG = 16.5, saturatedFatG = 1.9, sodiumMg = 82.0,
            fdcIds = "170903,171711,173904,170554,169640", cookMinutes = 0
        ),
        "disc_green_chia_smoothie" to Phase3RecipePatch(
            ingredientsAr = listOf("40 جم أوراق سبانخ طازجة", "60 جم موز مجمد", "10 جم أوراق نعناع", "240 مل ماء جوز الهند بارد", "10 جم بذور شيا"),
            ingredientsEn = listOf("40g fresh spinach leaves", "60g frozen banana", "10g fresh mint leaves", "240ml chilled coconut water", "10g chia seeds"),
            stepsAr = listOf(
                "ضع 40 جم سبانخ مع أوراق النعناع و240 مل ماء جوز الهند في الخلاط.",
                "أضف الموز المجمد واخلط 45 ثانية حتى يصبح القوام ناعماً وكريمياً.",
                "قلّب 10 جم بذور الشيا داخل الكوب واشربه بارداً مباشرة."
            ),
            stepsEn = listOf(
                "Add 40g spinach, fresh mint, and 240ml chilled coconut water to a blender.",
                "Drop in frozen banana and blend 45 seconds until silky and bright green.",
                "Stir in 10g chia seeds and serve immediately while cold."
            ),
            calories = 190, proteinG = 6.0, carbsG = 32.0, fatG = 4.5,
            fiberG = 6.4, sugarG = 14.2, saturatedFatG = 0.7, sodiumMg = 278.0,
            fdcIds = "168462,173944,170554,173475", cookMinutes = 0
        ),
        "disc_hummus_veggie_snack" to Phase3RecipePatch(
            ingredientsAr = listOf("100 جم حمص مطبوخ مهروس", "15 جم طحينة سمسم", "15 مل عصير ليمون", "150 جم جزر وخيار وفلفل ملون", "5 جم زيت زيتون وسماق"),
            ingredientsEn = listOf("100g cooked mashed chickpeas", "15g sesame tahini", "15ml lemon juice", "150g carrot, cucumber & bell pepper sticks", "5g olive oil & sumac"),
            stepsAr = listOf(
                "اطحن 100 جم حمص مع 15 جم طحينة وعصير الليمون وملعقتين ماء بارد حتى ينعم.",
                "قطّع الجزر والخيار والفلفل الملون إلى أصابع متساوية التقديم.",
                "اسكب الحمص في طبق ورشّ السماق وزيت الزيتون وقدّمه بجانب الخضار."
            ),
            stepsEn = listOf(
                "Blend 100g chickpeas with 15g tahini, lemon juice, and cold water until creamy.",
                "Slice carrot, cucumber, and bell pepper into crisp dipping sticks.",
                "Swirl hummus into a bowl, finish with sumac and olive oil, and serve with veggies."
            ),
            calories = 245, proteinG = 9.0, carbsG = 28.0, fatG = 10.5,
            fiberG = 8.2, sugarG = 6.8, saturatedFatG = 1.5, sodiumMg = 210.0,
            fdcIds = "173757,170189,170393,168409,171413", cookMinutes = 0
        ),
        "disc_light_herb_steak_dinner" to Phase3RecipePatch(
            ingredientsAr = listOf("160 جم فيليه ديك رومي أو دجاج", "150 جم بروكلي وفاصولياء خضراء", "10 جم ثوم وإكليل الجبل", "7 مل زيت زيتون", "2 جم ملح بحري وفلفل أسود"),
            ingredientsEn = listOf("160g turkey or chicken tenderloin fillet", "150g broccoli & green beans", "10g garlic & fresh rosemary", "7ml olive oil", "2g sea salt & black pepper"),
            stepsAr = listOf(
                "تبّل 160 جم فيليه الديك الرومي بالثوم وإكليل الجبل والفلفل الأسود 10 دقائق.",
                "اشوِ الفيليه 5 دقائق لكل جانب حتى ينضج تماماً ويحتفظ بعصارته.",
                "قلّب البروكلي والفاصولياء الخضراء بـ 7 مل زيت زيتون 4 دقائق وقدّمها ساخنة."
            ),
            stepsEn = listOf(
                "Rub 160g turkey tenderloin with garlic, rosemary, salt, and black pepper for 10 minutes.",
                "Sear or grill 5 minutes per side until juicy and cooked through.",
                "Sauté broccoli and green beans in 7ml olive oil for 4 minutes and plate beside the sliced fillet."
            ),
            calories = 350, proteinG = 39.0, carbsG = 14.0, fatG = 13.0,
            fiberG = 4.6, sugarG = 3.1, saturatedFatG = 2.6, sodiumMg = 460.0,
            fdcIds = "171494,170379,169961,171413", cookMinutes = 14
        ),
        "disc_shish_tawook_tabbouleh" to Phase3RecipePatch(
            ingredientsAr = listOf("160 جم مكعبات صدر دجاج", "30 جم زبادي قليل الدسم وثوم وبابريكا", "60 جم بقدونس ونعناع مفروم", "90 جم كينوا مطبوخة", "80 جم طماطم وبصل أخضر"),
            ingredientsEn = listOf("160g cubed chicken breast", "30g low-fat yogurt, garlic & paprika", "60g chopped parsley & mint", "90g cooked quinoa", "80g diced tomato & scallion"),
            stepsAr = listOf(
                "تبّل 160 جم مكعبات الدجاج بالزبادي والثوم والبابريكا والليمون لمدة 20 دقيقة.",
                "اشوِ أسياخ الدجاج 12 دقيقة مع التقليب حتى تتحمر بالتساوي.",
                "اخلط البقدونس والنعناع والكينوا والطماطم وقدّمها بجانب أسياخ الشيش طاووق."
            ),
            stepsEn = listOf(
                "Marinate 160g chicken cubes in yogurt, garlic, paprika, and lemon for 20 minutes.",
                "Grill skewers 12 minutes, turning occasionally until charred and juicy.",
                "Toss parsley, mint, quinoa, and tomato for tabbouleh and plate beside the skewers."
            ),
            calories = 410, proteinG = 40.0, carbsG = 31.0, fatG = 13.0,
            fiberG = 4.9, sugarG = 3.9, saturatedFatG = 2.4, sodiumMg = 310.0,
            fdcIds = "171077,170903,170416,168917,170457", cookMinutes = 12
        ),
        "disc_mujadara_lentils" to Phase3RecipePatch(
            ingredientsAr = listOf("80 جم عدس بني جاف", "60 جم برغل خشن", "110 جم بصل شرائح", "10 مل زيت زيتون وكمون", "5 جم ملح وبقدونس"),
            ingredientsEn = listOf("80g dry brown lentils", "60g coarse bulgur wheat", "110g sliced yellow onion", "10ml olive oil & cumin", "5g salt & parsley"),
            stepsAr = listOf(
                "اسلق 80 جم عدس بني في 400 مل ماء لمدة 15 دقيقة حتى يبدأ بالنضج.",
                "أضف 60 جم برغل خشن والكمون واترك القدر مغطى 12 دقيقة حتى يمتص الماء.",
                "كرمل شرائح البصل بـ 10 مل زيت زيتون حتى تقرمش ووزّعها فوق المجدرة."
            ),
            stepsEn = listOf(
                "Simmer 80g rinsed brown lentils in 400ml water for 15 minutes until half tender.",
                "Stir in 60g coarse bulgur and cumin; cover and steam 12 minutes until fluffy.",
                "Caramelize sliced onions in 10ml olive oil until deeply golden and crown the mujadara."
            ),
            calories = 370, proteinG = 16.5, carbsG = 54.0, fatG = 9.0,
            fiberG = 14.2, sugarG = 5.1, saturatedFatG = 1.3, sodiumMg = 290.0,
            fdcIds = "172420,170287,170000,171413", cookMinutes = 27
        ),
        "disc_kofta_tahini_salad" to Phase3RecipePatch(
            ingredientsAr = listOf("150 جم لحم عجل مفروم قليل الدهن أو دجاج مفروم", "35 جم بقدونس وبصل وبهارات سبعة", "15 جم طحينة وعصير ليمون", "120 جم طماطم وفلفل أخضر", "2 جم ملح وفلفل أسود"),
            ingredientsEn = listOf("150g lean ground beef or chicken", "35g parsley, onion & seven-spice", "15g tahini & lemon juice", "120g sliced tomato & green pepper", "2g salt & black pepper"),
            stepsAr = listOf(
                "اعجن 150 جم اللحم أو الدجاج المفروم مع البقدونس والبصل والبهارات السبعة وشكّله أصابع.",
                "اشوِ الكفتة 10 دقائق على الشواية أو في الفرن حتى تنضج تماماً.",
                "اخفق 15 جم طحينة مع الليمون والماء واسكبها فوق الكفتة بجانب سلطة الطماطم."
            ),
            stepsEn = listOf(
                "Mix 150g lean ground beef or chicken with finely chopped parsley, onion, and seven-spice; shape fingers.",
                "Grill or bake kofta 10 minutes until browned and cooked through.",
                "Whisk 15g tahini with lemon juice and water; drizzle over kofta alongside fresh tomatoes."
            ),
            calories = 390, proteinG = 34.0, carbsG = 15.0, fatG = 20.0,
            fiberG = 3.2, sugarG = 4.1, saturatedFatG = 6.2, sodiumMg = 420.0,
            fdcIds = "174036,170416,170189,170457", cookMinutes = 10
        ),
        "disc_pistachio_chia_mahalabia" to Phase3RecipePatch(
            ingredientsAr = listOf("240 مل حليب قليل الدسم", "10 جم نشا ذرة", "10 جم بذور شيا", "7 جم عسل طبيعي و2 مل ماء زهر", "10 جم فستق حلبي مجروش"),
            ingredientsEn = listOf("240ml low-fat milk", "10g cornstarch", "10g chia seeds", "7g honey & 2ml orange blossom water", "10g crushed pistachios"),
            stepsAr = listOf(
                "ذوّب 10 جم نشا في قليل من الحليب البارد ثم سخّن باقي 240 مل الحليب حتى يبدأ بالغليان.",
                "أضف النشا وحرّك باستمرار 4 دقائق ثم ارفع عن النار وأضف ماء الزهر وبذور الشيا.",
                "صبّ المهلبية في وعاء وبردها ساعتين ثم زيّنها بالعسل والفستق المجروش."
            ),
            stepsEn = listOf(
                "Dissolve 10g cornstarch in a splash of cold milk, then gently heat the remaining 240ml milk.",
                "Whisk in the slurry for 4 minutes until silky; remove from heat and stir in blossom water and chia.",
                "Chill in a bowl for 2 hours, then top with honey and crushed pistachios."
            ),
            calories = 235, proteinG = 11.0, carbsG = 26.0, fatG = 9.0,
            fiberG = 4.4, sugarG = 17.8, saturatedFatG = 2.8, sodiumMg = 115.0,
            fdcIds = "171265,169698,170554,170184,169640", cookMinutes = 6
        ),
        "disc_stuffed_dates_walnut" to Phase3RecipePatch(
            ingredientsAr = listOf("60 جم تمر مجدول منزوع النوى", "15 جم أنصاف جوز نيء", "2 جم قرفة مطحونة", "3 جم سمسم محمص"),
            ingredientsEn = listOf("60g pitted Medjool dates", "15g raw walnut halves", "2g ground cinnamon", "3g toasted sesame seeds"),
            stepsAr = listOf(
                "افتح 3 حبات تمر مجدول طولياً برفق وأزل النوى مع الحفاظ على الشكل.",
                "احشُ كل حبة بنصفي جوز نيء واضغط بلطف لإغلاق الحبة.",
                "رشّ القرفة المطحونة والسمسم المحمص وقدّمها بجانب القهوة العربية."
            ),
            stepsEn = listOf(
                "Slice 3 Medjool dates lengthwise and remove the pits while keeping the halves intact.",
                "Tuck walnut halves into each date cavity and press gently to seal.",
                "Dust with cinnamon and toasted sesame seeds and serve with coffee."
            ),
            calories = 220, proteinG = 4.5, carbsG = 34.0, fatG = 8.5,
            fiberG = 5.1, sugarG = 26.8, saturatedFatG = 0.9, sodiumMg = 2.0,
            fdcIds = "168191,170187,171320,170150", cookMinutes = 0
        ),
        "disc_hibiscus_berry_cooler" to Phase3RecipePatch(
            ingredientsAr = listOf("240 مل منقوع كركديه بارد غير محلى", "70 جم توت وفراولة طازجة", "5 جم أوراق نعناع", "10 مل عصير ليمون", "60 جم مكعبات ثلج"),
            ingredientsEn = listOf("240ml unsweetened chilled hibiscus tea", "70g fresh berries & strawberries", "5g fresh mint leaves", "10ml lemon juice", "60g ice cubes"),
            stepsAr = listOf(
                "اهرُس 70 جم توت طازج مع أوراق النعناع وعصير الليمون في قاع الكوب.",
                "أضف مكعبات الثلج ثم اسكب 240 مل منقوع الكركديه البارد ببطء.",
                "قلّب المشروب برفق وقدّمه فوراً بدون أي سكر مضاف."
            ),
            stepsEn = listOf(
                "Lightly muddle 70g fresh berries with mint leaves and 10ml lemon juice in a glass.",
                "Fill with ice cubes and pour 240ml chilled unsweetened hibiscus tea over the fruit.",
                "Stir gently and serve immediately with zero added sugar."
            ),
            calories = 55, proteinG = 0.8, carbsG = 12.5, fatG = 0.2,
            fiberG = 2.6, sugarG = 7.4, saturatedFatG = 0.0, sodiumMg = 12.0,
            fdcIds = "171711,167762,167747", cookMinutes = 0
        ),
        "disc_mint_ayran_kefir" to Phase3RecipePatch(
            ingredientsAr = listOf("120 جم زبادي طازج قليل الدسم", "120 مل ماء بارد", "40 جم خيار مفروم ناعم", "5 جم نعناع طازج", "1 جم ملح بحري"),
            ingredientsEn = listOf("120g low-fat plain yogurt", "120ml chilled water", "40g finely diced cucumber", "5g fresh mint leaves", "1g sea salt"),
            stepsAr = listOf(
                "اخفق 120 جم زبادي مع 120 مل ماء بارد ورشة ملح بحري حتى تتكون رغوة خفيفة.",
                "أضف الخيار المفروم ناعماً وأوراق النعناع المقطعة وقلّب جيداً.",
                "اسكب الشنينة فوق مكعبين ثلج وقدّمها باردة ومنعشة."
            ),
            stepsEn = listOf(
                "Whisk 120g plain yogurt with 120ml chilled water and sea salt until lightly frothy.",
                "Fold in finely diced cucumber and torn fresh mint leaves.",
                "Pour over ice cubes and serve chilled."
            ),
            calories = 115, proteinG = 7.5, carbsG = 9.0, fatG = 5.0,
            fiberG = 0.4, sugarG = 7.8, saturatedFatG = 3.1, sodiumMg = 245.0,
            fdcIds = "171284,168409,173468", cookMinutes = 0
        ),
        "disc_grilled_halloumi_mint" to Phase3RecipePatch(
            ingredientsAr = listOf("70 جم جبن حلومي قليل الدسم", "80 جم طماطم كرزية", "10 جم أوراق نعناع طازج", "3 جم زعتر بري وأوريغانو", "3 مل زيت زيتون"),
            ingredientsEn = listOf("70g light halloumi cheese", "80g cherry tomatoes", "10g fresh mint leaves", "3g wild za'atar & oregano", "3ml olive oil"),
            stepsAr = listOf(
                "قطّع 70 جم حلومي شرائح متوسطة واشوِها في مقلاة ساخنة دقيقتين لكل جانب.",
                "أضف الطماطم الكرزية إلى جانب الجبن 90 ثانية حتى تلين قليلاً.",
                "رتّب الطبق مع النعناع الطازج ورشة الزعتر البري وقدّمه دافئاً."
            ),
            stepsEn = listOf(
                "Slice 70g light halloumi into thick pieces and sear 2 minutes per side until golden.",
                "Blister 80g cherry tomatoes alongside the cheese for 90 seconds.",
                "Plate with fresh mint leaves, za'atar, and oregano; serve warm."
            ),
            calories = 230, proteinG = 16.0, carbsG = 5.0, fatG = 16.0,
            fiberG = 1.2, sugarG = 2.8, saturatedFatG = 9.6, sodiumMg = 540.0,
            fdcIds = "170846,170457,171413", cookMinutes = 5
        ),
        "disc_eggwhite_mushroom_omelette" to Phase3RecipePatch(
            ingredientsAr = listOf("180 جم بياض بيض وبيضة كاملة", "60 جم فطر طازج مقطع", "30 جم سبانخ صغيرة", "5 مل زيت زيتون", "2 جم فلفل أسود وأعشاب"),
            ingredientsEn = listOf("180g egg whites + whole egg", "60g sliced mushrooms", "30g baby spinach", "5ml olive oil", "2g black pepper & herbs"),
            stepsAr = listOf(
                "شوّح 60 جم فطر شرائح في 5 مل زيت زيتون 3 دقائق ثم أضف السبانخ حتى تذبل.",
                "اسكب مزيج البيض المخفوق بالأعشاب واتركه على نار هادئة حتى تتماسك الأطراف.",
                "اطوِ الأومليت برفق بنصف دائرة وقدّمه ساخناً مع الفلفل الأسود الطازج."
            ),
            stepsEn = listOf(
                "Sauté 60g sliced mushrooms in 5ml olive oil for 3 minutes, then wilt the spinach.",
                "Pour in whisked egg whites and whole egg with herbs over gentle heat until edges set.",
                "Fold the omelette neatly in half and serve hot with cracked black pepper."
            ),
            calories = 225, proteinG = 28.0, carbsG = 7.0, fatG = 9.0,
            fiberG = 1.5, sugarG = 1.9, saturatedFatG = 2.1, sodiumMg = 325.0,
            fdcIds = "172183,169251,168462,171413", cookMinutes = 7
        ),
        "disc_banana_oat_pancakes" to Phase3RecipePatch(
            ingredientsAr = listOf("50 جم شوفان مطحون", "90 جم موز ناضج مهروس", "50 جم بيضة كاملة", "60 جم زبادي يوناني", "30 جم توت طازج وقرفة"),
            ingredientsEn = listOf("50g rolled oat flour", "90g ripe mashed banana", "50g whole egg", "60g Greek yogurt", "30g fresh berries & cinnamon"),
            stepsAr = listOf(
                "اخفق 90 جم موز مهروس مع البيضة والزبادي اليوناني ثم أضف 50 جم شوفان وقرفة.",
                "اسكب أقراصاً متوسطة على مقلاة غير لاصقة دافئة واطهِ دقيقتين لكل جانب.",
                "صفّ الأقراص وزينها بـ 30 جم توت طازج وقدّمها دافئة."
            ),
            stepsEn = listOf(
                "Whisk 90g mashed banana, egg, and Greek yogurt, then fold in 50g oat flour and cinnamon.",
                "Ladle onto a warm nonstick skillet and cook 2 minutes per side until golden.",
                "Stack pancakes, top with 30g fresh berries, and serve warm."
            ),
            calories = 360, proteinG = 24.0, carbsG = 46.0, fatG = 8.5,
            fiberG = 6.3, sugarG = 14.5, saturatedFatG = 2.2, sodiumMg = 128.0,
            fdcIds = "173904,173944,171287,170903,171711", cookMinutes = 8
        ),
        "disc_caesar_chicken_wrap" to Phase3RecipePatch(
            ingredientsAr = listOf("140 جم شرائح دجاج مشوي", "55 جم تورتيلا قمح كامل", "50 جم خس روماني", "45 جم زبادي يوناني وثوم وبارميزان", "10 مل عصير ليمون"),
            ingredientsEn = listOf("140g sliced grilled chicken", "55g whole-wheat tortilla", "50g crisp romaine lettuce", "45g Greek yogurt, garlic & parmesan", "10ml lemon juice"),
            stepsAr = listOf(
                "امزج الزبادي اليوناني مع الثوم والليمون والبارميزان لتحضير صوص سيزر خفيف.",
                "وزّع الخس الروماني و140 جم الدجاج المشوي والصوص داخل خبز التورتيلا.",
                "لفّ الخبز بإحكام وحمّصه 90 ثانية على مقلاة جافة ثم قطّعه مائلاً وقدّمه."
            ),
            stepsEn = listOf(
                "Whisk Greek yogurt, garlic, lemon juice, and parmesan into a light Caesar dressing.",
                "Layer crisp romaine, 140g grilled chicken slices, and dressing over the tortilla.",
                "Roll tightly, toast 90 seconds on a dry skillet, slice diagonally, and serve."
            ),
            calories = 385, proteinG = 37.0, carbsG = 32.0, fatG = 11.0,
            fiberG = 4.2, sugarG = 3.5, saturatedFatG = 3.1, sodiumMg = 485.0,
            fdcIds = "171077,172716,169247,170903,170848", cookMinutes = 4
        ),
        "disc_caprese_quinoa_salad" to Phase3RecipePatch(
            ingredientsAr = listOf("185 جم كينوا مطبوخة باردة", "120 جم طماطم كرزية", "60 جم كرات موزاريلا لايت", "15 جم ريحان و10 مل خل بلسميك", "7 مل زيت زيتون بكر"),
            ingredientsEn = listOf("185g chilled cooked quinoa", "120g cherry tomatoes", "60g light mozzarella pearls", "15g basil & 10ml balsamic vinegar", "7ml extra-virgin olive oil"),
            stepsAr = listOf(
                "ضع 185 جم كينوا باردة في وعاء التقديم وأضف أنصاف الطماطم الكرزية.",
                "وزّع 60 جم كرات الموزاريلا اللايت وأوراق الريحان الطازج فوق المكونات.",
                "تبّل بزيت الزيتون والخل البلسميك وقلّب برفق قبل التقديم."
            ),
            stepsEn = listOf(
                "Place 185g chilled cooked quinoa in a bowl and scatter halved cherry tomatoes on top.",
                "Add 60g light mozzarella pearls and torn fresh basil leaves.",
                "Drizzle olive oil and balsamic vinegar, toss gently, and serve chilled."
            ),
            calories = 390, proteinG = 21.0, carbsG = 40.0, fatG = 15.0,
            fiberG = 6.2, sugarG = 5.4, saturatedFatG = 4.5, sodiumMg = 295.0,
            fdcIds = "168917,170457,170845,171413", cookMinutes = 0
        ),
        "disc_mexican_turkey_bowl" to Phase3RecipePatch(
            ingredientsAr = listOf("150 جم لحم ديك رومي مفروم", "90 جم فاصولياء سوداء مسلوقة", "35 جم ذرة حلوة", "60 جم أفوكادو", "15 مل عصير لايم وكمون"),
            ingredientsEn = listOf("150g lean ground turkey", "90g cooked black beans", "35g sweet corn", "60g diced avocado", "15ml lime juice & cumin"),
            stepsAr = listOf(
                "شوّح 150 جم لحم الديك الرومي المفروم مع البابريكا والكمون 7 دقائق حتى ينضج.",
                "سخّن الفاصولياء السوداء والذرة الحلوة دقيقتين ثم وزّعها في قاعدة الوعاء.",
                "ضع اللحم المتبل ومكعبات الأفوكادو وعصرة اللايم الطازجة وقدّمه ساخناً."
            ),
            stepsEn = listOf(
                "Brown 150g lean ground turkey with paprika and cumin for 7 minutes until cooked through.",
                "Warm black beans and sweet corn briefly and arrange as the base of the bowl.",
                "Top with spiced turkey, diced avocado, and fresh lime juice; serve warm."
            ),
            calories = 455, proteinG = 38.0, carbsG = 41.0, fatG = 15.0,
            fiberG = 10.6, sugarG = 3.2, saturatedFatG = 3.0, sodiumMg = 380.0,
            fdcIds = "171494,173735,169998,171705", cookMinutes = 10
        ),
        "disc_mediterranean_cod_asparagus" to Phase3RecipePatch(
            ingredientsAr = listOf("170 جم فيليه سمك قد أبيض", "120 جم هليون طازج", "20 مل عصير ليمون وثوم", "7 مل زيت زيتون", "10 جم بقدونس وملح"),
            ingredientsEn = listOf("170g white cod fillet", "120g fresh asparagus spears", "20ml lemon juice & garlic", "7ml olive oil", "10g parsley & sea salt"),
            stepsAr = listOf(
                "رتّب 170 جم فيليه السمك والهليون في صينية مبطنة بورق الخبز وتبّلها بالثوم والليمون.",
                "ادهن بزيت الزيتون واشوِ في فرن محمّى 200°م لمدة 14 دقيقة حتى يتفتت السمك بسهولة.",
                "انثر البقدونس الطازج وبرش الليمون وقدّم الطبق ساخناً."
            ),
            stepsEn = listOf(
                "Arrange 170g cod fillet and asparagus on a parchment-lined tray with garlic and lemon.",
                "Brush with olive oil and bake at 200°C for 14 minutes until fish flakes easily.",
                "Finish with chopped parsley and lemon zest; serve hot."
            ),
            calories = 285, proteinG = 36.0, carbsG = 8.0, fatG = 11.0,
            fiberG = 2.8, sugarG = 2.4, saturatedFatG = 1.6, sodiumMg = 290.0,
            fdcIds = "171955,168389,171413,170416", cookMinutes = 14
        ),
        "disc_zoodles_walnut_pesto" to Phase3RecipePatch(
            ingredientsAr = listOf("260 جم كوسا شرائط نودلز", "120 جم صدر دجاج مشوي", "30 جم بيستو ريحان وجوز", "70 جم طماطم كرزية"),
            ingredientsEn = listOf("260g spiralized zucchini noodles", "120g grilled chicken strips", "30g basil & walnut pesto", "70g cherry tomatoes"),
            stepsAr = listOf(
                "قلّب 260 جم شرائط الكوسا دقيقتين في مقلاة ساخنة حتى تطرى مع الحفاظ على القرمشة.",
                "أضف 120 جم شرائح الدجاج المشوية وأنصاف الطماطم الكرزية وحرّك دقيقة واحدة.",
                "ارفع المقلاة عن النار واخلط 30 جم بيستو الريحان والجوز وقدّمها فوراً."
            ),
            stepsEn = listOf(
                "Toss 260g zucchini noodles in a hot pan for 2 minutes until tender-crisp.",
                "Add 120g grilled chicken strips and halved cherry tomatoes for 1 minute.",
                "Remove from heat, swirl in 30g walnut basil pesto, and serve immediately."
            ),
            calories = 345, proteinG = 31.0, carbsG = 11.0, fatG = 19.0,
            fiberG = 3.5, sugarG = 6.2, saturatedFatG = 3.0, sodiumMg = 340.0,
            fdcIds = "169291,171077,170187,170457", cookMinutes = 4
        ),
        "disc_dark_choco_almond_bites" to Phase3RecipePatch(
            ingredientsAr = listOf("45 جم شوفان ناعم", "32 جم زبدة لوز طبيعية", "8 جم كاكاو خام داكن", "14 جم عسل طبيعي"),
            ingredientsEn = listOf("45g rolled oats", "32g natural almond butter", "8g raw dark cocoa powder", "14g natural honey"),
            stepsAr = listOf(
                "اخلط 45 جم شوفان ناعم مع 8 جم كاكاو خام في وعاء جاف.",
                "أضف 32 جم زبدة اللوز و14 جم العسل واعجن حتى تتشكل عجينة متماسكة.",
                "كوّر الخليط إلى كرات صغيرة وبرّدها 30 دقيقة في الثلاجة قبل التقديم."
            ),
            stepsEn = listOf(
                "Stir 45g fine oats with 8g raw cocoa powder in a dry mixing bowl.",
                "Work in 32g almond butter and 14g honey until a firm dough holds together.",
                "Roll into bite-sized spheres and chill 30 minutes before serving."
            ),
            calories = 210, proteinG = 7.5, carbsG = 21.0, fatG = 11.0,
            fiberG = 4.6, sugarG = 9.2, saturatedFatG = 1.4, sodiumMg = 6.0,
            fdcIds = "173904,170567,169593,169640", cookMinutes = 0
        ),
        "disc_matcha_almond_latte" to Phase3RecipePatch(
            ingredientsAr = listOf("2 جم بودرة ماتشا يابانية", "60 مل ماء دافئ", "240 مل حليب لوز غير محلى", "60 جم مكعبات ثلج و1 مل فانيليا"),
            ingredientsEn = listOf("2g Japanese matcha powder", "60ml warm water", "240ml unsweetened almond milk", "60g ice cubes & 1ml vanilla"),
            stepsAr = listOf(
                "انخل 2 جم ماتشا في كوب صغير وأضف 60 مل ماء دافئ غير مغلي.",
                "اخفق جيداً بحركة متعرجة حتى تتكون رغوة خضراء ناعمة بدون تكتلات.",
                "صبّ الماتشا فوق الثلج و240 مل حليب اللوز المبرد مع لمسة الفانيليا."
            ),
            stepsEn = listOf(
                "Sift 2g matcha powder into a cup and pour in 60ml warm (not boiling) water.",
                "Whisk briskly in a zigzag motion until smooth and lightly frothy.",
                "Pour over ice, 240ml chilled almond milk, and a drop of vanilla extract."
            ),
            calories = 85, proteinG = 2.5, carbsG = 6.0, fatG = 5.0,
            fiberG = 1.1, sugarG = 1.0, saturatedFatG = 0.4, sodiumMg = 155.0,
            fdcIds = "174832,171917", cookMinutes = 0
        ),
        "disc_roasted_edamame_almonds" to Phase3RecipePatch(
            ingredientsAr = listOf("80 جم حبوب إدامامي مقشرة", "18 جم لوز نيء كامل", "1 جم بودرة ثوم", "1 جم ملح بحري"),
            ingredientsEn = listOf("80g shelled edamame beans", "18g whole raw almonds", "1g garlic powder", "1g sea salt"),
            stepsAr = listOf(
                "جفف 80 جم حبوب الإدامامي جيداً وتبّلها ببودرة الثوم ورشة الملح البحري.",
                "حمّصها في المقلاة الهوائية أو الفرن على 190°م لمدة 7 دقائق حتى تقرمش.",
                "أضف 18 جم لوز نيء كامل واترك المزيج يبرد 3 دقائق ثم قدّمه."
            ),
            stepsEn = listOf(
                "Pat 80g shelled edamame dry and toss with garlic powder and sea salt.",
                "Air-fry or roast at 190°C for 7 minutes until lightly golden and crisp.",
                "Combine with 18g whole raw almonds, cool 3 minutes, and serve."
            ),
            calories = 225, proteinG = 17.0, carbsG = 12.0, fatG = 12.5,
            fiberG = 6.1, sugarG = 2.5, saturatedFatG = 1.2, sodiumMg = 195.0,
            fdcIds = "168411,170567", cookMinutes = 7
        )
    )
}
