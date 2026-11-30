---
name: zuno-sprites
description: ZUNO character art in code — walk sheet playback, mood stills, code-driven idle/hop/blink/sway, antenna-tip tint, rig part splitting, art TODOs. Use for sprite rendering or art-pipeline work.
---

# Sprites

Assets: `assets/characters/zuno/` — `walk_sheet.png` + `walk_sheet.json` (16 frames, 256x256, one row, faces RIGHT, 18 fps, ~55 ms/frame, feet baseline stable ±3 px), `moods/*.png` (normal, low_battery, sleepy, zombie, crying, angry, side_view), `originals/` (refs, marketing render).

## Playback
Parse json (frames x,y,w,h,durationMs). Decode the sheet once, scale to display size at load (no per-frame scaling). Walk left = flip with `canvas.scale(-1,1)` about the cell centre. Body occupies ~x79-180, y37-223 of the cell: use for hitbox and to put feet on the floor (floor offset = (256-223)*scale).

## Hybrid animation
Walk = sheet. Everything else = code on a still: breathing scale 1.00<->1.03 (sin), hop = squash -> jump -> land with overshoot, antenna sway ±8°, walk bob, blink (swap eyes 120 ms every few seconds). No AutoSprite jump (rejected).

## Tint
Interim: swap mood stills. Target: separate antenna-tip layer drawn white/grey, tinted with `PorterDuffColorFilter(color, SRC_IN)` (flat) or `MULTIPLY` (keeps shading). Colours from zuno-spec table. Needs the rig split.

## Rig parts (free tools: Krita / Pixelorama / LibreSprite)
body (no face), L/R arm, L/R foot, 2 antenna stems, antenna tip (white), eyes (open, closed, half, swirly, angry, teary), mouths (smile, yawn, frown, open), props (nightcap, battery icon, steam puff, tear, phone).

## Art TODOs
low_battery has an unwanted steam puff (remove). zombie body has a gradient (make solid). walk sheet shows yellow tips only. No idle/jump art (code). No outfit/stage art yet — Closet needs layered parts first.

## Rules
Flat 2D, solid colours, dark purple outline stays (wallpaper contrast). Keep processing scripts in `tools/` (Python+PIL), never overwrite originals; write to a new file.
