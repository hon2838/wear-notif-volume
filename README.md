# Wear Notif Volume

[![Latest Release](https://img.shields.io/github/v/release/hon2838/wear-notif-volume?label=release&color=A8C7FA)](https://github.com/hon2838/wear-notif-volume/releases/latest)
[![Wear OS](https://img.shields.io/badge/Wear%20OS-3.0%2B%20(API%2030%2B)-1F3B57?logo=wearos&logoColor=white)](https://developer.android.com/wear)
[![License: MIT](https://img.shields.io/badge/License-MIT-81C995.svg)](LICENSE)

A lightweight, standalone **Wear OS app + Tile** for adjusting **Notification sound volume (`STREAM_NOTIFICATION`)** independently on smartwatches where Android 14 decoupled notification and ring volumes without adding a notification slider to Wear OS Settings (such as the **Xiaomi Watch 2**).

<p align="center">
  <img src="docs/screenshots/watch-app.png" alt="Wear Notif Volume running on a Xiaomi Watch 2 (466×466 round display)" width="260" />
</p>

<p align="center">
  <em>Captured directly on a Xiaomi Watch 2 running Wear OS 5 (Android 14)</em>
</p>

---

## Features

- **Wear OS Tile (`Notif Volume`)** — Swipe from your watch face to adjust Notification volume (`0–7`) directly with `−` / `+`, view the segmented level bar and live ringer mode (`Normal` / `Vibrate` / `Silent`), play a **Test Sound**, or tap the level to launch the full app.
- **Standalone Wear OS App** — Pure black OLED round-screen UI with large tap targets, rotary crown support, haptic feedback, and a **Test Sound** button.
- **Secondary Stream Controls** — Scroll down inside the app for quick `−` / `+` controls for **Ring**, **Alarm**, and **Media** volumes.
- **Live Sync** — Changes in the app immediately update the Tile, and swiping to the Tile refreshes its live system volume state.
- **Zero Permissions & No Root** — Uses standard Android `AudioManager` APIs. Once installed, no PC or ADB connection is needed.

---

## Download & Install (Prebuilt APK)

Download the latest APK from the [**Releases**](https://github.com/hon2838/wear-notif-volume/releases/latest) page.

### Install via Wireless ADB (Xiaomi Watch 2 & other Wear OS watches)

1. On your watch, enable Developer Options (**Settings → System → About → Versions** → tap **Build number** 7 times).
2. Connect your watch and computer to the **same Wi-Fi network**.
3. On your watch, open **Settings → Developer options → Wireless debugging** and toggle it **ON**.
4. Pair once (first time only): tap **Pair new device**, then on your computer run:
   ```bash
   adb pair <WATCH_IP>:<PAIR_PORT> <6_DIGIT_CODE>
   ```
5. Connect using the main IP & port shown on the Wireless debugging screen:
   ```bash
   adb connect <WATCH_IP>:<CONNECT_PORT>
   ```
6. Install the APK:
   ```bash
   adb install -r wear-notif-volume-v1.1.1.apk
   ```

> **Tip:** You can also sideload the APK directly from your Android phone using apps like **Wear Installer 2** or **Bugjaeger**.

### Adding the Wear OS Tile

- **On the watch:** Swipe left/right from the watch face, long-press any tile, tap **`+` (Add tile)**, and select **Notif Volume**.
- **From your phone:** Open your watch companion app (e.g. **Mi Fitness** → **Device** → **Tiles**) and add **Notif Volume**.
- **Via ADB (optional):**
  ```bash
  adb shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE \
    --es operation add-tile \
    --ecn component com.hon2838.notifvolume/com.hon2838.notifvolume.NotifVolumeTileService
  ```

---

## Why This Exists (Technical Background)

### 1. Missing Notification Volume Slider on Wear OS / Android 14
Starting in Android 14, `AudioService` decoupled `STREAM_NOTIFICATION` from `STREAM_RING` (`mNotifAliasRing=false`). However, Wear OS's built-in Sound Settings (`/system/priv-app/ClockworkSettings/ClockworkSettings.apk` → `res/xml/prefs_sound.xml`) only defines five volume sliders:

| Slider in Wear OS Settings | Android Stream | ID |
| --- | --- | --- |
| Media volume | `STREAM_MUSIC` | `3` |
| Call volume | `STREAM_VOICE_CALL` | `0` |
| Accessibility volume | `STREAM_ACCESSIBILITY` | `10` |
| Ring volume | `STREAM_RING` | `2` |
| Alarm volume | `STREAM_ALARM` | `4` |
| *(Missing)* | `STREAM_NOTIFICATION` | `5` |

Because there is no `stream="5"` preference, lowering **Ring volume** to `1/7` in Settings leaves **Notification volume** orphaned at its default **`5/7`** (`volume_notification_speaker=5`) with no UI way to turn it down.

### 2. Why `adb shell cmd media_session volume` Fails on Android 14
On Android 14, `cmd media_session volume --stream 5 --set 1` fails silently with a `SecurityException` in `logcat` because `VolumeCtrl` passes `com.android.server.media` as the calling package under UID `2000` (`com.android.shell`), causing `AppOpsManager` to reject `AUDIO_NOTIFICATION_VOLUME`. A normal Android app calling `AudioManager.setStreamVolume(STREAM_NOTIFICATION, ...)` works cleanly with its own UID/package.

### 3. Why **Test Sound** Uses a Calibrated Synthesized Chime
On Wear OS, `com.google.wear.services` (`NotificationCollectorService`) holds `mListenerHints=6`, which applies an AppOps restriction (`PLAY_AUDIO usage=USAGE_NOTIFICATION: mode=ignore`) that causes `AudioFlinger` to silently mute direct `USAGE_NOTIFICATION` playback from third-party apps. Additionally, some Wear OS builds leave `settings/system/notification_sound` unset (`null`).

To work around this without root or privileged flags, `VolumeHelper` synthesizes a clean two-note bell chime and plays it via `AudioTrack` over an unmuted carrier stream (`USAGE_ALARM` or `USAGE_MEDIA`) with linear gain calibrated using `AudioManager.getStreamVolumeDb(STREAM_NOTIFICATION, level, TYPE_BUILTIN_SPEAKER)` to match your real notification speaker loudness.

---

## Tested Devices & Compatibility

- **Verified on:** Xiaomi Watch 2 (`axolotlaxie`), Wear OS 5 / Android 14 (`AW2A.240903.001.XM121S`)
- **Compatibility:** Any Wear OS 3.0+ (`minSdk 30`, `targetSdk 34`) smartwatch where `STREAM_NOTIFICATION` is independent or missing from Settings.

---

## Build from Source

Requires **JDK 17+** and the **Android SDK** (`ANDROID_HOME` or `local.properties` with `sdk.dir=...`).

```bash
git clone https://github.com/hon2838/wear-notif-volume.git
cd wear-notif-volume
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Uninstall

```bash
adb uninstall com.hon2838.notifvolume
```

---

## License

MIT — see [LICENSE](LICENSE).
