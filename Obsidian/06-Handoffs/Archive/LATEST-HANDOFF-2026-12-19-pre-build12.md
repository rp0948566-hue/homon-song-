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


## 2026-12-19 (Atmos + Apple glass)
Done (built OK, build log tools/kb/build.log):
- Atmos mode: core/.../playback/dsp/AtmosStage.kt (120Hz mono-bass split, widened highs 1.5x, 4 early reflections, 60ms ramp), AudioDsp.kt (DspParams.atmos, tone stages, ATMOS_HEADROOM_DB=4), PlaybackSettings.atmos (AppSettings.kt), PlaybackService passes atmos. Tests AtmosStageTest pass.
- UI: PlayerScreen.kt AtmosButton + DolbyMark (before dislike); SourceQualityBadge.kt label "· Dolby Atmos on". Verified on emulator (blue button, label).
- Mini-player back button: PlayerParts.kt MiniRow/MiniNext (always shown, dim 0.38/0.4 when no previous); Apple glass 38dp circles when appleLook.
- Glass: Poster.kt appleGlassFace richer (sheen, bottom glow, rim); PlayerButtons.kt AppleRing = glass circle per transport button; RefHome.kt MoodCard body alpha .62 when apple.
Unverified: last build (bgwrbkufe) NOT installed/screenshotted; adb appledesign on not sent; Atmos sound/bass crackle not heard (emulator only); title squeezed by 4th button.
Not started: Home mood-set shelf, haptics pass, Search items below.
New asks (next): (1) Search keyboard Popup leaves empty gap at bottom -> bottom-anchored typewriter keyboard exactly like Dicto reference video; (2) tap search bar -> search page rises up w/ mini player, keyboard interactive (Apple polish); (3) mic in search bar = in-place SpeechRecognizer, no redirect; remove "What's this song?" recognize page + buttons/entries navigating to it.

## 2026-12-19 (late) Search cleanup + mini-player glass + Atmos chip
Done (Opentune/app/src/main/java/com/opentune/ui/):
- Removed "What's this song?" page: AppRoot.kt route+onRecognize+long-press gone, Link target now just closes player; Home Recognise tile gone (onRecognize null); BottomChrome.kt recognize tip disabled. RecognizeScreen.kt kept (ListenOrb shared with widget RecognizeCard).
- Search: mic in bar = in-place SpeechRecognizer (search/SpeechInput.kt, wired in SearchScreen.kt). Custom TypewriterKeyboard DELETED; system keyboard shown (keyboard?.show()). User wanted default phone keyboard.
- player/PlayerParts.kt: mini-player play + prev/next now dark scrim + appleGlassFace (apple look); Atmos on => glass chip with DolbyMark in mini row.
Verified: release build ok, installed on emulator; Home + mini-player screenshot ok (chip, glass buttons visible).
Unverified: mic STT (no emulator mic), system keyboard in Search, mini-player back-btn look on phone.
Open: haptics/press feel on mini-player buttons + every click (user: "every click feels Apple"); rise-up animation on search tap with system keyboard; Home mood shelf; Atmos crackle check (ATMOS_HEADROOM_DB in AudioDsp.kt).

## 2026-12-19 mood-set shelf + glass icon
- Done: MoodSetShelf (RefHome.kt, before MoodSetShelf's neighbour MoodPicks) = 5 creature tiles ("Set your mood"), tap sets MoodState + onPlayMood(moodQuery); staggered spring pop-in. HomeScreen.kt item "ref-moodset" placed above "ref-popular". Compiles; NOT installed/seen.
- Done: default launcher icon = user's liquid-glass music-note art: res/drawable-nodpi/ic_launcher_foreground_glass.png, res/drawable/ic_launcher_background_glass.xml (#E9EDF7), mipmap-anydpi/ic_launcher.xml points to them (other icon variants untouched).
- In progress: release build bnpyoorw1 (log tools/build8.log) running at handoff; APK app/build/outputs/apk/release/app-release.apk.
- Next: after build, start QR server (python qr-share/server8081.py, serves /Honmoon.apk on :8081, LAN IP baked at start), give user link; adb install to emulator and check Home shelf + icon.
- Not started: haptics pass, Search rise-up, phone check of mini-player/Atmos.
