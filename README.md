<div align="center">
  <img src="docs/images/app-icon.png" width="120" alt="Console app icon" />

  <h1>Console</h1>

  <p><strong>A Kotlin-first terminal that runs a full Ubuntu Linux environment on Android with a Material 3 Expressive interface.</strong></p>

  <p>
    <a href="https://github.com/yafiun/Console/releases/latest"><img src="https://img.shields.io/github/v/release/yafiun/Console?style=for-the-badge&logo=android&label=Download" alt="Latest release" /></a>
    <a href="https://github.com/yafiun/Console/releases"><img src="https://img.shields.io/github/downloads/yafiun/Console/total?style=for-the-badge&logo=github&label=Downloads" alt="Downloads" /></a>
    <a href="LICENSE.md"><img src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" alt="GPLv3" /></a>
  </p>

  <p>Package: <code>app.console</code> · Android 7.0+ · No root required</p>
</div>

## Screenshots

<div align="center">
  <img src="docs/images/screenshot-1.jpg" width="230" alt="Terminal screen" />
  &nbsp;&nbsp;
  <img src="docs/images/screenshot-2.jpg" width="230" alt="Sessions drawer" />
  &nbsp;&nbsp;
  <img src="docs/images/screenshot-3.jpg" width="230" alt="Environment drawer" />
</div>

<p align="center"><em>App screenshots: terminal, sessions drawer, and Environment drawer.</em></p>

## What is Console?

Console runs the latest Ubuntu LTS userspace on Android. Because Android cannot execute
glibc binaries natively, the Ubuntu root filesystem is launched inside a `proot`
container (no root required). You get a normal Debian/Ubuntu shell with `apt`, `bash`,
`git`, language runtimes and everything else you install from the Ubuntu archives.

### Highlights

- Full terminal with sessions, scrollback and extra keys.
- Latest Ubuntu LTS root filesystem (`apt`, `bash`, `git`, and the standard Ubuntu archive).
- Runs without root using a bundled, natively-executed `proot` runtime.
- All command execution (agents, tools, boot scripts, plugins, RUN_COMMAND) runs inside Ubuntu.
- Linux-native device controls via `console-device` (battery, clipboard, notifications, USB/`lsusb`, `adb`, `fastboot`, ...).
- Material 3 Expressive UI with dynamic color, HCT palettes, and light/dark/system modes.
- Terminal font, font size, cursor style, and app-to-terminal color mapping.
- Automatic session restore, backup and restore, and Terminal Health diagnostics.
- Bootstrap installer with live progress, log console, and network retry handling.

## Device control

Device APIs are provided natively inside the container instead of through a separate API app.
`adb`, `fastboot` and `usbutils` are installed on first shell start, and the `console-device`
helper wraps Android system tools (bind-mounted at `/system`):

```bash
console-device battery
console-device clipboard get
console-device notify "Build" "Finished"
console-device usb            # lsusb + /dev/bus/usb
console-device adb devices    # control devices over USB/TCP (enable wireless debugging)
console-device fastboot devices
```

## Bootstrap

The `proot` runtime, its loaders and `liblink2symlink` are compiled into the APK as native
libraries and executed through the Android linker, so no native tooling is downloaded at
runtime. On first launch Console only downloads the architecture-specific Ubuntu 26.04 LTS
base root filesystem from the official upstream `cdimage.ubuntu.com` (progress is shown in a
dialog).

The root filesystem is extracted inside proot (`-r /` with the Android `tar`) into
`/data/data/app.console/files/usr`, with a direct `liblink2symlink` extraction fallback for
devices where running system binaries under proot is restricted. Host-side helper scripts
(`init`, `sandbox`, `setup`, `utils`) live in `files/bin` and are used to enter the container.
After installation the shell starts at `/home` (mapped to the app's persistent home), binds
`/storage`, `/sdcard`, `/data` and the Android system directories, and uses `--sysvipc` and
the symlink-size fix (`-L`) for good Linux compatibility.

```bash
# Inside the Ubuntu shell
apt update
apt install git build-essential
```

## Download

| Variant | File | Recommended for |
|---|---|---|
| arm64-v8a | `Console-M3-v2.1.1-arm64-v8a.apk` | Most modern Android devices |
| armeabi-v7a | `Console-M3-v2.1.1-armeabi-v7a.apk` | Older 32-bit devices |
| x86_64 | `Console-M3-v2.1.1-x86_64.apk` | Emulators and ChromeOS |
| x86 | `Console-M3-v2.1.1-x86.apk` | Older emulators |
| universal | `Console-M3-v2.1.1-universal.apk` | Any supported architecture |

[Download the latest release](https://github.com/yafiun/Console/releases/latest).

## Installation

1. Download the APK for your device, usually `arm64-v8a`.
2. Allow installation from your browser or file manager if prompted.
3. Open Console, keep the device online, and let the Ubuntu bootstrap finish.
4. Run `apt update` after the first launch.

Because the package name and signing key changed, back up your data and uninstall any
previous build before installing a differently signed APK.

## Build

Requirements: JDK 17, Android SDK 36, and Android NDK 29.0.14206865.

```bash
./gradlew assembleRelease
```

Release APKs are written to `app/build/outputs/apk/release/`.

## License

GPLv3. See [LICENSE.md](LICENSE.md).
