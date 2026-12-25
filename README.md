# Hold the gesture bar for Circle to Search

A small Android app without an icon: hold the bottom gesture bar for half a second and Google's own Circle to Search opens. A glow along the bottom edge shows how far the hold has come.

It is meant for phones that ship without that gesture, such as China-ROM vivo phones. It uses **no accessibility service, no root and no Internet permission**.

**[Tài liệu tiếng Việt](README.vi.md)**

**Tested only on a vivo X200 Pro mini, OriginOS 7, Android 17.** Other phones may need changes.

## Requirements

- Android 13 or later and the Google app, with Circle to Search available for the device
- adb for the one-time setup
- To build: a JDK, Python 3, and the Android SDK in `~/Android/Sdk` with build-tools 36.1.0 and platform android-36

## Build and install

Download the APK from the [latest release](https://github.com/anhctm1997/hold-bar-circle-to-search/releases/latest) and skip `./build.sh`, or build it yourself. An APK you build has a different signing key, so it cannot update the released one without uninstalling first.

```bash
./build.sh        # creates a signing key in key/ on the first run; keep it for updates
adb install out/cuchi.apk

P=vn.local.cuchi
G=com.google.android.googlequicksearchbox
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell settings put secure voice_interaction_service $G/com.google.android.voiceinteraction.GsaVoiceInteractionService
adb shell cmd statusbar add-tile $P/.BarTile
adb shell am start-foreground-service -n $P/.BarService
```

On OriginOS, also allow Autostart and high battery use for the app. Keep its quick settings tile: the system binds it after a reboot, which is what starts the app again.

### If the assistant is cleared after a reboot

OriginOS clears the default assistant at boot when there is no valid default speech service. In that case only, use the app's placeholder, which never listens:

```bash
adb shell settings put secure voice_recognition_service vn.local.cuchi/.NoSpeech
```

Apps that rely on the default speech service will get an error while this is set. Undo it with `adb shell "settings put secure voice_recognition_service ''"`.

## How it works

1. `BarService`, a foreground service, puts a transparent strip (40% of the screen width, at most 160 dp, and 16 dp high) over the gesture bar with the "display over other apps" permission. Swipes still reach the system, so going home works as before.
2. A touch that stays within 12 dp for 500 ms counts as a hold. Moving further or lifting the finger cancels it.
3. After 80 ms `GlowView` starts drawing. It is a separate full-width window that ignores touches, drawn with an AGSL shader, so it does not depend on the size of the phone's gesture bar.
4. When the hold completes, the glow is removed, the phone vibrates, and 50 ms later `Assist` makes the call. The wait keeps the glow out of the screenshot that Google takes.
5. `Assist` calls `showSessionFromSession` on the system's `voiceinteraction` service with the extra `omni.entry_point=1`. The system starts a session of the default assistant, the Google app, which opens Circle to Search. This app never sees the screenshot.

### Staying alive

| Component | Role |
|---|---|
| `BarTile` | Quick settings tile. System UI binds it at startup and again after a kill, and that starts the bar. This is the path that worked on OriginOS |
| `BootReceiver` | Starts the bar after a reboot or an app update. In our test OriginOS did not start the app this way after a reboot, even with Autostart allowed |
| `KeepAliveJob` | Persisted job about every 15 minutes, as a slow backup. OriginOS can hold it back |
| `NoSpeech` | Placeholder speech service, see above |

## Permissions

| Permission | Why |
|---|---|
| `SYSTEM_ALERT_WINDOW` | The touch strip and the glow |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the strip on screen |
| `RECEIVE_BOOT_COMPLETED` | Start after a reboot, keep the job |

`BarService` can only be started from outside by adb or the system.

## Limits

- `showSessionFromSession` is an internal Android interface. A system update can change or block it.
- The app cannot enable Circle to Search where Google has disabled it for the device.
- The assistant setting must point to the Google app, and only one assistant can be active.
- It does nothing while the screen is locked.
- The strip takes taps in that small area, so an app with a button there will not receive them.
- Some banking apps may object to apps that draw over others. This has not been tested here.
- `targetSdkVersion` is 34 on purpose: from 35 on, the overlay permission alone is not enough to start a foreground service from the background.

## Related

[MiCTS](https://github.com/parallelcc/MiCTS) triggers Circle to Search on many more devices, from an icon or a tile.

Not affiliated with Google or vivo. Circle to Search is a Google feature.

## License

[MIT](LICENSE)
