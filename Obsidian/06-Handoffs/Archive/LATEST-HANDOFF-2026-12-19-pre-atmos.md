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

## 2026-12-19 typewriter keyboard
- Done: Opentune/app/src/main/java/com/opentune/ui/search/TypewriterKeyboard.kt (new): in-app typewriter keyboard from reference video (round ring keys, type bars strike, red backspace, suggestion strip, auto-correct on space w/ backspace undo, 123 layer, mic, palette from MaterialTheme surface luminance, key size from screen width). Wired in SearchScreen.kt: TextField readOnly (no system IME), keyboard in Popup when focused, contentPaddingIn param + local contentPadding = kb height. AppRoot.kt:902 named arg contentPaddingIn.
- Verified emulator (1st build): keyboard shows, but hidden under mini-player/bottom bar -> moved to Popup (rebuild b5gp6iymc, log tools/kb/build.log, NOT yet installed/seen).
- Unverified: typing, autocorrect, light palette, tablet width, paste/cursor mid-text (unsupported, shortcut).
- New asks not started: (1) emulator vs phone look + Apple-real button feel (haptics, press) via /appledesign; (2) Home: move "Popular Today" shelf below, add mood-set shelf under mood card that swaps songs instantly on mood pick.
