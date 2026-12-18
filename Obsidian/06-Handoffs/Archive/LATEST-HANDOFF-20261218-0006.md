# Handoff 2026-12-17
Goal: NepTune (github.com/justshivv/Opentune, from Instagram post Dg-NxwUIw3Y) running in emulator, then Apple-Music + Apple Liquid Glass look.
## Done
- Cloned to `song/Opentune` (branch `apple-music-style`, `main` untouched). Reference lib cloned to `song/LiquidGlassKit` (read-only study).
- Built debug APK (JDK21, `local.properties` sdk.dir, junction `Sdk/platforms/android-37` -> `android-37.0`). Installed x86_64 APK on AVD `kharcha36` (API 36). App runs.
- Found: app already has Liquid Glass (`ui/components/Glass.kt`, kyant backdrop, settings Glass style, Material look must be OFF) and `PlayerStyle.APPLE_MUSIC` (Settings > Player layout).
- Only code edit: `app/src/main/java/com/opentune/ui/player/PlayerScreen.kt` ~10 lines: new `playerGlassButtons()` = posterLayout() || APPLE_MUSIC; used for star/more/bottom capsule glass.
## Verified
- `:app:assembleDebug` BUILD SUCCESSFUL; app launches; player renders; no crash seen.
## Unverified / failed
- Glass in Apple player still looks flat (dark discs, no refraction). Guess: full-screen cover not recorded as LocalBackdrop. Unconfirmed. Emulator software GPU may flatten it. Not tested on phone/unit tests.
## Open
- User wants real Apple-glass feel; will give exact instructions. Do what they say, small steps.
