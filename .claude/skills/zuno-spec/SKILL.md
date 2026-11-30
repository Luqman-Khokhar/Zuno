---
name: zuno-spec
description: ZUNO product source of truth. Use before any ZUNO feature work to check scope (Phase 1 only), the mood table, colour/font tokens, UI copy, unlock rules and locked decisions. Read docs/HANDOFF.md for the full text.
---

# ZUNO spec

Full text: `docs/HANDOFF.md`. Screens: `docs/design-screens/` (9 `.dc.html` files, read as a spec, never run). Art: `assets/characters/zuno/`.

## Scope guard
Phase 1 = overlay pet only. Android only, Kotlin native, min SDK 26, no game engine. NOT in Phase 1: launcher, icon grabbing, app blocking, accounts, friends, store, evolution art, Accessibility-service tricks. If a request touches these, stop and ask.
Order: M1 pet lives on phone, M2 battery+time, M3 usage, M4 app UI, M5 polish+release. Start with the lowest unfinished milestone.

## Modules
`:app` `:core-signals` `:core-brain` `:feature-overlay` `:feature-app-ui` `:data`. Flow: Signals -> Brain -> Overlay, Storage <-> App UI.

## Moods (locked) — antenna tip colour
normal #FFE14D | low battery #B3262E | exhausted #F28C38 | zombie #7A3FD1 (grey-green body) | sleepy #8EC9FF (nightcap) | angry #FF4A2E (body #FF7A90, steam) | sad #A9B9C9 | crying #2FA8FF.
Body shape never changes between moods. Scroll escalation: normal -> exhausted (warning) -> zombie (punishment).

## UI tokens
bg #F6F1FF | ink #2A1B47 | muted #5A4B75 / #6B5C86 | primary btn #3B1F6E | accent #6A3FD0 | yellow #FFD93D | cream #FFF6DF | track #EEE5FF | border #CDBAF5 / #E3D7FB. Fonts Baloo 2 (headings), Nunito (body). Touch targets >= 44dp.

## Copy rules
App name shows as ZUNO (design has [APP NAME] placeholder). Store title "ZUNO: Screen Time Pet". Privacy line: he sees time per app, never content, all data stays on the phone. Usage-access step always has "Later". Closet items unlock by habits, never payment.

## Decided
- Low-battery threshold is **dynamic (user setting), default 5%**. Overrides the <15% in the handoff table.
- No domain yet. Dev `applicationId` placeholder `com.luqmankhokhar.zuno`; real id chosen at production time.

## Open conflicts to confirm with owner (do not silently pick)
1. Mood priority when signals overlap (proposed in zuno-brain).
2. Slow/yawn tier (<20%) from the reaction catalogue: keep as configurable or drop.
3. Design sample data: "Day 6 together" vs "4-day streak" — sample data only.

## Owner context
Luqman: full-stack (React/RN/MERN), new to native Kotlin and game dev. Explain an Android concept in 1-2 lines the first time it appears. Budget phones (Infinix, Tecno, Xiaomi, Oppo, Vivo); modest laptop, keep builds light.
