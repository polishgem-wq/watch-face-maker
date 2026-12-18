# Watch Face Maker

An Android phone app for designing watch faces with a live preview and sending them straight to a Samsung Galaxy Watch5 (One UI 8 Watch / Wear OS 6). No store, server or account sits in between: the phone builds the face and sends it to the watch over Bluetooth.

Plan: [Watch face designer app plan](https://claude.ai/artifact/988jE1P4XKYAC3zJNfJqX4)

## Status

| Feature | State |
| --- | --- |
| Live round preview (450 x 450) | Done |
| Clock type, font and color | Done |
| Complications 1 to 5 and their color | Done |
| Import a background image | Done |
| Watch Face Format XML writer | Done, with unit tests |
| Package, validate and send the face to the watch | Done, needs testing on a real Watch5 |
| Built-in image packs (elephants, retro cartoons) | Later |

## Getting the APKs

Every push to `main` builds two APKs and publishes them on the [latest release](https://github.com/polishgem-wq/watch-face-maker/releases/latest).

- `watch-face-maker-phone.apk`: the designer app for your phone.
- `watch-face-maker-watch.apk`: the small companion app for the watch.

### Install on the phone

1. Download `watch-face-maker-phone.apk` on your phone.
2. Tap it. Android asks to allow installs from your browser or Files app the first time. Allow it, then tap Install.

### Install on the Galaxy Watch5

The watch can't install an APK by tapping it, so this is done once over Wi-Fi:

1. Make sure the watch is on One UI 8 Watch (Settings > Software update).
2. On the watch: Settings > About watch > Software information, tap **Software version** 5 times to turn on Developer options.
3. Settings > Developer options: turn on **ADB debugging** and **Wireless debugging**. Note the IP address and port shown, and tap **Pair new device** to get a pairing code.
4. On a computer with [Android platform-tools](https://developer.android.com/tools/releases/platform-tools) installed:
   ```
   adb pair <watch-ip>:<pairing-port>      # enter the pairing code
   adb connect <watch-ip>:<port>
   adb install watch-face-maker-watch.apk
   ```
   Without a computer, a phone sideload app that supports Wireless debugging can do the same.
5. Turn Wireless debugging off again when done.

## Using it

1. Open Watch Face Maker on the watch once and tap **Allow switching faces**.
2. Design a face on the phone and tap **Install on watch**.
3. The face is built and checked on the phone, sent over Bluetooth, installed and made active.
   Wear OS 6 lets the app keep one face on the watch, so each install replaces the previous one.
   If the face doesn't switch automatically, long-press the watch face and pick it.

## Project layout

- `app/`: phone app (Kotlin, Jetpack Compose). `model/FaceDesign.kt` is the design, `ui/FacePreview.kt` draws it, `wff/WffWriter.kt` turns it into Watch Face Format XML.
- `app/.../face/`: builds the face APK on the phone with [Pack](https://github.com/google/pack) (prebuilt native library from [Androidify](https://github.com/android/androidify), Apache 2.0), signs it, and runs Google's Watch Face Push validator.
- `app/.../transfer/` and `wear/`: send the APK over the Wear Data Layer and install it with the Watch Face Push API.
- Fonts in `app/src/main/assets/fonts` are under the SIL Open Font License (see `licenses/`).
