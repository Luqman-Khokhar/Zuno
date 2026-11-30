---
name: zuno-compose-ui
description: Rebuild ZUNO's 9 designed screens in Jetpack Compose — tokens, fonts, per-screen checklist, states, accessibility. Use for :feature-app-ui. Replaces the web ui.md rules for this project.
---

# Compose UI

Spec = `docs/design-screens/NN_*.dc.html`. Read layout, exact copy, colours, sizes, and the `renderVals()` script (state + tap behaviour). Don't run the HTML. Tokens/fonts: see zuno-spec. Bundle Baloo 2 + Nunito in `res/font` (offline). Custom `ColorScheme` from tokens; no default Material purple. Strings go in `strings.xml` (no hardcoded English). Touch targets >= 48dp preferred, never < 44dp. `contentDescription` on icon-only controls. Respect reduced animation (animator duration scale). Real components only, state hoisted to a ViewModel.

## Screens
01 Welcome: tap pet -> hop + bubble cycles 4 lines. CTA "Meet your buddy".
02 Name: label + field (max 14), chips Buddy/Bubu/Pixel/Antu, live "Hi, I'm X!". Step 1 of 4.
03 Overlay permission: story "Let me out!" -> real Android settings intent (the sheet in the file is a mock) -> on return re-check, pet jumps out -> Continue. Step 2.
04 Usage access: copy + privacy note, "Connect feelings" / "Later" (never blocks). Step 3.
05 Goal: 2h/3h/4h/Custom, pet reaction text changes. Step 4. "Start living together".
06 Live on phone: NOT an app screen — it is the overlay spec (see zuno-overlay): walking pet, status bubble, hide/"Bring him back".
07 Home: mood card + reason, Mood/Energy/Health, screen time vs goal + top 3 apps, streak line, settings gear.
08 Closet: 8 items, 2 start unlocked; locked shows requirement.
09 Share: weekly card 9:16 (good/rough), "Share to story", "Save". Render card to bitmap (see zuno-data).
Bottom nav: Home / Closet / Share.

## Every data surface ships
loading, empty, error+retry, partial/truncated visible, success. Add the state the design omits: Home with usage access skipped (CTA to connect). Onboarding-done flag in DataStore decides start destination.
