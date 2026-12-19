---
name: neptune-mood-screen
description: NepTune mood-pick screen + Blender fur creature state and user expectations
metadata:
  type: project
---
Mood screen route "vibe" (MoodScreen.kt) exists with flat 2D creature. User wants Blender-rendered cute fur creature (ref/blender/fur.py, Blender 5.3 installed) matching Pinterest reference, plus song recs by mood. sfw/forma is NOT Blender. **Why:** user angry at flat look. **How to apply:** render in Blender, ship sprites, be upfront about limits. See [[neptune-glass-project]].

## Update 2026-12-18
- Background render running: ref/blender/render_all.sh -> frames/f0..f29.png 4096px (resumable, ~12h est). fur.py args: mood out res.
- Play my mood wired in AppRoot.kt (untested on emulator).
- Reference videos catalogued in Obsidian/05-References/Reference-Videos.md; build order v5,v4,v3,v1 pending user choice.
- sfw/forma is a Rust language, not 3D; user wants max-quality fur matching reference, no 8K.

**Update 2026-12-18:** Blender frames done (12, f9-f11 colour-coded from f8; Blender must stay off, laptop overheated). App uses cutout webps mood_creature_{0..11}; Home has MoodCard + "Shuffle for my mood" (AppRoot playMood). Auto-reorder of library by mood not built.

2026-12-18 late: MoodPicks home shelf + moodSongs (liked random, not mood-matched); first-run Spotify dialog (prefs spotify_prompt); RubberBand capped 15%; PlayerSheet inset card w/ "Swipe down to hide" (INSET_DP=56). Unverified on device. See Obsidian/06-Handoffs.
