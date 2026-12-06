# Video Compressor v4 (Android, offline)

Native Kotlin + Jetpack Compose (Material 3) app that compresses videos **on the device**.
No internet permission, no accounts, no analytics, no uploads.

## Status — read this first
This project was generated in an environment **without Gradle, the Android SDK or network access**.
It has therefore **NOT been compiled, run, or tested on a device**. Dependency versions were chosen
from known, released versions, but you must do the first build yourself and report any errors.

Not verified: Gradle sync, compilation, unit tests, real compression, playback, cancellation,
airplane-mode run, ZIP-from-APK flow.

## What's new in v4.2
- Release signing: keystore `app/nh-videocompressor.jks` (alias `nh_videocompressor`, valid until 07 Mar 2054),
  configured via `keystore.properties`. Details in `KEYSTORE_INFO.txt`.
- `gradle assembleRelease` now produces a signed `app-release.apk`.
- Added `.github/workflows/build.yml` (debug + signed release APK artifacts).

## v4.1 notes
- Dotted stepped sliders are now much slimmer (28dp tall, 14dp track, 24dp thumb, tiny dots).

## v4 notes
- Ultra-slim layout: smaller fonts, 12dp card padding, 40dp icon tiles, 48dp buttons, compact top bar, slim floating nav, thinner sliders and line bars.

## v3 notes
- Slim, clean UI language: pastel icon tiles, count badges, one-card-per-row navigation, colourful line bars.
- Stepped dotted sliders (dark fill, round thumb) for quality preset, resolution and custom bitrate.
- Settings redesigned: Dark / Light / Auto theme chips, category pages (Compression, Output & Storage, Privacy & Help),
  new defaults (custom bitrate, remove audio) and the NH Developer card -> About page.
- Select Video and Home screens converted to slim list/card layouts.

## v2 notes
- Premium redesign: new typography, gradient hero cards, floating bottom navigation, grid video picker,
  animated gradient progress ring, animated result screen with before/after bars.
- New Settings layout (grouped cards, theme segmented control) and an **NH Developer** card.
- New **About** screen: NH Developer profile, app info, and a Telegram channel button (opens t.me/htmlmovievg in the browser;
  this is an external link, the app itself still has no INTERNET permission).

## Build
- Android Studio Koala+ (or CoGo / AndroidIDE), JDK 17, Android SDK 34.
- Open the folder, let Gradle sync (needs internet once to download dependencies), then Run.
- Versions: AGP 8.5.2, Kotlin 1.9.24, Compose compiler 1.5.14, Compose BOM 2024.09.03, Media3 1.4.1, Coil 2.7.0.
- `gradle/wrapper/gradle-wrapper.properties` points to Gradle 8.7. The wrapper JAR/scripts are not included;
  Android Studio creates them, or run `gradle wrapper --gradle-version 8.7`.
- Unit tests: `./gradlew testDebugUnitTest`.

## Compression engine and licensing
AndroidX **Media3 Transformer** (Apache-2.0). It uses the phone's hardware MediaCodec encoders and writes
MP4 with H.264 video + AAC audio. No FFmpeg, no GPL/LGPL code. Coil (Apache-2.0) is used for local thumbnails.
H.264 patent licensing is handled by the device's own codec, not shipped in the app.

How it works: preset -> target bitrate (bits-per-pixel x resolution x fps, capped at the source bitrate),
optional downscale (never upscales), real progress from the encoder, output validated (file exists, size > 0,
has video track, duration > 0) before it is shown as successful. Temp output is deleted on cancel/failure.

## Honest quality notes
Re-encoding is lossy. High Quality keeps more detail but is not pixel-identical. Already-compressed videos
can get larger; the Completed screen shows that clearly instead of a fake saving.

## Known limitations
- Output format is MP4 only (other formats are not offered because they are not implemented).
- Job state is not persisted across process death; leftover temp files are cleaned at next start.
  A foreground service keeps the process alive during compression.
- "Original" tab from the reference image is not included (not implemented).

## Real-device test checklist
- [ ] Small (<50 MB) and large (>1 GB) video
- [ ] Video with audio / without audio / "Remove audio" on
- [ ] Landscape, portrait, 4K, odd aspect ratios
- [ ] Each preset + each resolution; compare real before/after sizes
- [ ] Low free storage -> clear error, no crash
- [ ] Background the app mid-job; job continues; Home shows progress card
- [ ] Cancel mid-job -> temp file removed, original untouched
- [ ] Rotate during compression
- [ ] Airplane mode: whole flow works
- [ ] Output plays in the app, in Gallery (Save to Gallery), and after Share
- [ ] Rename / delete / sort in My Videos
