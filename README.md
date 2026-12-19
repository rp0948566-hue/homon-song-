# Honmoon Song

Music player project: Android app (Honmoon / NepTune, Kotlin + Jetpack Compose), a Rust desktop port, and supporting tools.

## Screenshots

| Home + Mood | Library | Player |
|---|---|---|
| ![Home with mood slider](docs/images/shot2s.png) | ![Library](docs/images/shot5s.png) | ![Player](docs/images/shot4s.png) |

![Screen](docs/images/shot3s.png)

## What's inside

| Folder | What |
|---|---|
| `Opentune/` | Android app (Kotlin, Compose), web, iOS, services |
| `honmoon-desktop/` | Rust + egui desktop port (Windows / Ubuntu) |
| `LiquidGlassKit/` | Apple-style glass UI kit (Swift) |
| `qr-share/` | Tiny Python LAN server to share APK via QR |
| `Obsidian/` | Project notes, handoffs, decisions |
| `docs/images/` | README screenshots and 3D previews |
| `ref/` | Blender scripts, renders, design references |
| `tools/` | Spider/strand Blender scripts, rust-blender-mcp, test shots |
| `releases/` | Latest APK and 3D asset zip |

## 3D assets (Blender)

Everything 3D was modelled and rendered in Blender 5.3 (Cycles, hair-particle fur). Sources, renders and ready-to-ship sprites are all in this repo.

| Asset | Preview | Where |
|---|---|---|
| Mood creature, 12 frames red (angry) to green (calm) | ![Mood creature frames](docs/images/mood-creature-frames.png) | sprites `Opentune/app/src/main/res/drawable-nodpi/mood_creature_*.webp`; Blender `ref/blender/fur.py`, `ref/blender/render_all.sh`; full 4096px renders `ref/blender/frames/`; morph video `ref/blender/mood_morph.mp4` |
| Fur spider (scroll handle) | ![Fur spider](docs/images/spider-fur.png) | `tools/spider/build_fur_spider.py`, sprite `spider_scroller.webp` |
| Spider on web (variant) | ![Spider web](docs/images/spider-web.png) | `tools/spider/build_fur_spider_web.py`, `build_web.py` |
| Silk thread tile | ![Silk strand](docs/images/silk-strand.png) | `tools/spider/build_strand.py`, sprite `web_strand.webp` |

**How they behave**
- *Mood creature:* a mood value 0..1 picks a position over the 12 frames; the two nearest are cross-faded, driven by a soft spring (damping 0.7), with idle breathing and sway. Microphone level adds +0.3 and a bounce while listening.
- *Spider scroller:* hangs from a silk thread top-right; dragging it down maps 0..1 to the item index of a long list, loose fibres and rungs splay as you pull, an "n / total" pill shows the position, and it springs back on release.

Render a frame: `blender -b -P ref/blender/fur.py -- <mood 0..1> <out.png> <resolution>`.
A standalone bundle of the assets with a plain-language guide is in `releases/Honmoon-3D-Assets.zip`.

## Downloads

- `releases/Honmoon-latest.apk`: latest release build of the Android app.
- `releases/Honmoon-3D-Assets.zip`: 3D asset bundle (sprites, Blender scripts, previews, README).

## Backup contents

This repo is a full backup: app source, Rust desktop port, Blender scripts and all renders (`ref/`), design references, tools, QR server, Obsidian vault with handoffs (`Obsidian/`, including `.obsidian`), and Claude memory notes (`docs/claude-memory/`). Only regenerable build outputs (`build/`, `target/`, `.gradle/`) and secrets (`local.properties`, keystores, `.env`) are left out. Sub-folders that were separate git repos (`Opentune`, `LiquidGlassKit`, `tools/rust-blender-mcp`, `ref/forma`, `ref/sculta`) are stored as plain files; their original remotes are listed in `docs/SUBREPOS.md`.

## Build

**Android**
```
cd Opentune
./gradlew assembleRelease
```

**Desktop (Rust)**
```
cd honmoon-desktop
cargo run --release
```

On Windows you can also run `run-honmoon-desktop.bat`.

## License

See `Opentune/LICENSE` (GPL-3.0).
