# Handoff 2026-12-18
## Done
- Release build ok (skip TDLib+lint flags, see Known-Limitations #12); installed on emulator. Emulator = software GPU, perf (77ms p50) invalid; app PSS ~125MB fine. 120fps needs real device: TODO(measure).
- Home: flags row removed (HomeScreen.kt); spring press Modifier.springClick (ui/home/RefHome.kt) on vinyl sleeves/popular/shortcuts.
- Blender stopped (do not restart). Frames f0-f8 real; f9-f11 by code colour transform from f8 (ref/blender/frames); eyes not enlarged. Contact sheet ref/blender/all12.png.
- Cutout webps app/src/main/res/drawable-nodpi/mood_creature_{0..11}.webp. ui/mood/MoodScreen.kt: Creature() crossfades frames by slider + breathing; MoodState object (SharedPrefs "mood") shared; moodLabel().
- Home: MoodCard (ui/home/RefHome.kt) between vinyls and Popular: creature+slider+"Shuffle for my mood". AppRoot.kt playMood(q) = search songs, shuffled, vm.playAll source "Mood"; used by Home and vibe page.
## Verified on emulator
Mood page red + green, Home card, tap Shuffle -> "Playing from Mood".
## Unverified / open
- Mood does not auto-reorder library/queue; only mood search shuffled. Not tested dark theme, other tabs with RefBottomBar, real-device 120Hz.
- Earlier screenshot issues (blank top gap, mini player overlapping shelf) not investigated.
- f11 slightly neon; f8->f9 jump.

## 2026-12-18 late session
Done (Opentune/app/src/main/java/com/opentune/ui/):
- mood/MoodScreen.kt: added `moodSongs(q)` (mood search + 15 random liked, shuffled). AppRoot.playMood uses it.
- home/RefHome.kt `MoodPicks` shelf + HomeScreen item "ref-mood-picks" (reloads on mood band change). Liked picks random, NOT mood-matched.
- First-run Spotify dialog in AppRoot.kt (prefs "spotify_prompt"/asked, fresh install only). Settings action relabeled "Sync Spotify". core SpotifySync.kt: Liked Songs also addLiked() (one-way).
- components/RubberBand.kt: pull cap 15% of size, RESISTANCE .4, BOUNCE .2 (user: rubber band too much).
- components/PlayerSheet.kt: open player = inset rounded card (56dp strip, 28dp corners, "Swipe down to hide" hint) via fullCard().
Decisions: skipped Spotify saved albums + recently played (no query / would fake listens).
Build: release APK built + installed via adb (success). All compile clean.
Unverified: PlayerSheet inset on device (drag-close alignment, page behind strip look, tint), rubber band feel, Spotify dialog, MoodPicks shelf. No tests added.
Open: "More area" mood placement unclear (ask user). Top gap + mini-player overlap on Home still not fixed. Mood-matched liked ranking needs tags.

## 2026-12-18 (Home dark + gym)
Done (built, installed on emulator, screenshot-checked on Home):
- ui/home/RefBottomBar.kt: rebuilt transparent bar (dark fade, icons+labels, Search = center tab, navigationBarsPadding inside bar so no gap). AppRoot: refBar always true; SystemBarBackdrops bottom off when DOCK.
- ui/theme/Theme.kt: isDark() forced true (all pages dark). Restore mode switch to bring light back.
- ui/home/RefHome.kt: dark palette, SpotifyGrid ("Your Spotify", 2-col, from LibraryStore playlists with spotifyId), MoodCard: dumbbell image + Gym button (glow, plays gymQuery(mood)); HomeScreen got onOpenPlaylist/onOpenLiked.
- VinylShelf.kt: record grey 3A3A3A. res/drawable-nodpi/gym_dumbbell.webp rendered via ref/dumbbell/db.py (Blender 5.3, 2400px).
- mood/MoodScreen.kt moodSongs: 3 parallel searches (q, q mix, q playlist), no liked filler for gym.
- components/PlayerSheet.kt: onClose param; tap in top (INSET+64dp) closes via playerOpen=false (non-consuming pointerInput).
Unverified: other tabs dark look, status-bar icon colour, Spotify grid with real synced data, Gym glow with player closed, tap-close vs drag.
Open: Home top gap/mini-player overlap, "mood in More" meaning, PlayerSheet inset tuning.
