---
name: zuno-release
description: ZUNO release readiness — OEM background-kill guidance, battery-optimisation prompts, Play policy justifications for overlay/usage/special-use service, privacy policy, store naming, signing. Use at M4/M5 or when the pet dies in background.
---

# Release

## OEM survival (Xiaomi, Oppo, Vivo, Infinix, Tecno)
Guided per-brand "Allow autostart / no battery restriction" screen after onboarding. Detect via `Build.MANUFACTURER`; open the OEM autostart screen with a known component intent, **always wrapped in try/catch** with fallback `ACTION_APPLICATION_DETAILS_SETTINGS` — component names change across ROM versions, verify on the real device. Prefer `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`; `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` needs a Play policy exemption — avoid. Detect pet death (heartbeat timestamp) and offer the fix.

## Play Console
Justify clearly: SYSTEM_ALERT_WINDOW (pet drawn over apps), PACKAGE_USAGE_STATS (time per app only, no content, on-device), FOREGROUND_SERVICE_SPECIAL_USE (continuous overlay pet; write the subtype + a video/steps for review). Data Safety form: no data collected/shared. Privacy policy URL required — all data stays on device. Check current target-SDK requirement before release. Re-verify policy text at submission time; it changes.

## Listing
Title "ZUNO: Screen Time Pet" (other apps use "Zuno"). Package id: dev placeholder `com.luqmankhokhar.zuno`; the real id (needs the owner's domain, not bought yet) must be fixed before first Play upload — it cannot change afterwards. Screenshots from real device.

## Signing / secrets
Play App Signing. Keystore + passwords never in the repo, never printed; use local `keystore.properties` (git-ignored) / env vars.
