# TermiCast — Master Build Prompt (v1, 2026-11-28)

You are building **TermiCast**, a 100% native Android casting + media player + terminal app.
Repository: `https://github.com/Creativeharshit/termicast`
License: GPLv3. No demo/mock data in release builds.

## Product
- Blur-blue glassmorphism over a code-editor background. Font: **Cutive Mono** everywhere.
- Bottom nav: `TERMINAL`, `FILES`, `QUEUE`, `PLAYER`.
- Neon logo: blue-cyan (default) and purple-pink (settings toggle).
- Typewriter, fade, blur and glitch animations; respect reduced motion.
- No WebView UI, no Capacitor, no HTML/CSS/JS app shell. Kotlin + Jetpack Compose only.
- The only web page is the Browser-QR cast receiver served by the app's local HTTP server.

## Milestone 1 (current) — installable APK
1. Native Compose shell: splash, header, bottom nav, settings, theme, Cutive Mono, logo.
2. **Terminal**: native `/system/bin/sh` session, output, input, extra keys, AI explain. PTY/proot is milestone 2.
3. **Files**: MediaStore scan, permissions, storage stats, grid/list, search, filters, path sheet, action card (Play / Queue / Cast Options / Delete / Info / Share / Favorite), real thumbnails.
4. **Queue**: persistent queue, reorder, remove, play all, shuffle, repeat modes, AI next-episode + auto next season matching.
5. **Player**: Media3 ExoPlayer, local file only, custom controls, seek, speed, aspect ratio, subtitles (sidecar SRT), audio tracks, AB repeat, sleep timer, EQ, volume boost, color effects, night mode, mirror, PiP, background playback service + notification, screenshot, share, delete, bookmarks/favorites, smooth landscape rotate.
6. **Cast**: real local HTTP server + browser QR, real DLNA (SSDP discovery + SOAP control), Bluetooth audio handoff. Other adapters scaffolded, never fake devices.
7. **Termi AI**: free offline rule engine + optional OpenAI-compatible cloud (user key). Context-aware, no media upload, never auto-runs dangerous commands.
8. **Background**: foreground playback service, notification controls, wake lock, session restore.
9. **GitHub Actions**: build debug + release APK, upload artifacts.

## Milestone 2
- Termux `terminal-emulator` + `terminal-view` + PTY JNI + proot Alpine/Debian (Pro flavor, targetSdk 28).
- Google Cast, LG webOS, Samsung Tizen, Roku ECP, Android TV, Fire TV, DIAL, AirPlay audio, Miracast handoff, WebRTC mirror, manual IP.
- Room DB, Hilt, full media probe (FFprobe), transcode service.
- Pro (sideload) / Lite (Play Store) flavors, signing, in-app updater.

## Hard rules
- Real data only: MediaStore/SAF files, real discovered devices, real queue. Empty states instead of fake content.
- No stock/demo media in the library. Visual Enhancer may use a clearly labelled procedural DEMO frame; live preview uses the current video.
- Offline-first. Cloud AI is opt-in and never uploads media.
- No DRM bypass, no piracy sources, no auto shell execution.
- Cutive Mono has one weight: hierarchy via size, colour, letter-spacing and glow.
- Devanagari fallback: Noto Sans Devanagari (add later).
- Build must stay green on GitHub Actions.

## Current status
- M1 scaffold in progress.
- Build route: GitHub Actions (`Creativeharshit/termicast`).
- Local machine has no JDK/Android SDK; CI is the source of truth for compilation.

## Acceptance for M1
- `./gradlew :app:assembleDebug` passes.
- APK installs on Android 8+.
- Terminal runs shell commands; Files lists real media; Queue persists; Player plays a real local video; Browser QR and DLNA discovery work on a real LAN; AI answers offline; background notification appears.
