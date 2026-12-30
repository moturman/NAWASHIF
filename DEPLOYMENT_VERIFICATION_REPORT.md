# Nawashef 3.0 — Deployment Verification Report

**Date:** 2026-12-29  
**Firebase Project:** `gen-lang-client-0571508182`  
**Named Firestore DB:** `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf`  
**Recipe Database Scope:** **EXCLUDED & PRESERVED UNCHANGED** (no recipe assets or engines read/modified)

## 1. Completed in This Pass
- **Firebase App Check Android Client Integration (Item 5 — COMPLETE)**:
  - Added `app/src/main/java/com/example/data/firebase/BackendAppCheckInterceptor.kt` (`X-Firebase-AppCheck` header attached via `FirebaseAppCheck.getInstance().getAppCheckToken(false)` with 5s bounded wait).
  - Strictly origin-scoped to `BuildConfig.BACKEND_BASE_URL` (exact scheme + host + port match so tokens never leak to third-party hosts).
  - Wired into `OkHttpClient` inside both `NawashefRepository.kt` and `NawashefAdminRepository.kt`.
  - Added `app/src/test/java/com/example/BackendAppCheckInterceptorTest.kt` (3 tests covering matching origin, cross-origin/scheme/port block, and missing token/base URL fallback).
- **Cloud Functions Gen 2 & Hosting Config**: Verified `firebase.json` (`functions`, `hosting` rewrite `/api/** -> api`, named `firestore`, `storage.rules`) and `.firebaserc`.
- **Google Auth (`AuthHelper.kt`)**: Untouched; debug APK signing SHA-1 `e79a98973a58b9a454165e5430fc1380406b2003` verified registered in `app/google-services.json`.
- **Vercel Rollback (`backend/`)**: Preserved untouched (23/23 tests passing).

## 2. Fresh Verification Matrix (2026-12-29)
| Check | Result |
| --- | --- |
| Android Build & Tests (`./gradlew testDebugUnitTest assembleDebug`) | **PASS** — `25 suites, 171 tests, 0 failures, 0 errors, 0 skipped` |
| Firebase Cloud Functions Gen 2 (`functions/functions.test.mjs`) | **PASS** — `6/6` (`tsc --strict` 0 errors, 14 routes) |
| Vercel Rollback Backend (`backend/backend.test.mjs`) | **PASS** — `23/23` |
| Firestore Emulator Rules (`firestore.test.js` on v1.22.0) | **PASS** — `12/12` |
| Static Security & Play Policy Scan | **PASS** — `0 matches` |
| APK ZIP Integrity & Signature (`apksigner verify`) | **PASS** — V2 verified, `zip_testzip_bad: None`, `766` entries |
| Live Hosting Probe (`https://gen-lang-client-0571508182.web.app/api/health`) | **NOT DEPLOYED** — `HTTP 404` |

## 3. Verified Installable APK
- **Path:** `app/build/outputs/apk/debug/app-debug.apk`
- **Size:** `69M`
- **SHA-256:** `8535bc168cd765177e9af13f1e921cb8d3cbf767dd4957aea6fad6ab411c8e4d`
- **V2 Signer SHA-1:** `e79a98973a58b9a454165e5430fc1380406b2003` (matches `app/google-services.json`)

## 4. Remaining External Blockers (Cannot Run Without Owner Credentials / Device)
1. **Firebase CLI Login & Live Deploy (Items 1–3)**: `firebase login` / `FIREBASE_TOKEN` / `GOOGLE_APPLICATION_CREDENTIALS` are unset in this container (`gcloud` missing). Live deployment of Cloud Functions Gen 2, Hosting, and Storage rules is blocked until executed with owner auth (`firestore.rules` was deployed previously via `fax.DeployRules`).
2. **Google Cloud Secret Manager Values (Item 4)**: `ADMIN_BOOTSTRAP_SECRET`, `PAYTABS_PROFILE_ID`, `PAYTABS_SERVER_KEY`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`, `AI_GATEWAY_API_KEY`, optional `UPSTASH_REDIS_REST_TOKEN`, and `BACKEND_BASE_URL` are unset.
3. **Live Payment, Shifo Server Route & SUPER_ADMIN End-to-End Probes (Items 7–9)**: Blocked until live Cloud Functions deploy and real Secret Manager credentials are configured.
4. **Real Android Device Installation Testing (Item 10)**: No emulator or physical device attached (`emulator` missing, `adb devices` empty).
5. **Signed Release APK (Item 11)**: Release keystore (`my-upload-key.jks` / `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) is absent.
