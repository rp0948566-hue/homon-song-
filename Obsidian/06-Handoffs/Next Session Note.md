# Next session (Honmoon ANDROID, spider scroller)
State: shipped + pushed (1c9c322). User said "perfect now". Spider 64dp under header pill, hint bubble, splaying silk, list>25 songs.
1. Optimize without quality loss: SpiderScroller.kt: read pull.value only in draw/offset lambdas (y, widthDp, strandW are computed in composition = recompose per frame); throttle snapTo; measure frame times (adb shell dumpsys gfxinfo com.opentune framestats). TODO(measure).
2. Check spring-back after release on emulator (never visually verified).
3. Ask user: message cut off "And after that add in the..."; confirm threshold 25 (was 50); where Settings goes; Library top gap + mini-player overlap.
Files: ui/library/SpiderScroller.kt (166+ lines, ok to read), LibraryHome.kt only Grep near line 1817.
Traps: adb=$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe MSYS_NO_PATHCONV=1; JAVA_HOME=/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot; build from Opentune: ./gradlew.bat :app:assembleRelease -PuniversalOnly=true -x checkTdlibLibraries -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease (3 min, one at a time, background). Emulator: Library tab tap (942,2225), Liked Music (150,450); drag spider from (960,300). Never blind-tap. Don't commit tools/rust-blender-mcp (519MB). Rust desktop paused.
User: caveman, follow exactly, never overcute spider.
