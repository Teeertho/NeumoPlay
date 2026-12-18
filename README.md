# NeumoPlay

A modern Android video, audio, and **Bodymovin / Lottie** player built with Jetpack Compose, Material 3, AndroidX Media3 (`ExoPlayer`), and a dual-engine Lottie renderer (`lottie-web` v5.13.0 + Airbnb `lottie-android`).

Designed with rounded edges, soft neumorphism (Dark & Light themes), full playback gestures, and reliable Android **"Open with"** bottom-sheet integration for `.json`, `.lottie`, `.mp4`, `.mkv`, `.mp3`, and more.

## Features

- **Big Lottie Files with Audio (Bodymovin / After Effects)**
  - Single-pass streaming JSON extractor (`LottieStreamExtractor`) that extracts embedded `data:audio/...;base64,...` assets directly to disk while writing a slimmed animation JSON so large video-length Lottie exports (100 MB+) load without OOM crashes.
  - Supports `ty: 6` audio layers, nested precomp audio timing offsets, After Effects `au.lv` dB volume keyframes, `.lottie` (dotLottie) ZIP archives, and manual external audio attachment.
  - **Dual Lottie engines** (switchable in Settings):
    - **Bodymovin SVG** *(default)* — powered by bundled `lottie-web` v5.13.0 via local `shouldInterceptRequest` streaming for full After Effects fidelity (text layers/animators, expressions, masks, inverted track mattes, effects, layer styles, and merge paths).
    - **Bodymovin Canvas** — faster raster vector rendering via `lottie-web`.
    - **Native Android** — upgraded `lottie-android` renderer with merge paths enabled, system font fallback, safe base64 image decoding, and `Auto` / `Hardware` / `Software` render modes.
- **Video & Audio Playback**
  - Powered by AndroidX Media3 (`ExoPlayer`) for `.mp4`, `.mkv`, `.webm`, `.mov`, `.avi`, `.3gp`, `.flv`, `.ts`, `.m4v`, `.mp3`, `.m4a`, `.aac`, `.wav`, `.flac`, `.ogg`, `.opus`, and more.
  - Includes an animated vinyl visualizer stage for audio-only files.
- **Opens from Any App ("Open with" Bottom Sheet)**
  - Registers `ACTION_VIEW` and `ACTION_SEND` intent filters for video, audio, JSON, and `.lottie` MIME types plus `pathSuffix` fallbacks so NeumoPlay pops up cleanly from file managers, WhatsApp, Telegram, Drive, etc.
- **Controls & Gestures**
  - **Double-tap left/right** to rewind/skip with configurable duration (**1–10 seconds**) in Settings and cumulative chaining.
  - **Vertical swipe left/right** for brightness and volume HUDs.
  - Inline volume slider & mute toggle, seekbar with live Lottie frame/FPS counter, speed control (`0.5x`–`2x`), loop toggle, aspect ratio (`Fit` / `Fill` / `Stretch`), screen rotation toggle, and controls lock.
  - Display-cutout-safe compact player UI that avoids selfie camera punch-holes/notches even in immersive mode.
- **Modern Neumorphic Design**
  - Rounded cards, dual-shadow raised buttons, recessed inset tracks, and flat shadow-free translucent player OSD controls.
  - Switch between **Dark** and **Light** neumorphism themes in Settings.
  - Built-in 60 FPS demo Lottie animation and filterable recent files with resume progress.

## Build Requirements

- Android Studio / JDK 17
- Android SDK `compileSdk 36`, `minSdk 31`

```bash
cd LottiePlayer
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Download

Grab the latest pre-built APK from the [Releases](https://github.com/Teeertho/NeumoPlay/releases) page.
