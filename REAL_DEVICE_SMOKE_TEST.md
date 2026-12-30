# REAL-DEVICE SMOKE TEST CHECKLIST — NAWASHEF / NAWACHIF 3.0

**Build Tested:** `________________________` (Version Code / SHA-256)  
**Device / Android OS:** `________________________` (e.g., Pixel 8 / Samsung S24, Android 14/15)  
**Backend URL (`BACKEND_BASE_URL`):** `________________________`  
**Tester / Date:** `________________________`

> Run this checklist on a **physical Android device** using the **signed Release AAB via Google Play Internal Testing** (NOT `app-debug.apk`). Mark every row `PASS` / `FAIL` / `BLOCKED` with notes.

---

## 1. First Launch, Start Slides & Sound
| # | Test Step | Expected Result | Status | Notes |
| --- | --- | --- | --- | --- |
| 1.1 | Fresh install & cold launch | App opens cleanly with custom adaptive Nawashef icon & edge-to-edge layout. | `[ ]` | |
| 1.2 | Navigate all 5 start slides (swipe + CTA + dots) | Crisp new soft-glass harmonic click/chime plays on slide change; zero crash or audio clipping. | `[ ]` | |
| 1.3 | Toggle Arabic RTL ↔ English LTR & Day ↔ Night | Layout mirrors properly; Day theme is comfortable soft turquoise (`>= 4.5:1` contrast). | `[ ]` | |
| 1.4 | Tap Skip / Finish | Routes to Login Gate without white/blue flash. | `[ ]` | |

## 2. Authentication, Onboarding & Privacy Defaults
| # | Test Step | Expected Result | Status | Notes |
| --- | --- | --- | --- | --- |
| 2.1 | Sign in with Google (`CredentialManager`) | Succeeds with Release SHA-1/SHA-256 registered in Firebase; returns to Onboarding or Home. | `[ ]` | |
| 2.2 | Complete 8-step Onboarding with Arabic-Indic numerals (`٢٨`, `١٧٥`, `٧٠`) | Saves cleanly without bouncing back to Step 1; `allowHealthDataInAi` defaults to **`false`**. | `[ ]` | |
| 2.3 | Verify notification runtime permission prompt (Android 13+) | Prompts once gracefully; denying does not crash or block app use. | `[ ]` | |

## 3. Unified Recipe Library (4,299 Recipes)
| # | Test Step | Expected Result | Status | Notes |
| --- | --- | --- | --- | --- |
| 3.1 | Open Home & verify full-library banner | Loads asynchronously on background thread with zero UI jank/ANR. | `[ ]` | |
| 3.2 | Open Top Bar Menu → Global Search → search `NW-0001` | Returns extended Arabic recipe immediately; tapping opens Recipe Details. | `[ ]` | |
| 3.3 | Tap **Load more (`+40`)** repeatedly | Appends next page cleanly without duplicates or scroll jump. | `[ ]` | |
| 3.4 | Verify nutrition labels on extended recipes | Displays `"قيمة غير محددة"` / `"Nutrition N/A"` (never fake `0 kcal` or invented numbers). | `[ ]` | |
| 3.5 | Open Recipe Details → Cooking Mode | Servings scaler, ingredient checkboxes, timers, and voice commands work smoothly. | `[ ]` | |

## 4. Shifo AI & Health-Data Consent
| # | Test Step | Expected Result | Status | Notes |
| --- | --- | --- | --- | --- |
| 4.1 | Keep `allowHealthDataInAi = false` and ask Shifo about personal allergies | Shifo does NOT reveal/infer private allergies or conditions from profile. | `[ ]` | |
| 4.2 | Enable `allowHealthDataInAi = true` in Settings and ask again | Shifo respects allergies/dietary constraints safely with non-medical disclaimer. | `[ ]` | |
| 4.3 | (If `/api/shifo` enabled) Verify server JSON returns `healthDataUsed: false` when denied and `true` when granted | Confirms end-to-end server consent enforcement. | `[ ]` | |

## 5. Performance, Health Connect & Notifications
| # | Test Step | Expected Result | Status | Notes |
| --- | --- | --- | --- | --- |
| 5.1 | Log Breakfast/Lunch meal & water cups | Updates Hero Ring, macros, and persists after force-stop & reopen. | `[ ]` | |
| 5.2 | Connect Health Connect & refresh steps | Displays real device steps (or honest `—` when unavailable/denied). | `[ ]` | |
| 5.3 | Wait for 5-minute reminder alarm (screen off / Doze test) | Fires with alert chime; Settings link opens Android Notification Settings properly. | `[ ]` | |

## 6. Community, Profile, Media Upload & Security
| # | Test Step | Expected Result | Status | Notes |
| --- | --- | --- | --- | --- |
| 6.1 | Check Profile before vs after opening Settings | Health metrics & Tools are hidden from public Profile and visible only inside Settings. | `[ ]` | |
| 6.2 | Set a unique custom `@username` & test search for another user | Public handle saves uniquely; no email prefix leaked when blank; clicking user opens Instagram-style profile. | `[ ]` | |
| 6.3 | Upload avatar/cover/post photo via `/api/upload` (Android Photo Picker) | Returns HTTPS Storage URL, strips EXIF, no storage permission prompt shown. | `[ ]` | |
| 6.4 | Open Community → create post, like, comment, repost | Counters update atomically and persist across reload. | `[ ]` | |

## 7. Food Scanner, Payments & Account Deletion
| # | Test Step | Expected Result | Status | Notes |
| --- | --- | --- | --- | --- |
| 7.1 | Run Food Scanner (free account) | Scans meal accurately, enforces 24h free quota; failed scan refunds quota cleanly. | `[ ]` | |
| 7.2 | Open Subscription screen (`1.5 دينار` / `16 دينار`) | Requires review sheet confirmation before launching Play Billing or PayTabs; pending PayTabs Verify keeps card until server confirms. | `[ ]` | |
| 7.3 | Test sandbox Google Play Billing & PayTabs purchase + restore | Grants `ACTIVE` + verified badge strictly from server claim; cross-account replay returns `409`. | `[ ]` | |
| 7.4 | Test Admin Center with owner account vs regular user | Regular user blocked; owner sees honest recipe audit report (`PENDING_VERIFICATION` count). | `[ ]` | |
| 7.5 | Delete a **disposable** test account via Settings (`/api/account/delete`) | Removes Auth/profile/posts/uploads cleanly while preserving anonymized financial ledger rows. | `[ ]` | |

---

## Sign-Off
- **Passed:** `___ / 25` | **Failed:** `___` | **Blocked:** `___`
- **Go / No-Go Decision:** `[ ] GO FOR PRODUCTION`  `[ ] HOLD (FIX FAILURES FIRST)`
- **Reviewer Signature & Date:** `________________________________`
