# Handoff 2026-12-18
## Done
- ref/blender/fur.py reworked: 60k parents x30 children, hair .36 long, tip-light root-dark gradient (Hair Info Intercept), short fur near eyes via vertex group 'len' (psys.vertex_group_length/density), furry ear brows, eyes proud of fur + bigger when happy, saturated colours, world .2 + 3 area lights, args: mood out.png res.
- Renders: 2048 frame = 5.6 min CPU (GPU not used). 1024 = ~2.5 min. Fur still reads soft/velvet at 1024 vs reference (long visible strands, bright tips).
- FINAL RENDER RUNNING: ref/blender/render_all.sh -> frames/f0..f29.png, 4096px, mood i/29. Resumable (skips existing). frames/ALLDONE when finished. Est ~25 min/frame (~12 h). TODO(measure) real per-frame time from frames/start.txt vs last.txt.
- Play my mood WIRED: Opentune/app/src/main/java/com/opentune/ui/AppRoot.kt (page "vibe", ~line 959) searches moodQuery via MusicRepository.search SONGS -> vm.playAll(source="Mood"). Compiles; NOT emulator-tested.
- Reference videos analysed: Obsidian/05-References/Reference-Videos.md (+ sheets s1-s5).
## Decisions
- forma repo (sfw/forma) = Rust programming language, NOT Blender/3D. Use real Blender 5.3 headless.
- No 8K/15K (days per frame, phone can't show). 4096 master.
- App plan: crossfade between mood frames by slider.
## Open
- Check f0.png vs reference (strands, tip rim, black glossy eyes). If off, kill render (taskkill blender + render_all.sh), tune fur.py, restart.
- Downscale frames (e.g. 1024 webp) into app res, replace Canvas in MoodScreen.kt Creature.
- Build order of reference videos: v5 mini->full player expand, v4 animated playlist card, v3 vinyl carousel, v1 floating album cards (user to choose).

## 2026-12-18 Home reference rebuild (v3)
Done (verified by emulator screenshot, debug build):
- ui/home/RefHome.kt: RefTitle 26sp bold, refPageBackground (grey #EDEDEF, light only), RefTopBar (black record icon->settings, white "Shazam & Learn" pill->recognise), shadows on flags/popular, shortcut tiles 130x95 with round badge, coral middle.
- ui/home/VinylShelf.kt: big sleeve 156dp, white shadow slab, per-item progress from layoutInfo (graphicsLayer: record slides out + sleeve lifts), tap plays.
- ui/home/RefBottomBar.kt (new): notched white bar, red selected icon, black round Search. Used in AppRoot.kt dock branch when theme light; mini player above it (fillMaxWidth + height CHROME_MINI_HEIGHT; without height it filled screen).
- AppRoot: TabPillBar hidden on Tab.HOME.
Perf: emulator debug median 32ms (~30fps), 32% janky. Shadows NOT the cause (removed, no gain, reverted). Emulator is 60Hz; MainActivity already picks max refresh.
Release build attempt: needs TDLib (build-android.sh is Linux-only; no php/gperf/make, WSL has no distro). Workaround tried: assembleRelease -PuniversalOnly=true -x checkTdlibLibraries; lint crashes (':core:lintVitalAnalyzeRelease' For input string "37.1"); retry with -x lintVital* was interrupted. Unverified: release smoothness, other tabs with new bar, tap-to-play, dark theme.
Open: recents has only 1 song so shelf cannot scroll in emulator; user garbled msg ended "Me up only one" (maybe wants more sleeves/fallback to show several).
