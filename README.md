# ScanRemote: Android TV remote in your phone's browser

<p align="center"><img src="docs/img/hero-en.png" alt="ScanRemote on a TV with a QR code and the remote open on a phone"></p>

<p align="center"><a href="https://github.com/amaneclipse/scanremote/releases/latest/download/ScanRemote.apk"><img src="docs/img/download-en.png" width="360" alt="Download for Android (APK)"></a></p>

<p align="center"><a href="README.ru.md">Русский</a> · <a href="https://github.com/amaneclipse/scanremote/releases">All versions</a> · <a href="https://github.com/amaneclipse/scanremote/issues">Report a problem</a></p>

ScanRemote is a free, open-source app that turns any phone, tablet or laptop into a remote for an Android TV, Google TV, TV box, projector or tablet. No root, no account, no app on the phone. iPhone works too.

**How it works**

1. Install ScanRemote on the TV.
2. Scan the QR code on the screen with your phone.
3. The remote opens in the browser.

**When it helps:** the TV remote is lost or broken, typing with arrows is slow, a box needs a mouse, or you are giving a presentation on a TV or projector and want slides and a laser pointer on your phone.

> **Beta.** Volume, mute, Home, Back, YouTube and slides have been tried on a real TV box. Arrows, the mouse, typing and tilt are new and still need testing on different devices. [Tell us](https://github.com/amaneclipse/scanremote/issues) what works on yours.

## What it does

<p align="center"><img src="docs/img/phone-en.png" alt="Remote, touchpad, text and slides on a phone"></p>

- **Remote.** Arrows and OK, Back, Home, volume, pause, power, YouTube.
- **Touchpad.** A mouse cursor on the TV, two-finger scroll, or swipes instead of arrows.
- **Text.** Type on your phone, or dictate with the phone keyboard's microphone.
- **Slides.** Send a PDF from the phone, turn pages, see the next slide, use a laser pointer with your finger or by tilting the phone.
- **Laptop.** The same remote with keyboard control.

<p align="center"><img src="docs/img/laptop-en.png" width="760" alt="The remote on a laptop"></p>

The interface speaks English, Russian and Kyrgyz.

## Install

1. Download [ScanRemote.apk](https://github.com/amaneclipse/scanremote/releases/latest/download/ScanRemote.apk) to the TV or box: open the link in its browser, or copy the file from a USB stick.
2. Open the file and allow installing from this source.
3. Start ScanRemote and press **Open settings**. In Accessibility, turn on ScanRemote. Android requires this for arrows, the mouse and typing.
4. Scan the code with your phone camera. Both devices must be on the same Wi-Fi.

On a laptop, open the address shown on the screen and enter the 6-digit code.

## Safety

- Only paired devices can send commands. The code in the QR works once and expires; the 6-digit code changes after repeated wrong tries. You can disconnect any phone on the TV screen.
- The app answers only devices on your local network. There are no accounts, ads or analytics. To find updates, it only reads a small file from this GitHub page.
- **Commands travel over your Wi-Fi without encryption.** That is fine at home. Do not use ScanRemote on public Wi-Fi in a café or hotel.
- Accessibility access is powerful. ScanRemote uses it to press buttons, move the cursor and fill in text when you ask from your phone.
- Tilt needs a secure page, so the phone opens a small static page ([`site/`](site)) at `scanremote-app.pages.dev`. It passes the tilt to the remote inside your phone and sends nothing to a server.

## Updates

When you open ScanRemote on the TV, it checks this page for a new version and offers **Update**, **Later** or **Skip this version**. You can also start the update from your phone. Android accepts only updates signed with the same key.

## Questions

**Do I need the app on my phone?** No. Only the TV or box needs it. The phone uses its browser.

**Does it work with an iPhone?** Yes, in Safari. The tilt pointer may not work there.

**Does it need root or internet?** No root. The remote works over local Wi-Fi without internet; only the tilt pointer page and updates need it.

**Can it turn the TV on?** No. When the box is off, the app is off too. It can turn the screen off.

**The arrows do nothing, accessibility shows "Off", or the app does not start with the box.** See [When something does not work](docs/troubleshooting.md). It also covers boxes such as TX68 that block background apps.

**Can I control a projector and show slides?** Yes, if it runs Android 7 or newer. Send a PDF from the phone.

## Build it yourself

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Kotlin, Jetpack Compose, Ktor. The remote itself is plain HTML, CSS and JavaScript in [`app/src/main/assets/web`](app/src/main/assets/web).

## Author and licence

Made by Aman Musaliev. Code is under the [MIT licence](LICENSE). The Onest font is under the [SIL Open Font License](app/src/main/assets/licenses/onest-ofl.txt).
