# Next session (Honmoon ANDROID, spider scroller)
State 2026-12-18 22:20: user chose ORIGINAL fur spider (tools/spider/spider_fur.png, no orb web, not overcute) + strand tile (tools/spider/strand.png) as thread. Wired: res/drawable-nodpi/spider_scroller.webp + web_strand.webp (lossless). SpiderScroller.kt: 64dp spider top-right, thread 30dp+20dp*pull, splayed silk fibres+rungs on pull, spring damping 0.8.
0. DONE+verified on emulator (build6): spider hangs under header pill (restTop 58dp), drag scrolls, pill 13/32, silk splays. Threshold lowered to >25 songs (LibraryHome.kt:1817, was PAGE_SIZE) - confirm w/ user.
1. (old) Check tools/build4.log BUILD SUCCESSFUL. Install: adb install -r 'C:/Users/rp094/OneDrive/Desktop/song/Opentune/app/build/outputs/apk/release/app-release.apk'; open Library > Liked, drag spider, screenshot, show user (SendUserFile).
2. User's message cut off at "And after that add in the..." -> ask what.
3. Optimize: pull.value read only in draw/offset lambdas (y/widthDp computed in composition now = recomposition per frame), measure frame times.
4. Ask: where Settings goes; Library top gap + mini-player overlap.
Traps: adb=$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe MSYS_NO_PATHCONV=1; JAVA_HOME jdk-21.0.13.10002-hotspot; one gradle at a time background; never blind-tap emulator; Rust desktop paused; Blender render 2048 fur ~9min (use background).
