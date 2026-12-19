# State
- Clone + build + emulator: done
- Apple Music player layout: exists (setting), working
- Glass on player buttons: edited, visual NOT achieved
- Mood: page uses rendered fur frames (12 webp), saved mood (MoodState), Home MoodCard + shuffle-for-mood works on emulator. Auto-reorder of library by mood: not started
- Blender frames: complete (f9-f11 coded), not rendering anymore
- Reference videos v1-v5 analysed (05-References); none built except v2 mood
- Lock-screen/now-playing card: not started

## Home screen (light)
- Done: grey page, top bar, vinyl shelf, mood card, popular, shortcuts, notched bottom bar, spring press. Flags removed.
- Not verified: other tabs w/ new bar, dark theme, real-device 120Hz, layout gap/overlap seen in user screenshot.

## Update 2026-12-18 late
- Done (compiles, installed, unverified on screen): MoodPicks home shelf, moodSongs mix, first-run Spotify dialog + Settings "Sync Spotify" + Spotify likes -> Liked Music, RubberBand cap, PlayerSheet inset card w/ "Swipe down to hide".
- Not started: Home top gap/mini-player overlap fix, mood in "More" (unclear), Spotify saved albums/recents (skipped by design).

## Update 2026-12-18 night
- Done: whole app forced dark, transparent bottom bar flush to bottom, Home dark palette, Spotify grid, Gym button + 3D dumbbell, bigger mood/gym queues, tap-top closes player.
- Not verified: other tabs dark, status-bar icons, Spotify grid w/ real data.
- Not started: Home top gap/mini-player overlap, mood in "More".

## Update 2026-12-18 stage
- Done (built, unverified on device): CoverStage 3D covers; Home Recommended stage replaces Radio tile; player Stage/Cover button.
- Not started: Home top gap/mini-player overlap, mood in More (ask user meaning), PlayerSheet inset verify.

## 2026-12-18 delta
Recommended tab (ex-Radio) full-screen done; stage removed from player+Home; Spotify import auto button done (unverified); no-autoplay edit unbuilt; QR site working.

## 2026-12-18 rename delta
App name now Honmoon (mobile modules only); new oni icon (default only); Shazam pill removed; Podcasts forced off (tab+home rows). All built+installed on emulator, Home verified.

## 2026-12-18 update
- Welcome: 4 steps, no Glass picker (done). Glass auto-lite off (phone unverified).
- /appledesign skill + appleLook preset: built, on/off verified on emulator; full restyle pass not started.
- Recommended swipe: code ok, untested. ImportScreen, Home gap/overlap: not started.

## 2026-12-18 /appledesign full pass
- Gated on ui.appleLook (default look untouched): AppleMotion MotionScheme (critically damped springs, Expressive.kt), AppleTypography (system sans if font=Outfit, size-specific tracking/leading, Theme.kt), pressable instant-down/critically-damped release (Motion.kt), AppleCoverStage 1:1 drag + rubber band + momentum projection + velocity handoff (CoverStage.kt). Skill state file = on.
- Status: release build OK; not installed, unverified on emulator.
- Not started: creature in "What's this song?" circle (voice-reactive, all moods); hex-pattern dark background on every page.

## 2026-12-18 creature + hex
- Done, built+installed, seen on emulator: mood creature inside ListenOrb (RecognizeScreen.kt; Creature(level=) in MoodScreen.kt, mic level -> frame shift + bounce); hex backdrop (ui/components/HexBackdrop.kt, applied in AppRoot, appleLook only) visible on Library/Search/Recognize.
- Not verified: creature reacting to real mic (emulator silent), Home hides hex (own bg), RecognizeCard overlay, Recommended/player under appleLook.

## 2026-12-18 creature replaces disc
- Recognize circle: disc+wave mark removed; fur creature always shown (78%, 3D sway via graphicsLayer rotation, bounce on mic level). Verified on emulator at rest. Home + Recommended no longer paint own bg under appleLook (hex shows). Not verified: listening state w/ real mic, overlay card (RecognizeCard 76dp).

## 2026-12-18 player pass (appleLook only, verified on emulator)
- Player bg = hex backdrop (PlayerParts.kt PlayerBackdrop early return). Bottom pill hidden outside queue (PlayerScreen MorphPill). Format sheet suppressed (showSignal LaunchedEffect). Spatial audio: Virtualizer+BassBoost in PlaybackService.applySpatial (appleLook; not heard, emulator).
- Not done: real-glass star/more buttons, transport look, cover art missing in screenshot (loading? check), quality badge text still shown.

## 2026-12-18 end-of-session
- Done: creature in recognize circle; plain dark bg all pages (appleLook); player dark bg, pill hidden, format sheet off; spatial audio coded; flat glass buttons coded; pull-refresh ring; Honmoon rename (UI/README); mood mix no random liked; gym categories; MoodPicks hidden; autoplay default off.
- In progress: final build bdxrgh04y not installed/verified.
- Not started: repeat-play recommendation learning; gym history personalisation; Apple transport look; mood button bug diagnosis.

## 2026-12-18 11:40
- Done+seen on emulator: mood shuffle works; plain dark bg in player; full cover art shows; transport buttons in glass circles; mood/gym queue weights artists played 3+ times.
- Not started: remove 6-tile shortcut grid; single "Import all playlists" button (Spotify all + Liked) + YouTube import; ImportScreen removal; 'Dancing on your own' shelf restyle (unclear).

## 2026-12-18 library/import cleanup (current)
- Done: shortcut tiles removed; Library "Import all" + Spotify/YouTube Music logo rows; Import page entries removed (route kept for links only); Home vinyl covers equal size; Home top circle removed.
- Not verified: import taps with real sign-in.
- Not started: taste-following recs after import; cat-grey question.

## 2026-12-18 deck + taste gate (current)
- Done: ListeningDeck (Replay page card), NOSTALGIA shelf filter. Not seen on screen.
- In progress (uncompiled): hasTaste gate on Home, ResetAll hold-to-delete in Library.
- Not started: stats report (files/size/RAM/storage/languages), item-level regional/"New release" filtering.

## 2026-12-18 12:45
- Done: taste-gate+ResetAll compile OK, release installed, Home verified (no feed shelves). Cassette widget picker preview drawable improved (label+reels). Stats: APK 27.0MB, PSS 409MB/RSS 558MB (emulator, Home idle), 239 Kotlin files ~81.6k lines, 379 XML.
- Not verified: ResetAll hold dialog, live widgets w/ song on launcher, item-level "New release" filter. Widget refs: live widgets drawn by WidgetArt.kt/StyledWidgets.kt; picker uses static previewLayout.

## 2026-12-18 default seed + taste drift (built, see 07-Plans/Default-Seed-Taste-Algorithm-PLAN.md)
- Done: SeedCatalogue (32 seeds, radio cached seed_catalogue.json), VibeBook (vibe states by replay, skip log vibe_book.json), RegionFilter (Bhojpuri/Haryanvi blocked unless >=15 through-plays in 30d), dislike button in player + Undo pill, radioShelf seed blend, Home picks gate (showPicks), mood/gym curated first. Unit tests pass.
- Extra scope: seed artists count as followed (VibeBook.ARTIST_PRIOR 0.5); before ~25 plays autoplay/Home picks keep only seed vibe.

## 2026-12-18 seed+taste build
- Done (built, installed, unit tests pass): SeedCatalogue (32 seeds+radio), VibeBook (vibe state machine, skip log), RegionFilter (Bhojpuri/Haryanvi blocked unless 15 through-plays/30d), Dislike button in player + Undo, seed artists 0.5 prior, gym queues start with seed. Plan: 07-Plans/Default-Seed-Taste-Algorithm-PLAN.md. APK app/build/outputs/apk/release/app-release.apk 25.8MB.
- Not verified on screen: seed picks on fresh install (emulator has old data; needs pm clear, ask user), dislike button look.
- Gaps: gym has no energy tag, search suggestions unfiltered, no trusted-vibe Home-feed check.

## 2026-12-18 14:00 (latest)
- Coded not installed: Rudra backup/restore (Library row), seed songs auto-liked, endless Recommended, Explore seed gate, Neptune banner removed.
- Not done: hide Search Moods/Genres tiles+chips (non-seed), ResetAll save-before-clean, background playback check, QR install link, A-Z test.
- Apple look must be re-enabled by adb after pm clear.

## 2026-12-18 final-stage verify (latest)
- Done+verified emulator: seed-only Search (tiles, chips, suggestions), Clean saves Rudra first, Restore via file picker (32 liked), screen-off playback, wake mode.
- In progress: QR link (old :8080 server serves /NepTune.apk; Honmoon route needs old server stopped).
- Not started: Library sections arranged by seed artists/vibes; Spotify-style playlist grid; real-phone test; Rudra duplicate-file cleanup.

## 2026-12-18 update
- Explore: seed vibe rows built (unseen). Apple player: full-screen sheet, no Song/Video, bare transport (gated appleLook, off by default). Smooth/morph polish not started.

## 2026-12-18 late (current)
- Done+seen: Apple look default ON first-run (MainActivity); player menu trimmed (rare rows removed); Home mood card glass (appleLook). Installed on emulator.
- In progress: "More like <seed>" rows unreachable (needs placement decision); GitHub repo vermilion-echo (gh installed, user must log in).
- Not started: glass slider, Home shortcuts/mini-player overlap, other tabs glass, real-phone test.

## Update (latest)
- Done: long-press menu = bottom sheet; glass mood slider; Apple shapes; Search Browse-all tiles; Atmos-like effect removed.
- In progress: Apple A-Z pass (Library, other tabs, mini-player overlap).
- Not started: Library chips+Recents, GitHub repo, real-phone QR check.

## Update 2026-12-18 evening
- Search tiles: vector art per category — done, unseen on device
- Recommended: seeded endless radio + sliding window — built, untested
- Top pill (history/gear/recognise) + Library switch removed — done, verified Home/Library
- Settings entry point: none (gear removed) — decision pending
- Library chips+Recents: not started (needs user confirm)

## 2026-12-18 Rust desktop port
- User asked for the exact Android Honmoon GUI in 100% Rust for Windows, Linux and Mac, responsive. Project: song/honmoon-desktop. Run: song/run-honmoon-desktop.bat.
- v1 generic egui build exists and runs but user rejected its look. v2 rewrite started: yt.rs (YouTube data/stream) and ui.rs (drawing helpers) written, main.rs v2 not written, nothing from v2 compiled or seen yet.
- Full details: [[Honmoon-Desktop-Rust]].

## 2026-12-18 desktop paused
- Rust desktop v2 built, unverified, user says not working: PAUSED. Android app + emulator is the focus.

## 2026-12-18 spider scroller
- Done + emulator-verified (build7, pushed 1c9c322): original fur spider (tools/spider/spider_fur.png, user chose it over v2 "cuter") on strand thread tile; SpiderScroller.kt 64dp top-right under header pill (restTop 58dp), drag scrolls list, "n / total" pill, silk fibres+rungs splay on pull, spring damping 0.8, hint bubble "Pull the spider to scroll" 5s. Assets lossless webp.
- Shown when list > 25 songs (LibraryHome.kt:1817, was PAGE_SIZE=50).
- In progress: optimize (pull.value read in composition = recompose per frame), TODO(measure) frame times; spring-back after release not visually checked.
- Not started: Settings placement, Library top gap + mini-player overlap, spider on other long lists, user msg cut off "add in the..." (ask).

## Update 2026-12-18 (Android)
- Spider scroller: optimized (no per-frame recompose), spring-back verified on emulator, uncommitted.
- Song speed: not reproducible (speed 1.0x measured). In progress.
- Spotify import via Rust engine: not started.
- Library Spotify-style layout (chips, Recents row, grid toggle, pinned): not started.
- 2026-12-19: root repo pushed to GitHub rp0948566-hue/homon-song- (main). Nested .git of Opentune/LiquidGlassKit excluded via temp rename; no binaries pushed.

## 2026-12-19 Library
- Done+seen on emulator (list mode): Spotify-style Library face (chips, sort row, grid toggle, pin icons) in LibraryHome.kt.
- Unverified: grid mode, sort menu, playlist rows. Not started: fast Spotify import (Rust), mini-player overlap, Settings spot, threshold 25. Song-too-fast: unconfirmed, emulator only.

## 2026-12-19 keyboard
- Search typewriter keyboard (TypewriterKeyboard.kt, Popup in SearchScreen.kt): built, Popup rebuild unverified on screen. Not started: Home mood-set shelf replacing Popular Today position, Apple press/haptics pass, emulator-vs-phone look check.


## Update 2026-12-19
- Atmos mode: done, emulator-verified UI; sound unverified on phone.
- Mini-player back button + Apple glass pass: built, not yet viewed.
- Search keyboard: in progress; must match Dicto video, fix bottom gap, rise-up animation, in-place mic, remove recognize page.
- Home mood-set shelf, haptics pass: not started.

## Android 2026-12-19 late
- Search: system keyboard + in-bar mic STT done (unverified on phone). Recognize page removed. Custom keyboard deleted.
- Mini-player: apple glass buttons + Atmos chip done. Haptics pass NOT started. Rise-up anim, mood shelf not started.

## 2026-12-19 mood shelf + icon
- Home "Set your mood" shelf (5 creature tiles) built, unseen. Glass music-note launcher icon set (default alias only), build in progress, unseen.
- Not started: haptics/Apple press pass, Search rise-up, phone check mini-player + Atmos, QR link for this build.


## Update 2026-12-19 (Android)
- Done: Search typing fixed (readOnly removed + imePadding); mood songs row "Set your mood" w/ cache+crossfade replaces mood tiles + Popular Today; moodSongs sort crash fixed; widget picker previews added (12 PNG + previewImage); lyrics unchecked fallback.
- In progress: build 12 (tools/build12.log) not yet installed/verified; Downloads/Honmoon.apk is stale crashing build, replace.
- Not started: haptics/Apple press feel, phone checks (mini-player glass, Atmos chip).

## Update 2026-12-19 (Android)
- Build 13 on emulator + Downloads/Honmoon.apk: done. Lyrics re-upload fallback: coded, unverified on device.
- Drive appDataFolder playlist sync + Vercel/GitHub in-app update: designed, not started.
- Haptics/press feel, Atmos chip phone check: not started.

- 2026-12-19: Spider on all long lists (built, unverified). Google chooser in LoginScreen (built, unverified). Widgets: restore originals + picker previews = IN PROGRESS. QR :8081 up.
