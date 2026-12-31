<div align="center">

<img src="desktop/assets/icon/icon.png" alt="Honmoon Icon" width="112" />

# Honmoon

**A modern, fast music player for Windows, Ubuntu, macOS, and Android.**

Spotify-style recommendations paired with YouTube Music playback, synced lyrics, mood discovery, and a native desktop window.

<br />

<a href="https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Windows.exe">
  <img src="https://img.shields.io/badge/DOWNLOAD_FOR_WINDOWS-10_%2F_11_(.exe)-0078D4?style=for-the-badge&logo=windows&logoColor=white" alt="Download Honmoon for Windows" height="44" />
</a>
&nbsp;
<a href="https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Ubuntu.deb">
  <img src="https://img.shields.io/badge/DOWNLOAD_FOR_UBUNTU-22.04%2B_(.deb)-E95420?style=for-the-badge&logo=ubuntu&logoColor=white" alt="Download Honmoon for Ubuntu" height="44" />
</a>
&nbsp;
<a href="https://github.com/rp0948566-hue/homon-song-/raw/main/releases/Honmoon-latest.apk">
  <img src="https://img.shields.io/badge/DOWNLOAD_FOR_ANDROID-(.apk)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Download Honmoon for Android" height="44" />
</a>

<br />

<a href="https://github.com/rp0948566-hue/homon-song-/releases/latest">
  <img src="https://img.shields.io/github/v/release/rp0948566-hue/homon-song-?style=flat-square&label=Latest%20Release&color=6E56CF" alt="Latest Release" />
</a>
<a href="https://github.com/rp0948566-hue/homon-song-/releases">
  <img src="https://img.shields.io/github/downloads/rp0948566-hue/homon-song-/total?style=flat-square&color=2EA043" alt="Downloads" />
</a>
<a href="https://github.com/rp0948566-hue/homon-song-/actions/workflows/release.yml">
  <img src="https://img.shields.io/github/actions/workflow/status/rp0948566-hue/homon-song-/release.yml?style=flat-square&label=CI%20Build" alt="CI Build" />
</a>
<a href="desktop/LICENSE">
  <img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square" alt="License GPL-3.0" />
</a>

<br />

[Download](#-downloads) · [Screenshots](#-screenshots) · [Install Guide](#-installation) · [Features](#-features--recommendations) · [Troubleshooting](#-troubleshooting) · [Build from Source](#-build-from-source)

</div>

---

## Downloads

| Platform | Package | Requirements | Direct Download |
| :--- | :--- | :--- | :--- |
| **Windows** | `Honmoon-Windows.exe` (Desktop Window App) | Windows 10 / 11 (x64) + Edge WebView2 Runtime | [**Download Windows Installer**](https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Windows.exe) |
| **Ubuntu / Linux** | `Honmoon-Ubuntu.deb` | Ubuntu 22.04+ (x64) | [**Download .deb**](https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Ubuntu.deb) |
| **Android** | `Honmoon-latest.apk` | Android phone / tablet | [**Download APK**](https://github.com/rp0948566-hue/homon-song-/raw/main/releases/Honmoon-latest.apk) |
| **macOS** | Source / Release builds | macOS | [**View Releases**](https://github.com/rp0948566-hue/homon-song-/releases) |

> **Windows fix included:** The latest `Honmoon-Windows.exe` installer now bundles **`WebView2Loader.dll`** right next to `Honmoon.exe`, fixing the `0xC0000135 (STATUS_DLL_NOT_FOUND)` startup failure on Windows 10/11.

---

## Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="shot2.png" alt="Mood Discovery & Vinyls" width="210" /><br /><sub><b>Mood Discovery &amp; Vinyls</b></sub></td>
      <td align="center"><img src="shot.png" alt="Now Playing & Lyrics" width="210" /><br /><sub><b>Now Playing &amp; Lyrics</b></sub></td>
      <td align="center"><img src="shot3.png" alt="Mood Picks & Shortcuts" width="210" /><br /><sub><b>Mood Picks &amp; Shortcuts</b></sub></td>
      <td align="center"><img src="shot5.png" alt="Library & Recently Played" width="210" /><br /><sub><b>Library &amp; Playlists</b></sub></td>
    </tr>
  </table>
</div>

---

## Installation

### Windows (10 / 11) — Desktop Window

1. Click [**Download for Windows (`Honmoon-Windows.exe`)**](https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Windows.exe).
2. Double-click `Honmoon-Windows.exe`.
   - It installs silently for the current user (no setup wizard, no admin prompt).
   - It places `Honmoon.exe` and `WebView2Loader.dll` in `%LOCALAPPDATA%\Programs\Honmoon\`.
   - It creates **Desktop** and **Start Menu** shortcuts and launches Honmoon in its own window.
3. Because the binary is not code-signed, Windows SmartScreen may prompt once: click **More info -> Run anyway**.

> **Verify install:** Open `%LOCALAPPDATA%\Programs\Honmoon\` and confirm both `Honmoon.exe` and `WebView2Loader.dll` are present.

**Uninstall on Windows:** Run `%LOCALAPPDATA%\Programs\Honmoon\uninstall.exe` or use **Settings -> Apps -> Installed apps -> Honmoon**.

### Ubuntu / Debian Linux

1. Click [**Download for Ubuntu (`Honmoon-Ubuntu.deb`)**](https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Ubuntu.deb).
2. Double-click the `.deb` file and press **Install**, or run:
   ```bash
   sudo apt install ./Honmoon-Ubuntu.deb
   ```
3. On older Ubuntu versions where system libraries differ, [build from source](#-build-from-source).

### Android

1. Click [**Download APK (`Honmoon-latest.apk`)**](https://github.com/rp0948566-hue/homon-song-/raw/main/releases/Honmoon-latest.apk).
2. Open the downloaded file on your phone and allow installation from your browser/files app if prompted.

---

## Features & Recommendations

- **Native Desktop Window (Rust):** Fast native UI built on `eframe`/`egui` + `wry` (WebView2 on Windows, WebKitGTK on Linux, WKWebView on macOS).
- **Rich Playback:** Volume normalization, downloads, synced lyrics, mini-player, system media controls, Discord Rich Presence, AirPlay/Chromecast support, and global hotkeys.
- **Same smart radio rules on Desktop and Phone:**
  - A song's radio starts with Spotify's picks for it, then YouTube Music's.
  - Bhojpuri, Haryanvi, and old songs are excluded from recommendations by default. Searching still finds them, and starting one directly plays radio of its own kind (desktop).
  - They automatically return to recommendations once you play 15 such songs through within 30 days.
  - Nothing played in the last 3 hours repeats, and the same artist does not play twice in a row.
  - When filtering leaves too few songs, the desktop radio digs further from its last pick.

---

## Project Structure

| Folder | Description |
| :--- | :--- |
| [`desktop/`](desktop) | Native desktop player (Rust, based on Aeri / `ytm-rs`) for Windows, Ubuntu, and macOS |
| [`app/`](app) | Android music app (Kotlin, Jetpack Compose, based on OpenTune) |
| [`releases/`](releases) | Pre-packaged Android APK, 3D assets archive, and git history bundle |
| [`docs/`](docs) | Additional documentation and notes |
| [`honmoon-desktop/`](honmoon-desktop) | Earlier lightweight desktop prototype (`run-honmoon-desktop.bat`) |
| [`.github/workflows/release.yml`](.github/workflows/release.yml) | Automated multi-platform CI release workflow |

---

## Troubleshooting

### Windows: App closes immediately with no window (`0xC0000135`)
- **Cause:** `WebView2Loader.dll` is missing from `%LOCALAPPDATA%\Programs\Honmoon\`.
- **Fix:** Download and run the latest [**Honmoon-Windows.exe**](https://github.com/rp0948566-hue/homon-song-/releases/latest/download/Honmoon-Windows.exe), which now includes `WebView2Loader.dll`. If Microsoft Edge WebView2 Runtime is missing on an older Windows PC, install it from Microsoft's WebView2 Runtime download page.

### Linux: Only Honmoon is very quiet while other apps are normal
- **Cause:** PipeWire saved a very low stream volume (`0.0156`) for the app. `wpctl set-volume` does not fix it because it only changes `channelVolumes`.
- **Fix** (while a song is playing):
  1. Run `wpctl status` and note the ID of `PipeWire ALSA [ytm-rs]` under **Streams**.
  2. Run:
     ```bash
     pw-cli set-param <id> Props '{ volume: 1.0 }'
     ```
  WirePlumber persists the setting across restarts.

### Loud songs crackle or sound harsh
- **Cause:** Volume normalization was off while system volume was above 100%.
- **Fix:** Open **Settings -> Normalization** and select **Loud** (or **Normal**).

---

## Build from Source

### Desktop (Rust)

```bash
cd desktop
cargo build --release
```

#### Build the Windows NSIS Installer
```bash
makensis -DEXE=target/release/ytm-rs.exe -DWEBVIEW2_DLL=target/release/WebView2Loader.dll -DOUT=Honmoon-Windows.exe installer/honmoon.nsi
```

#### Build the Windows Inno Setup Installer
Ensure `WebView2Loader.dll` is present next to `target\release\ytm-rs.exe`, then run:
```powershell
& "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe" /DAppVersion=0.5.0 desktop\installer\ytm-rs.iss
```

### Android (Gradle)

```bash
cd app
./gradlew :app:assembleRelease -PuniversalOnly=true -x checkTdlibLibraries
```

### Automated Releases

Multi-platform builds are run by [GitHub Actions](.github/workflows/release.yml) whenever a version tag (such as `v1.0.2`) is pushed:

```bash
git tag v1.0.2
git push origin v1.0.2
```

---

## Credits & License

- [`desktop/`](desktop) is based on the open-source **Aeri / ytm-rs** player (license in [`desktop/LICENSE`](desktop/LICENSE)).
- [`app/`](app) is based on **OpenTune** (license in [`app/LICENSE`](app/LICENSE)).
