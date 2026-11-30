---
name: zuno-overlay
description: Build/debug the ZUNO on-screen pet overlay — WindowManager overlay window, foreground service, touch/drag/gravity, frame loop, auto-hide, OEM-safe behaviour. Use for anything in :feature-overlay.
---

# Overlay

## Service
- Foreground service, `foregroundServiceType="specialUse"` + `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE">` with a plain-language value. Manifest: `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`.
- Start from a visible UI or a boot receiver; background starts are restricted on Android 12+. Verify boot start on API 34/35 before trusting it.
- Persistent notification: Zuno face + "<name> is <mood> · Today 1h 42m · Battery 76%". Return `START_STICKY`.

## Permission
`Settings.canDrawOverlays(ctx)`; if false launch `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` with `Uri.parse("package:"+pkg)`. Re-check in `onResume` — no result callback exists. On grant, start the service and play the "jumps out" moment.

## Window
- `WindowManager.addView` with `TYPE_APPLICATION_OVERLAY`, flags `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL`, `PixelFormat.TRANSLUCENT`, gravity TOP|START, **size = pet only**. Fullscreen window = blocks every touch on the phone. Never do it.
- Move by changing `LayoutParams.x/y` then `updateViewLayout`, at most once per frame and only when changed (cheap phones stutter).
- Status bubble (long-press): grow the same window briefly or use a second small window; remove it on dismiss.
- Remove the view in `onDestroy`; guard double add/remove.

## Loop
Custom `View`, draw sprite frames on `Canvas`, driven by `Choreographer`. 30 fps moving, 8-10 idle, 0 when screen off (stop callbacks on SCREEN_OFF, resume on USER_PRESENT). No allocations in `onDraw`. Clamp dt.

## Behaviour
Walk along the bottom, flip at edges. Floor = screen bottom minus nav/gesture inset. Tap = reaction; long-press = status bubble (mood, energy, health, today's time, "Hide him for 1 hour" -> edge tab "Bring him back"); drag = carry, release = gravity fall + bounce; drag to edge = hide. Gravity/bounce physics hand-written in dp/s.
Auto-hide for fullscreen video/games: no clean API — use a known-app list from usage events + the quick-hide gesture. Keep the list in config.

## Verify
Low-end device (Infinix X6880 via mirror-android / adb), not emulator. Check: touches pass through outside the pet, no jank while scrolling another app, service survives 1h, screen-off drops CPU to ~0.
