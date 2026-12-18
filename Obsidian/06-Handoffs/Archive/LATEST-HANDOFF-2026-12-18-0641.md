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
