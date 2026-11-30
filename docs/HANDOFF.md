# ZUNO — Phone Pet App · Project Handoff

> App name: **ZUNO** (confirmed by owner). Store title suggestion: "ZUNO: Screen Time Pet". Other apps already use the name Zuno (an Indian insurer, a media player, a pet-lovers community app), so always use the descriptor in store listings and a unique package id such as `com.<yourdomain>.zuno.pet`.
> Owner: Luqman · Platform: **Android only (Phase 1)** · Language: **Kotlin (native)**

This file is the single source of truth for building the app. Read it fully before writing code.

---

## 1. The idea in one line

A cute purple creature that **lives on top of the user's phone screen**, walks over their apps, and **reacts to how they use the phone**: battery, time of day and screen time / scrolling.

**Hook:** "Your phone habits, as a pet." Users share their pet's state ("my habits turned him into a zombie").

**Phase 1 = overlay pet only.** No custom launcher, no moving real app icons, no accounts, no multiplayer, no app blocking, no store.

---

## 2. Competitors and our gap

- **Screen-time pets** (Uuumi, Yeti, Palli, Goblingo, Sheepy, Chinchillers…): mostly iPhone-only; the pet lives *inside* the app.
- **Shimeji-style overlay pets** (Shimeji: Screen Buddies, Shijima…): walk on screen but are pure decoration and know nothing about usage.
- **Our gap:** Android overlay pet **plus** real usage/battery awareness **plus** mood and evolution. Strong fit for the Android-heavy South Asian market.

---

## 3. Character: Zuno (mascot)

- Chubby, round, lavender-purple (#C9A6F5-ish) body, **dark purple outline**, solid **cream belly**, big dark eyes, two antennae with round **tips that change color by mood**.
- Style: **flat 2D, solid colors, no gradients** (for clean scaling and runtime recoloring). Soft 3D render is for marketing only.
- **The body shape stays the same in all moods.** Only the face, antenna tips, small props and, for angry, the body color change.

### Mood and antenna color map (locked)

| Mood | Trigger (initial rules, tune later) | Antenna tips | Body | Extras |
|---|---|---|---|---|
| Normal / happy | default; healthy usage | Yellow `#FFE14D` | Purple | — |
| Low battery | battery < 15% | Dark red `#B3262E` | Purple | small empty-battery icon |
| Exhausted | 1–2 h continuous use | Orange `#F28C38` | Purple | sweat drop, dark circles |
| Zombie | 3 h+ continuous / heavy social | Purple `#7A3FD1` | Grey-green tint | swirly eyes, tiny phone |
| Sleepy | 00:00–06:00 & phone in use | Soft blue `#8EC9FF` | Purple | nightcap between antennae |
| Angry | phone shaken hard | Fiery red `#FF4A2E` | **Red/pink** `#FF7A90` | steam puff |
| Sad | over goal / skipped breaks | Grey-blue `#A9B9C9` | Purple | — |
| Crying | sad for a long time / ignored | Bright blue `#2FA8FF` | Purple | tears, shaking lines |

Escalation for scrolling: **normal → exhausted (warning) → zombie (punishment)**.

---

## 4. Assets (in `assets/characters/zuno/`)

- `walk_sheet.png` + `walk_sheet.json`: **16-frame side-view walk cycle**, 256×256 per frame, single row, facing **right** (flip to walk left). Made with AutoSprite and checked: feet baseline is stable within ~3 px. The character occupies roughly x 79–180, y 37–223 inside each cell.
- `moods/*.png`: 256×256 transparent stills: normal, low_battery, sleepy, zombie, crying, angry, side_view.
- `originals/`: high-res references: flat front, flat side, turnaround, mood sheet, soft render (marketing).

**Known art TODOs:** low_battery has an unwanted steam puff (remove it); the zombie body has a slight gradient (make it solid); idle and jump animations are missing (do them in code, see §6).

**Plan: hybrid animation.**
- Body motion (walk) = sprite sheet.
- Idle breathing, hop, squash and stretch, sway = **code transforms** on the still sprite.
- Antenna tip color = **runtime tint** (`PorterDuffColorFilter`) on a separate antenna-tip layer, once the character is split into parts (body, eyes, mouth, arms, feet, antennae, tips). Until then, use the mood stills.

---

## 5. User flow (designed and prototyped)

The design canvas with 9 clickable screens exists in Claude (owner's account). Summary:

**Onboarding (under 1 minute, no signup)**
1. **Welcome:** Zuno bobs; tap him and he hops and talks ("Hi! I want to live on your phone."). CTA "Meet your buddy".
2. **Name:** text field, default "Buddy", suggestion chips; live "Hi, I'm ___!".
3. **Overlay permission, as a story:** Zuno presses against the screen edge: "Let me out!" → button "Let him out" → Android *Display over other apps* settings → on return he **jumps out onto the home screen** (the wow moment).
4. **Usage access, as a story:** "I get sad when you scroll too much. Let me feel it?" Explains that he only sees time per app, never content, and all data stays on the device. Buttons: "Connect feelings" / "Later" (never block the user).
5. **Goal:** 2 h / 3 h / 4 h / Custom; Zuno reacts to the choice. CTA "Start living together".

**Daily use**
- Zuno walks along the bottom of the screen over other apps and turns at the edges.
- **Tap** → reaction. **Long-press** → status bubble (mood, energy, health bars, today's screen time, "Hide him for 1 hour").
- **Drag** to move, release → falls with gravity. Drag to the screen edge → hide.
- Persistent notification: Zuno's face + "Buddy is happy · Today 1h 42m · Battery 76%".
- **Auto-hide** during full-screen video and games.

**In-app (3 tabs)**
- **Home:** mood card + reason ("Battery at 8%, his antennae turned red"), Mood / Energy / Health bars, screen time vs goal, top 3 apps, streak ("3 more days under goal to evolve"). Gear icon → settings (size, speed, sleep hours, ignored apps, goal).
- **Closet:** 8 items unlocked by **habits, never by paying** (nightcap, headband, sunglasses: 7-day streak, scarf, hoodie, crown, Eid outfit, cape).
- **Share:** weekly story card (9:16), titles such as "Touch Grass Champion" or "Certified Doomscroller", 3 stats, "ZUNO · get your own buddy". Buttons: Share to story, Save.

Visual language: background `#F6F1FF`, ink `#2A1B47`, primary button `#3B1F6E`, accent purple `#6A3FD0`, yellow `#FFD93D`, cream `#FFF6DF`. Fonts: **Baloo 2** (headings) and **Nunito** (body). Touch targets ≥ 44 dp.

---

## 6. Architecture

Native **Kotlin**, no game engine.

```
[Signals] → [Pet Brain] → [Overlay Renderer] → screen
                ↕
            [Storage] ← [App UI (Jetpack Compose)]
```

**Signals (`:core-signals`)**: one `SignalBus` (`StateFlow`); nothing else touches Android APIs.
- Battery: `BroadcastReceiver` for `ACTION_BATTERY_CHANGED` (level, charging, temperature).
- Screen: `SCREEN_ON`, `SCREEN_OFF`, `USER_PRESENT`.
- Usage: `UsageStatsManager.queryEvents()` polled every 30–60 s (not real-time, which is fine).
- Shake: accelerometer, only while the screen is on.
- Clock tick for night and morning.

**Pet Brain (`:core-brain`, pure Kotlin, unit-tested)**
- Stats: Mood, Energy, Health (0–100). Rules live in a **config file** for tuning without code changes.
- Behavior: **state machine** (Idle, Walk, Sit, Sleep, Panic, Sulk, Dragged, Falling) plus **utility scoring** with randomness to choose the next behavior.
- The current mood maps to an asset or tint (table in §3).

**Overlay (`:feature-overlay`)**
- **Foreground service** (Android 14+: `foregroundServiceType="specialUse"` plus a Play Console justification).
- `WindowManager` view, `TYPE_APPLICATION_OVERLAY`, **window sized to the pet only** (never fullscreen, or it blocks all touches). Move it by updating `LayoutParams.x/y`.
- Custom `View` drawing sprite frames on a `Canvas`, driven by `Choreographer`.
- FPS: 30 while moving, 8–10 when idle, **0 when the screen is off**.
- Simple hand-written physics: gravity, edge collisions, throw.

**Storage and UI (`:data`, `:feature-app-ui`)**
- Room: daily usage summaries, streaks, unlocks. DataStore: settings, pet name, goal.
- WorkManager job at midnight: close the day, update Health and the streak, build the weekly card.
- Jetpack Compose for onboarding and the 3 tabs.

**Permissions:** `SYSTEM_ALERT_WINDOW`, `PACKAGE_USAGE_STATS` (Usage Access), `FOREGROUND_SERVICE` (+ `FOREGROUND_SERVICE_SPECIAL_USE`), `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`.

---

## 7. Known pitfalls (plan for them from day 1)

1. **OEM background killing** (Xiaomi, Oppo, Vivo, Infinix, Tecno: most of the target market). Add a guided per-brand "Allow autostart / no battery restriction" screen, or the pet dies after an hour.
2. **Play Store policy:** justify the overlay, usage access and special-use foreground service clearly; ship a privacy policy (all data stays on the device).
3. **Full-screen detection:** no clean API. Use a known video/game app list from usage events plus a quick-hide gesture.
4. **Stutter** from frequent `updateViewLayout` on cheap phones: test on a low-end device early.
5. Pastel purple can vanish on light or purple wallpapers. Keep the dark outline.

---

## 8. Milestones

1. **"He lives on my phone"**: project setup, overlay permission, foreground service, pet-sized overlay, walk sprite playback, walk along the bottom and turn at edges, tap bounce, drag and drop with gravity.
2. **Battery and time:** battery signals, antenna or mood changes (low battery, charging, overheating), night sleepy mode.
3. **Usage:** Usage Access onboarding, polling, stats engine, exhausted and zombie escalation, goal.
4. **App UI:** onboarding flow (§5), Home / Closet / Share tabs, notification, settings, OEM autostart guide.
5. **Polish and release:** weekly share card, streaks and unlocks, privacy policy, Play listing.

Start with Milestone 1 only. Module layout: `:app`, `:core-signals`, `:core-brain`, `:feature-overlay`, `:feature-app-ui`, `:data`. Min SDK 26.

---

## 9. Design screens (source of truth for UI)

`docs/design-screens/` has the 9 screens exactly as designed (390×844 phone frames):
`01_welcome`, `02_name`, `03_overlay_permission`, `04_usage_access`, `05_goal`, `06_live_on_phone`, `07_home_tab`, `08_closet_tab`, `09_share_tab`.

They are written in a design-canvas HTML format (`.dc.html`) and **won't render standalone**: they need the canvas runtime. Read them as a **spec**: layout (flex/grid), exact copy, colors, font sizes, spacing, interaction logic (the `renderVals()` script at the bottom of each file shows state and what each tap does). Image paths point to `assets/characters/zuno/`. Rebuild them in Jetpack Compose; don't try to run the HTML.

Key interactions in the files:
- 01: tap the pet → hop animation + speech bubble cycles through 4 lines.
- 03: "Let him out" → mock system sheet with switch → pet jumps out → "Continue".
- 05: goal options change the pet's reaction text and image.
- 06: scene chips (Normal / Battery 8% / 2 AM / 3h scrolling) swap the pet state; tapping the pet opens the status bubble; "Hide him for 1 hour" → edge tab "Bring him back".
- 07: tapping the pet cycles through all moods with reason text + stats.
- 08: unlocked items selectable, locked items show the requirement.
- 09: Good week / Rough week toggle swaps the share card.

## 10. Reaction catalogue (behaviour ideas to implement over time)

**Usage**
- 30 min nonstop scrolling → sits on screen, taps his wrist like checking a watch.
- 1 h → exhausted state (warning).
- 2 h → lies down and refuses to move until the app is closed.
- 3 h+ → zombie (swirly eyes, holds a tiny phone).
- App-specific: hides behind the screen edge on short-video apps, pretends to read on YouTube.
- Phone put down for 1 h+ → happy greeting jump when the user comes back.

**Battery**
- 100% / charging → full of energy, runs and jumps.
- < 20% → walks slowly, yawns.
- < 5% → panics, holds a tiny charger cable, begs.
- Plugged in → plugs himself into a charger and relaxes.
- Overheating → sweats and fans himself.

**Time**
- After midnight → nightcap, falls asleep on the screen; tapping him makes him grumpy.
- First unlock in the morning → stretches and yawns.
- Fridays / Eid → special outfits (local festivals make it feel personal).

**Physical**
- Shake the phone → angry (red body).
- Tap → small reaction; long-press → status bubble; drag → carry; release → fall with gravity and bounce.

## 11. Growth and evolution (Phase 1.5)

- Stages: **Egg → Baby (day 1) → Kid (day 3) → Teen (day 7) → Adult (day 14+)**.
- **Branching adult forms decided by habits** (all shareable, even the bad ones):
  - healthy habits → strong, glowing "cool" form
  - night scrolling → sleepy hoodie night-owl form
  - heavy social media → goofy zombie / "brainrot" form
  - always low battery → tired, messy form with a tiny charger
- Streak rule example: 7 days under goal → evolve to a better form.
- **Body shape stays chubby for now** (owner's decision). Fit/fat body variants are deferred.
- Art for stages/forms doesn't exist yet. Build the system with the current sprites and swap the art in later.

## 12. Phase 2+ ideas (do NOT build in Phase 1)

- **Fake icon grab:** the pet "picks up" a copy of a real app icon (read via PackageManager) and carries it around the overlay; tapping the carried icon opens the real app.
- **Hide-and-seek:** he grabs the user's most-used app icon and runs; the user must catch him.
- **Overlay mess:** drops fake leaves, sticky notes or snacks over apps, and the user swipes to clean them.
- **Sorting minigame** inside the app using the user's real app icons.
- **Optional "Chaos Mode" launcher** where he really rearranges icons. Never required: forcing a launcher switch drives uninstalls.
- Friends' pets, app blocking, more species, a premium 3D-rendered skin.
- Avoid Accessibility-service tricks for moving icons: unreliable across OEMs and often rejected by Google.

## 13. Asset workflow notes

- Character concept and moods were generated with ChatGPT image generation using the front view as the reference ("same character exactly… only change X").
- The walk cycle came from **AutoSprite** (side view input, 256 px), and its frames are well aligned.
- Rejected: a ChatGPT walk sheet (wrong angle, changed antenna color) and an AutoSprite jump (antennae cropped, invented a red tail). Do jump and hop **in code** (squash → hop → land).
- Owner prefers **free tools only**: Krita / Pixelorama / LibreSprite for cleanup and for splitting the character into rig parts.
- Parts to split later for the code rig: body (no face), left and right arm, left and right foot, 2 antenna stems, antenna tip (drawn white or grey so it can be tinted), eyes set (open, closed, half, swirly, angry, teary), mouths set (smile, yawn, frown, open), props (nightcap, battery icon, steam puff, tear, phone).
- Rig motions: breathing (body scale 1.00↔1.03), blink (swap eyes for 120 ms every few seconds), antenna sway (±8°), walk bob, easing with sin/overshoot.

## 14. Owner context

- Luqman: freelance full-stack developer (React, React Native, MERN; Laravel secondary), based in Lahore. New to native Kotlin and game dev, so explain Android-specific concepts briefly when they first appear.
- Development machine is a modest laptop, so keep builds light and avoid heavy tooling.
- Target users are mostly on budget Android phones (Infinix, Tecno, Xiaomi, Oppo, Vivo).
