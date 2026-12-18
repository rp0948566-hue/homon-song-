# Handoff 2026-12-18 (/appledesign pass)

## Done
- /appledesign state file = `on` (~/.claude/skills/appledesign/state).
- Opentune/app/src/main/java/com/opentune/ui/theme/Expressive.kt: `appleLook()` composable + `AppleMotion` MotionScheme (critically damped springs by response: spatial 0.3/0.4/0.5s, effects 0.15/0.25/0.35s). `motionFor(expressive, apple)`.
- ui/theme/Theme.kt: `AppleTypography` (same sizes, size-specific tracking, tighter leading on large, bold titles); system sans when font=Outfit. Both MaterialTheme calls pass appleLook().
- ui/components/Motion.kt `pressable`: apple = scale<=0.96, stiffness 3900 down / 440 release, damping 1.
- ui/player/CoverStage.kt: `AppleCoverStage` (apple only): 1:1 drag, rubber band past ends, momentum projection (0.998), velocity handoff, swipe steps / tap plays.
- All gated on ui.appleLook; default look unchanged.

## Verified
- Release build EXIT 0. NOT installed, NOT checked on emulator.

## Pending (user request, verbatim intent)
- A: 3D fur creature (mood frames, red angry ball) inside "What's this song?" circle (recognize screen), ALL moods; reacts live to user's voice (mic level): eyebrows, eyes, face expression move. Nothing turned off.
- B: every page background = near-black with faint dark hex/honeycomb pattern (user image 3), all pages, Apple glassmorphism, /appledesign style.

## 2026-12-18 session (creature/hex/player pass)
Done (paths under Opentune/app/src/main/java/com/opentune/ui unless noted):
- recognize/RecognizeScreen.kt: ListenOrb disc+mark removed; mood Creature always shown, 3D sway, mic-level bounce (mood/MoodScreen.kt Creature(level=)). Verified at rest on emulator.
- components/HexBackdrop.kt: now plain 0xFF050507 (hex lines dropped on request); AppRoot.kt, home/RefHome.kt refPageBackground, home/RecommendedScreen.kt skip own bg under appleLook; player/PlayerParts.kt PlayerBackdrop early-returns hexBackdrop under appleLook.
- player/PlayerScreen.kt: bottom MorphPill hidden when apple && !queue; showSignal sheet suppressed under apple.
- core/.../playback/PlaybackService.kt applySpatial (Virtualizer+BassBoost, appleLook). Unheard (emulator).
- components/Poster.kt appleGlassFace (flat liquid glass for posterGlass). Built, NOT seen on screen.
- components/MarkRefresh.kt pull-refresh logo -> ring.
- mood/MoodScreen.kt moodSongs: no liked-random mix; gym uses GYM_CATEGORIES. AppSettings autoplay default false (SerialName autoplayOffByDefault). HomeScreen.kt MoodPicks shelf disabled (if(false)).
- NepTune -> Honmoon in code strings/folders + README prose. LICENSE (GPLv3) deliberately kept; package com.opentune + protocol ids kept.
Unverified: last build (bdxrgh04y, running in background at handoff) with all of the above after glass; mood button "not working" cause unknown; spatial sound; glass look.
Open: learning recs from repeated plays (not built), gym picks by user history (not built), Apple transport look, install + screenshot of final build.

## 2026-12-18 11:40 session
Done: mood shuffle verified on emulator (queue + "Playing from Mood"); moodSongs history weighting (artists played 3+ times float up; ui/mood/MoodScreen.kt); hex pattern gone: PlayerBackdrop (ui/player/PlayerParts.kt) apple branch = plain 0xFF050507 bg, no early return, full cover art still drawn (that was the missing cover); ArtworkPane cover no longer hidden by PlayerMorph.coverAway under appleLook; transport buttons in flat glass circles (PlayerButtons.kt AppleRing 72dp, appleGlassFace).
Verified on emulator: plain bg, glass circles, cover shows (debug-log build). Unverified: final release build (bhngnegoo) install.
Open (user asked, unstarted): see Next Session Note.

## 2026-12-18 Honmoon library/import cleanup
- Done (built release, installed, seen on emulator): release verified (player cover, star/more, transport circles OK); 6-tile shortcut grid removed (LibraryHome.kt, `others = emptyList()`); Library Playlists header "Import all" button (Spotify checkPlaylists(withMixes) + YtmSync.check(force); nothing connected -> SpotifyConnectActivity); empty-state "Import a playlist" row + Spotify-tab import cards removed; new Spotify + YouTube Music logo rows (ic_spotify, ic_youtube_music) in Playlists area (key playlists-sources).
- Home: VinylShelf.kt covers same size (lift removed), shelf strip 14dp under covers; HomeScreen.kt top settings circle removed (spacer instead).
- Kept: `import?link=` route + ImportScreen only for pasted/shared Spotify links.
- Unverified: tapping Spotify/YouTube rows + Import all (no sign-in on emulator); dead RefTopBar/Settings access from Home gone (Settings via Library gear).
- Open: taste-following feed/shuffle/playlists after import; "cat grey" mood shelf question; remove dead `if (false) item(...)` MoodPicks in HomeScreen.kt.

## 2026-12-18 (deck + taste gating)
- Done (built+installed, not seen: emulator has no history): `ui/library/ListeningDeck.kt` swipe deck (Tinder tilt, solid cards, 365-day ring, month picker, 2 cards/month ~35 total); entry card "Your year in cards" in ReplayPage.kt (hidden if no plays in year).
- Done (built+installed): HomeScreen.kt NOSTALGIA regex filters shelves unless HomeEngagement.weight>=0.3.
- Edited, BUILD INTERRUPTED (not compiled, not installed): HomeScreen.kt `hasTaste` (History.records>=25) hides ALL feed shelves, Vinyl fallback, Popular, Quick picks on fresh app; NOSTALGIA regex widened (new release|chill|feel good|snug|coffee|mood|romantic|bhojpuri|haryanvi|odia|serial|bgm|trance). New `ui/library/ResetAll.kt` (ResetAllRow: confirm dialog + hold 2s -> ActivityManager.clearApplicationUserData) inserted after YouTube Music row in LibraryHome.kt playlists-sources.
- Open: compile+fix, install, verify reset + fresh Home; item-level "Single •" cards still show inside allowed shelves; then user wants stats report (file count, APK size, RAM, storage min-max, languages list). Original 4 steps (import taps, taste recs after import, "cat grey", dead MoodPicks) untouched.

## 2026-12-18 seed catalogue + taste engine
- Done: 32 seed songs (07-Plans/seed-video-ids.txt) = default catalogue (core/.../data/reco/SeedCatalogue.kt), VibeBook state machine + skip log (VibeBook.kt), RegionFilter (Bhojpuri/Haryanvi blocked unless 15 through-plays/30d), TasteModel skip merge, QueueEngine adjust, radioShelf seed blend, Home showPicks gate, MoodScreen filter, player DislikeButton + undislike + Undo pill. Plan: 07-Plans/Default-Seed-Taste-Algorithm-PLAN.md.
- Also: taste-gate + ResetAll compiled/installed; cassette widget preview drawable improved.
- Stats (emulator Home idle): APK 25.8-27MB, PSS 409MB, RSS 558MB, 239 Kotlin files ~81.6k lines.
- Built+installed release APK, unit tests pass. NOT verified on screen: seed picks on fresh install (emulator has old data), dislike button look, widgets with song.
- Gaps: gym has no energy tag; search suggestions unfiltered; no trusted-vibe Home-feed check.
- User latest ask: ONLY the 32 songs' vibe everywhere (auto shuffle, reference of that vibe) and their artists must come up.

## 2026-12-18 14:00 Honmoon seed-only + Rudra
Done (coded, NOT installed/seen): core/.../data/library/Rudra.kt (MediaStore Downloads/Honmoon-Rudra.json backup, `waiting` flag after fresh install, seedLiked once); ui/library/RudraRow.kt in LibraryHome before ResetAllRow; LibraryStore.init -> Rudra.attach; ExploreScreen tiles+artist pills gated to seed until 25 plays (hasTaste); RecommendedScreen endless pool (refresh near end); HomeScreen remote "Opentune is now Neptune" banner removed; Apple look ON via adb `am start -n com.opentune/.icon.Classic --es appledesign on` (default off, pm clear resets it).
Verified on emulator: fresh install Home = seed (Honey Singh) vinyls only; Search leaked generic feed BEFORE gate fix (old build).
Open: build bjjffnxay (assembleRelease) running/unverified -> install. User screenshots show Search Moods/Genres tiles (Bhojpuri/Arabic/Bengali/African/Carnatic) + chips still leak: hide Mood tiles/pills unless seed vibe. ResetAll must Rudra.save() BEFORE clearApplicationUserData. Verify clean->restore. Background/screen-off playback check. Then QR install link (qr-share/).

## 2026-12-18 final-stage verify
Done (built release, installed emulator):
- ExploreScreen.kt: Mood tiles + kind chips hidden until hasTaste (25 plays); seed-only tiles.
- SearchViewModel.kt watchSuggestions: seed-only suggestions before taste (verified "ar" -> arijit/anuv).
- ResetAll.kt: Rudra.save() before clearApplicationUserData (verified file has 32 liked).
- Rudra.kt: restoreFrom(uri); seedLiked tops up all seeds after all resolve (untested fresh). RudraRow.kt: Restore falls back to OpenDocument picker (verified: picked Honmoon-Rudra.json -> Liked 32).
- PlaybackService.kt: setWakeMode(WAKE_MODE_NETWORK). Verified PLAYING with screen asleep, foreground svc isForeground=true.
- qr-share/server.py renamed NepTune->Honmoon text/route.
Open: old server on :8080 (pids 23680/37352) still serves /NepTune.apk (works, current APK); new Honmoon route 404 until old stopped. User asked: Library playlists default empty (ok already), arrange sections by seed artists/vibes (NOT built). Non-seed New-release tiles (Daler Mehndi etc) still appear (maybe radio-linked). Not on real phone.

## 2026-12-18 (session: QR + seed vibe rows + Apple player)
- Done: qr-share server restarted (:8080, old pids killed); link http://192.168.3.217:8080/Honmoon.apk (APK served in place).
- Done: Opentune/app/.../ui/explore/ExploreScreen.kt: up to 6 "More like <seed>" rows (SeedCatalogue.entries, radio>=4) above filter pills; hidden in Search / when filter set. Built OK, NOT seen on screen.
- Done (all gated on ui.appleLook): PlayerSheet.kt fullCard = full screen, corner 0, hint hidden; PlayerVideo.kt SongVideoToggle returns early; PlayerButtons.kt AppleRing = bare glyphs (no circle); PlayerScreen.kt:2418 device label hidden when apple.
- Verified on emulator (build 1): edge-to-edge player, no Song/Video, no moon/phone/chat pill. Unverified: build 2 (bare transport glyphs, device label gone: label may come from another place, sdk_gphone64 text was still under controls before).
- Apple look is OFF by default; turn on: adb am start -n com.opentune/.icon.Classic --es appledesign on, or Settings. User phone needs Settings toggle (asked? not yet: default-on decision open).
- Gradle: -x 'lintVital*' glob FAILS; use -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease.
- Open: v1/v2 reference frames (ref/frames) = Community->player morph + floating mini player; not replicated beyond full-screen sheet. Smoothness pass not done.

## 2026-12-18 late (Apple default + menu trim + mood glass)
- MainActivity.kt: first-run block applies appleLookApplied(on) unless low-RAM (Apple look default ON; existing installs need adb appledesign on).
- PlayerScreen.kt ~2660: removed player menu rows Upgrade quality, Comments, View credits, Signal path, Listen together, Lyrics offset/source, Remix, Copy log (Revert-to-original kept). Sheets/state left in place.
- RefHome.kt MoodCard: appleGlassFace on card/shuffle/gym when appleLook (import added).
- Verified emulator: Apple player bare transport, no sdk label, mood card glass on Home. Release build OK, installed.
- Found: "More like <seed>" rows (ExploreScreen.kt:184) gated !inSearch; only Tab.EXPLORE page uses it, no tab -> unreachable. Waiting user: put in Search or Home?
- gh CLI installed (winget) not logged in; user wants private repo "vermilion-echo" (origin is third-party justshivv/Opentune: do not push). User's later request (exe/Ubuntu builds, remove previous version, chat-only) unclear: asked, no answer.
- Unverified: trimmed ⋯ menu on screen, mood slider glass, first-run default path.

## 2026-12-18 session (appledesign full pass, search tiles)
Done (verified on emulator-5554 release build):
- SongContextMenu (components/ContextMenu.kt) now opens SongMenuSheet (bottom sheet), not popup. Select + Remove-from-playlist kept as rows. Lost popup-only rows (Remove from cache, Song info, credits, Share-from, watch): TODO check sheet has them.
- Mood slider glass look (mood/MoodScreen.kt MoodSlider, apple only).
- Removed Atmos-like Virtualizer+BassBoost (core/.../PlaybackService.kt applySpatial). Likely cause of audio scatter/stop bug: UNVERIFIED, no repro. Dolby codec badges kept.
- Apple shapes (theme/Expressive.kt AppleShapes, shapesFor(expressive, apple)).
- Search idle page: Browse all grid + For you chip (search/Categories.kt, SearchScreen.kt). Tile tap runs submit(query): verified shows results.
- Frames contact sheet ref/up/frames/all.png.
Open: Library chips+Recents list (image 7) not built; mini-player overlaps Shortcuts/tab bar on Home; "weight mask" unknown; Daily Mix title + "remove the source" unclear; where "More like seed" rows go (Search or Home) unanswered; "latex exe" unclear (APK built); GitHub vermilion-echo not done.

## 2026-12-18 (evening)
Done (all built+installed on emulator, release APK):
- Search tiles: per-category vector art. New `app/.../ui/search/CategoryArt.kt` (14 Canvas drawings), wired in `Categories.kt` replacing the big letter. Seen on emulator? NOT checked.
- Recommended: `ui/home/RecommendedScreen.kt` — playing a song from the stage sets `seed`; list rebuilt from `MusicRepository.watchQueue(seed)`; near end the last song seeds the next batch; window WINDOW=40/DROP=20 trims oldest. NOT tested on device (speed, jump on trim unverified).
- Top bars removed: `AppRoot.kt` TabPillBar `visible = false` (history/gear/recognise pill gone on all tabs); `LibraryHome.kt` header Library/Playlists switch disabled (`if (false) Row`, spacer kept). Verified by screenshot: Home + Library clean.
- Settings now unreachable from app (gear gone) — user asked; ask where to put it back.
- QR share: `qr-share/server8081.py` copy on port 8081 (LAN IP changes; restart when it does). Old server on 8080 has stale QR (user's, not stopped).
Open: Library chips+Recents design still unconfirmed by user; Library top gap large; mini-player overlaps list ends; Rust not used (bottleneck is network, not language).
