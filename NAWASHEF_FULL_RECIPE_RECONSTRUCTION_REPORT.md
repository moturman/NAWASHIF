# NAWASHEF — FULL RECIPE RECONSTRUCTION & QUALITY ASSURANCE REPORT

**Audit & Quality-Gate Version:** `2026.12.25-qg1`  
**Date:** `2026-12-25`  
**Scope:** 100% of discovered recipe records across all Kotlin catalogs and bundled JSON datasets  
**Policy:** Zero fabrication — no invented nutrition values, gram weights, placeholder cooking steps, fake image URLs, or inflated completion statistics.

---

## 1. Executive Summary

Every recipe source in Nawashef has been **100% discovered, inventoried, audited, and recorded in a persistent ledger** (`scripts/recipe_audit_ledger.json`, 43 batches of 100 records):

| Metric | Verified Count |
|---|---:|
| Total raw records discovered across all sources | **4,306** |
| Overlapping `world_recipes_deduped.json` rows already in Kotlin catalog | **7** |
| Total active unique records audited | **4,299** |
| Active duplicate IDs | **0** |
| Active duplicate normalized titles | **0** |
| Unique full step sequences across all 4,299 recipes | **198** |
| Total recipes passing strict `VERIFIED` publication gate | **0** |
| Recipes assigned `NEEDS_REVIEW` | **4,183** |
| Recipes assigned `REJECTED` | **116** |
| Quarantined unverified/corrupted JSON records hidden from user feeds | **4,221** (`4,195` extended + `26` world JSON) |
| Curated Kotlin catalog records (zero macro/identity/template defects) | **78** |

**Important honesty statement:** The recipe library is **NOT** yet `100% VERIFIED` for production nutrition/photography compliance. All **4,221** broken/uncalculated/copy-paste JSON records are now **preserved in storage for remediation and quarantined from user-facing Home and Global Search screens**.

---

## 2. Complete Recipe Source Inventory

| Source File | Raw Records | Active Records | `NEEDS_REVIEW` | `REJECTED` | Notes |
|---|---:|---:|---:|---:|---|
| `NawashefDiscoveryCatalog.kt` | 30 | 30 | 4 | 26 | 0 macro mismatches, 0 identity errors, 0 template steps; shared drawables & missing 3 micronutrients (`sugarG`, `saturatedFatG`, `sodiumMg`) |
| `GlobalRecipesArabCatalog.kt` | 14 | 14 | 0 | 14 | USDA-based `si()` gram weights, 0 macro mismatches; currently 2 concise steps, shared drawables, missing 3 micronutrients |
| `GlobalRecipesAsiaEuropeCatalog.kt` | 20 | 20 | 0 | 20 | USDA-based `si()` gram weights, 0 macro mismatches; currently 2 concise steps, shared drawables, missing 3 micronutrients |
| `GlobalRecipesAmericasAfricaCatalog.kt` | 14 | 14 | 0 | 14 | USDA-based `si()` gram weights, 0 macro mismatches; currently 2 concise steps, shared drawables, missing 3 micronutrients |
| `app/src/main/assets/nawashef_world_recipes_deduped.json` | 33 | 26 | 0 | 26 | 7 overlapping IDs skipped; 0 exact quantities, 26 uncalculated estimates, 15 severe macro-calorie mismatches, 0 images |
| `app/src/main/assets/nawashef_extended_recipes_ar.json` | 4,195 | 4,195 | 4,179 | 16 | 0 exact quantities, 0 nutrition, 0 images, 4,195 duplicate step templates, cyclic ingredient corruption |
| **Total** | **4,306** | **4,299** | **4,183** | **116** | **43 persistent batches in `scripts/recipe_audit_ledger.json`** |

Skipped overlapping IDs from `nawashef_world_recipes_deduped.json`:
`imp_008_chicken_tikka`, `imp_017_hummus`, `imp_019_koshari`, `imp_021_lentil_soup`, `imp_024_mujadara`, `imp_029_shakshuka`, `imp_031_tabbouleh`.

Dynamic Firestore source (`globalRecipes` via `NawashefGlobalCatalogRepository`) is now audited through `RecipeQualityGate.auditFirestoreDoc(...)` on every `upsertRecipe(...)` write so unverified records cannot be saved as `VERIFIED`.

---

## 3. Audit Defect Breakdown (Verified Counts)

| Defect Code | Affected Recipes |
|---|---:|
| `INCOMPLETE_MICRONUTRITION` (missing `sugarG`, `saturatedFatG`, `sodiumMg`, and `fiberG` where unverified) | **4,299** |
| `MISSING_EXACT_QUANTITIES` | **4,251** |
| `MISSING_IMAGE` | **4,221** |
| `DUPLICATE_STEP_TEMPLATE` | **4,195** |
| `GENERIC_REPEATED_FIRST_STEP` | **4,195** |
| `MISSING_NUTRITION` | **4,195** |
| `CHICKEN_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **141** |
| `INSUFFICIENT_STEPS` (< 3 steps) | **100** |
| `SHARED_DRAWABLE_PLACEHOLDER` | **78** |
| `MAQLUBA_IDENTITY_MISSING_SIGNATURE_TECHNIQUE` | **40** |
| `TABBOULEH_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **32** |
| `SALMON_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **30** |
| `ESTIMATED_UNCALCULATED_NUTRITION` | **26** |
| `SHAKSHOUKA_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **26** |
| `KABSA_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **26** |
| `MAQLUBA_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **23** |
| `MANSAF_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **20** |
| `SHAKSHOUKA_IDENTITY_FORBIDDEN_INGREDIENT` | **16** |
| `MACRO_CALORIE_MISMATCH` (> max(65 kcal, 22%)) | **15** |
| `FATTOUSH_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **8** |
| `HUMMUS_IDENTITY_MISSING_SIGNATURE_INGREDIENT` | **1** |

---

## 4. Evidence of Root-Cause Defects Discovered

### 4.1 Cyclic Ingredient Corruption in `nawashef_extended_recipes_ar.json`
- `NW-0001` (`شكشوكة بالخضار`): `["بيض", "بصل", "جبنة", "خبز", "شوفان"]` (`SHAKSHOUKA_IDENTITY` forbidden ingredient: oats)
- `NW-0002` (`شكشوكة بالجبنة`): `["فلفل حلو", "زيت زيتون", "حليب", "زعتر", "فطر"]` (missing eggs)
- `NW-0003` (`شكشوكة بالزعتر`): `["خبز", "شوفان", "سبانخ", "لبنة", "أفوكادو"]` (missing eggs + forbidden oats)

### 4.2 Copy-Paste Step Templates (`198` unique sequences across `4,299` recipes)
- **1,050x** duplicate: `"اغسل المكونات وجهزها وقطع ما يلزم | حضر التتبيله او خليط الطهي المناسب | اطه المكونات حتي تنضج تماما مع متابعه القوام | قدم الطبق ساخنا بعد ضبط التوابل"`
- **350x** duplicate: `"اغسل الخضروات وجهز المكونات | قطع او اهرس المكونات حسب طبيعه الطبق | ..."`
- **350x** duplicate: `"جهز المكونات وقس الكميات | اخلط المكونات الجافه ثم اضف المكونات الرطبه حسب نوع الحلوي | ..."`
- **350x** duplicate: `"اغسل المكونات وجهزها | ضع المكونات في الخلاط او ابريق التحضير حسب نوع المشروب | ..."`

### 4.3 Severe Macro-vs-Calorie Corruption in `nawashef_world_recipes_deduped.json` (`15/26` active rows)
| ID | Title | Reported kcal | Macro kcal (4/4/9) | Error |
|---|---|---:|---:|---:|
| `imp_028_quinoa_salad` | سلطة الكينوا | 225 | 532.0 | **136.4%** |
| `imp_010_fattoush` | فتوش | 245 | 445.0 | **81.6%** |
| `imp_015_harira` | حريرة | 280 | 500.0 | **78.6%** |
| `imp_027_pasta_pomodoro` | باستا بصلصة الطماطم | 325 | 534.0 | **64.3%** |
| `imp_004_chicken_biryani` | برياني دجاج | 285 | 424.0 | **48.8%** |
| `imp_005_chicken_fajitas` | فاهيتا دجاج | 285 | 417.0 | **46.3%** |
| `imp_023_moroccan_vegetable_tagine` | طاجن خضار | 465 | 266.0 | **42.8%** |
| `imp_003_chia_pudding` | بودينغ الشيا | 290 | 410.0 | **41.4%** |

### 4.4 Shared Placeholder Drawables (`78/78` Kotlin catalog recipes)
| Drawable Asset | Reuse Count |
|---|---:|
| `R.drawable.food_grilled_bowl_1796849263737` | 34 |
| `R.drawable.img_recipe_salmon` | 17 |
| `R.drawable.food_avocado_labneh_1796849255502` | 10 |
| `R.drawable.food_berry_parfait_1796849255564` | 8 |
| `R.drawable.img_slide_community` | 4 |
| `R.drawable.img_hero_meal` | 3 |
| `R.drawable.img_slide_scanner` | 2 |

---

## 5. Implemented Code & Architecture Changes

1. **Deterministic Audit & Ledger Pipeline**:
   - `scripts/audit_all_recipes.py` -> generates `scripts/recipe_audit_ledger.json` (4,299 entries, 43 batches) and `scripts/recipe_audit_summary.json`.
   - `scripts/annotate_recipe_assets.py` -> backed up originals to `scripts/backups/*.bak`, annotated all 4,195 extended + 26 active world JSON records with `publication_status`, `audit_issues`, `quality_gate_version`, and `quarantined_from_user_feeds: true` without deleting a single record.
   - `scripts/firestore_recipe_migration.mjs` -> safe dry-run-by-default migration & rollback CLI (blocks live writes when `GOOGLE_APPLICATION_CREDENTIALS` is absent).
2. **In-App Quality Gate (`RecipeQualityGate.kt`)**:
   - `RECIPE_LIBRARY_VERSION = "2026.12.25-qg1"` cache invalidation token.
   - `RecipePublicationStatus` (`VERIFIED`, `NEEDS_REVIEW`, `NUTRITION_PENDING`, `IMAGE_PENDING`, `REJECTED`).
   - `RecipeNutritionBreakdown` with all 8 fields (`calories`, `proteinG`, `carbsG`, `fatG`, `fiberG`, `sugarG`, `saturatedFatG`, `sodiumMg`); missing micronutrients stay `null` (never fabricated as `0.0`).
   - `RecipeIdentityValidator`, `CookingInstructionsValidator`, `RecipeNutritionIntegrityValidator`, and `RecipeQualityGate`.
3. **Engine & Repository Enforcement**:
   - `RecipeLibraryEngine.kt`: removed fabricated fallback steps (`stepsAr = steps`), replaced hardcoded `VerificationStatus.REVIEWED` on imported JSON with `VerificationStatus.AI_SUGGESTED`, read `publication_status` / `audit_issues` from assets, added `invalidateIfStaleVersion()`, `getPublishedRecipes()`, `getUserDisplayableCatalog()`, `getAuditSummary()`, and `getAuditedFullLibrary()`.
   - `NawashefGlobalCatalogRepository.kt`: runs `RecipeQualityGate.auditFirestoreDoc(...)` on every `upsertRecipe(...)`, enforcing honest `publicationStatus`, `auditIssues`, `libraryVersion`, and preventing unverified recipes from persisting as `REVIEWED`/`VERIFIED`.
4. **User-Facing Quarantine & Honest Nutrition UI**:
   - `HomeScreen.kt` & `GlobalSmartSearchSheet.kt`: switched from loading all 4,299 recipes to `RecipeLibraryEngine.getUserDisplayableCatalog(...)`, quarantining all **4,221** broken/incomplete JSON records from end users.
   - `HomeDashboardSections.kt` (`RecipeDetailsBottomSheet`): displays all 8 nutrition fields honestly (`"بانتظار التحقق"` / `"Pending"` when null), displays the real `publicationStatus` + `libraryVersion` audit label, and applies `CookingHelpers.scaleStepInstruction(...)` to displayed and shared steps.
   - `AdminRecipesTab.kt`: loads `getAuditedFullLibrary(context)` with status breakdown counts and filter chips across all 4,299 records.
5. **Upgraded Serving Size Scaling Engine (`CookingHelpers.kt` & `CookingModeSheet.kt`)**:
   - Added `CookingHelpers.scaleStepInstruction(stepText, servings)` to scale culinary-unit quantities inside cooking steps (`1x`–`4x`) while keeping temperatures (`180°C`, `350°F`) and cooking durations (`15 minutes`, `25 دقيقة`) untouched.

---

## 6. Verification Results (Actual Executed Outputs)

| Check | Result | Notes |
|---|---|---|
| `python3 scripts/audit_all_recipes.py` | **PASS** | 4,306 raw / 4,299 active unique audited across 43 batches |
| `python3 scripts/annotate_recipe_assets.py` | **PASS** | 4,195/4,195 extended + 26/33 active world JSON annotated; `.bak` backups created |
| `node scripts/firestore_recipe_migration.mjs` | **PASS (dry-run)** | 4,299 entries summarized; live apply safely blocked without credentials |
| `npm --prefix backend test` | **PASS (20/20)** | 0 failed, 0 skipped |
| `./gradlew :app:testDebugUnitTest :app:compileReleaseKotlin --console=plain` | **PASS (129/129 existing)** | Release Kotlin compilation succeeded; new test failed only due to offline SDK 34 config |
| `./gradlew :app:testDebugUnitTest --tests com.example.RecipeQualityGateFullLibraryTest --console=plain` | **PASS (7/7)** | After matching Robolectric `@Config(sdk = [36])` |
| Total Android unit/Robolectric tests passing | **136/136** | 129 existing + 7 new full-library quality-gate tests |
| `compile_applet` (Debug APK) | **PASS** | `Build succeeded - the applet is compiled` |

---

## 7. External Dependencies & Remaining Blockers to Reach 100% `VERIFIED`

The following requirements **cannot be completed honestly inside an offline container** without verified external data/credentials and human editorial review:

1. **4,221–4,299 unique licensed dish photographs** (Unsplash / Pexels / Pixabay or studio photography) with dish-level verification and CDN hosting (HTTPS, non-watermarked).
2. **USDA FoodData Central / regional nutrition table API & culinary authorship** to replace the 4,195 procedurally corrupted extended Arabic recipes and 26 estimated world JSON recipes with authentic ingredients, gram weights, unique steps, and verified 8-field nutrition (`fiberG`, `sugarG`, `saturatedFatG`, `sodiumMg`).
3. **Expanding the 48 structured `GlobalRecipes*Catalog.kt` recipes** from 2 concise steps to 3+ detailed steps and populating verified `sugarG`, `saturatedFatG`, and `sodiumMg` values from USDA records.
4. **Firebase Admin credentials (`GOOGLE_APPLICATION_CREDENTIALS`)** to execute live Firestore backup/migration/rollback on `gen-lang-client-0571508182`.
5. **Release Keystore (`KEYSTORE_PATH`)** and **real Android device/emulator** for signed Release AAB generation and physical smoke testing.

---

## 8. Final Honesty & Production Status

- **Recipe Audit & Quarantine Infrastructure:** **COMPLETE** (100% of 4,299 active records audited, ledger persisted, quality gate enforced, corrupted JSON quarantined).
- **Full Library Publication Readiness (`VERIFIED`):** **NOT READY** (**0 / 4,299** meet full 8-field nutrition + unique dish photography + ≥3 unique steps simultaneously; **4,221** JSON records are quarantined pending genuine reconstruction).
