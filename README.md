# Homiboard

A light, offline Android keyboard with a soft glass look.

> Beta. APKs are on the [releases page](https://github.com/gabialonso/homiboard/releases).

## Features

- Glass panel: system blur with a tint and soft light along the edges. Solid color when the system turns blur off.
- Spanish and English at the same time, with autocorrection and on-device learning.
- Toolbar, clipboard history, emojis, one-handed, floating and split modes.
- No Internet permission and no launcher icon.

## Planned

- Glide typing with an open engine, no proprietary libraries.
- Dictation with the system's speech recognizer. Today the microphone key switches to the voice input of another keyboard.

## Install

Android 13 or newer on a 64-bit ARM device. Download the APK from the releases page, install it, and enable Homiboard under the system's keyboard settings. The `.sha256` file next to it lets you check the download.

## Build

Requires JDK 21, Android SDK 37 and NDK 28.0.13004108.

```
./gradlew :app:assembleDebugNoMinify
```

Publishing a version is described in [docs/releasing.md](docs/releasing.md).

## Design

Colors, sizes and effects come from [`design/tokens/tokens.json`](design/tokens/tokens.json). After changing it, run `python3 design/tools/generate_tokens.py`.

## Origin and license

Homiboard is a fork of [HeliBoard](https://github.com/HeliBorg/HeliBoard), which is based on OpenBoard and the AOSP keyboard. It is not affiliated with those projects: please report Homiboard issues here, not to HeliBoard.

Distributed under [GPL-3.0](LICENSE). Parts from AOSP remain under [Apache-2.0](LICENSE-Apache-2.0), and the icons listed by HeliBoard under [CC BY-SA 4.0](LICENSE-CC-BY-SA-4.0).

The icon is HeliBoard's for now, made by [Fabian OvrWrt](https://github.com/FabianOvrWrt) with contributions from [The Eclectic Dyslexic](https://github.com/the-eclectic-dyslexic).
