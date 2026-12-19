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

## 2026-12-19 (Android, Opentune)
- Lyrics fix: core/.../data/lyrics/LyricsRepository.kt lookup(): last-resort title-only LRCLIB search accepting same title + duration within CLOSE_S (2s) regardless of artist. Cause: re-upload channels ("Timeless Tunes") never match artist -> "No lyrics for this one".
- Build 13 (tools/build13.log) BUILD SUCCESSFUL 2m49s. APK installed on emulator-5554 (pm: com.opentune). Copied to C:/Users/rp094/Downloads/Honmoon.apk (26.4M, overwrote stale).
- Launched app, logcat AndroidRuntime:E empty (no crash).
- UNVERIFIED: lyrics fix on "Toota Jo Kabhi Tara" (Timeless Tunes) in emulator; screenshot at scratchpad s.png never viewed; no unit test added for new step.
- Design discussed, NOT built: (a) Google sign-in + Drive appDataFolder JSON sync of playlists/favs/history/settings (free, restore on re-login; OAuth Testing mode caps 100 emails); (b) Vercel Hobby static version.json + GitHub Releases APK, in-app update check, DownloadManager + installer (user taps Install once; silent install impossible). Check existing data/account/ + Connect code before building.
- Still pending from earlier note: haptics/Apple press feel (PlayerParts.kt ~1850-1900), Atmos chip phone check.

## 2026-12-19 late (spider everywhere + Google chooser)
- Added `AutoSpider` (library/SpiderScroller.kt): counts list rows, hangs spider when > max(14, 3 screens). Wired: Library pager faces (LibraryHome.kt), ListPageList (browse/BrowseScreens.kt, params spider/spiderTotal/spiderEnsure; Liked keeps own spider, spider=false), LibraryScreens.kt + SmartPlaylistScreens.kt LazyColumns. Built OK, unverified on screen.
- Google login: account/LoginScreen.kt opens system chooser (AccountManager.newChooseAccountIntent, com.google) first, then loads SIGN_IN_URL + &Email=hint. Unverified on device.
- QR: qr-share/server8081.py running on :8081 serves Opentune/app/build/outputs/apk/release/app-release.apk; page http://192.168.3.217:8081/. Downloads/Honmoon.apk = same build (~19:00).
- OPEN: user says widgets were changed by me: restore originals (git diff widget_*_info.xml, drawable-nodpi/widget_preview_*), no redesign; picker previews (Studio controls, Retro TV) show only the mask icon, make them show real widget look as before. Then rebuild, cp to Downloads, adb install -r emulator, show QR link.
