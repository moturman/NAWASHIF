# Nawashef 3.0 — Complete Vercel to Firebase Migration & Production Readiness Report

**Date:** 2026-12-29  
**Firebase Project ID:** `gen-lang-client-0571508182` (Project Number `246759728677`)  
**Firestore Database ID (Named):** `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf`  
**Firebase Storage Bucket:** `gen-lang-client-0571508182.firebasestorage.app`  
**Verified `SUPER_ADMIN` Owner:** `mohammad1212445@gmail.com`  
**Android Package / `applicationId`:** `com.aistudio.nawashef.krmxvp` (`namespace = "com.example"`)  
**Release Decision:** **NOT READY FOR PUBLIC LAUNCH** (Code migration, tests, and debug APK build succeeded; live Firebase deployment, Secret Manager values, live PayTabs/Play billing tests, editorial enrichment of 4,195 quarantined recipes, physical-device testing, and release signing keystore require owner credentials/environment.)

---

## 1. Phase 1 — Complete Project Audit & Endpoint Migration Map

All 13 Vercel endpoints in `backend/vercel.json` were audited alongside all Android callers (`NawashefRepository.kt`, `NawashefAdminRepository.kt`) and migrated 1:1 into **Firebase Cloud Functions Gen 2 (`functions/`)** with **zero `@vercel/node` dependencies**, plus a new `/api/health` readiness endpoint. `backend/` is intentionally preserved untouched as a rollback option until live parity is verified.

| Endpoint | Methods | Android Caller | Firebase Function Route (`api`) | Auth / Guard |
| --- | --- | --- | --- | --- |
| `/api/health` | `GET` | Ops probe | `functions/src/api/health.ts` | Public (returns booleans only, zero secrets) |
| `/api/paytabs/create` | `POST` | `NawashefRepository.kt` | `functions/src/api/paytabs/create.ts` | Bearer ID token + rate limit + App Check hook |
| `/api/paytabs/callback` | `POST` | PayTabs Server Webhook | `functions/src/api/paytabs/callback.ts` | Raw-body HMAC-SHA256 (`req.rawBody`) + PayTabs `/payment/query` re-verification |
| `/api/paytabs/verify` | `POST` | `NawashefRepository.kt` | `functions/src/api/paytabs/verify.ts` | Bearer ID token + owner check + terminal-state & auditLogs parity |
| `/api/play/verify` | `POST` | `NawashefRepository.kt` | `functions/src/api/play/verify.ts` | Bearer ID token + Google Play SubscriptionsV2 + `gplay_<sha256>` replay guard |
| `/api/upload` | `POST` | `NawashefRepository.kt` | `functions/src/api/upload.ts` | Bearer ID token + magic bytes + EXIF stripping + Admin Storage upload |
| `/api/shifo` | `POST` | Backend AI route | `functions/src/api/shifo.ts` | Bearer ID token + fail-closed `allowHealthDataInAi` consent + country dialect |
| `/api/scanner/quota` | `GET`/`POST` | `NawashefRepository.kt` | `functions/src/api/scanner/quota.ts` | Bearer ID token + transactional 24h free quota & `scanToken` refund |
| `/api/admin/set-claim` | `POST` | `NawashefAdminRepository.kt` | `functions/src/api/admin/set-claim.ts` | Verified `SUPER_ADMIN`/`ADMIN` or locked one-time owner bootstrap secret |
| `/api/admin/overview` | `GET` | `NawashefAdminRepository.kt` | `functions/src/api/admin/overview.ts` | Admin Center Custom Claim RBAC |
| `/api/admin/actions` | `POST` | `NawashefAdminRepository.kt` | `functions/src/api/admin/actions.ts` | Admin Center RBAC + gateway-verified refund execution |
| `/api/admin/promos` | `GET`/`POST`/`PATCH` | `NawashefAdminRepository.kt` | `functions/src/api/admin/promos.ts` | Admin Center RBAC |
| `/api/promo/redeem` | `POST` | `NawashefRepository.kt` | `functions/src/api/promo/redeem.ts` | Bearer ID token + transactional promo lock |
| `/api/account/delete` | `POST` | `NawashefRepository.kt` | `functions/src/api/account/delete.ts` | Bearer ID token + full user cleanup (usernames `userId`, reposts subcollection/`collectionGroup`, Storage) |

---

## 2. Phases 2–5 — Firebase Cloud Functions Gen 2, Security, Secrets & Feature Parity

### Implemented & Preserved
- **Cloud Functions Gen 2 (`functions/`)**:
  - `functions/package.json` (Node 22, `firebase-admin@^13`, `firebase-functions@^6`, TypeScript `5.7`, zero `@vercel/node`).
  - `functions/src/api/_types.ts` (runtime-agnostic `ApiRequest`/`ApiResponse`/`ApiHandler`).
  - `functions/src/api/_firebaseAdmin.ts` uses **Application Default Credentials (ADC)** natively on Cloud Functions Gen 2, explicitly binds named Firestore DB `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf` via `getFirestore(app, dbId)`, and verifies `X-Firebase-AppCheck` tokens via `adm.appCheck().verifyToken(...)` (fail-closed `401` when `ENFORCE_APP_CHECK=true`).
  - `functions/src/api/_paytabs.ts` prioritizes `req.rawBody` so Cloud Functions Gen 2 verifies exact raw request bytes for PayTabs HMAC-SHA256 signatures.
  - `functions/src/index.ts` exports single Gen 2 HTTPS function `api` (`us-central1`, `512MiB`, `60s`, `maxInstances: 20`, `cors: false` with strict allowlist) bound to **Google Cloud Secret Manager** via `defineSecret(...)`:
    - `ADMIN_BOOTSTRAP_SECRET`
    - `PAYTABS_PROFILE_ID`
    - `PAYTABS_SERVER_KEY`
    - `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`
    - `AI_GATEWAY_API_KEY`
    - `UPSTASH_REDIS_REST_TOKEN`
- **Firebase Hosting & Project Config**:
  - `.firebaserc` pinned to `gen-lang-client-0571508182`.
  - `firebase.json` configured with `firestore` (named DB), `storage` (`storage.rules` zero-trust deny-all for clients), `functions` (`source: "functions"`, `runtime: "nodejs22"`), and `hosting` rewrite `/api/** -> api` (`us-central1`) with strict security headers (`nosniff`, `DENY`, HSTS, CSP, `no-store`).
- **Shifo Country-Based Dialects**:
  - Added `ShifoDialectResolver.kt` (Android passive country detection via `TelephonyManager.networkCountryIso` → `simCountryIso` → `Locale.getDefault().country` with **zero location permissions**).
  - Wired into `NawashefAiService.kt`, `VoiceConversationManager.kt` (Gemini TTS style prompt, device fallback voice matching, STT `EXTRA_LANGUAGE`), `NawashefApp.kt`, `backend/api/_security.ts`, `backend/api/shifo.ts`, and `functions/src/api/shifo.ts` (reading `x-appengine-country` with fallback to `x-vercel-ip-country`).
- **Bug Fixes Applied**:
  - `backend/api/paytabs/callback.ts` & `functions/src/api/paytabs/callback.ts`: keep PayTabs Hold (`H`) and Pending (`P`) payments unsettled (`PENDING`) instead of prematurely marking `FAILED`.
  - `backend/api/paytabs/verify.ts` & `functions/src/api/paytabs/verify.ts`: record `auditLogs` entry on direct `PAID` settlement for parity with webhook.
  - Fixed 3 strict TypeScript `response.json()` type annotations inside `functions/src/api/{paytabs/create,paytabs/verify,shifo}.ts`.
  - Updated 7 user-facing labels/messages in Android (`NawashefRepository.kt`, `NawashefAdminRepository.kt`, `AdminCenterScreen.kt`) from "Vercel Backend" to "Firebase Backend" without changing any API contracts or error codes.
- **Unchanged / Preserved**:
  - `AuthHelper.kt` (Google Sign-In via Credential Manager) — untouched.
  - `firestore.rules` (previously deployed live via `DeployRules` RPC) & `storage.rules` (all client read/write denied) — preserved.
  - All Firestore collections, user IDs, recipe IDs, and Storage paths (`uploads/{uid}/{purpose}/{uuid}.{ext}`) — preserved.

### Recipe Database Audit (Measured Directly)
- `app/src/main/assets/nawashef_extended_recipes_ar.json`: **4,195 records** (`breakfast: 700, lunch: 700, dinner: 696, appetizer: 699, dessert: 700, drink: 700`), `0` duplicate IDs, `0` duplicate titles, **`4,195` missing images**, **`4,195` missing nutrition**, **`4,195` missing exact quantities/units** (`iq` holds image search queries), generic repeated step templates. Safely quarantined (`isQuarantinedSource = true`) in `RecipeLibraryEngine.kt`; zero nutrition values or approvals were fabricated.
- `app/src/main/assets/nawashef_world_recipes_deduped.json`: **33 records** (**26 `VERIFIED`** with verified images, **7** overlapping built-in catalogs).
- `app/src/main/assets/nawashef_review_queue.json`: **83 items**, `human_approvals_fabricated: 0`.

---

## 3. Phase 6 — Fresh Verification & Test Evidence

| Suite | Command | Result |
| --- | --- | --- |
| Firebase Functions Gen 2 TypeScript Build | `npm --prefix functions run build` | **PASS** (`tsc --strict`, 0 errors, 14 compiled routes) |
| Firebase Functions Gen 2 Tests | `node --test functions/functions.test.mjs` | **PASS** (`6/6 pass, 0 fail`) |
| Functions Compiled Router Smoke Test | `dispatchApiRequest` against `functions/lib/index.js` | **PASS** (`/api/health` → `200`, unknown route → `404`, `ENFORCE_APP_CHECK=true` → `401 APP_CHECK_REQUIRED`, webhook exempt) |
| Legacy Vercel Backend Tests (Rollback) | `node --test backend/backend.test.mjs` | **PASS** (`23/23 pass, 0 fail`) |
| Firestore Emulator Security Rules | `FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js` | **PASS** (`12/12 pass, 0 fail`) |
| Android Clean Build + Unit/Robolectric Tests + Debug APK | `./gradlew clean testDebugUnitTest assembleDebug --console=plain` | **PASS** (`BUILD SUCCESSFUL in 2m 46s`; `suites=24, tests=168, failures=0, errors=0, skipped=0`) |
| Static Security & Play Policy Scan | `grep` across `app/src/main/`, `functions/src/`, `backend/api/`, `.github/` | **PASS** (`0` matches for anonymous/email auth, `GEMINI_API_KEY`, broad storage permissions, hardcoded keys/private keys) |
| Localhost / Test URL Scan | `grep` across `app/src/main/`, `backend/api/`, `backend/vercel.json` | **PASS** (`0` matches) |

---

## 4. Phase 7 — Live Deployment Status & Remaining External Blockers

Live deployment **could NOT be executed inside this container** because:
1. **Firebase CLI is not authenticated** (`firebase projects:list` failed; `FIREBASE_TOKEN` and `GOOGLE_APPLICATION_CREDENTIALS` are unset; `/root/.config/configstore/firebase-tools.json` is empty).
2. **External Secret Manager values are unset** (`ADMIN_BOOTSTRAP_SECRET`, `PAYTABS_PROFILE_ID`, `PAYTABS_SERVER_KEY`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`, `AI_GATEWAY_API_KEY`, optional `UPSTASH_REDIS_REST_TOKEN`).
3. **Android Emulator / Physical Device unavailable** (`emulator` CLI missing; `adb devices` returned empty list).
4. **Google Play RTDN Webhook (`/api/play/rtdn`)** for asynchronous Play Console renewals/revocations is not yet wired (client-side re-verification via `/api/play/verify` handles active checks).
5. **4,195 Quarantined Arabic Recipes** still require real editorial quantities, unique steps, verified nutrition sources, and unique food photos before release from quarantine.
6. **Release Signing Keystore (`my-upload-key.jks`, `STORE_PASSWORD`, `KEY_PASSWORD`)** is absent in this environment (GitHub Actions workflow `.github/workflows/android-build.yml` and `app/build.gradle.kts` are properly wired to receive them via secrets without exposing passwords).

### Exact Cutover Commands for Project Owner
```bash
firebase login
firebase use gen-lang-client-0571508182
firebase functions:secrets:set ADMIN_BOOTSTRAP_SECRET
firebase functions:secrets:set PAYTABS_PROFILE_ID
firebase functions:secrets:set PAYTABS_SERVER_KEY
firebase functions:secrets:set GOOGLE_PLAY_SERVICE_ACCOUNT_JSON
firebase functions:secrets:set AI_GATEWAY_API_KEY
# Optional: firebase functions:secrets:set UPSTASH_REDIS_REST_TOKEN
firebase deploy --only functions,hosting,firestore,storage
```
Then set `BACKEND_BASE_URL=https://gen-lang-client-0571508182.web.app` in `.env` / GitHub Secrets, run live HTTP checks against `/api/health`, `/api/paytabs/*`, `/api/play/verify`, `/api/upload`, `/api/shifo`, and `/api/admin/*`, and keep `backend/` Vercel running until live parity is verified.

---

## 5. Phase 8 — Verified Android APK Artifact

- **File:** `app/build/outputs/apk/debug/app-debug.apk`
- **Size:** `69M`
- **SHA-256:** `0558765ef5e86692e67e62d9ebcbb85e08444e8f487dfca88db387b1276c5ab6`
- **Signed Release AAB/APK:** Not generated (requires owner upload keystore and passwords).

---

## 6. Final Verdict

**NOT READY FOR PUBLIC LAUNCH** — The full Vercel-to-Firebase Cloud Functions Gen 2 code migration, security wiring, Shifo dialect support, unit/emulator test suites, and installable debug APK build are all verified green. Live deployment to Firebase, real Secret Manager configuration, live PayTabs/Play billing verification, RTDN webhook setup, real-device smoke testing, release keystore signing, and editorial enrichment of the 4,195 quarantined recipes remain external/production completion gates.
