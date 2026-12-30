# Nawashef 3.0 — Minimal Premium UI/UX & Motion Redesign Report

## 1. Visual Simplification & Selective Glassmorphism
- **Serene Background (`GlassComponents.kt`, `SplashArtwork.kt`):**
  - Removed the 6 drifting bokeh particles and the 12-second infinite orb drift loop from `NawashefAtmosphericBackground`, replacing them with a calm static vertical gradient and two subtle static tint washes.
  - Replaced decorative floating leaves, rings, and spark particles in `SplashFloatingAccents` (used on `AuthScreen`, `LoginGateScreen`, and `OnboardingScreen`) with ultra-subtle static ambient washes.
  - Removed the idle floating vertical loop in `LoginGateScreen`.
  - Removed the decorative concentric target circles in `PreferencesAnalysisHeroBanner` (`HomeHeroAndNutrition.kt`) and the `Eco` watermark icon behind text in `TodayPickHorizontalCard` (`HomeTimelineAndDiscovery.kt`).
- **Selective Glassmorphism (`Theme.kt`, `GlassComponents.kt`, `HomeDashboardSections.kt`, `PerformanceScreen.kt`, `SubscriptionScreen.kt`, `OnboardingVisualSteps.kt`):**
  - Preserved exact brand palette: Navy `#103B5C`, Primary `#1685AC`, Sky `#70BCE0`, Ice `#EAF5FA`, Background `#F2F6F9`, White, and Dark Text `#173247`.
  - Softened glass hairline borders (`0.75.dp`, lower opacity) and natural card shadows (`1.dp`–`4.dp`).
  - Removed unconditional `selectedGlow = true` from static cards (`HomeGreetingHeroCard`, `PerformanceScreen` daily card, `OnboardingQuestionBanner`, `SubscriptionScreen` guest callout) so blue glow highlights only genuinely active/selected/pending states.
  - Increased vertical breathing room on `HomeScreen` (`spacedBy(22.dp)`).

## 2. Typography (`Type.kt`)
- Kept local bundled **IBM Plex Sans Arabic** (`res/font/ibm_plex_sans_arabic.ttf`) and **Plus Jakarta Sans** (`res/font/plus_jakarta_sans.ttf`).
- Increased line heights slightly for clearer small-screen Arabic & English readability (`bodyLarge` 15.sp/25.sp, `bodyMedium` 13.5.sp/22.sp, `bodySmall` 12.5.sp/20.sp, `labelLarge` 14.sp/21.sp, `labelMedium` 12.sp/18.sp, `labelSmall` 11.5.sp/16.5.sp).

## 3. Modern Motion Design (`NawashefMotion.kt`, `NextGenNavigation.kt`, `MainTabsPagerHost.kt`, `HomeScreen.kt`, `HomeDashboardSections.kt`)
- **Critically Damped Spring Physics:** Replaced exaggerated bounce (`DampingRatioMediumBouncy`) in `NextGenNavigation.kt` and `ShifoMascotOrb` with calm critically damped springs (`dampingRatio = 0.88f`) and subtle active tab scale (`1.035f`).
- **Scroll-Driven Cinematic Parallax:** Added `Modifier.scrollParallax(...)` reading scroll offset inside `graphicsLayer` (zero recompositions) and wired it to `HomeCurvedHeroFeaturedBanner` from `HomeScreen` `listState`.
- **Fluid Depth & Layer Navigation:** Added a GPU-only `graphicsLayer` page transformer on `HorizontalPager` in `MainTabsPagerHost.kt` (subtle scale + cross-alpha while swiping between Home, Performance, Scanner, Community, and Profile). Preserved `beyondViewportPageCount = 1` so tab content is not unnecessarily reloaded.
- **Food Visual Experience:** Defaulted `SoftBlendedImage` `animateBreathing = false` (no continuous random zooming on food photos), calmed `OnboardingVisualSteps` floating amplitude (`±2.5f`, tilt `0f`), and kept clean edge-to-edge rounded imagery with soft gradient feathering and no heavy white frames.
- **Reduced Motion & Performance:** Every transition, parallax transform, breathing pulse, and staggered entrance respects `LocalReducedMotion.current` (which honors both user setting and Android `ANIMATOR_DURATION_SCALE`).

## 4. Shifo AI Assistant (`ExpandableActionMenu.kt`, `SplashArtwork.kt`, `NawashefApp.kt`, `GuestPreviewShell.kt`)
- **Selective Visibility:** Scoped the floating Shifo chef-hat button to show **only** on `MainNavTab.HOME` and `MainNavTab.PERFORMANCE` (and `HOME` only in guest preview), hidden on `SCANNER`, `COMMUNITY`, `PROFILE`, and overlay screens so it never competes with primary content.
- **Graceful Transitions & Calm Presence:** Wrapped visibility in smooth `AnimatedVisibility` (fade + subtle scale), softened the FAB size (`60.dp -> 56.dp`), shadow (`14.dp -> 6.dp`), border (`2.2.dp -> 1.2.dp`), and breathing pulse (`1.045f / 2000ms -> 1.022f / 3200ms`).
- **Active-Only Orb Rings:** `ShifoMascotOrb` now shows expanding energy rings only during active `LISTENING`, `THINKING`, or `SPEAKING` states, keeping `IDLE` calm and minimal. All voice, chat, and cooking-mode flows are preserved.

## 5. Modified Files
1. `app/src/main/java/com/example/ui/theme/NawashefMotion.kt`
2. `app/src/main/java/com/example/ui/theme/Theme.kt`
3. `app/src/main/java/com/example/ui/theme/Type.kt`
4. `app/src/main/java/com/example/ui/components/GlassComponents.kt`
5. `app/src/main/java/com/example/ui/components/SplashArtwork.kt`
6. `app/src/main/java/com/example/ui/components/NextGenNavigation.kt`
7. `app/src/main/java/com/example/ui/components/ExpandableActionMenu.kt`
8. `app/src/main/java/com/example/ui/MainTabsPagerHost.kt`
9. `app/src/main/java/com/example/ui/NawashefApp.kt`
10. `app/src/main/java/com/example/ui/screens/GuestPreviewShell.kt`
11. `app/src/main/java/com/example/ui/screens/HomeScreen.kt`
12. `app/src/main/java/com/example/ui/screens/HomeDashboardSections.kt`
13. `app/src/main/java/com/example/ui/screens/HomeHeroAndNutrition.kt`
14. `app/src/main/java/com/example/ui/screens/HomeTimelineAndDiscovery.kt`
15. `app/src/main/java/com/example/ui/screens/OnboardingVisualSteps.kt`
16. `app/src/main/java/com/example/ui/screens/LoginGateScreen.kt`
17. `app/src/main/java/com/example/ui/screens/PerformanceScreen.kt`
18. `app/src/main/java/com/example/ui/screens/SubscriptionScreen.kt`
19. `apk/app-debug.apk` (rebuilt Debug APK)
20. `UI_UX_MOTION_REDESIGN_REPORT.md` (this report)

## 6. Build, Test & APK Verification Results
- **Android Build & Tests (`./gradlew testDebugUnitTest assembleDebug --no-daemon`):** **BUILD SUCCESSFUL** — **82 tests, 0 failures, 0 errors, 0 skipped**:
  - `ExampleRobolectricTest`: 1
  - `ExampleUnitTest`: 1
  - `GlobalRecipeExpansionTest`: 6
  - `NawashefFoodCatalogTest`: 4
  - `NawashefHelpersTest`: 14
  - `NawashefRedesignFlowRobolectricTest`: 4
  - `NawashefUiRobolectricTest`: 42
  - `NutritionCalculatorTest`: 7
  - `ScannerAndAdminRemediationTest`: 3
- **Backend Tests (`node --test backend/backend.test.mjs`):** **18/18 passed, 0 failed** (547.61 ms).
- **Debug APK (`apk/app-debug.apk`):**
  - Size: `46,483,376` bytes
  - SHA-256: `cbda2e358a48e8633b52bdf966da9725f6eb8f243c5cbc151aaf8b72b0d11c3b`
  - Signature (`apksigner verify --verbose`): **Verifies** — APK Signature Scheme v2 = `true`, Number of signers = `1`.

## 7. Remaining Warnings & Hardware Notes
- Pre-existing non-blocking compiler warnings remain unchanged (`ExpandableActionMenu.kt:96` deprecated `MenuBook` icon, `HomeTimelineAndDiscovery.kt:131` deprecated `Locale(String)` constructor, and 5 unnecessary `!!`/`?.` warnings in `FavoritesAnalysisScreen.kt`).
- Real-device 60/90/120Hz frame-timing and memory profiling cannot be measured inside this headless build container; all animations use GPU-layer `graphicsLayer` transforms without continuous background Canvas loops to minimize overdraw and battery load.
