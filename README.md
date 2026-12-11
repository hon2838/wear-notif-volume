# Wear Notif Volume

A lightweight standalone **Wear OS app + Tile** for adjusting **Notification sound volume (`STREAM_NOTIFICATION`)** independently on watches where Android 14 decoupled notification and ring volumes without adding a notification slider to Wear OS Settings (such as the **Xiaomi Watch 2**).

## Why this exists

Starting in Android 14, `AudioService` decoupled `STREAM_NOTIFICATION` from `STREAM_RING` (`mNotifAliasRing=false`). However, Wear OS's built-in Sound Settings (`ClockworkSettings`) only exposes sliders for:

- Media (`STREAM_MUSIC`)
- Call (`STREAM_VOICE_CALL`)
- Accessibility (`STREAM_ACCESSIBILITY`)
- Ring (`STREAM_RING`)
- Alarm (`STREAM_ALARM`)

As a result, lowering **Ring volume** in Settings leaves **Notification volume** stuck at its default (`5/7`) with no UI control to adjust it.

**Wear Notif Volume** exposes `STREAM_NOTIFICATION` directly via `AudioManager`—no root, no special permissions, and no PC/ADB required after installation.

## Features

- **Wear OS Tile (`Notif Volume`)**: Swipe from your watch face to adjust Notification volume (`0–7`) directly with `−` / `+`, see the segmented level bar and ringer mode status, play a **Test Sound**, or tap the level to open the full app.
- **Standalone Wear OS App**: Circular OLED-friendly UI with `−` / `+` buttons, rotary crown support, **Test Sound** playback through `USAGE_NOTIFICATION`, and scrollable controls for **Ring**, **Alarm**, and **Media** streams.
- **Auto-sync**: Changes made in the app immediately refresh the Tile, and swiping to the Tile refreshes its live volume readout.

## Build & Install

Requires JDK 17+ and the Android SDK (`ANDROID_HOME` or `local.properties`).

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Adding the Tile on your watch

1. Swipe left/right from the watch face and long-press (or scroll to **Add tile**), or open your phone's Wear OS companion app → **Tiles**.
2. Select **Notif Volume**.

*(Optional via ADB on Wear OS)*:
```bash
adb shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE \
  --es operation add-tile \
  --ecn component com.hon2838.notifvolume/com.hon2838.notifvolume.NotifVolumeTileService
```

## License

MIT — see [LICENSE](LICENSE).
