<div align="center">
  <img src="https://raw.githubusercontent.com/yafiun/Console/main/docs/images/app-icon.png" width="110" alt="Console app icon" />

  <h1>Console v2.1.9</h1>

  <p><strong>A Kotlin-first Android terminal running Ubuntu 26.04 LTS through proot.</strong></p>

  <p>Package: <code>app.console</code> · Android 7.0+ · No root required</p>
</div>

Console runs a full Ubuntu 26.04 LTS environment on Android using a bundled proot runtime, with a Material 3 Expressive interface.

## Highlights

- Full terminal with sessions, scrollback, extra keys, and IME support.
- Ubuntu 26.04 LTS root filesystem with `apt`, `bash`, `git`, and standard packages.
- Material 3 Expressive UI with dynamic color and light/dark/system themes.
- Terminal font, font size, cursor style, and app-to-terminal color mapping.
- Automatic session restore, backup and restore, and Terminal Health diagnostics.
- Bootstrap installer with live progress, log console, and network retry handling.
- Repositories and Tools drawer with search and pull-to-refresh.
- Terminal notification icon and Monet light/dark launcher icon.

## Downloads

| Variant | File | Recommended for |
|---|---|---|
| arm64-v8a | [Console-M3-v2.1.9-arm64-v8a.apk](https://github.com/yafiun/Console/releases/download/v2.1.9/Console-M3-v2.1.9-arm64-v8a.apk) | Most modern Android devices |
| armeabi-v7a | [Console-M3-v2.1.9-armeabi-v7a.apk](https://github.com/yafiun/Console/releases/download/v2.1.9/Console-M3-v2.1.9-armeabi-v7a.apk) | Older 32-bit devices |
| x86_64 | [Console-M3-v2.1.9-x86_64.apk](https://github.com/yafiun/Console/releases/download/v2.1.9/Console-M3-v2.1.9-x86_64.apk) | Emulators and ChromeOS |
| x86 | [Console-M3-v2.1.9-x86.apk](https://github.com/yafiun/Console/releases/download/v2.1.9/Console-M3-v2.1.9-x86.apk) | Older emulators |
| universal | [Console-M3-v2.1.9-universal.apk](https://github.com/yafiun/Console/releases/download/v2.1.9/Console-M3-v2.1.9-universal.apk) | Any supported architecture |

## Installation

1. Download the APK for your device, usually `arm64-v8a`.
2. Allow installation from your browser or file manager if prompted.
3. Open Console and complete the Ubuntu bootstrap.
4. Run `apt update` after the first launch.

## Build information

- Version: 2.1.9
- Version code: 309
- Minimum Android: 7.0
- Release APKs are signed with a public test key. Use a private key for production distribution.

This is an independent project. License: GPLv3.
