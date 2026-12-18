# Handoff 2026-12-18 (spider scroller)
## Done
- Speed bug: AppSettings.kt:1428 speed/pitch now always 1f at load (stale sound_speed=2x). Built + installed emulator. Unverified by playing a song.
- Rust Blender MCP: cloned tools/rust-blender-mcp (EL4CTEO, Apache-2.0), `cargo install --path crates/server` -> ~/.cargo/bin/rust-blender-mcp.exe v0.5.7. Bridge .pyd auto-downloaded (SHA ok). Blender 5.3 launched with `rust-blender-mcp launch --blender "C:/Program Files/Blender Foundation/Blender 5.3/blender.exe"`; drive with `rust-blender-mcp call '<json op>'` (Exec, Look, Render). NOT registered as claude MCP.
- sfw/forma = programming language, NOT 3D tool (verified twice).
- Blender scripts in tools/spider/: build_fur_spider.py (fur spider, Cycles, hair particles like ref/blender/fur.py), build_strand.py (seamless 512x2048 silk rope tile, 7 fibres, fuzz, branches, glass dew), build_web.py (orb web, not used, flat), build_spider.py (old non-fur).
- Assets in Opentune/app/src/main/res/drawable-nodpi/: spider_scroller.png (fur spider 1024, 581KB), web_strand.png (816KB).
- Code: ui/library/SpiderScroller.kt (new, BoxScope composable: drag spider down -> pull 0..1 -> ensureShown + listState.scrollToItem(target+headerRows), spring back, "n / total" pill, strand tiled, width grows with pull). Wired in LibraryHome.kt after Liked ListPageList (shows when storeReady && !searching && shown.size > PAGE_SIZE(50)).
## State
- Release build was started in background (log tools/build2.log): result UNKNOWN, not installed, SpiderScroller never compiled/seen on screen.
## Open (user's latest ask)
1. Spider v2: much cuter, better fur, more visual appeal (user image: current spider too grumpy/pale violet, thin legs).
2. Connect everything (re-render spider, strand, wire in app, check on emulator).
3. Then optimize: max detail, no quality loss, no jank (user: "so it doesn't call any setter"; likely means no lag/recompose per frame). TODO(measure).
4. Still open from before: Settings placement (gear removed), Library chips/Recents confirm (image 7), Library top gap + mini-player overlap, Apple A-Z pass.
