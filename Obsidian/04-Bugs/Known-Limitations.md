# Gotchas
- Build needs platform android-37; SDK had android-37.0 -> junction needed. JDK 21 via JAVA_HOME.
- Full build (`assembleDebug`) ~7.5min; use `:app:assembleDebug` (~13s warm). APK: `app/build/outputs/apk/debug/app-x86_64-debug.apk`.
- adb in Git Bash: set `MSYS_NO_PATHCONV=1` for /sdcard paths.
- NEVER blind-tap the emulator: gear menu has Account > Sign in (opened Google sign-in once). Use `uiautomator dump` to find coords. Too many BACK presses exit the app.
- Settings search box tap (335,515) then `input text`. Material look ON = no glass.
- Glass over black page shows nothing; needs colourful backdrop.
- adb not on PATH: use $LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe.
- sfw/forma is a language, not Blender/3D. Blender 5.3 installed; drive headless via ref/blender/fur.py.
- Search tab hosts Explore; ExploreBoard `inSearch` param replaced `header==null` check.
- Render: render_all.sh runs blender in background (nohup); resumable; kill with taskkill //F //IM blender.exe + pkill -f render_all. fur.py args: -- mood out res. GPU not used (CPU only). Vertex group length/density are on particle_systems[0], not settings.
- Release build on Windows: checkTdlibLibraries fails (TDLib script Linux-only). Use `-x checkTdlibLibraries`; lintVitalAnalyzeRelease crashes ("37.1") so also skip lint tasks. Result has no Telegram.
- MiniPlayerBar inside new RefBottomBar column needs explicit height or it fills the screen.
- Emulator debug build ~30fps; not a valid 120fps test.
- Renders: render_all.sh is 12 frames (not 30); blender may respawn, kill with taskkill //F //IM blender.exe. Video of RGBA frames looked black: frames are opaque studio bg; cutout via saturation mask (scipy).
- Colour-shift frames: don't scale blue channel (lighting-dominated) -> teal artefact.
- Dead-code note: FlagsRow still defined in RefHome.kt, unused.

- MoodPicks/moodSongs: liked songs random, not mood-matched (no mood tags).
- Spotify likes sync is one-way; unlike on Spotify doesn't unlike here. Unmatched tracks dropped silently. Unofficial web-player API.
- PlayerSheet: fullCard() scales player evenly under 56dp strip; dragProgress assumes top from 0 so drag tracking approximate.
- Forced dark: Theme.kt isDark()=true; gradle must run from Opentune root; one gradle at a time.
- Player stage overlay fixed 380dp at top=64dp: may cover title/controls on small screens (unverified). Home stage auto-advance resets on tap.
- (2026-12-18) kotlin.math.min fails on Dp: use minOf. Live radio stations page unreachable after Radio tab replaced. cp of release APK blocked by deny rule: serve in place. segno SVG cropped in CSS: use PNG.

- Podcasts pref persisted as true in old installs: default flip alone not enough; forced false at AppRoot.kt:172 + HomeScreen.kt:194.
- Launch app: `adb shell am start -n com.opentune/.icon.Classic` (package com.opentune; monkey -p fails w/ debug suffix guess).
- Rename left desktop/web/docs/.github + alt icon variants on old name/art.
- Emulator nav taps: bottom nav x: Home 133, Recommended 403, Search 673, Library 943 at y~2290 (1080x2400); mini-player overlaps nav (known Home bug).
- appledesign toggle = adb: am start -n com.opentune/.icon.Classic --es appledesign on|off (exported intent extra, cosmetic only).
- Welcome re-run: Settings > About > Show the welcome again.

- MotionScheme impl needs @OptIn(ExperimentalMaterial3ExpressiveApi::class) or build fails.
- Bash: no pkill/sleep; grep over ~/.gradle times out, never do it.

- Spatial audio = platform Virtualizer/BassBoost (not Atmos); emulator can't confirm. Glass over plain dark bg shows nothing real; Poster.kt appleGlassFace fakes it flat.
- GPL3: do not remove LICENSE/attribution when renaming. Protocol ids (OpenTune pairing v1, headers) must not be renamed.
- `if (false) item(...)` used to hide MoodPicks shelf in HomeScreen.kt (remove dead code later).

- (2026-12-18) PlayerBackdrop early return for appleLook removed the full cover (Apple layout's picture) = "cover missing". Keep apple branch drawing cover. adb install needs relative path (not /c/...). PlayerMorph.coverAway can leave ArtworkPane alpha 0; ignored under appleLook.

- adb BACK on Library exits app; tap coords = screenshot px * 2.7 (1080x2400 vs 400px thumb). Don't blind-tap: launcher/Photos opened once.
- Home has no Settings entry now (circle removed); Settings via Library gear.

- (2026-12-18) Feed shelves come from YouTube (feed.cards); filter by title only (HomeScreen NOSTALGIA). Interrupted gradle (tool "interrupt") leaves state unknown: rebuild before trusting. ResetAll uses clearApplicationUserData (kills app, wipes all data incl. sign-ins).

- (2026-12-18) Stopping playback or closing the app within 30 s of a song start is logged as a skip (finishListen cannot tell stop from skip); feeds VibeBook and can retire a vibe after 3 early stops. Region filter is keyword-only (title+artist), misses unlabelled tracks. Gym "aggressive" = seed vibe only, no energy tag. Search-suggestion shelves not filtered.

- (2026-12-18) Seed catalogue needs network on first run (Innertube.next x32); empty Home offline. Stop/close <30s logs a skip. Region filter is keyword-based (misses some). Emulator has old data: fresh-install test needs pm clear (wipes sign-ins, ask user). Only one gradle at a time.

- (2026-12-18) Apple look default off: pm clear resets glass. Re-enable: am start -n com.opentune/.icon.Classic --es appledesign on. Rudra copy in Downloads survives clean only on Android 10+ (MediaStore); after fresh install with copy, autosave paused until Restore/Start fresh. `if (false && x != null)` breaks Kotlin smart-cast: delete the line instead.

- (2026-12-18) After clean, app can't see its old Downloads Rudra file (MediaStore ownership lost): autosave writes "Honmoon-Rudra (N).json" copies; Restore needs SAF picker (pick the biggest/oldest). Old qr-share server may hold :8080 (two listeners); dual bind on Windows. New-release tiles may still show non-seed artists linked via seed radios.
- gradle -x 'lintVital*' wildcard fails (use 3 exact lintVital* task names). Apple look default off: phone shows none of it until Settings toggle.

- (2026-12-18) gh CLI at C:\Program Files\GitHub CLI\gh.exe (not on bash PATH). origin = third-party justshivv/Opentune: never push. ExploreScreen "More like" rows gated !inSearch and Tab.EXPLORE has no tab: unreachable. Apple default-on only on first run (liteChecked false).
- Audio scatter/stop: removed Virtualizer/BassBoost; unverified. If returns, look at DSP (Space3D, PhoneEqualizer) and AudioTrack underrun.
- Search tile tap: screenshot px*2.7 = tap px (emulator 1080 wide, shot scaled to 400).
- gradle in bash must be run from Opentune dir via cd in same command; find on app/build blocked by deny rule when cwd wrong.

- No Settings access in UI after pill removal (2026-12-18).
- qr-share bakes LAN IP at start; Wi-Fi IP changes -> restart server (use port 8081 copy).
- Recommended window trim shifts index; possible visual jump (unverified).

- (2026-12-18 rust) cargo release build ~2 min: run in background. ANDROID_VR YT client may break anytime; no cipher/PoToken in Rust. egui has no rounded gradient: use ui.rs fan meshes. Rust port v1 look rejected by user; must match Android screenshots.
- Desktop Rust v2: cargo release ~2min; PAUSED, user said not working.

- rust-blender-mcp: adb-style MSYS paths fail in some tools; pass Windows paths (C:/...). Blender launch is `rust-blender-mcp launch --blender ...`; `call` needs a running instance (check `instances`). Python via Exec is "guarded". Render op JSON: {"Render":{"action":"run","camera":"cam","engine":"CYCLES","samples":128,"resolution":[w,h],"output":"C:/...png","preview_size":0}}. Cycles 1024 fur render ~50s CPU.
- adb install needs Windows path: 'C:/Users/.../app-release.apk' (not /c/...). Emulator avd name: kharcha36 (emulator.exe -avd kharcha36).
- Liked list pages 50 rows; scroller must raise shownCount before scrollToItem (header = item 0).
- sound_speed pref could persist 2x; now ignored at load (speed/pitch reset 1f each launch).
- Spider hidden under header pill if restTop <~56dp (fixed: 58dp). Blender 2048 fur render ~9 min: run in background; guarded exec blocks `globals`. Orb web in same render is huge at 64dp: don't.

## 2026-12-18
- adb `input motionevent DOWN/MOVE/UP` works for held drags; screencap after MOVE shows mid-drag state.
- Emulator gfxinfo is software-GPU: jank numbers pessimistic, not valid for perf conclusions.
- Python in Git Bash: pass C:/ paths, not /c/ paths inside -c code.
- Root git repo nests Opentune/.git and LiquidGlassKit/.git: plain `git add` makes gitlinks. Rename .git temporarily before add.

- (2026-12-19) Library chips don't highlight (selected=false always; they jump pager pages). Grid/sort menu/playlist rows unverified on emulator (no playlists). Python on Windows can't see msys /tmp: write temp files in cwd. Library header (LibrarySwitch) still `if (false)`; faces 1-4 still swipeable.

- (2026-12-19) Search TextField is readOnly (no system IME): no paste, no cursor move, edits end of text only; pasted links can't be typed. Keyboard must be a Popup or mini-player/bottom bar paint over it. Autocorrect dictionary is a tiny embedded list (TypewriterKeyboard.kt WORDS), same-length 1-letter typos only.


- 2026-12-19: Atmos switch-off is instant (DSP bypass when neutral skips ramp-out). 4th player button squeezes title. appleGlassFace is flat (no backdrop), not true refraction.
- (2026-12-19) User wants SYSTEM default keyboard in Search (not custom). 'undo typing bar' = remove custom bar. Mini-player play/next need dark scrim under appleGlassFace to read as glass. Haptics not yet on MiniNext/play.

- (2026-12-19) Bash with an Opentune-relative path after cd into res dir was blocked by deny rule; always cd to Opentune root first, separate commands. Icon: adaptive foreground PNG scaled 68% of 432px; masks may crop tile corners (unseen).


## 2026-12-19
- Never `sortedBy { Math.random() }` (selector re-rolls, TimSort throws "Comparison method violates its general contract" on 32+ items). Precompute key.
- Emulator DNS can fail (UnknownHostException): network rows (mood songs) stay empty/hidden there; test on phone or restart emulator.
- localhost.run free tunnel: ssh -R 80:localhost:8081 needs IPv6 server (server8081_v6.py), dies in minutes. Windows Firewall (Public net, "fast floor B_2G" isolates clients) blocks phone->laptop LAN; USB `adb reverse tcp:8080 tcp:8080` for localhost.
- Lyrics fallback may show another cut's text/timing.
- Lyrics title-only fallback (same title, duration within 2s, any artist) can in theory attach a cover's lyrics; needs known duration. Unverified on device. (2026-12-19)

- (2026-12-19) Widget picker previews (previewImage/previewLayout in res/xml/widget_*_info.xml) show only app icon; uncommitted diffs in those xmls. Extension composables (BoxScope.AutoSpider/SpiderScroller) must be imported, not called fully-qualified.
