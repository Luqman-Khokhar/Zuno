---
name: zuno-signals
description: ZUNO phone signals — battery, screen on/off, per-app usage time, shake, clock — exposed through one SignalBus. Use for anything in :core-signals or when the brain needs a new input.
---

# Signals

Only this module touches Android APIs. Everything exits as an immutable `Signals` data class on a `StateFlow` (`SignalBus`). Brain never imports Android.

- **Battery**: `ACTION_BATTERY_CHANGED` cannot be manifest-registered; register dynamically in the service. Read the sticky intent once at start. Level = level/scale, charging via `EXTRA_STATUS`/`EXTRA_PLUGGED`, temperature `EXTRA_TEMPERATURE` is tenths of °C.
- **Screen**: dynamic receivers for `SCREEN_ON`, `SCREEN_OFF`, `USER_PRESENT`.
- **Usage**: `UsageStatsManager.queryEvents()` every 30-60 s while screen on (not real time, fine). Use `ACTIVITY_RESUMED/ACTIVITY_PAUSED` (`MOVE_TO_FOREGROUND/BACKGROUND` below API 29). Derive today's total, top 3 apps, and "continuous use" (reset after a screen-off or idle gap; gap length = config). Never read content, only durations.
- **Permission**: `PACKAGE_USAGE_STATS` via `AppOpsManager` (`unsafeCheckOpNoThrow` on API 29+); grant is Settings > Usage access, no callback — re-check on resume. When missing, emit `usage = Unavailable` so brain and UI degrade (the onboarding "Later" path).
- **Shake**: accelerometer, register only while screen on, `SENSOR_DELAY_UI`, threshold + 2 spikes inside ~500 ms (config), debounce.
- **Clock**: minute tick for night (00:00-06:00) and morning first-unlock; respect device timezone.
- Battery drain is a feature: unregister sensors/receivers when not needed, poll slower when screen off, nothing when off.
- Privacy: no network code in this module. Ever.
