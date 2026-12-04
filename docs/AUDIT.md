# ZUNO audit, 2026-12-04 (main @ 82883b9)

## Verdict
Not releasable. 1 confirmed crash, pet does not survive reboot, several Phase 1 flows missing, store copy promises things that do not exist.

## Method
Read all main Kotlin, manifests, Gradle and resources. Ran `./gradlew test lintDebug assembleDebug assembleRelease --continue`.
132 tests pass (0 fail). Debug and unsigned release APKs build. `lintDebug` FAILS (1 error). No device run: runtime items come from code reading.
Merged manifest has no INTERNET permission, so the "nothing leaves the phone" claim holds. Git history has no keystore or keystore.properties.

## Status
1-9 and 13-21 fixed on branch `fix/audit-bugs` (2026-12-04): unit tests, lintDebug, assembleDebug pass. Finding 11: false claims removed from the listing. 21 covers the main count strings only. Finding 3 auto-hide differs from the zuno-overlay skill: phone held sideways, or a game in front (needs usage access). CI added (`.github/workflows/ci.yml`). R8 release build smoke-tested on the phone (signed with the debug key): Home, pet, game level, status bubble ok. Open, needs art or owner: 10, 12, package id, release keystore, privacy contact and hosted URL, adaptive icon. Real reboot not tested.
Batch 1 detail: Phone check on Infinix X6880 (Android 15): frame rates, game, slingshot, scroll acts ok; Android 8 path, midnight and unlock fixes not checkable there. Devices that ran the old build may hold fake 0-minute days: clear app data.

## P0: blockers

**1. Crash on Android 8.0/8.1 (confirmed, lint).** `core-signals/.../ScrollTrackerService.kt:36` calls `scrollDeltaY` (API 28), minSdk 26. First scroll in a tracked app throws NoSuchMethodError.
Fix: version guard plus a fallback from `fromIndex`/`scrollY`, or hide scroll tracking below 28. A bare `0` fallback stops all swipe counting there.

**2. Pet never comes back by itself.** No boot or package-replaced receiver, no saved "pet is out" flag, opening the app does not restart him. After reboot, update or OEM kill he stays gone until the user finds the Home card. HANDOFF section 6 lists RECEIVE_BOOT_COMPLETED (only WorkManager adds it today).
Fix: persist the flag (cleared by "Put him away" and the Settings switch), restart from BOOT_COMPLETED, MY_PACKAGE_REPLACED and app start.

**3. Core overlay controls from HANDOFF section 5 are missing.** No auto-hide on full-screen video or games, no long-press status bubble, no "Hide him for 1 hour", no drag-to-edge hide. He sits over video and takes touches on other apps' bottom bars; the only escape is the notification or Settings.

## P1: real bugs

**4. Idle animation runs at half speed.** `feature-overlay/src/main/kotlin/dev/zuno/overlay/PetOverlay.kt:142-152`: idle interval is 100 ms but `tick(min(dt, 0.05f))` discards half. Idle pauses and breathing take twice as long.
Fix: raise the clamp to about 0.12 when not flying.

**5. Frame callback fires every vsync, even at "10 fps".** Same loop, line 154. Keeps the main thread waking at 60-120 Hz whenever the screen is on. Hurts battery and invites OEM killers.
Fix: `postFrameCallbackDelayed` by the remaining interval.

**6. Usage across midnight is dropped.** `core-signals/.../UsageReader.kt:30-56`: a PAUSED with no RESUMED inside the window is ignored. Scrolling 23:50 to 03:00 in one app gives zero for the new day, resets continuous use, and `UsageDays.kt:20` awards an "early night".
Fix: query from some hours earlier and clip sessions to the window.

**7. Days with no data count as under goal.** `data/.../DayCloser.kt:27-29` stores 0 ms when events are purged or empty, which builds fake streaks and unlocks. `PetOverlay.kt:351` already treats 0 as "no data".
Fix: skip the day when there are no sessions.

**8. Earned items lock again.** `core-brain/.../Habits.kt:40-47`: Sunglasses, Cape and Crown depend on the current streak, so one bad day removes them.
Fix: persist unlocked ids.

**9. Low-battery threshold is not configurable.** task.md decision says user setting; there is no UI or pref, `BrainConfig` default 5 is always used. HANDOFF and zuno-spec say 15.

## P2: product, store and UX

10. Closet has no outfit art; picking an item changes nothing on the pet. "Evolve" is referenced (streak card, Cape) but not built. Eid outfit can never unlock.
11. Play listing promises outfits, "glows" and "yawns". Risk of a misleading-metadata rejection.
12. Sad has no overlay look (only 0.8 speed). Crying, angry/shake, charging and overheat are not built; `tempC` is read and unused.
13. Share unlocks after 1 closed day ("Under goal 1 of 1 days" under a 7-day date range) while the sample text says "after your first full week". `Share.kt:60-101`.
14. Share renders and compresses a 1080x1920 PNG on the main thread; a failed save leaves an empty gallery entry. `ShareCard.kt:84-104`.
15. Home preview of low battery shows the real percentage ("Battery is at 80%, antennae red"). `Home.kt:67`.
16. Home shows "Usage access is off" while access is granted but the first poll has not landed. `Home.kt:234`.
17. Goal or name changes reach the pet and notification only on the next signal change. `OverlayService.kt:66`.
18. "Day N together" counts 24 h blocks, not calendar days. `AppViewModel.kt:114`.
19. Backfilled days are judged against today's goal. `DayCloser.kt:26`.
20. `scrollConsent` is saved but never read: enabling the service from Android settings starts counting without the in-app disclosure.
21. Hardcoded "h m" strings and 18 missing plurals (lint).

## Likely, needs a device
- `addView` calls (arena, editor, aim, effects) are unguarded; revoking overlay permission while running may crash.
- `refreshBounds` only subtracts the bottom nav inset; landscape side bar and cutout ignored.
- Apps that do not report scroll delta send -1, so every swipe reads as "Down".
- Sprite sheets decode on the main thread; first swipe may stutter.
- OEM autostart intents verified on no brand (code says so).

## Release readiness
- Placeholder applicationId, no keystore (release APK unsigned), contact email blank in privacy policy, no hosted URL.
- `app/build.gradle.kts:38-39`: comment says R8 off, code turns it on. R8 build never smoke tested. No resource shrinking.
- AccessibilityService is the biggest Play rejection risk (already accepted). Keep a build variant without it.
- Single PNG launcher icon, no adaptive icon.

## Tests and process
- All 132 tests are in core-brain. Zero for signals, data, overlay, app UI; bugs 1, 4, 6, 7 live there.
- No CI. Add `test lintDebug` on pull requests.
- task.md still says M1 is not device-verified and lists old deferrals; refresh it.

## Suggested order
1, 4, 5, 6, 7, 8 (small, one branch) → 2 → 3 → 9, 13, 15, 16 → store copy and release items.
