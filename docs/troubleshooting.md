# When something does not work

[Русский](troubleshooting.ru.md) · [Back](../README.md)

## Arrows and touchpad do nothing

ScanRemote must be on in the TV's Accessibility settings. Switch on the service itself, not its shortcut, then return to ScanRemote: it should show a green dot.

**"Open settings" does not open anything.** Open them with the TV remote: Settings, Accessibility, ScanRemote.

## Accessibility says "Off" in the list but "On" inside

"On" inside means you gave permission. "Off" in the list means the box did not start the service. Switching it again rarely helps. Restart the box once. If nothing changes, the firmware is probably blocking background apps, see the next part.

## The box blocks ScanRemote (Allwinner: TX68 and similar)

Signs: accessibility stays "Off" in the list, and ScanRemote does not start after a restart.

Some Allwinner firmware has a limiter that runs background services only for apps on its own list. To check, connect a computer on the same network ([adb](https://developer.android.com/tools/releases/platform-tools), debugging must be on):

```
adb connect BOX_ADDRESS:5555
adb shell cat /vendor/etc/awbms_config
```

If you see `skipService: true` and a `whitelist:` without ScanRemote, that is the reason.

If the firmware allows `adb root`, [`scripts/allow-on-allwinner.ps1`](../scripts/allow-on-allwinner.ps1) adds ScanRemote to the list (Windows):

```
powershell -ExecutionPolicy Bypass -File allow-on-allwinner.ps1 -Ip BOX_ADDRESS
```

Restart the box afterwards. To undo, run the same command with `-Undo`.

> This changes a system file, so do it only on your own box and at your own risk. Confirmed on a TX68 with Android 12 (firmware of August 2023): after a restart the service starts by itself. Please [tell us](https://github.com/amaneclipse/scanremote/issues) whether it worked on yours.

## Accessibility switches off after every restart

Allow ScanRemote to switch its own service back on, once, from a computer:

```
adb shell pm grant kg.com.pixelberry.scanremote android.permission.WRITE_SECURE_SETTINGS
```

This does not help if the box blocks the service as described above.

## ScanRemote does not start with the box

Look for "Autostart" or "Startup manager" in the box settings and allow ScanRemote. Open the app once after installing it. On Allwinner boxes, see the part above.

## The phone lost the remote

- After a restart, give it a minute: the page reconnects by itself.
- Scan the code again if the address under it has changed. To keep the address, reserve it for the box in your router (DHCP reservation).
- Both devices must be on the same network. Guest Wi-Fi often separates them.

## An update does not install

- "Signed with a different key": remove ScanRemote once and install it from [Releases](https://github.com/amaneclipse/scanremote/releases). You will need to scan the code and switch on accessibility again.
- Allow ScanRemote to install apps if the box asks.
- Android 7 may not trust GitHub's certificate. Copy the APK from a USB stick.

## Tilt does not work

The phone needs internet to open the tilt page, and a gyroscope. On an iPhone the tab with the remote may be paused; use the finger pointer there.

## Debugging port 5555

Anyone on your network can control a box with this port open. Turn debugging off when you are done, and never open the port on your router.

## Still stuck

[Open an issue](https://github.com/amaneclipse/scanremote/issues) with the box model, Android version and ScanRemote version. **Device check** in the app shows the first two.
