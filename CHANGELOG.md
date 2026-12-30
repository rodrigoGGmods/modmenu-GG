# Changelog

Changes made by rodrigoGGmods to [LGLTeam/Android-Mod-Menu](https://github.com/LGLTeam/Android-Mod-Menu) (from commit `60d092d`).

## 1.0.0 - 2026-12-30

### Fixed
- App closing on startup when launched with overlay permission (dialog shown from a service)
- Game closed after 5 seconds if the overlay permission was missing. Now the menu opens as soon as it is granted
- Release build (minified) removing classes used by the native code
- Dragging the icon to the left or up opened the menu
- Closing the menu (hold HIDE) left its service running and could crash when it ended
- "Close settings" required two taps on the gear to open the settings again
- Saved preferences set sliders that were never changed to 0 instead of their minimum
- Spinner not showing on some devices. It is a dialog now
- Minimum value of sliders before Android 8
- Links with `_` in ButtonLink
- A wrong line in the feature list closed the game. It is shown as invalid now
- Crash log handler: toast not shown, duplicated causes, old logs never deleted
- Native:
  - Crash when patching or hooking before the library is loaded, or with a wrong address
  - Symbols starting with hex letters (such as `add_score`) treated as offsets
  - A missing symbol in relative patches changed the wrong memory
  - Same offset in two libraries shared one patch
  - `dPATCH` ignored new values for the same address
  - File descriptor leak in `isLibraryLoaded`, and a data race in the library address cache

### Added
- New look, with 5 themes and icon opacity
- Portuguese translation of the menu, chosen by the language of the device
- `-` and `+` buttons on sliders
- Reset all features
- The menu remembers its position and never leaves the screen, also after rotating
- Credits in the settings
- 16 KB memory pages support (Android 15+)
- Gradle wrapper and automatic build on GitHub

### Changed
- App ID of the test app is `com.rodrigoggmods.modmenu`. The Java package is still `com.android.support`, so the original guides still work
- The service is not exported anymore
- Android Gradle Plugin 8.13.2 and NDK 28.2
