# ANDROID RELEASE SIGNING GUIDE — NAWASHEF / NAWACHIF 3.0

**App Package:** `com.aistudio.nawashef.krmxvp`  
**Signing Block Location:** `app/build.gradle.kts` (lines 35–42 & 51–60)

> **NEVER commit `.jks` / `.keystore` files, `.env`, or plaintext passwords into Git, chat, email, or AI Studio source files.**

---

## 1. Existing Signing Configuration (Verified On Disk)
`app/build.gradle.kts` already reads signing credentials exclusively from environment variables:
- `storeFile`: `System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"`
- `storePassword`: `System.getenv("STORE_PASSWORD")`
- `keyAlias`: `"upload"`
- `keyPassword`: `System.getenv("KEY_PASSWORD")`
- Release build enables R8 minification (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), and ProGuard rules (`proguard-rules.pro`).

*(Do NOT edit or remove `debugConfig` or `debug.keystore`.)*

---

## 2. Generate a Production Upload Keystore (First Time Only — Run Offline)
Perform this once on a trusted, encrypted workstation and back up the keystore + passwords in a password manager (e.g., 1Password / Bitwarden / offline encrypted vault):

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -storetype PKCS12 \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias upload
```
When prompted, choose strong unique passwords and enter your organization details (e.g., YANSON Technology Company). **Do NOT use `android` or debug passwords.**

Extract public SHA-1 / SHA-256 fingerprints (safe to share with Firebase & Google Cloud Console):
```bash
keytool -list -v -keystore my-upload-key.jks -alias upload
```
Register **both** the **Upload Key SHA-1/SHA-256** AND the **Play App Signing Key SHA-1/SHA-256** (shown in Google Play Console → *App integrity*) inside:
1. **Firebase Console → Project Settings → Android app (`com.aistudio.nawashef.krmxvp`)** (required for Google Sign-In via `CredentialManager` in Release builds!).
2. **Google Cloud Console → Credentials → Android API key restrictions**.

---

## 3. Build a Signed Release AAB Safely (Local Terminal — Zero Secrets Saved)
```bash
# Read secrets interactively without leaving them in shell history
export KEYSTORE_PATH="/secure/path/to/my-upload-key.jks"
export BACKEND_BASE_URL="https://<YOUR-VERCEL-DOMAIN>"
read -s -p "Store password: " STORE_PASSWORD && export STORE_PASSWORD && echo
read -s -p "Key password: " KEY_PASSWORD && export KEY_PASSWORD && echo

# Clean release build with R8 minification & resource shrinking
./gradlew :app:bundleRelease --console=plain

# Immediately clear passwords from shell memory
unset STORE_PASSWORD KEY_PASSWORD
```

---

## 4. Verify the Signed Release AAB Before Uploading to Google Play
```bash
AAB_PATH="app/build/outputs/bundle/release/app-release.aab"

# 1. Verify signature integrity
jarsigner -verify -verbose -certs "$AAB_PATH" | tail -n 20

# 2. Verify SHA-256 checksum for release audit record
sha256sum "$AAB_PATH"

# 3. Confirm bundle is NOT signed by debug certificate
keytool -printcert -jarfile "$AAB_PATH" | grep -E "Owner:|Issuer:|SHA1:|SHA256:"
```
Expected: `Owner:` matches your release DN (NOT `CN=Android Debug`), and `jar verified.` is printed.

---

## 5. GitHub Actions / CI Secrets Setup (Recommended)
Store the following as **encrypted repository secrets** (never plaintext YAML):
- `UPLOAD_KEYSTORE_BASE64` — output of `base64 -w 0 my-upload-key.jks`
- `STORE_PASSWORD`
- `KEY_PASSWORD`
- `BACKEND_BASE_URL`

In CI, decode the keystore to a temporary path (`$RUNNER_TEMP/my-upload-key.jks`), run `./gradlew :app:bundleRelease`, upload `app-release.aab` to Play Internal Testing, and delete the temp keystore inside an `always()` cleanup step.
