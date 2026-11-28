# TermiCast

Native Android casting + media player + terminal.

- Kotlin + Jetpack Compose
- Media3 ExoPlayer
- Cutive Mono everywhere
- Blur-blue glassmorphism on a code-editor background
- Local browser-QR cast receiver + real DLNA discovery/control
- Offline Termi AI + optional cloud provider

## Build

GitHub Actions builds the APK on every push to `main`.

Local build (needs JDK 17 + Android SDK 35):

```bash
./gradlew :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Status — Milestone 1

Working: native shell, MediaStore files, persistent queue, Media3 player, background playback, PiP, local cast server, DLNA, offline AI, settings.

Next: Termux PTY + proot, Google Cast/webOS/Tizen/Roku/Android TV/Fire TV adapters, Room + Hilt, Pro/Lite flavors, FFprobe/transcode.

## License

GPLv3. See `LICENSE`.
