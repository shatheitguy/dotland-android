<div align="center">

<img src="docs/icon.svg" width="112" height="112" alt="Island icon">

# Island for Android

**A Dynamic Island around your camera.**<br>
Calls, music, timers, downloads and Live Updates from any app, in a black pill around your front camera. Tap it to open a card with the buttons you need: mute, speaker and end for calls, play and skip for music. Island has no app icon: it runs quietly in the background.

[![Latest release](https://img.shields.io/github/v/release/shatheitguy/island-android?style=for-the-badge&label=Download&color=30d158)](https://github.com/shatheitguy/island-android/releases/latest)
[![Android 11+](https://img.shields.io/badge/Android-11%2B-34A853?style=for-the-badge&logo=android&logoColor=white)](#-install)

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![No ads](https://img.shields.io/badge/ads-none-lightgrey)

[Website](https://shatheitguy.github.io/island-android/) · [Features](#-features) · [Install](#-install) · [Build](#%EF%B8%8F-build-from-source) · [Author](#-author)

</div>

---

## ✨ Features

### 🏝️ Around the camera
- A black pill that finds your phone's camera hole and wraps around it
- Two things at once: the most important one in the pill, the other in a small bubble beside it
- Tap to open the big card, tap outside to close it, long-press to jump to the app
- Nudge it left, right, up or down, or make it taller, to line it up with your camera

### 📞 Calls
- Incoming calls drop down with Decline and Accept while you use the phone
- During a call: a green timer, and a card with Mute, Speaker and End (with [Phone](https://github.com/shatheitguy/phone-android); other dialers show their own buttons)

### 🎵 Music, timers and progress
- Album art and a moving wave while music plays; the card has the song, a progress bar and play, pause and skip
- Timers and stopwatches count in orange
- Downloads, copying and updates show a ring that fills up
- Android 16 Live Updates from any app (rides, food, navigation) show their short text

### 🤫 No app icon
- Turn it on or off from the **Island** tile in Quick Settings; long-press the tile for settings
- Settings also open from Island's app info page
- New versions arrive as a notification

## 🤝 Part of the family

Island sits next to [Phone](https://github.com/shatheitguy/phone-android), [Messages](https://github.com/shatheitguy/messages-android), [Photos](https://github.com/shatheitguy/photos-android) and [Files](https://github.com/shatheitguy/files-android). They post Android's own Live Update notifications, and Island shows them around the camera.

## 🔒 Privacy

No accounts, no ads, no analytics. Island reads notifications on your phone to know what's going on and never sends them anywhere. It only uses the internet to check GitHub for new versions.

## 📥 Install

1. **Download**: Get `Island.apk` from the [latest release](https://github.com/shatheitguy/island-android/releases/latest).
2. **Install**: Open the file on your phone. If Android asks, allow installing from this source.
3. **Set up**: Island has no icon, so add the **Island** tile to Quick Settings (edit the tiles and drag it in), then tap it. Turn on **Notification Access** and **Display Over Other Apps**.

> Requires **Android 11 or newer**.

## 🛠️ Build from source

You need JDK 17 and the Android SDK (platform 35).

```bash
git clone https://github.com/shatheitguy/island-android.git
cd island-android
echo "sdk.dir=/path/to/Android/Sdk" > local.properties
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`.
## 👤 Author

<table>
  <tr>
    <td><img src="https://github.com/shatheitguy.png" width="72" height="72" alt="Sharqan Ahamed"></td>
    <td>
      <b>Sharqan Ahamed</b><br>
      Designer and developer of Phone, Messages, Files, Photos and Island for Android<br>
      <a href="https://github.com/shatheitguy">github.com/shatheitguy</a>
    </td>
  </tr>
</table>

If you enjoy the app, ⭐ the repo. It really helps!

---

<sub>Island for Android is an independent project and isn't affiliated with Apple or Google. The app icon is an original design.</sub>
