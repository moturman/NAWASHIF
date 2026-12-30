# NAWASHEF — UX, Functionality & Data Integrity Final Report

**Date:** 2026-12-25  
**App:** Nawashef (`com.aistudio.nawashef.krmxvp`, `namespace = com.example`, `versionName = 1.0`)  
**Scope:** Root-cause fixes across Profile UX & animated side drawer, Gemini Cloud Voice & fallback engine, Recipe identity & nutrition integrity, Home Pull-to-Refresh & dynamic discovery, Scanner deduplication, global accessibility touch targets, and automated regression tests.

---

## 1. Executive Summary

- **Android/Robolectric Unit & UI Tests:** **147 / 147 PASS** (0 failures, 0 skipped, 0 errors — including 10 new regression tests in `NawashefUxStabilityRegressionTest`).
- **Backend Unit Tests:** **20 / 20 PASS** (`npm --prefix backend test`).
- **Debug Build / APK:** **PASS** — `app/build/outputs/apk/debug/app-debug.apk` (53 MB, SHA-256 `032bd91d340030327ee66e4aa54ae64885b1b099a0a63cfd584f529e6e56bfbe`).
- **Live Cloud / Hardware Items:** Honestly classified as `BLOCKED` / `NOT TESTED` inside this headless build container (live Gemini 3.1 Flash TTS cloud audio round-trip, live Firestore/Storage writes, physical mic/camera capture, and signed Release APK).

---

## 2. Issues Identified & Root Causes

| # | Area | Issue | Confirmed Root Cause |
|---|------|-------|----------------------|
| 1 | **Profile** | Duplicate Settings/Tune icons, duplicate `"تغيير البانر"` pill & bottom Edit/Banner button row | `ProfileScreen.kt` rendered 2 top header buttons (`profile_settings_button`, `profile_open_drawer_button`), a banner pill (`change_cover_button`), and a bottom row (`edit_profile_button`, `profile_change_banner_button`) duplicating existing drawer/picker capabilities. |
| 2 | **Side Drawer** | Side panel lacked full grouped sections, swipe-to-dismiss, staggered animations, and double-tap protection | `ProfilePushDrawer.kt` had basic open/close animation only, no horizontal drag dismiss gesture, no per-item entrance animation, and did not expose edit profile, avatar, cover, notifications, scanner, voice, legal, or admin actions. |
| 3 | **Voice Assistant** | Cloud Gemini TTS fell back silently/misleadingly without retry rules, AudioFocus, or explicit connection states | `GeminiTtsAudioEngine.kt` lacked `AudioFocus`, `AudioTrack.STATE_INITIALIZED` check, typed error classification, and bounded transient retry. `VoiceConversationManager.kt` lacked `ConnectivityManager` check, consumed STT quota *before* verifying `SpeechRecognizer.isRecognitionAvailable`, falsely kept `ttsReady = true` and reset `activeEngineLabel` to Gemini during fallback, and dropped `playResult` failure reasons. |
| 4 | **Shifo UI** | Avatar jumped larger when chatting; no Retry Cloud button or clear engine separation | `ShifoScreen.kt` used `if (messages.isEmpty()) 48.dp else 68.dp`, showed no separate STT vs TTS labels, and offered no button to retry Gemini Cloud Voice after fallback. |
| 5 | **Recipe Integrity** | `disc_kofta_tahini_salad` failed identity check | `Phase3DiscoveryEnrichment.kt` dropped `"أو دجاج"` / `"or chicken"` from ingredients/steps while original title/catalog kept beef-or-chicken identity, triggering `CHICKEN_IDENTITY_MISSING_SIGNATURE_INGREDIENT`. |
| 6 | **Nutrition Display** | Some Home cards displayed raw `calories kcal` even when `hasKnownNutrition == false` | Unguarded strings in `HomeTimelineAndDiscovery.kt` and `HomeDashboardSections.kt` rendered numeric `0` instead of `"غير متوفر"` / `"Not available"`. |
| 7 | **Home Discovery** | Static feed, no Pull-to-Refresh, no foreground staleness refresh | `HomeScreen.kt` sorted recipes statically and lacked `PullToRefreshBox`, `LifecycleEventObserver`, empty/error/offline/skeleton states, and recently-shown diversification. |
| 8 | **Scanner UI** | Duplicate camera capture buttons | `ScannerScreen.kt` rendered both a circular shutter button (`scanner_camera_button`) AND an adjacent `GlassActionButton("تصوير")` invoking the exact same `launchCameraFlow()`. |
| 9 | **Touch Targets** | `minimumInteractiveComponentSize()` overridden by `.size(44.dp)` | `ShifoScreen.kt` (`shifo_voice_mic_button`, `shifo_send_button`) and `GlassComponents.kt` (`top_back_button`) applied `.size(44.dp)` directly after `.minimumInteractiveComponentSize()`, shrinking the interactive box below 48 dp. |
| 10 | **Drawer Debounce Edge Case** | First drawer tap could be ignored immediately after boot/Robolectric clock start | Initializing `lastActionDispatchMs` / `lastDrawerToggleMs` to `0L` failed `now - 0L > 300L` when `elapsedRealtime() < 300ms` (caught immediately by regression tests and fixed to `-1000L` sentinel). |

---

## 3. Modified & Added Files

### Modified
- `app/src/main/java/com/example/ui/components/ProfilePushDrawer.kt` — Upgraded into animated 5-section RTL-aware side panel (`الحساب الشخصي`, `التفضيلات`, `إعدادات التطبيق`, `الاشتراك`, `معلومات` + conditional Admin Center & Sign Out), horizontal swipe-to-dismiss, staggered item reveal, icon scale+fade, `BackHandler`, tap-outside dismiss, and 300ms timestamp double-tap guard (`-1000L` initial sentinel).
- `app/src/main/java/com/example/ui/screens/ProfileScreen.kt` — Replaced two top icons with **one** circular Hamburger Menu icon (`profile_menu_button`), removed duplicate banner pill (`change_cover_button`) and duplicate bottom buttons (`edit_profile_button`, `profile_change_banner_button`), and wired `drawerActionSignal` to reuse the existing `EditProfileDialog`, `PickVisualMedia` avatar/cover pickers, and `LegalAndPrivacyBottomSheet`.
- `app/src/main/java/com/example/ui/MainTabsPagerHost.kt` — Forwarded `profileDrawerActionSignal` to `ProfileScreen`.
- `app/src/main/java/com/example/ui/NawashefApp.kt` — Wired all 5 drawer sections to real routes/actions, added drawer open/close transition guard (`-1000L` sentinel), and preserved `isAdmin` gating and version `1.0`.
- `app/src/main/java/com/example/data/ai/GeminiTtsAudioEngine.kt` — Added `TtsErrorKind`, `GeminiTtsException`, `classifyError()`, `isRetryable()` (strictly `TIMEOUT` & `SERVER_UNAVAILABLE`; never retries `400`/`401`/`403`/`APP_CHECK_FORBIDDEN`/`OFFLINE`/`QUOTA_EXCEEDED`), bounded exponential backoff (`MAX_TRANSIENT_RETRIES = 2`), injectable `synthesizeWithExecutor()`, `AudioFocus` request/abandon (API 24–37+), `AudioTrack.STATE_INITIALIZED` check, and zero-transcript logging.
- `app/src/main/java/com/example/data/ai/VoiceConversationManager.kt` — Added 10-state `VoiceConnectionState` machine (`IDLE`, `REQUESTING_PERMISSION`, `CONNECTING`, `CONNECTED`, `LISTENING`, `PROCESSING`, `SPEAKING`, `FALLBACK`, `ERROR`, `DISCONNECTED`), `ConnectivityManager` check, truthful `ttsInitialized` & `isUsingFallback` flags, separated STT vs TTS labels, STT quota guard moved *after* `isRecognitionAvailable`, playback failure classification, and `retryCloudVoice()`.
- `app/src/main/java/com/example/ui/screens/ShifoScreen.kt` — Fixed steady `46.dp` Shifo avatar, synced mic permission states, added explicit engine labels (`shifo_voice_engine_label`), `Retry Cloud` button (`shifo_retry_cloud_voice_button`), warning-tinted fallback banner (`shifo_voice_error_banner`), and proper 48 dp touch targets.
- `app/src/main/java/com/example/data/model/Phase3DiscoveryEnrichment.kt` — Restored `"أو دجاج"` / `"or chicken"` in `disc_kofta_tahini_salad` ingredients & preparation steps.
- `app/src/main/java/com/example/ui/screens/HomeTimelineAndDiscovery.kt` — Guarded `recipeOfDay`, trending card, and related recipe nutrition labels with `hasKnownNutrition`.
- `app/src/main/java/com/example/ui/screens/HomeDashboardSections.kt` — Guarded suggestion card calories and standardized missing nutrition text to `"غير متوفر"` / `"Not available"`.
- `app/src/main/java/com/example/ui/screens/HomeScreen.kt` — Added Material 3 `PullToRefreshBox` (Navy/Cyan indicator), `LifecycleEventObserver` (`ON_RESUME`) staleness refresh, `HomeDiscoveryEngine` dynamic diversification, skeleton loading, empty state with Clear Filters, error banner with Retry, offline banner, and last-updated pill (`home_last_updated_pill`).
- `app/src/main/java/com/example/ui/screens/ScannerScreen.kt` — Removed duplicate `GlassActionButton("تصوير")`, leaving one primary circular shutter (`scanner_camera_button`) with short label and one separate Gallery button (`scanner_gallery_button`).
- `app/src/main/java/com/example/ui/components/GlassComponents.kt` — Removed `.size(44.dp)` after `.minimumInteractiveComponentSize()` on `top_back_button`.
- `app/src/test/java/com/example/NawashefUiRobolectricTest.kt` — Updated Profile assertions for intentional single Hamburger menu redesign and drawer action clock advancement.

### Added
- `app/src/main/java/com/example/data/model/HomeDiscoveryEngine.kt` — Preference-, goal-, cuisine-, and history-aware recommendation scoring, cuisine interleaving, refresh rotation, and 5-minute `ON_RESUME` staleness check.
- `app/src/test/java/com/example/NawashefUxStabilityRegressionTest.kt` — 10 deterministic Robolectric regression tests covering every repaired flow.

---

## 4. Verification & Honest Test Matrix

### Executed & Passed (`PASS`)
- `NawashefUxStabilityRegressionTest` (10 tests): **PASS**
  - Single Hamburger menu & absence of duplicate Profile controls (`profile_settings_button`, `profile_open_drawer_button`, `edit_profile_button`, `profile_change_banner_button`, `change_cover_button`).
  - 5-section animated `ProfilePushDrawerHost` rendering & actions (`edit_profile`, `change_avatar`, `change_cover`, `admin_center`, `legal_terms`).
  - `ScannerScreen` single capture button + separate gallery button.
  - `GeminiTtsAudioEngine` error classification & strict non-retry on `400`/`401`/`403`/`429`/`OFFLINE`.
  - `GeminiTtsAudioEngine` bounded retry success on transient `503` vs zero retries on `403`.
  - `VoiceConversationManager` daily quota preserved when `SpeechRecognizer` is unavailable.
  - `HomeDiscoveryEngine` staleness check & cuisine/seed rotation diversification.
  - `HomeDashboardScreen` Pull-to-Refresh container & list rendering.
  - `disc_kofta_tahini_salad` passes identity gate without `CHICKEN_IDENTITY_MISSING_SIGNATURE_INGREDIENT`.
  - `RecipeQualityGate` refuses `VERIFIED` status for incomplete recipe without nutrition.
- Full Android/Robolectric test suite (`./gradlew :app:testDebugUnitTest --console=plain`): **147 / 147 PASS** across 20 test classes (`ExampleRobolectricTest`, `ExampleUnitTest`, `FinalLaunchReadinessTest`, `GeminiTtsAudioEngineTest`, `GlobalRecipeExpansionTest`, `NawashefFoodCatalogTest`, `NawashefHelpersTest`, `NawashefQaRegressionTest`, `NawashefRedesignFlowRobolectricTest`, `NawashefRedesignVerificationTest`, `NawashefSoundManagerTest`, `NawashefTypographyTest`, `NawashefUiRobolectricTest` [42], `NawashefUxStabilityRegressionTest` [10], `NutritionCalculatorTest`, `NutritionProfileAndLibraryTest`, `RecipeImageSystemTest`, `RecipeQualityGateFullLibraryTest`, `ScannerAndAdminRemediationTest`, `ShifoAndDaylightThemeTest`).
- Backend test suite (`npm --prefix backend test`): **20 / 20 PASS**.
- Debug APK compile & package (`compile_applet`): **PASS** (`app/build/outputs/apk/debug/app-debug.apk`, 53 MB).

### Not Executed / Environment-Blocked (`BLOCKED` / `NOT TESTED`)
| Check | Status | Reason / What Is Required |
|-------|--------|--------------------------|
| Live `gemini-3.1-flash-tts-preview` cloud audio synthesis & playback | `BLOCKED` | Container has no registered App Check debug token, no audio output hardware, and cannot confirm regional model availability for `gemini-3.1-flash-tts-preview`. Test on a physical device with Debug App Check token registered in Firebase Console. |
| Live microphone STT (`SpeechRecognizer`) & `AudioFocus` ducking | `NOT TESTED` | No physical microphone or Android emulator/ADB in build container. |
| Live camera capture & Gallery upload to Firebase Storage | `NOT TESTED` | Requires physical device/emulator + live Firebase Auth session. |
| Live Firestore/Auth/Admin writes & security rule deployment | `BLOCKED` | No `GOOGLE_APPLICATION_CREDENTIALS` or signed-in Google account in container. |
| Visual swipe-to-dismiss animation pacing & RTL layout inspection on device | `NOT TESTED` | No emulator/ADB screenshot access; verified logically and via Robolectric composition/assertions. |
| Signed Release APK / AAB | `BLOCKED` | Release keystore credentials are not stored in the container. |

---

## 5. Additional Observations & Remaining Blockers

1. **Legacy package entries in `app/google-services.json`:** In addition to `com.aistudio.nawashef.krmxvp`, the file still includes two legacy client entries (`com.aistudio.madares.qrxvkt`, `com.aistudio.nawashef.krmvqz`). Leaving them does not break compilation, but removing unused legacy clients from Firebase Console keeps configuration clean.
2. **Gemini Cloud TTS Root Cause Outside Code:** Code-level resilience (error classification, App Check/403 detection, retry discipline, AudioFocus, AudioTrack init check, truthful fallback, Retry Cloud recovery) is fully implemented. If the user still sees `"تعذر الاتصال بصوت Gemini السحابي"` on a real device, verify in Firebase Console:
   - App Check Debug Token is registered for debug builds (or test on Play-installed / reCAPTCHA-valid build),
   - Firebase AI Logic API & billing are enabled for project `gen-lang-client-0571508182`,
   - `gemini-3.1-flash-tts-preview` is available in the active region/plan.
3. **Minor non-blocking compiler warnings:** Three Java `Locale(String, String)` deprecation warnings and one unnecessary safe-call warning in `ProfilePushDrawer.kt:602` remain (harmless, zero impact on behavior).
4. **Full 4,299-recipe library completion:** Existing `RecipeQualityGate` quarantine remains intact (no unverified recipe labeled `VERIFIED`; only genuinely verified recipes show verified status; extended Arabic recipes awaiting unique images/nutrition stay safely quarantined per prior Phase 3 baseline).

---

## 6. Honest Completion Estimate

- **Requested code, UI/UX, voice resilience, recipe identity, Home refresh/discovery, Scanner cleanup, and automated regression testing:** **~95% complete** in-repo (verified by 147/147 Android tests, 20/20 backend tests, and built Debug APK).
- **End-to-end production sign-off (incl. live cloud Gemini TTS audio, live device sensors/camera/mic, live Firebase Auth/Firestore, signed Release APK):** **~75–80%** until device & Firebase Console checks listed in Section 4/5 are completed.
