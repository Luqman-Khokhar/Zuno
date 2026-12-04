# ZUNO — task state

Read docs/HANDOFF.md (source of truth) and .claude/skills/zuno-spec/SKILL.md first.

## Goal
Android overlay pet (Kotlin native, min SDK 26) that lives on top of the phone screen and reacts to battery, time and usage. Phase 1 = overlay pet only.

## Decisions
- Skills/agents are project-local (.claude/). Reused globals: git-commit, github-personal, mirror-android, ponytail(-review); agents Plan, checker, cavecrew-*.
- Commits: one line, no AI mention, `type: what`. Feature branches only, push needs owner YES.
- Repo: github.com/Luqman-Khokhar/Zuno, main has first commit. Working branch: feature/project-setup.
- UI spec = docs/design-screens (rebuild in Compose). Art = assets/characters/zuno.

- Package id: no domain yet. Dev placeholder `com.luqmankhokhar.zuno` (set `applicationId` once, change before production release; keep code namespace separate so the swap is cheap).
- Low-battery threshold is user-configurable (settings), default 5%. Not a fixed constant; lives in brain config + DataStore. Catalogue tiers (<20% slow/yawn, <5% panic) become configurable offsets or are dropped; confirm when building M2.

## Open (ask owner)
- Mood priority order (proposal in zuno-brain).
- Gradle project created (AGP 8.12, Kotlin 2.1.20, Gradle 8.14.3). M3 code written (UsageMath + UsageReader, exhausted/zombie/sad moods, goal prefs, usage-access button; crying/angry/shake not built; exhausted+sad have no art so use walk sheet). M2 code written (core-signals SignalBus, MoodResolver low-battery/sleepy, mood stills; overheat/charging art not done; priority low-batt > sleepy > normal still unconfirmed). M1 code written: :core-brain (PetMotion + tests), :feature-overlay, :app. Since verified on Infinix X6880.

- M4 code written on feature/m4-app-ui: :feature-app-ui (Compose onboarding 5 steps, Home/Closet/Share tabs, Settings, OEM guide), live notification text, PetStats (+tests), top-3 apps. Builds + unit tests pass; NOT run on a device. Share export and streak/unlock logic since built. Deferred: closet outfit art, settings size/speed/sleep-hours/ignored-apps, OEM heartbeat detection, notification face icon, DataStore move (still SharedPreferences). OEM intents unverified per brand.

- SCOPE CHANGE (owner, 2026-12-01): ship ONCE when the app is fully complete (no early launch), and scroll tracking is IN scope. Opt-in AccessibilityService (:core-signals ScrollTrackerService) counts swipes per app and Instagram reels (no screen content read), pet looks up/down on swipes, reel count drives mood + Home. Accepted risk: Play AccessibilityService review, privacy policy/Data Safety/onboarding copy must be rewritten before release. Instagram Reels id `clips_viewer_view_pager` verified on Infinix X6880; other apps count swipes only. Steps: 1 counter+store (done, device-verified), 2 pet eyes follow swipes, 3 reel-driven moods, 4 Home count + consent screen + policy.

- Scroll animations (owner, 2026-12-03): while scrolling tracked apps he sits and watches in every mood; mood art returns when he walks again. 6 swipes in 5 s = spin, fall, knocked out, get up. Replaces the old lean and the planned look_up/look_down stills. Sheets built by tools/process_grid.py from GPT grids. Device-verified on Infinix X6880 (Instagram Reels).

- Play modes (owner, 2026-12-03): Settings "How he plays": Zuno Free (default, full size, no collisions) or Zuno Block (small, default-launcher icons are solid via accessibility, own disclosure dialog, launcher added to service packages only while active, positions never stored). Policy/listing text updated. Verified on Infinix XOS only.

- Zuno Block game (owner picked Star Hunt, power icons, rewards on 2026-12-03): plan in docs/GAME_PLAN.md. Steps A (slingshot, Flick/Slingshot setting), B (Star Hunt rounds) and C (result card, best, bank, 5 paid rounds a day, double after under-goal day) built. D (icon powers + editor) built and phone tested; checker findings fixed (lava wall trap, BlockBus.editing keeps blocks while editor is up). E (star shop in Closet, trails and landing bursts drawn in GameLayer) built and phone tested. Aim line = PetMotion.preview (ghost copy; flight runs in fixed 1/60 slices so line matches at any frame rate), faded after first bounce, shorter in rounds, band shows strength, haptic at full pull (VIBRATE permission needed on the Infinix). Overlay reads yesterday's usage itself via UsageDays.

- Game mode (owner, 2026-12-04): double-tap in Zuno Block opens ArenaLayer (opaque, touchable, covers real home) with copies of random installed launcher icons (<queries>, no QUERY_ALL_PACKAGES), ArenaLevels scatters them and assigns powers, new level every 30 s for ever, 5 paid levels a day, break card every 10, Exit button, 60 s idle close, closes when another app opens. Replaces Star Hunt on the real icons. Manual power editor kept for normal Block mode. Power labels now glow + symbol badge. Real home icons are never moved. Built and phone tested. Levels have a score target (30, +10 a level, ceiling 200) in 30 s: win = stars banked and level saved (ZunoPrefs arena_level, kept across days), lose = Game over card, retry the same level; every level starts from a button, nothing auto-starts; break reminder in the win card every 10. Religious apps are never copied into the game (owner rule): word lists in feature-overlay/src/main/assets/religious_apps.json, matcher core-brain ReligiousApps; fails closed (no pictures) if the file cannot load. Unreadable apps give a null window root: IconScanner clears blocks after two such ticks.

- Mood meter (owner, 2026-12-04): Home shows a speedometer card (happy/tired/zombie) with when he gets back to happy and what makes him worse, from core-brain MoodForecast. Scroll-caused moods name the app, count and limit. Scroll and daily-goal moods only clear after midnight, then sleep until 6.

## Done criteria per milestone
M1: overlay permission, foreground service, pet-sized overlay, walk sheet playing, walks + turns at edges, tap bounce, drag+gravity, tested on a low-end device.
M2: battery/time signals -> moods. M3: usage + escalation + goal. M4: onboarding + 3 tabs + notification + OEM guide. M5: share card, streaks/unlocks, privacy policy, Play listing.
Before calling a milestone done: checker agent.

## Audit fixes, rest (2026-12-04)
Owner: fix all remaining audit findings on fix/audit-bugs, commit per batch, one push at the end. Batches: 2 pet restart, 3 overlay controls, 4 app bugs (9, 13-20), 5 copy/release/CI. Art and owner decisions (outfits, new moods, package id, keystore, contact email) stay open.
Decisions: auto-hide = phone in landscape, or foreground app is a game (needs usage access); hide for 1 hour leaves an edge tab; low-battery default stays 5%.
Done: tests + lintDebug + assembleDebug pass per batch, checker agent at end, phone check.
State: batches 2-5 built and phone checked (2026-12-04), R8 release smoke tested. Checker run, its 4 findings fixed (hold-then-drag, star bonus goal, nap cut by app open, share save crash). Waiting owner YES for the push. Share export not checkable until a full week of data. Reboot not tested.

## Done: audit fixes, batch 1 (2026-12-04, branch fix/audit-bugs)
Goal: fix docs/AUDIT.md findings 1, 4-8. Next batches: 2 (pet restart), then 3 (overlay controls).
Decisions: unlocks computed from best streak in history (no new storage); usage events read 12 h before the window and clipped; days with no sessions are not stored; below API 28 swipe delta comes from list position.
Done: unit tests + lintDebug + assembleDebug pass, checker agent run, phone check on Infinix X6880 (Android 15) 2026-12-04. Below API 28 path not checked on a device.
