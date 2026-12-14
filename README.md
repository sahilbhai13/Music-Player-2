# One3 Infinite - Music Player — Luxe Gold Edition

Developer: **One3 Infinite Studio**

An audiophile-grade offline Android music player crafted with a **Luxe Gold & Obsidian Glass** UI, fluid gesture animations, 18 customizable themes, and a complete 32-bit Studio DSP engine.

## Highlights

- **Luxe Gold Now Playing UI**: Deep obsidian-warm black (`#0A0908`), champagne gold (`#E8C480`) accents, serif editorial track titles, hairline-framed song counter (`51 / 832`), 48-bar glowing real waveform seek bar, glowing gold Play button, centered **Up Next** queue capsule with `-10s / +10s`, clean 2-column `Speed` + `A-B repeat` row, plain-text audio spec line (`FLAC · 48k · 950k`), and a bottom glass navigation bar with **Library**, **Equalizer**, **Themes (Palette)**, and **Settings**.
- **Fluid Animations**: Cover-art `HorizontalPager` with peeking neighbours, vertical swipe-to-library spring gesture, cross-fading song-art glow (`ArtGlow`), title `Crossfade`, `.bounce()` spring button physics, `NowBars` live animated equalizer bars, and directional screen/tab slide transitions.
- **18 Themes & Live Customization**: Default **Luxe Gold**, **Obsidian Liquid Glass**, plus 16 extra themes, custom wallpapers (blur/dim/transparency), Solid/Gradient HSV pickers, accent swatches + hue slider, corner roundness, and dynamic glow range.
- **Studio DSP Engine**: 5/10/15/31-band Graphic EQ, 16-band Parametric EQ, live 32-band spectrum & EQ curve, Auto Output EQ (Speaker/Wired/Bluetooth), 3D/8D, Surround, Stereo Expand, Air, Virtual Bass, Tube Warmth, Balance/Mono, Volume Leveler, 7-slider Reverb, Limiter, Compressor, Auto Headroom, Crossfeed, ReplayGain, Per-Song EQ, Tempo & Pitch, 32-bit Hi-Res Float output, Dither, and 0–12s Overlapping Crossfade.
- **Complete Offline Toolkit**: Integrated Library search bar, 8 reorderable Library tabs, 10 sort modes, Pinch-to-zoom Grid/List view, Embedded & `.lrc` Synced Lyrics, Queue editor, Tag editor, Sleep Timer with fade-out, Home Screen Widget, Earbuds Codec shortcut, and JSON Backup & Restore.

## Build APK via GitHub Actions

1. Push all files (including `.github/workflows/android-build.yml`) to a clean GitHub repository.
2. Open the **Actions** tab and wait ~2–3 minutes for **Build One3 Infinite - Music Player APK** to finish.
3. Download **`One3Infinite-Debug-APK`** from Artifacts, extract, and install `app-debug.apk`.
4. (Optional) Add `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` secrets under **Settings → Secrets and variables → Actions** to auto-build a signed `app-release.apk`.
