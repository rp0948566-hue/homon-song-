# Honmoon Desktop (Rust port)

## Goal
User wants the exact same GUI as the Android Honmoon app on Windows, Linux and Mac, built 100% in Rust, auto-adjusting to any screen size. User was angry at the first version because it did not look like the Android app. Screens must match the Android screenshots, not a generic layout.

## Location
- Project: song/honmoon-desktop (crate name honmoon)
- Stack: eframe/egui 0.29, rodio 0.19 (symphonia), ureq 2, serde_json, image 0.25
- One-line run command: double-click or run `song/run-honmoon-desktop.bat` (does cargo run --release)
- Or from PowerShell: `cargo run --release --manifest-path C:\Users\rp094\OneDrive\Desktop\song\honmoon-desktop\Cargo.toml`
- Built exe: honmoon-desktop/target/release/honmoon.exe
- Rust 1.98.1 and cargo are installed. First release build takes about 2 minutes.

## State (2026-12-18)
- v1 (done, builds, runs 5 s without crash, never looked at visually): generic egui app with Home, Recommended, Search, Library tabs, local-folder playback. This is what main.rs currently contains. It does NOT match the Android look. User rejected it.
- v2 rewrite in progress:
  - src/yt.rs written: YouTube Music search (WEB_REMIX), audio stream via ANDROID_VR client (direct m4a URL, ranged download), image fetch. Not compiled yet.
  - src/ui.rs written: rounded gradient and textured meshes, tilted cover, vinyl disc, star, nav icons, category icons. Not compiled yet (not yet declared as a module).
  - assets/: 12 mood_creature webp frames and gym_dumbbell.webp copied from Opentune res/drawable-nodpi.
  - src/main.rs v2 NOT written yet. Needs: Msg channel + texture cache, Home (Your recent Vinyls shelf, mood card with creature + slider + "Shuffle for my mood" + Gym pill, Popular Today covers, Shortcuts tiles), Recommended (stacked tilted covers + Row view toggle), Search (pill field, Browse all / For you chips, two-column gradient category tiles), Library tiles + Recently played, glass mini-player pill, bottom nav (selected icon in white circle), full player screen, responsive layout (bottom nav on narrow, sidebar on wide).
- Not verified anywhere: YouTube streaming from Rust (ANDROID_VR can break any time), audio decode of m4a through rodio, visuals.

## Design facts taken from emulator screenshots
- Pure black background, white bold large titles, orange accent in Library "Show all".
- Mood colour: red E53935 to amber F2A93B to green 7CB342. Labels: <.2 Fired up, <.4 Moody, <.6 Chill, <.8 Feeling good, else Amazing. Queries: angry rock workout, dark moody, chill mix, feel good pop, happy upbeat hits. Creature frame is about round(mood*11).
- Search category tiles: Hindi pink, Punjabi orange, Hip-Hop purple, Gym red, Chill blue, Love pink, Party violet, Devotional yellow, then green, blue, Classical brown, Sleep slate. Each has a translucent icon at bottom right.
- Mini-player: rounded glass pill with cover, title, artist, play button in a ring, skip. Tinted by cover colour.

## Known limits
- Pure Rust cannot do: Android-only Spotify import, Telegram, system media session. YouTube cipher/PoToken is not ported; only direct-URL ANDROID_VR streams work.
- Library/likes not persisted yet.

## Next
1. Write main.rs v2 using yt.rs and ui.rs, build, run, screenshot, compare with Android screenshots (Home, Search, Recommended, Library).
2. Fix visual gaps, then test a real song plays.
3. Then return to the Android handoff list (Library chips and Recents, Home mini-player overlap, Apple A-Z pass, GitHub vermilion-echo). See Next Session Note.
