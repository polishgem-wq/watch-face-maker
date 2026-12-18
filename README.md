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
| Package, validate and send the face to the watch | Next |
| Built-in image packs (elephants, retro cartoons) | Later |

## Getting the APKs

Every push to `main` builds two APKs on GitHub Actions (Actions tab, latest run, **apks** artifact). Tagged versions (`v0.1.0`, ...) also appear on the Releases page.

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

## Project layout

- `app/`: phone app (Kotlin, Jetpack Compose). `model/FaceDesign.kt` is the design, `ui/FacePreview.kt` draws it, `wff/WffWriter.kt` turns it into Watch Face Format XML.
- `wear/`: watch companion app. It will receive faces and install them with the Watch Face Push API.
