# Next session (Honmoon, ANDROID ONLY)
0. User dropped Rust desktop (honmoon-desktop) - do NOT work on it. Start emulator and verify the app.
1. Start emulator, install release apk, launch: am start -n com.opentune/.icon.Classic --es appledesign on
2. Verify on emulator: Search tiles art, Recommended (play song -> list reseeds, endless, no jump on trim).
3. Ask user: where should Settings go now (gear removed)? Library chips+Recents design confirm (image 7).
4. Fix: Library top gap too big; mini-player overlaps Home Shortcuts + list ends.
5. Then Apple A-Z pass (appleGlassFace components/Poster.kt:115, gate appleLook()), GitHub private vermilion-echo (user runs gh auth login).
Files: search/CategoryArt.kt, search/Categories.kt, home/RecommendedScreen.kt, AppRoot.kt (TabPillBar ~1127), library/LibraryHome.kt (header ~456).
Don't reread whole: HomeScreen/BottomChrome/PlayerSheet/PlayerScreen/PlayerParts/LibraryHome.
Traps: adb=$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe MSYS_NO_PATHCONV=1; JAVA_HOME=/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot; build from Opentune: ./gradlew.bat :app:assembleRelease -PuniversalOnly=true -x checkTdlibLibraries -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease (background, one at a time); apk app/build/outputs/apk/release/app-release.apk; screen 1080x2400. Nav taps y~2290: Home 133, Recommended 403, Search 673, Library 943. Never blind-tap (gear->sign in).
User: caveman, follow instructions exactly, never guess silently, tell truth. Images given = bugs to fix.
