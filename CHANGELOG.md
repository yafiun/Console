## [2026-12-11] Build #11

### Changes
- febbd1f docs: refresh app icon preview and remove remaining Termux references

### Build Status
- Prefix Validation: failure
- APK Build: skipped
- Emulator Tests: skipped

---

## [2026-12-11] Build #10

### Changes
- d18b663 feat: terminal notification icon and Monet light/dark launcher icon (2.1.9)

### Build Status
- Prefix Validation: failure
- APK Build: skipped
- Emulator Tests: skipped

---

## [2026-12-10] Build #9

### Changes
- fda8476 docs: remove screenshot preview from README and release notes

### Build Status
- Prefix Validation: failure
- APK Build: skipped
- Emulator Tests: skipped

---

## [2026-12-10] Build #7

### Changes
- 0747247 ci: remove workflow that deleted published releases

### Build Status
- Prefix Validation: failure
- APK Build: skipped
- Emulator Tests: skipped

---

## [2026-12-10] Build #1

### Changes
- 5204ef5 Initial commit: Console 2.1.4 (Ubuntu 26.04 proot terminal)

### Build Status
- Prefix Validation: failure
- APK Build: skipped
- Emulator Tests: skipped

---

# Changelog

All notable changes to this Console app are documented here.

## [2.1.1] - 2026-11-09

### Added

- Material 3 Expressive app interface with Compose-based Settings, About, Help, Report, Upgrade, and bootstrap screens.
- HCT theme palette engine, dynamic color, palette styles, and app-to-terminal color mapping.
- Right Environment drawer with Repositories and Tools tabs, search, and pull-to-refresh.
- Session snapshot restore after cold app starts.
- Terminal Health diagnostics and native terminal-engine load guard.
- Bootstrap log console, real progress stages, wavy progress indicator, and network retry dialog.
- Hardened backup and restore with archive validation and restore verification.

### Changed

- Renamed the application and all package namespaces to `app.console`.
- Rebranded the app as Console and removed the old Shell branding.
- Renamed release APKs to `Console-M3-v<version>-<abi>.apk`.
- Added release APKs for arm64-v8a, armeabi-v7a, x86, x86_64, and universal.
- Switched to upstream Console bootstrap compatibility with the standard `app.console` prefix.
- Updated the Environment drawer search field to a compact filled design.
- Changed the Debug Options icon and removed outdated About links.
- Release builds now target version `2.1.1` with version code `301`.

### Fixed

- Missing Material Symbol imports in the Environment drawer.
- Search field alignment and spacing.
- Search button positioning and corner radius.
- Release lint failure caused by the legacy target SDK.
- Terminal prompt initialization for incomplete bootstrap configurations.
