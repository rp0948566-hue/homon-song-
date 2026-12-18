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
| `docs/images/` | README screenshots |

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
