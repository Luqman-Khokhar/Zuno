---
name: zuno-data
description: ZUNO persistence and habits — Room daily summaries, DataStore settings, midnight WorkManager close-of-day, streaks, closet unlocks, weekly share card export. Use for :data and the share tab plumbing.
---

# Data

- **DataStore**: pet name, goal (ms), sleep hours, ignored apps, pet size/speed, onboarding done, hide-until timestamp.
- **Room**: DailySummary (date, total ms, top apps, goal, underGoal, worst mood), Streak, Unlock. Migrations from day one.
- **Midnight job**: WorkManager. Don't trust exact timing: on every run (and app/service start) catch up all unclosed days. Handle timezone change and device off at midnight. Job closes the day, updates Health + streak, builds weekly stats.
- **Unlock rules** (design): nightcap, headband = start unlocked; sunglasses 7-day streak; scarf 10 days on goal; hoodie 5 early nights; crown 30-day streak; Eid outfit festival; cape = evolve once. Unlock logic is pure and unit-tested; never payment.
- **Share card**: Compose card -> 1080x1920 bitmap -> MediaStore (Save) or `FileProvider` + `ACTION_SEND` image/png (Share). Titles by week result: "Touch Grass Champion", "Certified Doomscroller". Footer "ZUNO · get your own buddy". Date range from real data, not hardcoded.
- Privacy: all local, no network, no analytics SDK. Decide `allowBackup` deliberately.
