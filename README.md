# TermiCast

Native Android casting + media player + terminal.

- Kotlin + Jetpack Compose (no WebView app shell)
- Media3 ExoPlayer 1.5.1
- Cutive Mono everywhere
- Blur-blue glassmorphism on a code-editor background
- Local browser-QR cast receiver + real DLNA discovery/control
- Real Roku ECP, Kodi JSON-RPC, VLC HTTP and AirPlay v1 video control
- Offline Termi AI + optional cloud provider
- Real GitHub Releases update card
- In-app logo-size and font-size controls

## Install

Download the latest signed APK from GitHub Releases:

```text
https://github.com/Creativeharshit/termicast/releases/latest
```

Release APK application id: `com.termicast.app`

If an older TermiCast build is already installed, uninstall it once before installing
this build. Older CI APKs used a temporary debug signing key, so Android may reject an
in-place update. From version `1.1.1` onward the project uses the stable sideload key in
`keystore/termicast.jks`, so future builds can update in place.

Debug builds use the separate application id `com.termicast.app.debug` and are labelled
`TermiCast DEV`, so they can be installed next to the release build.

## Appearance controls

Open **Quick Panel → CONFIG → Appearance**:

- **Font size** — slider plus `A-`, `Reset`, `A+` buttons (90%–180%, default 140%).
- **App logo size** — slider (60%–200%).
- **Live appearance preview** — shows the real logo and current scale values.
- **Reset appearance** — restores font 140% and logo 100%.

Font scaling is applied globally through Compose density, so it affects every screen.
Logo scaling is applied to the real `TermiLogo` in the header and the preview.

## Updates

**Quick Panel → CONFIG → About → Check for updates** calls the real GitHub Releases API:

```text
https://api.github.com/repos/Creativeharshit/termicast/releases/latest
```

The card distinguishes four real states: update available, already up to date, no release
published yet, and network/API failure. It shows the real release title, version, date,
APK size and release notes. Buttons open the real release or APK download URL in the
browser. There is no fake update, no simulated success and no auto-install.

## Build

GitHub Actions builds debug and release APKs on every push to `main`:

```bash
./gradlew :app:assembleDebug :app:assembleRelease
```

Local build needs JDK 17 + Android SDK 35. The build expects the sideload keystore at
`keystore/termicast.jks`. CI creates it on the first run and uploads it as the
`termicast-keystore` artifact; commit that file once so later builds keep the same
signature. This key is for direct APK distribution, not for Google Play.

APKs:

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

## Status — Milestone 1

Working: native shell, MediaStore files, persistent queue, Media3 player, background
playback, PiP, local cast server, DLNA, offline AI, settings, font/logo scaling,
GitHub release update card.

Player controls wired to real Media3 state: play/pause (including ended/idle recovery),
seek, speed, volume boost, repeat modes, next/previous, A-B repeat, sleep timer, video
effects, equalizer, loudness enhancer, subtitles, audio tracks, screenshots, share,
delete, PiP, fullscreen, visual enhancer and background playback service. The video
surface is a `TextureView`, so mirroring, screenshots and effects operate on the real
decoded frames.

Next: Termux PTY + proot, Google Cast/webOS/Tizen/Fire TV adapters, Room + Hilt,
Pro/Lite flavors, FFprobe/transcode.

## Casting implementation status

Implemented and real:

- **Browser QR receiver** — the native local HTTP server serves a range-capable media
  URL to a browser on the same LAN.
- **DLNA / UPnP AVTransport** — SSDP MediaRenderer discovery, device-description
  parsing, `SetAVTransportURI`, `Play`, `Pause` and `Stop`, with UPnP fault detection.
- **Roku ECP** — probe `GET /query/device-info` on TCP 8060 and launch Roku Media Player
  channel `15985` with the TermiCast media URL. Roku must have that channel installed
  and permit ECP access.
- **Kodi JSON-RPC over HTTP** — probe `JSONRPC.Ping` on TCP 8080 and invoke
  `Player.Open`; pause uses `Player.GetActivePlayers` followed by `Player.PlayPause`.
  Kodi HTTP remote control must be enabled.
- **VLC HTTP interface** — probe `/requests/status.xml` and issue `in_play` /
  `pl_pause` commands. Enable VLC's web interface; enter its HTTP password in the Cast
  screen if configured.
- **AirPlay v1 video** — probe `/info` on TCP 7000 and POST `/play` with a real
  `text/parameters` body; pause uses `/rate?value=0.0`. This is AirPlay v1 video, not
  AirPlay 2 screen mirroring.

The phone and target must reach each other on the same LAN, and the target must accept
the incoming media URL from the phone. This is not screen mirroring.

Not implemented in this source:

- Google Cast SDK sender/receiver integration
- Miracast
- Fire TV ADB pairing
- Samsung Tizen WebSocket pairing
- LG webOS SSAP pairing
- WebRTC screen mirroring

Those entries remain visibly marked **NOT BUILT**. They are not treated as working cast
targets and no fake success is reported.

## License

GPLv3. See `LICENSE`.
