# NAWASHEF / NAWACHIF RC1 — RELEASE CANDIDATE STABILIZATION REPORT

**Release Candidate:** `RC1 (Controlled Beta Candidate — Debug-Signed)`  
**Report Date:** 2026-12-24  
**App Identity:** `Nawashef` (`namespace = "com.example"`, `applicationId = "com.aistudio.nawashef.krmxvp"`, `versionCode = 1`, `versionName = "1.0"`)  
**Firebase Project:** `gen-lang-client-0571508182` | **Firestore DB:** `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf`  
**Final Determination:** **`RC1 READY FOR CONTROLLED BETA — NOT PRODUCTION-READY`**

> Existing features, architecture, UI, and all **4,299 unique recipes** were preserved without redesign or unnecessary dependencies. Only two verified defects in `NawashefSoundManager.kt` (missing mute/ringer-mode checks and missing duplicate/overlap playback guard) were fixed, with 3 dedicated regression tests added (`146/146` total automated tests now pass).

---

## 1. Start-Screen Sound Replacement & Audio Defects Fixed (Tasks #1 & #2)
- **Audio asset verified:** `app/src/main/res/raw/start_slide_whoosh.wav` — **135.0 ms**, mono, **24,000 Hz**, 16-bit linear PCM, peak headroom verified (`> 1000` audible, `< 30000` no clipping) — replacing the prior 190ms whoosh sound across onboarding/start slide transitions (`NawashefStartSlides.kt:162` calls `NawashefSoundManager.playSlideTransition(context)` only when `safeIndex != lastPlayedSlide`).
- **Two real defects discovered & fixed in `NawashefSoundManager.kt`:**
  1. **Mute / Silent / Vibrate enforcement:** Previously `playRaw()` played unconditionally even when the device was on Silent, Vibrate, or stream volume `0`. It now checks `AudioManager.ringerMode == RINGER_MODE_NORMAL` and stream volume `> 0` (`STREAM_SYSTEM` for UI/slide sounds, `STREAM_NOTIFICATION` for alerts) before allocating a `MediaPlayer`.
  2. **Duplicate & overlapping playback guard:** Previously rapid taps/swipes allocated multiple simultaneous `MediaPlayer` instances. Added a synchronized `180ms` debounce guard (`DUPLICATE_GUARD_MS`) using `SystemClock.elapsedRealtime()` and single-flight stop/release of any previously active `MediaPlayer` before starting the next sound.
- **Regression coverage:** Added `app/src/test/java/com/example/NawashefSoundManagerTest.kt` (`3/3 PASS`) verifying WAV format/duration/headroom, mute detection, and duplicate suppression.

---

## 2. Automated Test Suite Results (Task #3 — **146 / 146 PASS**)

| Suite | Command | Result | Duration |
| --- | --- | --- | ---: |
| **Backend (Node)** | `node --experimental-strip-types --test backend/backend.test.mjs` | **`20 / 20 PASS`**, 0 fail | `500.9ms` |
| **Firestore Rules (Emulator)** | `firebase emulators:exec --only firestore --project demo-no-project "node --test --test-reporter=spec firestore.test.js"` | **`12 / 12 PASS`**, 0 fail | `14.96s` |
| **Android JVM & Robolectric** | `./gradlew :app:testDebugUnitTest --console=plain` | **`114 / 114 PASS`**, 0 fail, 0 err, 0 skip | `56s` |
| **Grand Total** | — | **`146 / 146 PASS` (100%)** | — |

**Exact Android XML Breakdown (`app/build/test-results/testDebugUnitTest/TEST-*.xml`):**
- `ExampleRobolectricTest`: `1/1`
- `ExampleUnitTest`: `1/1`
- `FinalLaunchReadinessTest`: `5/5`
- `GlobalRecipeExpansionTest`: `6/6`
- `NawashefFoodCatalogTest`: `4/4`
- `NawashefHelpersTest`: `14/14`
- `NawashefRedesignFlowRobolectricTest`: `5/5`
- `NawashefRedesignVerificationTest`: `4/4`
- `NawashefSoundManagerTest` *(new)*: `3/3`
- `NawashefUiRobolectricTest`: `42/42`
- `NutritionCalculatorTest`: `7/7`
- `NutritionProfileAndLibraryTest`: `7/7`
- `RecipeImageSystemTest`: `5/5`
- `ScannerAndAdminRemediationTest`: `3/3`
- `ShifoAndDaylightThemeTest`: `7/7`

---

## 3. RC1 Build Artifacts & Checksums (Tasks #4 & #8)
Built cleanly via `./gradlew :app:assembleDebug :app:bundleDebug --console=plain` (**`BUILD SUCCESSFUL in 12s`**).

| Artifact | Path | Size (bytes) | SHA-256 | Signing |
| --- | --- | ---: | --- | --- |
| **RC1 Debug APK** | `app/build/outputs/apk/debug/app-debug.apk` | `50,663,954` | `037bdfcabad33af634f8bd07e62de421040e1e278bf5b0be16ae4d5b86d3b270` | `debug.keystore` (internal beta/testing only) |
| **RC1 Debug AAB** | `app/build/outputs/bundle/debug/app-debug.aab` | `46,098,392` | `1e4caac33db4d0bb4ca64a428a604c2127af71d53f42a2a3971b0469b8b9f8e8` | `debug.keystore` (do NOT upload to Play Production) |
| **Release-Signed AAB** | `app/build/outputs/bundle/release/` | **NOT BUILT** | — | External blocker: `my-upload-key.jks`, `STORE_PASSWORD`, `KEY_PASSWORD` unavailable |

---

## 4. Recipe Library Integrity (Task #5 — 4,299 Unique Preserved)
- **Built-in curated catalog:** `78` unique recipes with verified macros/calories and studio artwork.
- **World deduped (`nawashef_world_recipes_deduped.json`):** `26` non-overlapping (`33` raw, `7` overlapping built-in IDs skipped).
- **Extended Arabic (`nawashef_extended_recipes_ar.json`):** `4,195` unique IDs & titles, `0` empty ingredients, `0` empty steps, `0` external image URLs (`PENDING_VERIFICATION`), `0` fabricated calories (`"قيمة غير محددة"` / `"Nutrition N/A"`).
- **Total unified:** **`4,299` unique recipes**, loaded asynchronously on `Dispatchers.IO` with pagination (`+40` Load More), full-pool search (`GlobalSmartSearchSheet`), and details/cooking views intact.

---

## 5. Permissions & Backend Security Review (Task #6)
- **`AndroidManifest.xml` (Play-policy compliant, least-privilege):**
  - Install-time: `INTERNET`, `com.android.vending.BILLING`, `RECEIVE_BOOT_COMPLETED`.
  - Runtime dangerous: `CAMERA` (`camera.any` `required="false"`), `POST_NOTIFICATIONS`, `RECORD_AUDIO`.
  - Health Connect: `READ_STEPS`, `READ_ACTIVE_CALORIES_BURNED`, `READ_TOTAL_CALORIES_BURNED`, `READ_EXERCISE`.
  - Prohibited broad media/storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`): **NONE**.
  - Hardening flags: `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`.
  - Internal components (`NawashefReminderJobService`, `NawashefReminderReceiver`, `FileProvider`): all `android:exported="false"`.
- **Backend security:**
  - All 11 Vercel endpoints include strict security headers (`HSTS`, `CSP`, `nosniff`, `Referrer-Policy`, `Permissions-Policy`, `no-store`) and exact-match CORS allowlist (`ALLOWED_CORS_ORIGINS`, never `*` or `null`).
  - `backend/api/shifo.ts` enforces fail-closed server-side `users/{uid}.allowHealthDataInAi === true` consent via strict culinary allowlist in `backend/api/_security.ts`.
  - `backend/api/play/verify.ts` blocks cross-account purchase token replay (`409 TOKEN_ALREADY_CLAIMED`).
  - Client HTTP responses sanitize internal errors (`sanitizePublicError`).

---

## 6. Firebase Configuration & Deployment Status (Task #7)
- **Consistent project/DB IDs:** `gen-lang-client-0571508182` / `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf` across `google-services.json`, `firebase_applet_config.xml`, `firebase.json`, and `backend/.env.example`.
- **Firestore rules:** Deployed live previously via `deploy_firebase` (`Firestore rules deploy completed`) and re-verified **`12/12 PASS`** against the emulator in this RC1 run.
- **Storage rules (`storage.rules`):** Zero-trust deny-all, now configured in `firebase.json` (`"storage": { "rules": "storage.rules" }`); **live CLI deployment still pending**.
- **Public API key hygiene:** Standard Android client key in `app/google-services.json` must be restricted in Google Cloud Console by package (`com.aistudio.nawashef.krmxvp`) and release SHA fingerprints.

---

## 7. Known Limitations & Outstanding External Dependencies
See companion guides (`EXTERNAL_DEPENDENCIES_CHECKLIST.md`, `FINAL_DEPLOYMENT_RUNBOOK.md`, `ANDROID_RELEASE_SIGNING_GUIDE.md`, `REAL_DEVICE_SMOKE_TEST.md`):
1. **Production Release Signing:** `my-upload-key.jks`, `STORE_PASSWORD`, and `KEY_PASSWORD` required to produce a Play-ready Release AAB.
2. **Vercel Backend Live Deployment:** Requires Vercel token/login, `npm install && npm audit` (`package-lock.json`), live PayTabs/Play/Firebase Admin/AI/CORS env vars, and setting `BACKEND_BASE_URL` for Release builds.
3. **Firebase Storage Rules Live Deploy:** Run `firebase deploy --only storage` after owner CLI login.
4. **Git History Secret Scan:** `.git` directory is unavailable here; run `gitleaks detect` on the full source repository history.
5. **Extended Recipe Photos & Nutrition:** All **4,195** extended recipes honestly remain `PENDING_VERIFICATION` / `"قيمة غير محددة"` until licensed provider keys (`UNSPLASH`/`PEXELS`/`PIXABAY` + `USDA`/`EDAMAM`/`SPOONACULAR`) are configured (zero fabricated values).
6. **Physical-Device E2E Smoke Testing:** Execute the 25 checks in `REAL_DEVICE_SMOKE_TEST.md` on real Android hardware with the signed internal-testing AAB.
7. **Non-blocking warnings:** Firestore emulator logs a 1000-expression warning on negative `communityPosts` `update` tests (safely fails closed); minor Kotlin deprecation/unchecked-cast warnings remain unchanged.

---

**Final RC1 Status:** **`RC1 READY FOR CONTROLLED BETA — NOT PRODUCTION-READY`**
