# Nawashef 3.0 — Final Project Closure Report

**Generated:** 2026-12-29  
**Application ID:** `com.aistudio.nawashef.krmxvp` (namespace `com.example`)  
**App Name:** `Nawashef` (`metadata.json` & `res/values/strings.xml` synced; `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` preserved)  
**Target / Min / Compile SDK:** `targetSdk 36` · `minSdk 24` · `compileSdk 36.1`  
**Firestore Named Database:** `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf`  
**Verified Primary Owner (`SUPER_ADMIN`):** `mohammad1212445@gmail.com` (aligned across Android, Backend, Rules, and Tests; **live `firestore.rules` deployed**)  
**Google Sign-In (`AuthHelper.kt`):** Preserved unmodified per directive.

---

## Executive Readiness Summary

| Phase | Domain | Status | Evidence / Key Finding |
| :--- | :--- | :--- | :--- |
| **Phase 1** | Meal Logging & Firestore Integration | **PASS (Verified on Emulator)** | Real-time `snapshots()` listener, deterministic `meal_...` idempotency, local-timezone `dateKey` normalization anchored at noon to avoid DST drift, strict owner-only rules. Expanded `firestore.test.js` covers all 4 meal types, multi-ingredient lists, updates, deletes, invalid inputs, and cross-user denial (**12/12 pass** on Firestore Emulator v1.22.0). |
| **Phase 2** | Recipe Database Completion | **AUDITED — NOT ALL VERIFIED** | Zero records deleted or fabricated. **26/33** world JSON records are `VERIFIED` with USDA FDC provenance and unique local drawables; **7/33** overlap built-in Kotlin catalogs. All **4,195** extended Arabic records remain truthfully `NEEDS_REVIEW` (**4,179**) or `REJECTED` (**16**) with **0** nutrition records and **0** assigned images. **98** Kotlin built-in catalog entries have **0** broken drawable refs. |
| **Phase 3** | Backend & Vercel Production | **CODE VERIFIED · DEPLOY EXTERNALLY BLOCKED** | All 13 routes in `backend/vercel.json` match Android client callers 1:1. Fixed 2 real backend bugs in `account/delete.ts` and `admin/actions.ts`. `backend.test.mjs` passes **22/22**. Live deployment & HTTP probes are **blocked** in this container (`vercel` CLI absent, `.env` absent, `BACKEND_BASE_URL` unset). |
| **Phase 4** | PayTabs & Google Play Billing | **CODE VERIFIED · LIVE GATEWAY EXTERNALLY BLOCKED** | PayTabs HMAC-SHA256 raw-body verification, server `/payment/query` re-verification, atomic transaction idempotency, and refund approval execution verified by unit tests. Google Play SubscriptionsV2 server verification (`play/verify.ts`) prevents token replay (`TOKEN_ALREADY_CLAIMED` 409); client calls `acknowledgePurchase`. **Gap noted:** no `/api/play/rtdn` webhook route for asynchronous Play renewals/revocations. Live gateway calls blocked (credentials unset). |
| **Phase 5** | Firebase Security & Data Integrity | **PASS & DEPLOYED** | Owner email aligned to `mohammad1212445@gmail.com` across all 7 code/test files (**0** leftover `nawachif.com` matches). `firestore.test.js` passes **12/12** on real Firestore Emulator (`127.0.0.1:8085`). **Live `firestore.rules` deployed** via `fax.DeployRules` (`succeeded`). `storage.rules` enforces client deny-all. `NawashefGlobalCatalogRepository.kt` fixed to use `R.string.firestore_database_id`. Static scans clean. |
| **Phase 6** | Device Testing & App Quality | **EXTERNALLY BLOCKED** | No Android Emulator, ADB, or physical device exists in this container. All UI/ViewModel journeys were verified via JVM Robolectric tests (**164/164 pass**). Physical-device smoke testing remains mandatory before public rollout. |
| **Phase 7** | Release Engineering | **DEBUG VERIFIED · SIGNED RELEASE BLOCKED** | `app-debug.apk` built (**69M**, SHA-256 below). Release Kotlin compilation (`:app:compileReleaseKotlin`) succeeded. R8/ProGuard rules, `usesCleartextTraffic="false"`, `allowBackup="false"`, and manifest permissions verified. Signed release APK/AAB (`assembleRelease` / `bundleRelease`) are **blocked** because `my-upload-key.jks`, `STORE_PASSWORD`, and `KEY_PASSWORD` are not present. |
| **Phase 8** | Final Automated Audit | **PASS** | `compile_applet` succeeded · `:app:compileReleaseKotlin` succeeded · JUnit/Robolectric **23 suites, 164/164 pass** · `backend.test.mjs` **22/22 pass** · `firestore.test.js` **12/12 pass** · live `firestore.rules` deployed. |

---

## Defects Fixed in This Audit

1. **Named Firestore Database Bug (`NawashefGlobalCatalogRepository.kt` & `NawashefApp.kt`)**
   - `NawashefGlobalCatalogRepository` used parameterless `Firebase.firestore` (targeting the unprovisioned `(default)` database instead of `R.string.firestore_database_id`).
   - Updated it to accept `Context` and lazily resolve `FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))`; updated `NawashefApp.kt` to pass `app`.
   - Re-verified `grep` across `app/src/main`: **0** remaining parameterless Firestore instances.
2. **Orphaned Data on Server Account Deletion (`backend/api/account/delete.ts`)**
   - Changed `db.collection('usernames').where('uid', '==', uid)` → `.where('userId', '==', uid)` to match `firestore.rules` and `NawashefRepository.kt`.
   - Replaced invalid top-level `db.collection('reposts')` query with subcollection deletion (`postDoc.ref.collection('reposts')`) plus `db.collectionGroup('reposts').where('userId', '==', uid)` with transactional `repostsCount` decrement.
3. **Admin User Detail Report Count Query (`backend/api/admin/actions.ts`)**
   - Changed `db.collection('reports').where('targetOwnerId', '==', targetUid)` (nonexistent field) → `.where('targetType', '==', 'USER').where('targetId', '==', targetUid)` to match `firestore.rules` and `NawashefRepository.kt`.
4. **Expanded Firestore Emulator Meal-Logging Integration Tests (`firestore.test.js`)**
   - Added real emulator tests covering `BREAKFAST`, `LUNCH`, `DINNER`, and `SNACK` creation, multi-ingredient lists, Kotlin-aligned `updateMeal` payloads (`notes`, `fiberG`, immutable `userId`/`createdAt`), `deleteMeal`, invalid `mealType`/`dateKey` rejection, and cross-user update/delete denial.

---

## Phase 1: Meal Logging & Firestore Integration Report

- **Pipeline Verified:** `NawashefRepository.kt`
  - `observeMeals(uid)` uses real-time `.snapshots()` with `DocumentSnapshot.ServerTimestampBehavior.ESTIMATE`, deduplicates by `id` (fallback composite key), and sorts deterministically by `dateKey` desc → `createdAt` desc → `id` desc.
  - `addMealReturningId(entry)` enforces `requireUserId()`, normalizes `dateKey` via `NawashefHelpers.normalizeDateKey()`, sanitizes macros (`proteinG`, `carbsG`, `fatG`, `fiberG`), supports deterministic SHA-256 `meal_...` IDs (`mealIdForClientRequest`) for idempotent retries, and updates vs creates cleanly.
  - `updateMeal(entry)` matches `firestore.rules:507` `affectedKeys().hasOnly(...)` exactly (`dateKey`, `mealType`, `title`, `servingSize`, `calories`, `proteinG`, `carbsG`, `fatG`, `fiberG`, `notes`, `updatedAt`).
  - `deleteMeal(mealId)` enforces owner UID and valid document ID regex.
  - **Timezone safety:** `NawashefHelpers.todayDateKey()` uses `TimeZone.getDefault()` and `dateKeyRangeEndingAt` anchors calendars at `12:00` local noon to prevent DST boundary shifts.
- **Emulator Test Result:** `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" NODE_PATH="/usr/local/lib/node_modules" node --test firestore.test.js` → **12/12 pass, 0 fail**.

---

## Phase 2: Recipe Database Validation Report

*Measured directly from `app/src/main/assets/*.json` and Kotlin catalog files on 2026-12-29. No nutrition values were invented and no unverified records were promoted.*

| Dataset | Total Records | Duplicate IDs / Titles | Status Breakdown | Images | Nutrition | Ingredients / Exact Qty | Steps & Times |
| :--- | :---: | :---: | :--- | :--- | :--- | :--- | :--- |
| `nawashef_extended_recipes_ar.json` | **4,195** (`breakfast: 700`, `lunch: 700`, `dinner: 696`, `appetizer: 699`, `dessert: 700`, `drink: 700`) | 0 / 0 | `NEEDS_REVIEW`: **4,179**<br>`REJECTED`: **16** | **4,195 missing** (`img` empty; `ista=PENDING_VERIFICATION`) | **4,195 missing** | 0 empty lists; **4,195 missing exact qty/units** (`iq` holds image search queries) | All have steps & times, but **4,195** flagged with `GENERIC_REPEATED_FIRST_STEP` & repeated templates |
| `nawashef_world_recipes_deduped.json` | **33** (`غداء: 18`, `مقبلات: 5`, `فطور: 3`, `شوربة: 3`, `عشاء: 2`, `تحلية: 1`, `وجبة خفيفة: 1`) | 0 / 0 (**7 overlap built-in catalogs**) | `VERIFIED`: **26**<br>`UNSET` (overlapping): **7** | **26 verified** unique local drawables (0 broken refs); **7 empty** (overlapping) | **26** with `nutrition_per_serving` + USDA FDC provenance; **33** with `nutrition_per_serving_estimate` | 0 empty; **7 missing exact qty** (overlapping) | 0 missing steps, 0 missing prep/cook, 0 missing servings |
| Kotlin Built-in Catalogs (6 files) | **98** `id` entries (`Discovery: 30`, `Arab: 14`, `AsiaEurope: 20`, `AmericasAfrica: 14`, `Expansion2026: 12`, `Expansion2026Part2: 8`) | — | See `scripts/phase3_summary.json` | **0 broken `R.drawable.*` refs** (79 total drawable stems in `res/`) | Present on catalog items (per `phase3_summary.json`, 104 complete 8-field USDA across prior pool) | — | — |
| `nawashef_review_queue.json` | **83** queued items | — | `human_approvals_fabricated`: **0** | Pending human review | Pending human review | — | — |

**Honest Summary:** Only the **26** unique world JSON records (plus verified built-in Kotlin recipes tracked in `phase3_summary.json`) have verified USDA nutrition and unique imagery. The **4,195** extended Arabic recipes require genuine editorial ingredient quantities, unique step instructions, USDA nutrition computation, and unique recipe photography before being marked verified.

---

## Phase 3 & 4: Backend, Vercel, PayTabs & Google Play Billing Report

- **Route Coverage (`backend/vercel.json`, 13 routes):** `/api/paytabs/create`, `/api/paytabs/callback`, `/api/paytabs/verify`, `/api/play/verify`, `/api/upload`, `/api/shifo`, `/api/scanner/quota`, `/api/admin/set-claim`, `/api/admin/overview`, `/api/admin/actions`, `/api/admin/promos`, `/api/promo/redeem`, `/api/account/delete`. All routes align with Android callers in `NawashefRepository.kt` and `NawashefAdminRepository.kt`.
- **Security Controls Verified:**
  - Strict CORS allowlist (`resolveAllowedCorsOrigin`, wildcard `*` rejected).
  - Security headers (`nosniff`, `DENY`, `HSTS`, `CSP`, `no-referrer`, `no-store`).
  - Distributed rate limiting (Upstash Redis with Firestore transaction fallback).
  - Image upload sanitizer (`_imageSanitizer.ts`): magic-byte validation, dimension/pixel limits, PNG re-encode, JPEG/WebP EXIF/XMP/ICC stripping, 4MB cap.
  - Shifo AI gateway (`shifo.ts`): fail-closed server-side `allowHealthDataInAi` consent check.
  - PayTabs (`_paytabs.ts`, `create.ts`, `callback.ts`, `verify.ts`): timing-safe HMAC-SHA256 over raw body (`bodyParser: false`), direct server `/payment/query` validation (tran_ref, cart_id, status `A`, currency `JOD`, exact amount), transactional idempotency, gateway-verified refund execution before marking `REFUNDED`.
  - Google Play (`_googlePlay.ts`, `play/verify.ts`): SubscriptionsV2 server verification via service account OAuth JWT, SHA-256 hashed token doc ID preventing replay/cross-user claims (`TOKEN_ALREADY_CLAIMED` 409). Client calls `acknowledgePurchase` in `NawashefBillingManager.kt`.
- **Backend Automated Test Result:** `node --test backend/backend.test.mjs` → **22/22 pass, 0 fail**.
- **Known Gaps & External Blockers:**
  - `BACKEND_BASE_URL` is unset (no `.env` file in workspace); `vercel` CLI and `VERCEL_TOKEN` are unavailable here, so live deployment and live HTTP endpoint probes could not run.
  - `PAYTABS_PROFILE_ID`, `PAYTABS_SERVER_KEY`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`, and `FIREBASE_SERVICE_ACCOUNT_JSON` are unset in this container.
  - No `/api/play/rtdn` endpoint exists yet for asynchronous Google Play Real-Time Developer Notifications (renewals/revocations/refunds); renewals currently rely on client re-verification.

---

## Phase 5: Firebase Security Audit Report

- **Live Emulator Verification:** `12/12` test suites passed on Cloud Firestore Emulator `v1.22.0` (`127.0.0.1:8085`).
- **Storage Rules (`storage.rules`):** Client reads/writes denied globally; uploads flow strictly through `/api/upload` (Admin SDK).
- **Static Hygiene Scans (`app/src/main` & `backend/api`):**
  - `signInAnonymously` / `signInWithEmailAndPassword`: **0 matches**
  - `GEMINI_API_KEY` / `BuildConfig.GEMINI`: **0 matches** (uses `Firebase.ai`)
  - Broad media/storage permissions (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`): **0 matches**
  - Hardcoded private keys / `AIza...` / `sk-...`: **0 matches**
  - Parameterless `Firebase.firestore` / `FirebaseFirestore.getInstance()`: **0 matches**
- **Completed Updates & Advisory Notes:**
  1. **Primary Owner Email Aligned & Deployed (`mohammad1212445@gmail.com`):** Updated `AdminModels.kt`, `AdminRecipesTab.kt`, `RecipeQualityGateFullLibraryTest.kt`, `backend/api/_adminRbac.ts`, `backend/backend.test.mjs`, `firestore.rules`, and `firestore.test.js` from `mohammad1212445@nawachif.com` to `mohammad1212445@gmail.com` (**0** leftover code references). Re-verified `12/12` on the emulator, `22/22` in backend tests, `164/164` in Android tests, and **deployed `firestore.rules` to production (`fax.DeployRules` succeeded)**.
  2. **Firestore CEL Expression Limit Notice:** During rejected `communityPosts` `allow update` tests, the emulator logged `maximum of 1000 expressions to evaluate has been reached` (fails closed / denies safely). Consider simplifying nested `get()`/`existsAfter()` expressions in `firestore.rules:640` during future maintenance.
- **Production Rules Deployment Status:** **DEPLOYED** via `rpc_action("fax", "DeployRules")` on 2026-12-29. (`storage.rules` remains deny-all for clients; confirm deployment in Firebase Console if Storage is enabled.)

---

## Phase 7 & 8: Release Engineering, Checksums & Deliverables Status

| Deliverable | Status | Details / Checksum |
| :--- | :--- | :--- |
| 1. Updated Nawashef 3.0 Source Code | **COMPLETE** | Includes fixes in `NawashefGlobalCatalogRepository.kt`, `NawashefApp.kt`, `backend/api/account/delete.ts`, `backend/api/admin/actions.ts`, and `firestore.test.js`. |
| 2. Signed Production APK | **EXTERNALLY BLOCKED** | Requires `my-upload-key.jks`, `STORE_PASSWORD`, and `KEY_PASSWORD`. |
| 3. Production AAB | **EXTERNALLY BLOCKED** | Requires `my-upload-key.jks`, `STORE_PASSWORD`, and `KEY_PASSWORD`. |
| 4. Debug Verification APK | **BUILT & VERIFIED** | `app/build/outputs/apk/debug/app-debug.apk` (**69 MB**) |
| 5. SHA-256 Checksums | **RECORDED (Debug APK)** | `5ddb89a69d440fefde4c619d77e1726f97d5c4a23e6c89001cc2a3948a46643b  app/build/outputs/apk/debug/app-debug.apk` |
| 6. Complete Test Reports | **COMPLETE** | Android JUnit/Robolectric: **23 suites, 164/164 pass** · Backend: **22/22 pass** · Firestore Emulator: **12/12 pass** |
| 7. Firebase Security Audit | **COMPLETE & DEPLOYED** | Owner email aligned to `mohammad1212445@gmail.com` and `firestore.rules` deployed live. |
| 8. Recipe DB Validation Report | **COMPLETE** | Included in Phase 2 above (all 4,195 unverified recipes remain safely quarantined). |
| 9. Backend Deployment Report | **COMPLETE** | Included in Phase 3 above (external Vercel deployment required). |
| 10. Payment Verification Report | **COMPLETE** | Included in Phase 4 above (external live credentials required). |

---

## Remaining External Prerequisites Outside This Environment

1. **Release Signing Keystore:** Supply `my-upload-key.jks` + `STORE_PASSWORD` + `KEY_PASSWORD` (and add the release SHA-1/SHA-256 to Firebase Console for Google Sign-In & App Check) to build signed APK/AAB.
2. **Vercel Backend Deployment & Live Billing Credentials:** Deploy `/backend` to Vercel with env vars from `backend/.env.example` (including `PAYTABS_PROFILE_ID`, `PAYTABS_SERVER_KEY`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`, `FIREBASE_SERVICE_ACCOUNT_JSON`, and `ADMIN_BOOTSTRAP_SECRET`), verify live endpoints over HTTPS, and set `BACKEND_BASE_URL` in AI Studio Secrets / `.env` / GitHub CI.
3. **Recipe Library Editorial Enrichment:** The 4,195 extended Arabic recipes are safely quarantined from end users; real human review of the 83 queued items plus verified nutrition, exact quantities, unique steps, and unique photos are required before promoting their status.
4. **Physical-Device Smoke Testing:** Test Google Sign-In, meal logging/offline sync, camera/barcode scanner, Shifo voice AI, PayTabs/Google Play purchase & restore, and account deletion on real Android devices before promoting to Google Play production.
