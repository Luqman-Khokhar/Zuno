# Play Store listing draft

Status: DRAFT. Package id, policy URL and contact email are owner decisions (see bottom).

## Title (30 max)
ZUNO: Screen Time Pet

## Short description (80 max)
A tiny purple buddy walks over your apps and reacts to how you use your phone.

## Full description
Meet Zuno, a chubby little buddy who lives on top of your phone screen.

He walks across your apps, hops when you tap him and falls when you drag him. Hold him to see how he is doing, or hide him for an hour; he steps aside for games and sideways video. And he feels how you use your phone:

• Low battery? His antennae turn red and he slows down.
• Up past midnight? He puts on a nightcap and slows down.
• Hours of nonstop scrolling? He gets exhausted, then turns into a zombie.
• Stayed under your daily goal? You build a streak.

Share your weekly story card: "Touch Grass Champion" or "Certified Doomscroller".

PRIVATE BY DESIGN
Everything stays on your phone. No account, no ads, no tracking. Zuno sees how long you use apps and, only if you switch on scroll tracking, counts your swipes and reels. It never reads what is inside your apps.

PERMISSIONS, EXPLAINED
• Display over other apps: so Zuno can walk on your screen.
• Usage access: time per app only, to feel your screen time. Optional: Zuno works without it.
• Notifications: shows how he feels.
• Accessibility service (optional): counts your swipes and reels in a short list of social apps so he can get tired when you pass your own limits. In the optional Zuno Block mode it also sees where your home screen icons are, so he can play on them. It never reads text, names or messages.

## Category / tags
Lifestyle (or Health & Fitness). Tags: digital wellbeing, screen time, virtual pet.

## Permission justifications (Play Console)
- SYSTEM_ALERT_WINDOW: the pet character is drawn over other apps. This is the core feature. The pet window is pet-sized. A long press opens a small status card, and "Hide him for 1 hour" leaves a small tab at the edge. The pet hides by itself in games and on a phone held sideways. While the user aims, plays the game or sets icon powers, or while a bought effect is fading, full-screen layers (up to two while aiming) draw on top; they let touches pass through, except the game screen and the icon power editor, which have Exit and Done buttons. Never reads content.
- PACKAGE_USAGE_STATS: foreground time per app to compute screen time and mood. On-device only. No content, no upload. App is fully usable if the user skips it.
- FOREGROUND_SERVICE_SPECIAL_USE: continuous overlay pet. Subtype text in manifest: "Shows an animated pet character on top of other apps". Prepare a short screen recording showing the overlay pet + the persistent notification and the "Put him away" action.
- Package visibility: a `<queries>` entry for launcher activities only (no QUERY_ALL_PACKAGES). Game mode draws copies of app icons; held in memory, never stored or sent. App names and package ids are matched on-device against `assets/religious_apps.json` so religious apps are never used as game objects. The game screen is full-screen, takes touches, has an Exit button and closes after 60 s idle.
- POST_NOTIFICATIONS: the foreground-service status notification.
- VIBRATE: one haptic tick at full slingshot pull.
- AccessibilityService (Play Console declaration, high risk, expect review): optional wellbeing feature, off by default and enabled by the user in system settings after an in-app disclosure screen. Reads only package name, scroll direction, list position and the scrolled view id, only for 8 listed apps (see `res/xml/scroll_tracker_config.xml` `packageNames`). In the opt-in Zuno Block mode (own disclosure dialog) it checks which app is in front and reads the on-screen rectangles of tappable items of the default launcher (home screen, folders, app list), added to the service package list only while that mode is active; used live, never stored. Does not read text or content, takes no actions, does not perform gestures. Stores daily swipe and reel counts on-device only, never transmitted. Reviewers need steps and a screen recording of the consent screen, enabling the service, and the Home count. Honest risk: Play often rejects accessibility use that is not for accessibility; prepare an appeal and consider a build without the service.
- RECEIVE_BOOT_COMPLETED: brings the pet back after a reboot, only if the user had him on screen.

## Data safety form
Data collected: none. Data shared: none. Encrypted in transit: n/a (no network). Deletion: uninstall or clear storage.

## Assets still needed
Feature graphic 1024x500, 8 phone screenshots from a real device, 512x512 icon, privacy policy URL.

## Owner decisions before first upload
1. Real package id (needs a domain; cannot change after first upload). Dev placeholder: com.luqmankhokhar.zuno.
2. Host docs/PRIVACY_POLICY.md at a public URL and fill the contact email.
3. Generate the release keystore (keep it outside the repo, back it up) and fill keystore.properties.
4. Enrol in Play App Signing.
5. Verify current target SDK requirement and policy text at submission time.
