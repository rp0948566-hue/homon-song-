# Handoff 2026-12-19 (Honmoon ANDROID)
## Done
- Spotify-style Library face: Opentune/app/src/main/java/com/opentune/ui/library/LibraryHome.kt (libraryFace ~line 501). Chips row (Playlists/Artists/Smart/Spotify -> pager pages 1-4), sort row (PlaylistOrder, default Most played) + list/grid toggle, Liked Music + Downloads rows, playlists, followed artists. Pin icon via new `pinned` param on PlaylistRow/PlaylistLine/ActionLine. Grid = 3-col chunked Rows.
- Release build OK (2m32s), installed + launched on emulator, screenshot seen (tools/lib_shot.png).
## Verified / unverified
- Verified: list mode renders (chips, sort row, Liked pinned, Downloads).
- Unverified: grid mode, sort menu, playlist/artist rows (emulator has no playlists), chips tap navigation.
- Not done: song-too-fast (user: emulator only, real phone unknown; measured 1.0x earlier), fast Spotify import (Rust), open questions (threshold 25, Settings spot, mini-player overlap).
## Notes
- Sort label shows real order ("Most played"), not "Recents": no recents order exists for playlists.
- Uncommitted: LibraryHome.kt, SpiderScroller.kt, Obsidian notes. Don't commit tools/rust-blender-mcp or tools/*.png.
