# Zuno Block game plan (picks 1, 2, 4)

Written 2026-12-03. Status: owner accepted slingshot with a Settings choice between slingshot and flick (both modes); steps A, B and C built and tried on the Infinix (not committed); D built and tried on the Infinix (editor, saving, pads in a round, second page, closing over another app). E built and tried (buy, equip, sparkle trail, dust puff): star shop at the bottom of the Closet; star colours not done. Pads show during rounds and in the editor only. Only rounds that run to time-up pay or set a best; rounds scoring 0 use no paid slot. Rounds start and end by double-tap; the notification button is not built. Estimates are rough.

## Game mode (replaces rounds on the real home screen, 2026-12-04)
Double-tap in Zuno Block opens our own full screen with copies of app icons, shuffled into endless 30 s levels with powers given automatically. The real home screen cannot be rearranged by an app and is left alone. Each level has a score target: pass it to save progress and bank the stars, miss it and retry the same level. The sections below describe the earlier design; scoring, pay limit and shop still apply.

## Goal
Make throwing Zuno at your own home screen a short game worth repeating, without turning a screen-time pet into one more time sink.

## Core loop
Double-tap Zuno on the home screen (or use the notification button) -> 30 s round -> sling him, grab stars off the icons, chain bounces -> score and stars earned -> spend on rewards.

## Design decisions (proposed)
1. **Slingshot during a round.** Pull back from where he sits, a dotted arc shows the path, release to launch. With free dragging he could simply be carried to every star. Outside a round, drag and throw stay as today.
2. **Stars count only in flight.** A new throw is allowed once he lands, or one mid-air "second jump" per flight (tune in testing).
3. **Combo.** Each star or new icon bounce in one flight raises the multiplier (x1 to x5). Landing on the floor resets it.
4. **Stars:** yellow 10 points, gold 50 (high, hard spots). 3 on screen at a time, spawned just above icon tops or in gaps, never under the pet, never in the status bar.
5. **Round ends** on timer, leaving the home screen, screen off, or a call. Page swipe keeps the round and respawns stars.
6. **Healthy limits.** Only the first 5 rounds a day pay stars; later rounds are practice. Under goal yesterday = double stars today.
7. **No accessibility changes.** Positions only, as disclosed now.

## Technical design
| Piece | Where | Notes |
|---|---|---|
| StarGame (spawn, collect, combo, timer, score) | :core-brain, pure Kotlin | seeded Random, unit tests |
| Flight events and bounce material | :core-brain PetMotion | report block hits and landings; per-block restitution and friction; swept check so fast throws cannot skip a star |
| Slingshot input | :core-brain math, :feature-overlay PetView | launch velocity from pull, capped by MAX_THROW; arc from the same gravity constant |
| GameLayer window (stars, arc, score, effects) | :feature-overlay | one full-screen overlay, FLAG_NOT_TOUCHABLE, window alpha <= InputManager.getMaximumObscuringOpacityForTouch() so touches reach apps on Android 12+; exists only during a round or pad editing |
| Frame rate | PetOverlay | 60 fps during a round only, current rates otherwise |
| Star wallet, best score, daily rounds | SharedPreferences store | move to Room with the rest later |

## Phase 2 of the plan: power icons
Pads: trampoline (bounce 1.0), ice (almost no friction), sticky (stops dead), lava (launches him up, breaks combo).
Edit mode from Settings: icons get outlines, tap to cycle the pad. The layer is touchable only while editing, with a visible Done button.
**Limit:** we only know positions, so a pad belongs to a spot on the grid and appears on every home page with an icon there. Binding it to an app would need icon names and a new disclosure.

## Phase 3 of the plan: rewards
Start with things drawn in code, no new art: flight trails, landing bursts, star colours. Prices e.g. 100 / 250 / 500 stars.
Outfits in the Closet need art that does not exist yet. The Closet says "Unlocked by healthy habits, never by paying": keep that, stars come from play and habits only, never money.

## Build steps and gates
| Step | Work | About | Gate before next step |
|---|---|---|---|
| A | Check layer touch pass-through on the Infinix; livelier Block-mode bounce; slingshot with arc | 1 day | owner finds throwing fun; apps still tappable |
| B | StarGame + layer + stars, combo, timer, score | 1-1.5 days | 10 rounds on the phone without a stuck or unreachable star |
| C | Result card, best score, daily pay limit | 0.5 day | counts survive restart and midnight |
| D | Power pads + edit mode | 2 days | pads behave on two home pages |
| E | Wallet, trails and bursts, unlock screen | 2 days | buy and equip works |

## Done criteria for every step
Unit tests and assembleDebug pass, tried on the phone, Zuno Free unchanged, checker agent run, Play listing and policy still accurate.

## Risks
- Round lowers frame rate or battery on low-end phones: measure in step B.
- Overlay layer blocks touches on some Android builds: step A tests first.
- Stars unreachable on sparse or very full pages: spawn from simulated arcs if testing shows it.
- Accessibility review risk grows as the feature becomes a headline game.
- Icons near the very top cannot be landed on today: never spawn a star that needs it.

## Open questions for the owner
1. Slingshot during rounds, or keep flick-throw?
2. Daily paid rounds: 5 right?
