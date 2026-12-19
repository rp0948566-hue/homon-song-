# Latest handoff (2026-12-18, Honmoon ANDROID)
## Done
- Opentune/app/src/main/java/com/opentune/ui/library/SpiderScroller.kt: target via derivedStateOf; pull.value read only in Canvas/offset lambdas (yOf lambda). No per-frame recompose. UNCOMMITTED.
- Release build OK (3m06s), installed on emulator-5554.
## Verified
- Drag spider: counter "14 / 32", release springs back to top (tools/s_strip.png).
- gfxinfo during drag: 38 frames, 5 janky, p50 25ms p90 48ms p99 97ms (emulator software GPU). No before-baseline: TODO(measure) on real device.
## Song too fast (user report, emulator)
- Measured: position +8.9s per 9.05s wall, speed=1.0, AudioTrack 48000 Hz stereo float. No app bug found. Likely emulator audio clock; unconfirmed.
- Next: ask real device or emulator only + which song; check dsp/PrecisionAudioSink.kt + nativeout/NativeOutputs.kt (setPlaybackParameters = Unit) sample-rate handling.
## Pending user asks (not started)
1. Spotify import near-instant (<1s), Rust-backed. Files: core/.../data/spotify/SpotifySync.kt (sync fun ~126), SpotifyLibrary.kt. Options: Kotlin parallel fetch + progress, or Rust JNI (cargo-ndk). User said Rust.
2. Library screen like Spotify screenshot: chips Playlists/Podcasts/Albums/Artists; row sort icon + "Recents" + grid toggle right; list rows square art ~70dp, title, "Playlist . owner", green pin icon on pinned (Liked Songs, Your Episodes). LibraryHome.kt: Grep only (near line 1817).
## Open questions
threshold 25 vs 50; Settings placement; Library top gap + mini-player overlap; cut-off message "And after that add in the...".

## 2026-12-19 GitHub push
- Whole repo pushed: https://github.com/rp0948566-hue/homon-song-.git (main, commit a731b0c). README + docs/images/ screenshots in root.
- Root .gitignore excludes ref/, target/, build/, .gradle/, *.log, *.apk, keystores, Obsidian/.obsidian.
- Opentune/ and LiquidGlassKit/ have own .git: moved to .git_bak for the push, restored after. Their history NOT on GitHub; code is plain files. Re-pushing needs the same swap.
- No exe/Ubuntu binaries built or pushed. No secrets scan beyond filenames.
