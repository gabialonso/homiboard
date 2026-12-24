# Homiboard

A light, offline Android keyboard with a soft glass look.

> In development. There are no downloads yet.

## Goals

- Glass panel: system blur with a tint and soft light along the edges. Solid color when the system turns blur off.
- Spanish and English at the same time, with autocorrection and on-device learning.
- Glide typing with an open engine, no proprietary libraries.
- Dictation with the system's speech recognizer.
- No Internet permission, no launcher icon and no background services.

## Build

Requires JDK 21, Android SDK 37 and NDK 28.0.13004108.

```
./gradlew :app:assembleDebugNoMinify
```

## Design

Colors, sizes and effects come from [`design/tokens/tokens.json`](design/tokens/tokens.json). After changing it, run `python3 design/tools/generate_tokens.py`.

## Origin and license

Homiboard is a fork of [HeliBoard](https://github.com/HeliBorg/HeliBoard), which is based on OpenBoard and the AOSP keyboard. It is not affiliated with those projects: please report Homiboard issues here, not to HeliBoard.

Distributed under [GPL-3.0](LICENSE). Parts from AOSP remain under [Apache-2.0](LICENSE-Apache-2.0), and the icons listed by HeliBoard under [CC BY-SA 4.0](LICENSE-CC-BY-SA-4.0).

The icon is HeliBoard's for now, made by [Fabian OvrWrt](https://github.com/FabianOvrWrt) with contributions from [The Eclectic Dyslexic](https://github.com/the-eclectic-dyslexic).
