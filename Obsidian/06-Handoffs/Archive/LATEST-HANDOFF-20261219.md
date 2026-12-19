# Handoff 2026-12-19 (Android build 12)
## Done (Opentune/)
- Build 8 verified on emulator: mood shelf + glass icon ok. QR page: qr-share/server8081.py (LAN) + server8081_v6.py (::1, needed for ssh tunnel) + server8080_localhost.py (adb reverse).
- SearchScreen.kt: removed `readOnly = true` (typing was blocked), added `.imePadding()` so page rises with keyboard. Verified on emulator build 11.
- RefHome.kt: MoodSetShelf replaced by MoodSongsShelf ("Set your mood · <label|Gym>"): per-query cache `moodCache`, prefetch all 5 moods + 5 gym queries, Crossfade swap, last songs stay until new arrive. Popular Today item removed from HomeScreen.kt. MoodState.gym now shared (MoodScreen.kt).
- MoodScreen.kt moodSongs: sortedBy re-rolled Math.random() -> crash "Comparison method violates its general contract" (build 10). Fixed with one key per song; loadMood runs on Dispatchers.Default.
- LyricsRepository.kt find(): if every vetted source fails, shows first raw answered source unchecked (fallback=true, not cached). Not guaranteed for every song.
- Widgets: 12 PNGs res/drawable-nodpi/widget_preview_*.png (tools/gen_widget_previews.py) + android:previewImage in res/xml/widget_*_info.xml (phone picker showed generic icon).
## Unverified
- Build 12 (widget previews + lyrics fallback) was still compiling: check tools/build12.log. Not run on emulator yet. Mood songs row never seen populated (emulator DNS flaky earlier). Nothing tested on real phone.
## Open
- Install build 12 on emulator, verify mood row + search; copy APK to C:/Users/rp094/Downloads/Honmoon.apk (currently CRASHING build 10 copy there: replace!); give user link.
- Link: localhost.run tunnel dies fast (free tier). Downloads copy is reliable route.
- Haptics/Apple press feel; Search rise-up check on phone; Atmos chip/mini-player check.
