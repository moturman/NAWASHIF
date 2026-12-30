# Nawashef — Phase 2: Recipe Verification & Publication Report

**Report Date:** 2026-12-25  
**Library Quality Gate Version:** `2026.12.25-qg1`  
**Phase 2 Asset Reconstruction Version:** `2026.12.25-p2`  
**USDA FDC Reference Table Version:** `2026.12.25-fdc1` (`scripts/usda_fdc_reference_table.json`)  
**Overall Publication Readiness:** **NOT 100% COMPLETE — STRICTLY GATED (5 / 4,299 VERIFIED)**

---

## 1. Executive Summary

Phase 2 upgraded real recipe content, ingredient-level USDA FoodData Central 8-field nutrition, 1-to-1 unique dish photography (5 flagship generated drawables), an in-app Admin Human Review Diff Workflow (42 queued review items, 0 fabricated approvals), and full 43-batch incremental processing across all **4,299 active unique recipes**.

Strict honesty and zero-fabrication rules were enforced at every layer:
- **Zero fabricated nutrition values, images, or human approvals.**
- **Zero generic image reuse** to inflate verified counts (`sharedDrawable = 4,293` remain blocked from `VERIFIED`).
- **Zero rejected recipes deleted** — all `REJECTED` records remain preserved and quarantined for audit/remediation.
- **Human approval cannot bypass `RecipeQualityGate`** — approving a recipe that still has `MISSING_IMAGE` / `SHARED_DRAWABLE_PLACEHOLDER` or other blockers records the reviewer decision while keeping publication status blocked.

---

## 2. Authoritative Inventory & Kotlin Quality Gate Counts

The numbers below come directly from the live Kotlin runtime audit (`RecipeQualityGate.evaluateLibrary(...)` executed in `RecipeQualityGateFullLibraryTest`, `version=2026.12.25-qg1`):

| Metric | Count | % of 4,299 Active |
| --- | ---: | ---: |
| Total Raw Records Discovered | **4,306** | — |
| Overlapping World JSON IDs Skipped (deduped) | **7** | — |
| **Total Active Unique Recipes Audited** | **4,299** | **100.00%** |
| **VERIFIED** (strictly published in `getPublishedRecipes`) | **5** | **0.12%** |
| **IMAGE_PENDING** (content + 8-field USDA ready, awaiting unique photo) | **26** | **0.60%** |
| **NEEDS_REVIEW** (incomplete content/quantities/steps/identity) | **4,182** | **97.28%** |
| **NUTRITION_PENDING** (content clean, missing 8-field nutrition only) | **0** | **0.00%** |
| **REJECTED** (preserved & quarantined, not deleted) | **86** | **2.00%** |
| **Sum Check** (`5 + 26 + 4,182 + 0 + 86`) | **4,299** | **100.00%** |
| Complete 8-field USDA Nutrition in App Code | **31** | **0.72%** |
| Unique Verified 1-to-1 Dish Images | **5** | **0.12%** |
| Macro-to-Calorie Mismatches (`macroMismatch`) | **0** | **0.00%** |
| Shared Placeholder Drawables (`sharedDrawable`) | **4,293** | **99.86%** |
| Identity Failures Flagged (`identityFailures`) | **326** | **7.58%** |
| Quarantined by Gate (`isQuarantinedSource \|\| REJECTED`) | **4,291** | **99.81%** |
| Unique Step Sequences (`uniqueStepSequences`) | **198** | — |

### Authoritative Breakdown by Source (Kotlin Runtime)

| Source | Total | Complete 8-Field USDA | VERIFIED | IMAGE_PENDING | NEEDS_REVIEW | REJECTED |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `NawashefDiscoveryCatalog.kt` (`disc_*`) | 30 | **5** | **5** | 0 | 3 | 22 |
| `GlobalRecipesCatalog.kt` (3 Kotlin files) | 48 | **0** | 0 | 0 | 0 | 48 |
| `nawashef_world_recipes_deduped.json` (`imp_*`) | 26 | **26** | 0 | **26** | 0 | 0 |
| `nawashef_extended_recipes_ar.json` (`NW-*`) | 4,195 | **0** | 0 | 0 | 4,179 | 16 |
| **Total** | **4,299** | **31** | **5** | **26** | **4,182** | **86** |

> **Why are 22 Discovery + 48 Global Kotlin recipes `REJECTED` in Kotlin `RecipeQualityGate`?**  
> Because `RecipeQualityGate` requires at least **3 detailed dish-specific cooking steps** (`steps.size >= 3`) plus full 8-field nutrition (`calories`, `protein`, `carbs`, `fat`, `fiber`, `sugar`, `saturatedFat`, `sodium`). The 48 `GlobalRecipes*Catalog.kt` recipes and 22 remaining `NawashefDiscoveryCatalog.kt` recipes currently have 2 steps and omit `sugarG`/`saturatedFatG`/`sodiumMg` in Kotlin code — they are strictly flagged and NOT artificially inflated to `VERIFIED`.

### Reconciliation with Offline Batch Processor (`scripts/phase2_summary.json`)

All 43 incremental 100-recipe batches completed and persisted (`scripts/phase2_batches/batch_001.json` through `batch_043.json`). Two classification differences exist between the offline Python triage script and the stricter live Kotlin `RecipeQualityGate`:

1. **Self-redundant procedural titles (209 extended Arabic records):** The Python script flagged **209** additional `nawashef_extended_recipes_ar.json` titles as `REJECTED` (e.g., `"شكشوكة بالزعتر مع زعتر"`, `"مناقيش بالزعتر مع زعتر"`, `"توست بالزعتر مع زعتر"`), producing `16 + 209 = 225` extended rejections in Python vs. `16` cyclic-corrupted Shakshouka rejections in Kotlin (where those 209 remain in `NEEDS_REVIEW`).
2. **Remaining 73 Kotlin catalog recipes (`25` Discovery + `48` Global):** Python counted them as `IMAGE_PENDING` based on existing core macros (`104` total), whereas Kotlin `RecipeQualityGate` strictly requires all 8 nutrition fields AND 3+ steps, so Kotlin counts **31** complete 8-field recipes (`5` Discovery + `26` reconstructed world JSON) and keeps the other 73 in `NEEDS_REVIEW` (3) / `REJECTED` (70).

---

## 3. Reconstructed Recipes & USDA 8-Field Nutrition

### A. 5 Flagship `VERIFIED` Recipes (`NawashefDiscoveryCatalog.kt`)
Each has gram-weighted Arabic/English ingredients, 3 authentic dish-specific cooking steps (Maqluba includes explicit invert/flip technique), complete 8-field USDA FoodData Central nutrition with FDC provenance IDs, and a unique 1-to-1 generated editorial dish photograph stored in `app/src/main/res/drawable/`:

| Recipe ID | Local Unique Drawable Asset | Size (bytes) | Per-Serving USDA Nutrition (kcal / P / C / F / Fib / Sug / Sat / Na) |
| --- | --- | ---: | --- |
| `disc_shakshuka_spinach` | `img_dish_shakshuka_1798200503724.jpg` | 1,104,740 | `439 / 27.2g / 23.9g / 26.9g / 7.3g / 12.9g / 8.7g / 772.8mg` |
| `disc_healthy_kabsa` | `img_dish_kabsa_1798200502172.jpg` | 1,145,309 | `616 / 54.8g / 57.5g / 17.6g / 4.8g / 4.9g / 2.9g / 432.9mg` |
| `disc_healthy_maqluba` | `img_dish_maqluba_1798200503607.jpg` | 877,925 | `619 / 54.8g / 54.0g / 20.3g / 7.1g / 6.1g / 3.3g / 456.0mg` |
| `disc_foul_mudammas` | `img_dish_foul_1798200503801.jpg` | 1,035,872 | `369 / 18.6g / 51.6g / 11.5g / 14.0g / 6.6g / 1.7g / 259.1mg` |
| `disc_arabic_lentil_soup` | `img_dish_lentil_soup_1798200533606.jpg` | 973,135 | `429 / 20.6g / 71.8g / 8.3g / 12.6g / 7.8g / 1.1g / 364.6mg` |

### B. 26 Reconstructed World JSON Recipes (`nawashef_world_recipes_deduped.json`)
- Backup preserved at `scripts/backups/nawashef_world_recipes_deduped.json.bak`.
- Original-vs-reconstructed diffs stored in `scripts/phase2_world_diffs.json`.
- **26 / 26** upgraded with exact gram-weighted Arabic/English ingredients, 3+ authentic dish-specific Arabic/English instructions, verified prep/cook times, and ingredient-level summed 8-field USDA FDC nutrition (`nutrition_per_serving`, `nutrition_total`, `nutrition_provenance`).
- **0 / 26** macro-to-calorie mismatches.
- **26 / 26** remain strictly `IMAGE_PENDING` and quarantined from `getUserDisplayableCatalog(...)` until unique licensed dish photos are added.

---

## 4. Image Completion & Migration Audit

Per live `RecipeImageSystemTest` output:
- `total=4299`
- `assignedExternal=0`
- `verified=5` (`0.12%`, 5 unique local editorial assets — 5/5 image-generation quota used for this build environment)
- `pending=4294` (`99.88%`)
- `failed=0`, `duplicates=0`, `missingUrl=4294`, `storageBytes=4225825`
- Generic image reuse is strictly blocked by `RecipeQualityGate`.

---

## 5. Human Review Workflow & Approval Statistics

- In-app queue asset: `app/src/main/assets/nawashef_review_queue.json`
- UI & Logic: `AdminRecipesTab.kt` → `AdminRecipeReviewDialog` (`AdminRecipeReviewSheet.kt`) backed by `RecipeReviewWorkflowEngine` (`RecipeReviewWorkflow.kt`)
- Queue composition: **42 real review items** (26 reconstructed world JSON diffs + 16 individually triaged cyclic-corrupted extended Arabic records)
- **Human approvals fabricated:** **0**
- **Human approvals recorded:** **0** (`42 / 42` currently `PENDING_REVIEW`)
- **Non-bypassable gate verified by unit test:** calling `applyHumanDecision(item, APPROVED, ...)` on an item with `MISSING_IMAGE` logs the reviewer sign-off while returning `gatePassedForVerification = false` and keeping status blocked from `VERIFIED`.

---

## 6. Batch Processing Verification

- Incremental 100-recipe processor: `scripts/phase2_batch_processor.py`
- Persisted batch files verified: **43 / 43** (`scripts/phase2_batches/batch_001.json` .. `batch_043.json`)
- Resumable tracker: `scripts/phase2_progress.json`
- Summary output: `scripts/phase2_summary.json`

---

## 7. Automated Tests & Build Verification

### Backend Tests (`npm --prefix backend test`)
- **Result:** **20 / 20 PASS** (`0` fail, `0` skipped, `461.46ms`)

### Android JVM + Robolectric Unit Tests (`./gradlew :app:testDebugUnitTest --console=plain`)
- **Result:** **19 suites, 137 / 137 PASS** (`0` fail, `0` error, `0` skipped)
  - `RecipeQualityGateFullLibraryTest`: **8 / 8 PASS** (includes full 4,299 audit, exactly 5 `VERIFIED` flagship recipes, 26 reconstructed `IMAGE_PENDING` world JSON recipes, 42-item review queue with 0 fabricated approvals, non-bypassable quality gate, identity validators, serving scaling, cache invalidation)
  - `RecipeImageSystemTest`: **5 / 5 PASS**
  - `NutritionProfileAndLibraryTest`: **7 / 7 PASS**
  - `NawashefUiRobolectricTest`: **42 / 42 PASS**
  - All other 15 suites: **75 / 75 PASS**

### Compilation & APK Artifact Verification
- `:app:compileReleaseKotlin --console=plain`: **PASS** (verified alongside debug compilation)
- `compile_applet`: **BUILD SUCCEEDED**
- **Debug APK Artifact:** `app/build/outputs/apk/debug/app-debug.apk`
  - Size: **57,770,658 bytes** (~56 MB)
  - SHA-256: `bba495ec0d025ed2dd729d18f51f449284414b9c87e61c1c174b9d977099ffef`
- **Signed Release APK / AAB:** **Not generated in this environment** — release signing keystore (`KEYSTORE_PATH`) is not provisioned in this container. Existing `signingConfigs` were left untouched.

---

## 8. Remaining Blockers Before 100% Publication Readiness

1. **4,294 unique licensed dish photos** (`99.88%` of library) — requires licensed food photography API/CDN hosting or staged editorial generation (this environment is capped at 5 generated assets per project).
2. **4,195 extended Arabic recipes (`nawashef_extended_recipes_ar.json`)** — procedurally generated dataset with 0 exact quantities, 0 USDA nutrition, 0 images, copy-paste step templates, **16** cyclic-corrupted Shakshouka records, and **209** self-redundant titles. Requires culinary deduplication/authoring and ingredient-level USDA nutrition calculation (currently safely quarantined).
3. **73 remaining Kotlin catalog recipes** (`25` in `NawashefDiscoveryCatalog.kt` + `48` in `GlobalRecipes*Catalog.kt`) — require adding 3rd dish-specific steps (for the 70 with 2 steps), `sugarG`/`saturatedFatG`/`sodiumMg` USDA values, and unique dish images.
4. **Human culinary sign-off** — 42 queued items in `AdminRecipeReviewDialog` await real review by `mohammad1212445@nawachif.com` (0 approvals recorded so far).
5. **External deployment & release signing** — Firebase Admin credentials for running `scripts/firestore_recipe_migration.mjs` against live Firestore, release keystore for signed Release APK/AAB, and physical Android device smoke testing.
