# FINAL DEPLOYMENT RUNBOOK — NAWASHEF / NAWACHIF 3.0

**Scope:** Step-by-step exact commands for Vercel backend deployment, Firebase Storage & Firestore rules deployment, Git history secret scanning, and post-deploy verification.  
**Firebase Project:** `gen-lang-client-0571508182`  
**Firestore Database:** `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf`  
**Android Package:** `com.aistudio.nawashef.krmxvp`

---

## 1. Pre-Deployment Checklist (Run on Your Machine / CI)

### 1.1 Git History Secret Scan (Mandatory — `.git` is absent in cloud preview)
Install `gitleaks` (https://github.com/gitleaks/gitleaks) and scan the full repository history:
```bash
# Scan all commits, branches, and tags without printing secret values
gitleaks detect --source . --redact --report-format sarif --report-path gitleaks-report.sarif

# Verify exit code is 0 and check for leaked files
gitleaks detect --source . --redact --verbose
git log --all --full-history --stat -- "*.jks" "*.keystore" ".env" "backend/.env" "*service-account*.json"
```
**If any secret is found:**
1. Immediately rotate/revoke that key in the issuing provider console (Firebase, PayTabs, Google Cloud, AI Gateway, Upstash).
2. Remove it from Git history using `git filter-repo` before making the repo public or shipping.
3. Never commit `.env`, `backend/.env`, `my-upload-key.jks`, or service account JSON files.

### 1.2 Backend Dependency Lockfile & Vulnerability Audit
```bash
cd backend
npm install
npm audit --audit-level=high
git add package-lock.json
cd ..
```

### 1.3 Run All Automated Tests Locally Before Deploying
```bash
# 1. Backend tests (expect 20/20 pass)
node --experimental-strip-types --test backend/backend.test.mjs

# 2. Firestore Security Rules Emulator tests (expect 12/12 pass)
firebase emulators:exec --only firestore --project demo-no-project "node --test --test-reporter=spec firestore.test.js"

# 3. Android JVM & Robolectric tests (expect 111/111 pass)
./gradlew :app:testDebugUnitTest --console=plain
```

---

## 2. Vercel Backend Deployment

### 2.1 Link Project & Install Vercel CLI
```bash
npm i -g vercel
vercel login
cd backend
vercel link
```

### 2.2 Set All Required Production Environment Variables (Never Commit Values)
Set these in **Vercel Dashboard → Project Settings → Environment Variables** (Production & Preview) or via `vercel env add <NAME> production`:

| Variable | Required? | Notes |
| --- | --- | --- |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | **YES** | Full JSON string of Firebase Admin service account |
| `FIRESTORE_DATABASE_ID` | **YES** | `ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf` |
| `FIREBASE_STORAGE_BUCKET` | **YES** | `gen-lang-client-0571508182.firebasestorage.app` |
| `ADMIN_BOOTSTRAP_SECRET` | **YES** | Strong random 32+ byte secret |
| `ADMIN_ALLOWED_EMAILS` | **YES** | `mohammad1212445@gmail.com` |
| `PAYTABS_PROFILE_ID` | **YES (for PayTabs)** | Live merchant profile ID |
| `PAYTABS_SERVER_KEY` | **YES (for PayTabs)** | Live merchant server key |
| `PAYTABS_BASE_URL` | **YES (for PayTabs)** | `https://secure-jordan.paytabs.com` |
| `PUBLIC_BACKEND_URL` | **YES** | Your deployed HTTPS URL, e.g. `https://api.nawashef.app` |
| `PAYTABS_CALLBACK_URL` | Optional | Defaults to `${PUBLIC_BACKEND_URL}/api/paytabs/callback` |
| `PAYTABS_RETURN_URL` | Optional | Defaults to `${PUBLIC_BACKEND_URL}/api/paytabs/verify` |
| `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` | **YES (for Play)** | Play Console API service account JSON |
| `ANDROID_PACKAGE_NAME` | **YES** | `com.aistudio.nawashef.krmxvp` |
| `AI_GATEWAY_API_KEY` | Optional | Required only if calling `/api/shifo` proxy |
| `UPSTASH_REDIS_REST_URL` | Optional | Recommended distributed rate limiter |
| `UPSTASH_REDIS_REST_TOKEN` | Optional | Token for Upstash Redis |
| `ALLOWED_CORS_ORIGINS` | **Optional** | Comma-separated exact HTTPS origins (never `*`). Leave empty for native-only clients. |

### 2.3 Deploy Production Backend
```bash
vercel deploy --prod
```

### 2.4 Post-Deploy Backend Verification
Replace `https://<YOUR-VERCEL-DOMAIN>` with the actual production URL:
```bash
# Confirm security headers and method enforcement (expect 405 + HSTS, CSP, nosniff, no-referrer, no-store)
curl -i -X GET "https://<YOUR-VERCEL-DOMAIN>/api/shifo"
curl -i -X GET "https://<YOUR-VERCEL-DOMAIN>/api/upload"
curl -i -X GET "https://<YOUR-VERCEL-DOMAIN>/api/play/verify"
curl -i -X GET "https://<YOUR-VERCEL-DOMAIN>/api/paytabs/create"

# Confirm unauthenticated POST is rejected with 401 UNAUTHORIZED (never 500 or raw stack trace)
curl -i -X POST "https://<YOUR-VERCEL-DOMAIN>/api/shifo" \
  -H "Content-Type: application/json" \
  -d '{"prompt":"test"}'

# Confirm unauthorized CORS origin gets NO Access-Control-Allow-Origin header
curl -i -X OPTIONS "https://<YOUR-VERCEL-DOMAIN>/api/shifo" \
  -H "Origin: https://evil.example"
```

---

## 3. Firebase Storage & Firestore Security Rules Deployment

`firebase.json` is already updated with both `firestore` and `storage` rules:
- `firestore.rules` → already deployed once via AI Studio tooling (`Firestore rules deploy completed`); re-deploy anytime you change rules.
- `storage.rules` → zero-trust deny-all (`allow read, write: if false;` on `/{allPaths=**}`); **still needs live deploy via Firebase CLI**.

```bash
# 1. Login and target the exact project
firebase login
firebase use gen-lang-client-0571508182

# 2. Dry-run validate rules syntax
firebase deploy --only storage,firestore --dry-run --project gen-lang-client-0571508182

# 3. Deploy Storage rules (and Firestore rules if modified)
firebase deploy --only storage,firestore --project gen-lang-client-0571508182
```

### Firebase Console Manual Hardening
1. **Google Cloud Console → APIs & Services → Credentials:** Restrict the Android API key from `app/google-services.json` to:
   - Application restriction: **Android apps** → `com.aistudio.nawashef.krmxvp` + your **Release & Play App Signing SHA-1/SHA-256** fingerprints.
   - API restriction: restrict to only required Firebase/Identity/Gemini APIs.
2. **Firebase Console → Project Settings:** Review the 3 registered Android apps (`com.aistudio.madares.qrxvkt`, `com.aistudio.nawashef.krmvqz`, `com.aistudio.nawashef.krmxvp`) and confirm whether unused test apps should be removed.
3. **Firebase App Check:** Register your release SHA-256 fingerprint under reCAPTCHA Enterprise / Play Integrity before enforcing App Check in production.

---

## 4. Rollback Plan
- **Vercel Backend:** Run `vercel rollback` (or promote previous green deployment in Vercel Dashboard).
- **Firestore / Storage Rules:** Re-deploy the last known good rules commit via `firebase deploy --only firestore,storage --project gen-lang-client-0571508182`.
- **Android Release:** Pause rollout in Google Play Console (**Release → Production → Halt rollout**) and promote previous healthy AAB version code.
