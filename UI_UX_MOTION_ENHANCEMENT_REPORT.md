# Nawashef 3.0 — UI/UX & Motion Enhancement Report

## 1. Design System & Typography
- **Brand Color Palette (preserved and unified across Compose theme tokens):**
  - Navy: `#103B5C`
  - Primary: `#1685AC`
  - Sky: `#70BCE0`
  - Ice: `#EAF5FA`
  - Background: `#F2F6F9`
  - Success: `#25865B`
- **Restrained Glassmorphism:** Refined `LightGlassPalette` and `DarkGlassPalette` with calmer radial orb opacity, clean hairline translucent borders, and reduced card/navigation/button shadows (`GlassCard`, `GlassActionButton`, `ShrinkingFloatingPillNav`, and the overlapping Home search pill). Replaced harsh `#5AE2FF` / `#42D7FF` indicator accents with smooth `PrimaryBlue` / `SkyBlue` gradients.
- **Typography (`Type.kt`):**
  - Bundled local fonts: `IBM Plex Sans Arabic` (`res/font/ibm_plex_sans_arabic.ttf`, 54 KB) for Arabic and `Plus Jakarta Sans` (`res/font/plus_jakarta_sans.ttf`, 29 KB) for English — no downloadable-font network dependency.
  - Added explicit `displaySmall` (28.sp Bold) and `headlineSmall` (21.sp Bold) styles; `FontWeight.Bold` for major headings, `FontWeight.Medium` for body text, and improved small label legibility (`labelSmall` / `labelMedium`).

## 2. Motion System (`NawashefMotion.kt`) & Accessibility
Centralized motion tokens in `app/src/main/java/com/example/ui/theme/NawashefMotion.kt`, all collapsing to instant transitions when `LocalReducedMotion.current` is `true`:
- **Screen transitions (`350ms`):** `liquidScreenEnter` / `liquidScreenExit` (fade + subtle scale + directional horizontal glide) wired into both the guest `AnimatedContent` route switcher and authenticated `NavHost` (`enterTransition`, `exitTransition`, `popEnterTransition`, `popExitTransition`).
- **Card entrance (`400ms` staggered):** `Modifier.nawashefStaggeredEntrance(index, key, riseDp)` applied to Home suggestion grid cards, Home trending row cards, Shifo chat bubbles, Scanner detection/match/result cards, and aligned with `FavoritesAnalysisScreen` reveal transition.
- **Button & selection feedback (`150ms`):** `buttonFeedbackSpec` applied to `GlassCard`, `GlassActionButton`, `ShrinkingFloatingPillNav` icon morphing, and `SubscriptionScreen` plan card selection scale.
- **Nutrition & profile progress (`1200ms`):** `progressSpec` applied to `AnimatedCalorieRing` sweep & calorie counter, `GlassMacroBar` fill bars, and `ProfileMatchRing`.
- **Ambient background:** Added 6 slow-drifting blue and turquoise radial bokeh light particles in `NawashefAtmosphericBackground` (paused under reduced motion).
- **Shifo AI:** Restrained orb halo opacity while preserving distinct `IDLE`, `LISTENING`, `THINKING`, and `SPEAKING` states; upgraded `VoiceWaveformStrip` to a 12-bar multi-phase harmonic waveform reacting to `rmsLevel` with distinct state colors (`SkyBlue` listening, `SuccessMint` speaking, `GoldPremium` processing) plus an animated pulsing status dot.
- **Food Scanner:** Added an animated turquoise scanning laser line inside the viewfinder (faster sweep when analyzing, paused under reduced motion) and dynamic corner bracket colors (`SkyBlue` scanning, `SuccessMint` on detection success, white when idle).

## 3. UI Refinements, Deduplication & Auth UX
- **Google Sign-In cancellation fix (`NawashefApp.kt`):** Changed `onAuthCancelled` to reset `preEntryActionState = ActionState.Idle` so voluntary Google Sign-In cancellation never displays an error banner. Actual authentication failures still surface accurately via `onAuthError`.
- **Home deduplication (`HomeScreen.kt`):** Selected a distinct recipe for `TodayPickHorizontalCard` so the same dish is no longer displayed in both the hero featured banner and Today's Pick while keeping all existing `testTag`s intact.
- **Subscription pricing hierarchy (`SubscriptionScreen.kt`):** Computed dynamic annual savings from active Google Play / fallback prices (`monthly * 12 - yearly`), displaying the crossed-out annualized reference price, savings badge (e.g. `وفّر 2.0 JD (11%)` / `Save 2.0 JD (11%)`), and monthly equivalent.
- **RTL/LTR, Light/Dark & Accessibility:** All updated components read `LocalGlassColors`, `LocalIsArabic`, and `LocalReducedMotion`, preserve existing `48.dp` minimum touch targets, and retain YANSON Technology Company copyright and existing business logic/Firebase/billing flows.

## 4. Modified & Created Files
1. `app/src/main/java/com/example/ui/theme/NawashefMotion.kt` (created)
2. `app/src/main/java/com/example/ui/theme/Type.kt` (updated)
3. `app/src/main/java/com/example/ui/theme/Theme.kt` (updated)
4. `app/src/main/java/com/example/ui/components/GlassComponents.kt` (updated)
5. `app/src/main/java/com/example/ui/components/NextGenNavigation.kt` (updated)
6. `app/src/main/java/com/example/ui/components/SplashArtwork.kt` (updated)
7. `app/src/main/java/com/example/ui/NawashefApp.kt` (updated)
8. `app/src/main/java/com/example/ui/screens/ShifoScreen.kt` (updated)
9. `app/src/main/java/com/example/ui/screens/ScannerScreen.kt` (updated)
10. `app/src/main/java/com/example/ui/screens/HomeScreen.kt` (updated)
11. `app/src/main/java/com/example/ui/screens/HomeDashboardSections.kt` (updated)
12. `app/src/main/java/com/example/ui/screens/SubscriptionScreen.kt` (updated)
13. `app/src/main/java/com/example/ui/screens/FavoritesAnalysisScreen.kt` (updated)
14. `apk/app-debug.apk` (rebuilt Debug APK artifact)
15. `UI_UX_MOTION_ENHANCEMENT_REPORT.md` (this report)

## 5. Verification Results (Executed Locally)
- **Android Unit & Robolectric Tests (`./gradlew testDebugUnitTest assembleDebug --no-daemon`):** **BUILD SUCCESSFUL** — **82 tests, 0 failures, 0 errors, 0 skipped**:
  - `ExampleRobolectricTest`: 1
  - `ExampleUnitTest`: 1
  - `GlobalRecipeExpansionTest`: 6
  - `NawashefFoodCatalogTest`: 4
  - `NawashefHelpersTest`: 14
  - `NawashefRedesignFlowRobolectricTest`: 4
  - `NawashefUiRobolectricTest`: 42
  - `NutritionCalculatorTest`: 7
  - `ScannerAndAdminRemediationTest`: 3
- **Backend Tests (`node --test backend/backend.test.mjs`):** **18/18 passed, 0 failed** (536.68 ms).
- **Android Lint (`lint_applet` / `:app:lint`):** **BUILD SUCCESSFUL** (report written to `app/build/reports/lint-results-debug.html`).
- **Debug APK Artifact (`apk/app-debug.apk`):**
  - Source: `app/build/outputs/apk/debug/app-debug.apk`
  - Size: `46,482,384` bytes
  - SHA-256: `b1f5001da7c730cd850eafd5e718623544af05ab0bcda8e1f14436083f2b8303`
  - Signature (`apksigner verify --verbose`): Verified, APK Signature Scheme v2 = `true`, Number of signers = `1`.

## 6. Remaining Warnings & Notes
- Pre-existing non-blocking Kotlin compiler warnings in `FavoritesAnalysisScreen.kt` (lines 332, 379, 387, 425, 438: unnecessary `!!` / `?.` on non-null `UserAccount`).
- Physical device visual/60fps motion inspection cannot be run in this headless container; all animations are native Jetpack Compose APIs verified to compile and pass Robolectric UI tests cleanly.
