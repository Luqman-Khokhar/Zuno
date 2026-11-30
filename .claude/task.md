# ZUNO — task state

Read docs/HANDOFF.md (source of truth) and .claude/skills/zuno-spec/SKILL.md first.

## Goal
Android overlay pet (Kotlin native, min SDK 26) that lives on top of the phone screen and reacts to battery, time and usage. Phase 1 = overlay pet only.

## Decisions
- Skills/agents are project-local (.claude/). Reused globals: git-commit, github-personal, mirror-android, ponytail(-review); agents Plan, checker, cavecrew-*.
- Commits: one line, no AI mention, `type: what`. Feature branches only, push needs owner YES.
- Repo: github.com/Luqman-Khokhar/Zuno, main has first commit. Working branch: feature/project-setup.
- UI spec = docs/design-screens (rebuild in Compose). Art = assets/characters/zuno.

## Open (ask owner)
- Package id / domain.
- Low-battery threshold: <15% (table) vs <20%/<5% (catalogue).
- Mood priority order (proposal in zuno-brain).
- Gradle project not created yet.

## Done criteria per milestone
M1: overlay permission, foreground service, pet-sized overlay, walk sheet playing, walks + turns at edges, tap bounce, drag+gravity, tested on a low-end device.
M2: battery/time signals -> moods. M3: usage + escalation + goal. M4: onboarding + 3 tabs + notification + OEM guide. M5: share card, streaks/unlocks, privacy policy, Play listing.
Before calling a milestone done: checker agent.
