---
name: spider-scroller-rust-blender
description: Spider scroller for Liked list; fur spider + silk strand made via rust-blender-mcp; state and traps
metadata:
  type: project
---

Spider scroller: SpiderScroller.kt wired in LibraryHome Liked page (uncompiled at handoff). Assets spider_scroller.png, web_strand.png in res/drawable-nodpi. Blender scripts in song/tools/spider/. Tool = EL4CTEO/rust-blender-mcp installed via cargo (user wanted "Rust Blender MCP"); sfw/forma is only a language, not 3D.

**Why:** user wants a memorable Apple-smooth jump through 8,000 liked songs; wants fur-creature level quality (like mood creature) and cuter spider.
**How to apply:** see Obsidian/06-Handoffs/LATEST-HANDOFF.md; start with build log check, then spider v2.

Update 2026-12-18 end: shipped+pushed 1c9c322. User chose ORIGINAL fur spider (not cuter v2; "do not overcute"), strand thread tile, no orb web. 64dp under header pill, hint bubble, list>25. Remaining: optimize, ask cut-off message.

2026-12-18: Android SpiderScroller optimized (derivedStateOf + draw-lambda reads), spring verified, uncommitted. Pending asks: song-too-fast (measured 1.0x), Rust Spotify import, Spotify-style Library layout. See Obsidian/06-Handoffs/LATEST-HANDOFF.md.
