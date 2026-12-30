# FINAL NAWASHEF 3.0 — ENGINEERING AUDIT, SECURITY HARDENING & RELEASE REPORT

**Report Date:** 2026-12-24  
**App Identity:** Nawashef (`namespace = "com.example"`, `applicationId = "com.aistudio.nawashef.krmxvp"`)  
**Owner Account:** `mohammad1212445@gmail.com`  
**Final Release Status:** **`READY FOR CONTROLLED BETA`** (NOT `READY FOR PRODUCTION` — see Section 12 External Blockers)

---

## 1. Executive Summary
Nawashef 3.0 has been audited, hardened, repaired, and verified without rebuilding the project from scratch, removing existing features, or weakening security invariants. All **4,299 unique recipes** (78 built-in + 26 world deduped + 4,195 extended Arabic recipes) are now loaded asynchronously in Preview, Search, and Admin with pagination and honest nutrition labels. Backend APIs, CORS policy, HTTP security headers, Firestore security rules, Play purchase replay protection, and AI context isolation have been hardened. All **142 automated tests pass** (`111/111` Android JVM/Robolectric + `19/19` Backend + `12/12` Firestore Rules Emulator).

---

## 2. Preserved Architecture & Branding
- **Android Client:** Kotlin + Jetpack Compose + Material 3 + Coroutines/StateFlow + Navigation Compose (`@Serializable` type-safe routes), preserving soft light-turquoise Day theme, deep-navy glass Night theme, Arabic RTL & English LTR localization, and `Alexandria` typography.
- **Identity & Core Flows:** `Nawashef` branding, Shifo AI coach character & animations, Firebase Authentication + Google Sign-In via Jetpack `CredentialManager`, 5-slide connected start experience (`NawashefStartExperience`), unified top bar with collapsible tray (Search, Notifications, Language, Theme), Instagram-style public Profile (private health data gated behind Settings), and `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` preserved in `metadata.json`.
- **Android Hardening:** `android:allowBackup="false"` and `android:usesCleartextTraffic="false"` enabled in `AndroidManifest.xml`; `NotificationHelper` cancels pending alarms before re-scheduling `setAndAllowWhileIdle` (default 5-minute configurable interval); Settings includes bilingual Doze/battery-optimization guidance.

---

## 3. Recipe Library & Image Assignment Audit (4,299 Unique Recipes)
| Source | Path / Component | Count | Size on Disk | Duplicate IDs/Titles | External Image URLs | Verified Nutrition |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| Built-in curated catalog | `NawashefDiscoveryCatalog.allRecipes` | 78 | Compiled | 0 | N/A (local/mapped) | Yes (`calories > 0`) |
| Deduped world dishes | `app/src/main/assets/nawashef_world_recipes_deduped.json` | 26 | 87,720 bytes | 0 | 0 | Preserved from source |
| Extended Arabic dataset | `app/src/main/assets/nawashef_extended_recipes_ar.json` | 4,195 | 3,017,945 bytes | 0 | 0 | 0 (honestly labeled) |
| **Unified Total** | `RecipeLibraryEngine` | **4,299** | **3,105,665 bytes** | **0** | **0** | **Built-in only** |

### Fixes Completed for Preview & Honesty
- **Async Full-Library Loading:** `HomeScreen.kt`, `GlobalSmartSearchSheet.kt`, and `AdminRecipesTab.kt` now load the full 4,299-recipe library asynchronously on `Dispatchers.IO` instead of dropping extended records or blocking the main thread.
- **Pagination & Search:** `RecipesCatalogModalSheet`, `GlobalSmartSearchSheet` (full-pool search when category is `ALL`), and `AdminRecipesTab` paginate results cleanly (`load more` controls + `home_full_recipe_library_banner`).
- **No Fabricated Nutrition Values:** Added `hasKnownNutrition` (`calories > 0`) and `formattedCaloriesLabel(isArabic)` returning `"قيمة غير محددة"` / `"Nutrition N/A"` for extended recipes without verified nutrition data. Guarded calorie/macro filtering and scoring in `GlobalRecipeSearchEngine.kt` and `RecipeLibraryEngine.kt`.
- **Image Pipeline Honesty:** `NawashefRepository.saveRecipe()` sanitizes and persists HTTPS-only `imageUrl` and metadata fields. `AdminRecipesTab` displays a live audit report card (`admin_recipe_image_report_card`) with progress indicator, dataset size, scan timestamp, Re-scan button, and an explicit notice that Unsplash/Pexels/Pixabay API keys are unconfigured (zero fabricated URLs or fake stock images inserted).

---

## 4. Security Hardening Summary
### Prioritized Fixes Applied (Verified on Disk)
1. **Strict Security Headers & CORS Allowlist (High):** Created zero-dependency `/backend/api/_security.ts` and updated `/backend/api/_firebaseAdmin.ts` and `/backend/vercel.json` to emit HSTS, CSP (`default-src 'none'; frame-ancestors 'none'`), `Referrer-Policy: no-referrer`, `Permissions-Policy: camera=(), microphone=(), geolocation=()`, and exact-match CORS origin checks via `ALLOWED_CORS_ORIGINS` (never `*` or `null`).
2. **Error Message Sanitization (High):** Applied `sanitizePublicError()` across all 11 backend endpoints (`play/verify.ts`, `upload.ts`, `shifo.ts`, `paytabs/callback.ts`, `paytabs/create.ts`, `paytabs/verify.ts`, `scanner/quota.ts`, `admin/overview.ts`, `admin/actions.ts`, `admin/set-claim.ts`, `account/delete.ts`). Removed raw `storageErr?.message` from the `upload.ts` HTTP 502 client response, raw upstream payloads from `shifo.ts` (now returns `502 AI_GATEWAY_UNAVAILABLE`), and raw `fetchErr?.message` from `admin/actions.ts` refund failures.
3. **Google Play Cross-Account Replay Guard (Critical):** `backend/api/play/verify.ts` checks `existingTx` inside a Firestore transaction and returns `409 TOKEN_ALREADY_CLAIMED` if the purchase token was already claimed by another `uid`, preserving original `createdAt`.
4. **AI Prompt Boundary Isolation (High):** `backend/api/shifo.ts` uses `buildShifoPromptContent()` to move `userContext` out of the `system` role into a bounded (2,000-character) delimited `<user_context>` block within the user message.
5. **Webhook & Endpoint Cleanup (Medium):** `paytabs/callback.ts` retains raw-body HMAC verification without browser CORS preflight. Removed redundant dynamic `import('./_firebaseAdmin.js')` in `upload.ts`.
6. **Firestore Rules Hardening (High):** Short-circuited `isOperationalAdmin()` on `request.auth.token.get('adminRole', '') == 'ADMIN'`; added fast paths in `chk20`/`chk30`/`chk40`; added `isValidRecipeImageFields(d)` enforcing HTTPS-only or empty `imageUrl`, bounded metadata strings, and enum `imageStatus` (`VERIFIED`, `PENDING_VERIFICATION`, `FAILED`, `DUPLICATE`, `MISSING`) across `savedRecipes` and global recipes.

### Remaining Security Observations
- **No `.git` directory on disk (`NO_GIT_DIR`):** Full historical secret scanning across past commits could not be executed in this workspace.
- **No `backend/package-lock.json` / `backend/node_modules`:** Dependency lockfile generation and vulnerability audit (`npm audit`) require network/install access outside this container.
- **Non-blocking compiler warnings:** 8 unchecked cast warnings remain in `NawashefRepository.kt` (`Map<String, Any?>` → `Map<String, Any>`).

---

## 5. Secrets & Configuration Hygiene
- **Zero `.env` files** or hardcoded private credentials found in the workspace.
- `/backend/.env.example` documents `ALLOWED_CORS_ORIGINS=`.
- Firebase client configuration remains in the project's standard platform-managed config; no `local.properties` created or modified.
- `debug.keystore` and `signingConfigs` untouched.

---

## 6. Firestore Security Rules Verification
- **Command:** `firebase emulators:exec --only firestore --project demo-no-project "node --test --test-reporter=spec firestore.test.js"`
- **Result:** **12 pass, 0 fail** (exit code `0`)
- Covers: auth isolation, user data ownership, public profile privacy separation, admin RBAC, subscription tamper protection, saved-recipe HTTPS-only image URL & status enum validation, and schema bounds.

---

## 7. Backend Verification
- **Command:** `node --experimental-strip-types --test backend/backend.test.mjs`
- **Result:** **19 pass, 0 fail, 0 cancelled, 0 skipped** (`duration_ms: 379.5ms`)
- Covers: PNG/JPEG magic-byte validation & EXIF stripping, PayTabs raw-body HMAC & query verification, PayTabs refund idempotency, scanner 24h free quota & Premium exemption, admin RBAC & sole `SUPER_ADMIN` owner check, distributed rate limiting, analytics accuracy, health probe classifier, Google Play SubscriptionsV2 validation, `vercel.json` routing & security headers, CORS allowlist, error sanitization, Shifo context isolation, Play replay protection, and client-response leak guards.

---

## 8. Android JVM & Robolectric Test Verification
- **Command:** `./gradlew :app:testDebugUnitTest --console=plain`
- **Result:** **`BUILD SUCCESSFUL` — 111 tests total, 111 passed, 0 failed, 0 errors, 0 skipped**

| Test Suite | Tests | Pass | Fail |
| --- | ---: | ---: | ---: |
| `com.example.ExampleRobolectricTest` | 1 | 1 | 0 |
| `com.example.ExampleUnitTest` | 1 | 1 | 0 |
| `com.example.FinalLaunchReadinessTest` | 5 | 5 | 0 |
| `com.example.GlobalRecipeExpansionTest` | 6 | 6 | 0 |
| `com.example.NawashefFoodCatalogTest` | 4 | 4 | 0 |
| `com.example.NawashefHelpersTest` | 14 | 14 | 0 |
| `com.example.NawashefRedesignFlowRobolectricTest` | 5 | 5 | 0 |
| `com.example.NawashefRedesignVerificationTest` | 4 | 4 | 0 |
| `com.example.NawashefUiRobolectricTest` | 42 | 42 | 0 |
| `com.example.NutritionCalculatorTest` | 7 | 7 | 0 |
| `com.example.NutritionProfileAndLibraryTest` | 7 | 7 | 0 |
| `com.example.RecipeImageSystemTest` | 5 | 5 | 0 |
| `com.example.ScannerAndAdminRemediationTest` | 3 | 3 | 0 |
| `com.example.ShifoAndDaylightThemeTest` | 7 | 7 | 0 |
| **Total** | **111** | **111** | **0** |

*Stale pre-redesign UI assertions in 6 test files were aligned to the current verified UI (5-slide start experience, top-bar global search/menu tray, no email-prefix username fallback, redesigned Performance/Subscription screens, soft light-turquoise Day theme tokens with `>= 4.5:1` contrast, and honest `"قيمة غير محددة"` / `"Nutrition N/A"` labels). No tests were deleted and no security invariants were weakened.*

---

## 9. Payment, Billing & Subscription Status
- **Pricing Configured:** Monthly `1.5 دينار` / `1.5 JD` and Yearly `16 دينار` / `16 JD` (overridden dynamically by live Google Play Billing store pricing when available).
- **Review Guard:** Selecting a plan requires tapping the primary CTA and confirming inside the Review bottom sheet before initiating Play Billing or PayTabs checkout.
- **PayTabs Pending Flow:** Tapping Verify checks the server without clearing the pending card prematurely until server confirmation arrives.
- **Server-Side Replay Protection:** Cross-account Play purchase token claims return `409 TOKEN_ALREADY_CLAIMED`.
- **Live Settlement Status:** **Blocked externally** — live PayTabs server keys, Google Play Console service account credentials, and live Play product SKUs are not provisioned in this build container. No fabricated payment confirmations exist.

---

## 10. Backend & Firebase Deployment Status
- **Firebase Rules & Tests:** Hardened locally in `firestore.rules` and verified **12/12 PASS** against the Firestore emulator. Live deployment of updated rules requires running `deploy_firebase` / Firebase CLI against the production project.
- **Vercel Backend:** Source code and `vercel.json` headers are complete and tested (`19/19 PASS`), but live deployment to Vercel requires external Vercel credentials and production environment variables.

---

## 11. Build Deliverables & Checksums
Built cleanly via `./gradlew :app:assembleDebug :app:bundleDebug --console=plain` (**`BUILD SUCCESSFUL in 44s`**).

| Artifact | Path | Size (bytes) | Human Size | SHA-256 |
| --- | --- | ---: | ---: | --- |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` | `50,781,058` | 49M | `5eaba6a80faa4c4f2bcda5989fdf44bf3db9ad27c943b7fbfe99ea0ee041b7f8` |
| Debug AAB | `app/build/outputs/bundle/debug/app-debug.aab` | `46,099,706` | 44M | `9bb33b94e3a889ef3c3fcd3b07f2c366405706d6196f23b5aecd22bee27cf6ec` |

*Release-signed APK/AAB: **NOT BUILT** — upload keystore (`my-upload-key.jks`) and signing secrets are not present in this environment. No synthetic or debug keystore was substituted as a release keystore.*

---

## 12. External Blockers Preventing Full Production Release
1. **Production Release Signing Keystore:** `my-upload-key.jks` and credentials are absent on disk.
2. **Live Backend Hosting & Environment Variables:** Vercel deployment and runtime secrets (`ALLOWED_CORS_ORIGINS`, Firebase Admin SDK credentials, PayTabs server/profile keys, Google Play Billing service account) must be provisioned externally.
3. **Recipe Image Stock Provider Keys:** Unsplash/Pexels/Pixabay API keys are unconfigured, leaving the 4,195 extended recipes honestly marked pending/missing external URLs.
4. **Git History Scan:** `.git` directory is unavailable (`NO_GIT_DIR`), so commit history cannot be scanned here.
5. **Backend Lockfile:** `backend/node_modules` and `backend/package-lock.json` are not present; install and run `npm audit` prior to public launch.

---

## 13. Recommended Owner Action Checklist
1. Generate/supply `my-upload-key.jks` securely in CI or Play App Signing and build/verify a signed release AAB (`assembleRelease` / `bundleRelease`).
2. Run `npm install` + `npm audit` in `/backend`, commit `package-lock.json`, configure all production env vars including `ALLOWED_CORS_ORIGINS`, and deploy `/backend` to Vercel.
3. Deploy the updated `firestore.rules` to the live Firebase project and execute a live end-to-end smoke test (Google Sign-In, meal logging, global search on `NW-0001`, notification settings, Shifo AI, and sandbox PayTabs / Play Billing).
4. Configure licensed image provider API keys (Unsplash/Pexels/Pixabay) and run verified batch matching to populate real HTTPS dish photographs and audited nutrition values for the 4,195 extended recipes.
5. Run a secret scanner (e.g., `gitleaks`) on the full source Git repository history before opening production traffic.

---

## 14. Final Release Determination
**Status: `READY FOR CONTROLLED BETA`**

All code changes, security hardenings, recipe library integration, Firestore rules, backend endpoints, automated tests (`142/142 PASS`), and debug build deliverables (`app-debug.apk`, `app-debug.aab`) are verified and complete. Public production release remains gated solely on the external signing, deployment, live payment/image secrets, and repository-history checks documented in Sections 12–13.
