<div align="center">
  <img src="https://raw.githubusercontent.com/yafiun/Console/main/docs/images/app-icon.png" width="110" alt="Console M3 app icon" />

  <h1>Console M3 v2.1.1</h1>

  <p><strong>A Kotlin-first Console terminal with a Material 3 Expressive interface.</strong></p>

  <p>Package: <code>app.console</code> · Android 7.0+ · No root required</p>
</div>

Console M3 keeps the standard Console environment and adds a modern Material 3 Expressive interface. It uses the `app.console` package name and prefix, so upstream Console packages and tools work without path rewriting.

<div align="center">
  <img src="https://raw.githubusercontent.com/yafiun/Console/main/docs/images/screenshot-1.jpg?v=console" width="220" alt="Terminal screen" />
  &nbsp;&nbsp;
  <img src="https://raw.githubusercontent.com/yafiun/Console/main/docs/images/screenshot-2.jpg" width="220" alt="Sessions drawer" />
  &nbsp;&nbsp;
  <img src="https://raw.githubusercontent.com/yafiun/Console/main/docs/images/screenshot-3.jpg" width="220" alt="Environment drawer" />
</div>

<p align="center"><em>App screenshots: terminal, sessions drawer, and Environment drawer.</em></p>

## Highlights

- Full terminal with sessions, scrollback, extra keys, and Console:API support.
- Upstream Console bootstrap with `apt`, `pkg`, and standard Console packages.
- Material 3 Expressive UI with dynamic color, HCT palettes, and light/dark/system modes.
- Terminal font, font size, cursor style, and app-to-terminal color mapping.
- Automatic session restore, backup and restore, and Terminal Health diagnostics.
- Bootstrap installer with live progress, log console, and network retry handling.
- Repositories and Tools drawer with search and pull-to-refresh.

## Downloads

| Variant | File | Recommended for |
|---|---|---|
| arm64-v8a | [Console-M3-v2.1.1-arm64-v8a.apk](https://github.com/yafiun/Console/releases/download/v2.1.1/Console-M3-v2.1.1-arm64-v8a.apk) | Most modern Android devices |
| armeabi-v7a | [Console-M3-v2.1.1-armeabi-v7a.apk](https://github.com/yafiun/Console/releases/download/v2.1.1/Console-M3-v2.1.1-armeabi-v7a.apk) | Older 32-bit devices |
| x86_64 | [Console-M3-v2.1.1-x86_64.apk](https://github.com/yafiun/Console/releases/download/v2.1.1/Console-M3-v2.1.1-x86_64.apk) | Emulators and ChromeOS |
| x86 | [Console-M3-v2.1.1-x86.apk](https://github.com/yafiun/Console/releases/download/v2.1.1/Console-M3-v2.1.1-x86.apk) | Older emulators |
| universal | [Console-M3-v2.1.1-universal.apk](https://github.com/yafiun/Console/releases/download/v2.1.1/Console-M3-v2.1.1-universal.apk) | Any supported architecture |

## Installation

1. Download the APK for your device, usually `arm64-v8a`.
2. Allow installation from your browser or file manager if prompted.
3. Open Console and complete bootstrap setup.
4. Run `pkg update` after the first launch.

The official Console app uses the same package name. Android will only update it when the signing certificate matches; otherwise, back up your data and uninstall it first.

## Build information

- Version: 2.1.1
- Version code: 301
- Minimum Android: 7.0
- Bootstrap variant: apt-android-7
- Release APKs are signed with the project's untrusted test key. Use a private key for production distribution.

This is an independent Console-compatible project, forked from [console/console-app](https://github.com/console/console-app), and is not the official Console app. License: GPLv3.
