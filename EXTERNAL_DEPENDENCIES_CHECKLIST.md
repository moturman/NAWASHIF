# EXTERNAL DEPENDENCIES CHECKLIST — NAWASHEF / NAWACHIF 3.0

**Audit Date:** 2026-12-24  
**App Package:** `com.aistudio.nawashef.krmxvp` | **Firebase Project:** `gen-lang-client-0571508182`  
**Current Status:** **`NOT READY FOR PRODUCTION — READY FOR CONTROLLED BETA`**

> Automated verification baseline: **143/143 tests passing** (`111` Android JVM/Robolectric + `20` Backend + `12` Firestore Rules Emulator), **4,299 unique recipes** preserved, and live **Firestore rules deployed**. Every remaining blocker is categorized strictly below as **Owner/Credentials Required** vs **Automatable Once Credentials/Hardware Are Available**.

---

## A. Tasks Requiring Owner Credentials / External Accounts (Cannot Run Without You)

| ID | Dependency | Required Credentials / Inputs | Why It Blocks Production | Completion Criterion |
| --- | --- | --- | --- | --- |
| EXT-01 | **Android Upload Keystore** | `my-upload-key.jks` (or CI secret), `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload` | Release AAB cannot be signed; `app-debug.aab` is rejected by Google Play. | `app/build/outputs/bundle/release/app-release.aab` built and verified with `apksigner` / `jarsigner`. |
| EXT-02 | **Google Play Console Setup** | Service account JSON (`GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`) with Play Developer API access; live monthly/yearly subscription SKUs matching `1.5 JD` / `16 JD` | `/api/play/verify` cannot validate live subscriptions without Play API credentials & active products. | Sandbox Play Billing purchase verified end-to-end returning `200` and granting `ACTIVE`. |
| EXT-03 | **PayTabs Merchant Account** | `PAYTABS_PROFILE_ID`, `PAYTABS_SERVER_KEY`, `PAYTABS_BASE_URL` (`https://secure-jordan.paytabs.com`), callback/return URLs | Checkout, HMAC callback verification, query verify, and refunds fail with `PAYTABS_NOT_CONFIGURED`. | Sandbox payment & refund verified server-side. |
| EXT-04 | **Vercel Production Project** | Vercel account/project, `VERCEL_TOKEN`, `BACKEND_BASE_URL`, `ALLOWED_CORS_ORIGINS` (exact list, never `*`) | Backend endpoints (`/api/upload`, `/api/paytabs/*`, `/api/play/verify`, `/api/shifo`, `/api/admin/*`, `/api/account/delete`) are not live yet. | All 11 routes live over HTTPS with security headers verified via `curl -I`. |
| EXT-05 | **Firebase Admin SDK Credentials** | `FIREBASE_SERVICE_ACCOUNT_JSON`, `FIREBASE_STORAGE_BUCKET` (`gen-lang-client-0571508182.firebasestorage.app`), `FIRESTORE_DATABASE_ID` (`ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf`) | Required by Vercel Admin SDK routes for auth verification, uploads, claims, deletes, and Shifo consent checks. | `/api/admin/overview` health probes report Firestore & Storage `OK`. |
| EXT-06 | **Admin Bootstrap Secret & Allowlist** | `ADMIN_BOOTSTRAP_SECRET` (strong random secret), `ADMIN_ALLOWED_EMAILS` (`mohammad1212445@gmail.com`) | Protects `/api/admin/set-claim` Custom Claim issuance. | Non-allowlisted accounts receive `403`. |
| EXT-07 | **AI Gateway Key (Optional `/api/shifo` Proxy)** | `AI_GATEWAY_API_KEY` | Needed only if enabling the server-side `/api/shifo` proxy (app currently uses `Firebase.ai` directly). | Server `/api/shifo` verified with `allowHealthDataInAi=false` vs `true`. |
| EXT-08 | **Upstash Redis (Optional)** | `UPSTASH_REDIS_REST_URL`, `UPSTASH_REDIS_REST_TOKEN` | Recommended for low-latency distributed rate limiting (otherwise falls back to Firestore transactions). | Rate-limit headers/429 verified under burst test. |
| EXT-09 | **Firebase Console Hardening & Storage Rules Deploy** | Owner Firebase CLI login (`firebase login` or `FIREBASE_TOKEN`) | Live `storage.rules` deploy is still pending (`firebase.json` is already updated); Google API key in `app/google-services.json` must be restricted to package + release SHA-1/SHA-256; review unused Android clients (`madares.qrxvkt`, `nawashef.krmvqz`). | `firebase deploy --only storage` succeeds; GCP API key restricted. |
| EXT-10 | **Full Git Repository Access** | Original `.git` history on owner machine / GitHub CI | `.git` directory is absent in this cloud workspace, so commit-history secret scanning could not run here. | `gitleaks detect` exits clean (`0` leaks) across entire Git history. |
| EXT-11 | **Licensed Image & Nutrition API Keys** | Chosen provider API keys (see Section C below) | All **4,195 extended recipes** currently have `0` real remote dish images (`PENDING_VERIFICATION`) and `0` verified nutrition entries (`"قيمة غير محددة"` / `"Nutrition N/A"`). | Verified HTTPS images + attributed nutrition stored without fabricated estimates. |
| EXT-12 | **Real Android Hardware** | Physical Android phone (API 29–35+, Health Connect installed, Google account) | No Android Emulator or ADB exists in this cloud container. | All checks in `REAL_DEVICE_SMOKE_TEST.md` signed off. |

---

## B. Tasks That Are Automatable Once Credentials / Access Are Supplied

| ID | Task | Ready Prerequisite | Automated Output / Command |
| --- | --- | --- | --- |
| AUTO-01 | Build & verify signed Release AAB | EXT-01 | `./gradlew :app:bundleRelease` + `jarsigner -verify` |
| AUTO-02 | Lockfile & vulnerability audit for `/backend` | Internet/npm registry access | `cd backend && npm install && npm audit` |
| AUTO-03 | Deploy Vercel backend & verify response headers | EXT-02..EXT-08 | `vercel deploy --prod` + `curl -sI` check |
| AUTO-04 | Deploy `storage.rules` (+ re-verify `firestore.rules`) | EXT-09 | `firebase deploy --only storage,firestore` |
| AUTO-05 | Full Git history secret scan | EXT-10 | `gitleaks detect --source . --redact` |
| AUTO-06 | Automated batch image matching + HTTPS/dimension validation | EXT-11 | Reuse `RecipeImageSystem.kt` matching rules + HTTPS HEAD/MIME check; add `'recipe'` to `backend/api/upload.ts` `ALLOWED_PURPOSES` if hosting on Firebase Storage |
| AUTO-07 | Automated nutrition lookup & source attribution | EXT-11 | Store exact provider ID, serving basis, calories, macros, and `reliabilityGrade` (`VERIFIED` / `CALCULATED`); leave unknown dishes as N/A |
| AUTO-08 | Regression verification | None (already runnable) | `node --experimental-strip-types --test backend/backend.test.mjs`, Firestore emulator tests, `./gradlew :app:testDebugUnitTest` |

---

## C. Recommended Licensed Image & Nutrition Data Providers (for 4,195 Extended Recipes)

### 1. Licensed Food Photography Providers (Commercial App Safe — Check Terms & Attribution)
| Provider | API Env Key | License / Attribution | Notes for Nawashef |
| --- | --- | --- | --- |
| **Unsplash API** | `UNSPLASH_ACCESS_KEY` | Unsplash License (free commercial use, **attribution + download tracking endpoint required**) | Best aesthetic food photography; verify dish match strictly (avoid ingredient-only mismatches). Store `photographer` & `sourceUrl` in `iatt` / `isrc`. |
| **Pexels API** | `PEXELS_API_KEY` | Pexels License (free commercial use, attribution recommended) | Strong coverage for salads, pasta, desserts, coffee/smoothies; rate-limited free tier. |
| **Pixabay API** | `PIXABAY_API_KEY` | Pixabay Content License (free commercial use; cache/host permitted per terms) | Useful fallback for traditional Middle Eastern items where Unsplash/Pexels miss. |
| **Self-Hosted / Commissioned Studio Photos** | Upload via `/api/upload` (after adding `'recipe'` purpose) | Full Nawashef ownership | Strongly recommended for iconic Levantine dishes (Mansaf, Maqluba, Kunafa, Makdous, Mulukhiyah) where stock APIs often mismatch dishes. |

> **Never use:** Google Images scraping, watermarked stock previews (Shutterstock/Getty/iStock), non-HTTPS URLs, or expiring signed CDN links. `RecipeImageSystem.kt` already enforces HTTPS-only validation and watermark domain blocking.

### 2. Verified Nutrition Data Providers (Zero Fabrication Policy)
| Provider | API Env Key | Best Strength | Attribution / Caveat |
| --- | --- | --- | --- |
| **USDA FoodData Central API** | `USDA_API_KEY` | Highest-trust public ingredient-level nutrition (free, public domain) | Compute recipe totals strictly when **exact gram/ml quantities** exist; label `CALCULATED` + source `USDA FDC`. Never guess missing gram weights. |
| **Edamam Recipe / Nutrition Analysis API** | `EDAMAM_APP_ID`, `EDAMAM_APP_KEY` | Structured parsing of multi-ingredient recipes + allergen tags | Commercial tier required for production apps; verify Arabic-to-English ingredient mapping accuracy before saving. |
| **Spoonacular Food API** | `SPOONACULAR_API_KEY` | Recipe nutrition + dish photos + diet/intolerance tags | Review caching/storage limits in paid plan terms before bulk-storing data in bundled assets. |
| **FatSecret Platform API** | OAuth credentials | Strong international & branded food nutrition coverage | Check regional licensing & attribution rules. |

---

## D. Intact Inventory Baseline (Verified 2026-12-24)
- **Built-in curated recipes:** `78` (verified macros & studio visuals)
- **World deduped recipes (`nawashef_world_recipes_deduped.json`):** `26` non-overlapping (`33` raw, `7` overlap skipped)
- **Extended Arabic recipes (`nawashef_extended_recipes_ar.json`):** `4,195` (`0` duplicate IDs, `0` duplicate titles, `0` empty ingredients/steps, `0` external image URLs, `0` fabricated calories)
- **Total unified catalog:** **`4,299` unique recipes**
- **Start-screen transition/click sound:** Updated `app/src/main/res/raw/start_slide_whoosh.wav` to a crisp, velvety **135ms soft-glass harmonic chime** (24kHz, mono, 16-bit PCM).
