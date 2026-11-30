---
name: zuno-brain
description: ZUNO pet brain — stats, mood resolution, behaviour state machine, utility scoring, tunable config, evolution-ready model. Pure Kotlin, unit-tested. Use for :core-brain.
---

# Brain

Pure Kotlin module, **zero Android imports**. Core is a pure function: `step(state, signals, now, config, rng) -> state`. Inject clock + seeded RNG so tests are deterministic.

## Model
- Low-battery threshold is a config value fed from user settings, **default 5%**; never hardcode it.
- Stats Mood/Energy/Health 0-100. Rules + thresholds live in a config file (JSON/Kotlin resource), not in code.
- Behaviour state machine: Idle, Walk, Sit, Sleep, Panic, Sulk, Dragged, Falling. Next behaviour = utility scoring (weights from mood + signals + randomness), with cooldowns.
- Mood -> asset/tint via the locked table in zuno-spec.
- Reaction catalogue (handoff `10) is DATA: rows of `trigger -> behaviour id -> asset/anim`. Add rows, not branches. Missing art falls back to the mood still.
- Evolution-ready: keep `stage` (Egg/Baby/Kid/Teen/Adult) and `form` (cool/night-owl/brainrot/tired) fields in state, art-agnostic, ignored in Phase 1. Do not build evolution logic yet.

## Proposed mood priority (confirm with owner)
angry (timed, ~20 s) > low battery > sleepy (night + in use) > zombie (3h+) > exhausted (1-2h) > crying > sad > normal.

## Tests
JUnit, fake clock. Cover every row of the mood table, threshold edges (default 5% and a custom value), escalation order, night boundary 23:59/00:00/06:00, shake -> angry -> decay, usage Unavailable, config reload. No test = not done.
