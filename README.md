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


## Casting implementation status (this build)

Implemented:
- Browser QR receiver using the local HTTP media server.
- DLNA / UPnP MediaRenderer discovery and AVTransport control.
- Android system share handoff (not a Bluetooth casting protocol).

Not implemented in this build:
- Google Cast, AirPlay, Miracast, Roku ECP, Fire TV ADB/DIAL,
  Samsung Tizen, LG webOS, Kodi JSON-RPC, VLC RC and WebRTC.
These entries must not be treated as working cast targets until their
protocol adapters, pairing/discovery flows and playback control are added
and tested against real hardware.

## Readability update
The default UI font scale is 140%, the settings range is 90%-180%,
and very small hard-coded labels have been increased.


## Network protocol adapters (rebuild)

This source includes the following real control paths:

- **DLNA / UPnP AVTransport**: SSDP MediaRenderer discovery, device-description parsing, `SetAVTransportURI`, `Play`, `Pause`, and `Stop`.
- **Roku ECP**: probe `GET /query/device-info` on TCP 8060 and launch Roku Media Player channel `15985` with the TermiCast HTTP media URL. The Roku must have that channel installed and permit ECP access.
- **Kodi JSON-RPC over HTTP**: probe `JSONRPC.Ping` on TCP 8080 and invoke `Player.Open`; pause uses `Player.GetActivePlayers` followed by `Player.PlayPause`. Kodi HTTP remote control must be enabled.
- **VLC HTTP interface**: probe `/requests/status.xml` and issue `in_play` / `pl_pause` commands. Enable VLC's web interface; enter its HTTP password in the Cast screen if configured.
- **Browser receiver**: local HTTP server serves a range-capable media URL to a browser on the same LAN.

Roku, Kodi and VLC are added using the target device IP/hostname in Cast Deck. The optional password is kept only in the current app process; it is not written to settings. The phone and target must be able to reach each other on the same LAN, and the target must accept the incoming media URL from the phone. This is not screen mirroring.

**Not implemented in this source:** Google Cast SDK sender/receiver integration, AirPlay, Miracast, Fire TV ADB pairing, Samsung Tizen WebSocket pairing, LG webOS SSAP pairing, and WebRTC screen mirroring. They remain visibly marked NOT BUILT; do not treat their cards as working adapters.
