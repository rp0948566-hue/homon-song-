---
name: neptune-glass-project
description: NepTune (Opentune) clone in song/Opentune; user wants Apple liquid-glass look; app already has glass + Apple Music layout
metadata:
  type: project
---
Clone song/Opentune, branch apple-music-style, emulator AVD kharcha36. Only edit: PlayerScreen.kt playerGlassButtons (no visual win yet).
**Why:** user wants Apple Music player with real Liquid Glass feel; was frustrated by flat result and token waste.
**How to apply:** read Obsidian/06-Handoffs/Next Session Note.md; ask user for exact spec; small steps; never blind-tap emulator.

**2026-12-18:** App renamed Honmoon (mobile modules), oni icon, Shazam pill removed, Podcasts forced off in AppRoot.kt:172/HomeScreen.kt:194. Launch: `am start -n com.opentune/.icon.Classic`.

- 2026-12-18: /appledesign full pass coded (AppleMotion, AppleTypography, pressable, AppleCoverStage), gated on ui.appleLook. Queued: voice-reactive creature in recognize circle; hex dark bg all pages. See Obsidian/06-Handoffs.
- 2026-12-18: Apple pass 2 + Explore seed rows coded; see Obsidian/06-Handoffs/LATEST-HANDOFF.md
