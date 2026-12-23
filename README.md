# Honmoon

Music player for phone and desktop.

| Section | Folder | What |
|---|---|---|
| **App** | [`app/`](app) | Android music app (Kotlin, Jetpack Compose) |
| **Desktop** | [`desktop/`](desktop) | Desktop player (Rust) for Windows, Ubuntu, macOS |

## Download

| | Click to download |
|---|---|
| 🪟 **Windows** (10/11) | [**⬇ Honmoon-Windows.exe**](https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Windows.exe) |
| 🐧 **Ubuntu** (26.10+) | [**⬇ Honmoon-Ubuntu.deb**](https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Ubuntu.deb) |

### Install
- **Windows:** download, then double-click `Honmoon-Windows.exe`. It installs silently (no setup window, no admin prompt) and opens the app. Because the file is not code-signed, Windows SmartScreen may ask once: *More info → Run anyway*.
- **Ubuntu:** double-click the `.deb` and press Install (Ubuntu always asks for your password), or run `sudo apt install ./Honmoon-Ubuntu.deb`.
- Older Ubuntu: build from source (below).

## Recommendations (same rules on desktop and phone)
- A song's radio starts with Spotify's picks for it, then YouTube Music's.
- Bhojpuri, Haryanvi and old songs are not recommended. Searching still finds them, and a song you start this way gets radio of its own kind (desktop).
- They come back on their own once you play 15 such songs through within 30 days.
- Nothing played in the last 3 hours repeats, and one artist doesn't play twice in a row.
- When filtering leaves too few songs, the desktop radio digs further from its last pick.

## Build from source
- Desktop: `cd desktop && cargo build --release`
- Android app: `cd app && ./gradlew :app:assembleRelease -PuniversalOnly=true -x checkTdlibLibraries`

Releases are built by [GitHub Actions](.github/workflows/release.yml): push a tag like `v1.0.0`.

## Notes
`desktop/` is based on the open-source Aeri / ytm-rs player, `app/` on OpenTune; their licenses are in each folder.
