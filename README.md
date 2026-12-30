<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/brand/txtly_light.png">
    <img src="assets/brand/txtly_dark.png" width="220" alt="Txtly" />
  </picture>
</p>

<h1 align="center">Txtly</h1>

<p align="center">
  A lightweight text and source-code editor for Android — local files and folders, Markdown preview with LaTeX, quick formatting, PDF/HTML export and GitHub repositories.
</p>

<p align="center">
  Status: <strong>RC</strong> (Release Candidate) · Build <strong>261230005</strong> · Android 8.0+
</p>

<p align="center">
  <a href="README.pl.md">Polski</a>
</p>

## Download and installation

- **Release:** [Txtly RC-261230005](https://github.com/bartku-eu/txtly/releases/tag/rc-261230005)
- **APK:** [Txtly-RC-261230005.apk](https://github.com/bartku-eu/txtly/releases/download/rc-261230005/Txtly-RC-261230005.apk)
- **Requirements:** Android 8.0+ (`minSdk 26`), `versionCode 2`, `versionName RC-261230005`
- **SHA-256 (APK):** `5029cf6bcadaa4c9c5aec379d58af74f3c9dc80187fa1dd77f12f1c325f96e0e`

1. Download `Txtly-RC-261230005.apk` from the release page in your phone browser.
2. When prompted, allow your browser to install unknown apps (“Install unknown apps”).
3. Open the downloaded APK and confirm installation.
4. If updating an older Txtly debug build, uninstall it first (different package/signature).

## Screenshots

Screenshots rendered from the real Compose UI with Robolectric + Roborazzi (411 × 891 dp, xxhdpi, Polish language). How they are generated: [docs/screenshots/README.md](docs/screenshots/README.md).

| Home — light | Home — dark |
| :---: | :---: |
| <img src="docs/screenshots/home-light.png" width="250" alt="Txtly home screen — light"> | <img src="docs/screenshots/home-dark.png" width="250" alt="Txtly home screen — dark"> |

| Editor — light | Editor — dark |
| :---: | :---: |
| <img src="docs/screenshots/editor-light.png" width="250" alt="Txtly editor — light"> | <img src="docs/screenshots/editor-dark.png" width="250" alt="Txtly editor — dark"> |

| Settings | |
| :---: | :---: |
| <img src="docs/screenshots/settings-light.png" width="250" alt="Txtly settings"> | Screenshots do not verify system bars, keyboard, TalkBack or live GitHub traffic. |

## Features

- **Files and folders:** open files and folders through the Android Storage Access Framework, “Open with” / “Edit” from other apps, folder tree and sidebar, create, rename, move and delete.
- **Editor:** save, Save As (copy) and unsaved-changes prompt, optional “All files access” to overwrite files opened from other apps, search and replace, scrollable/two-row Markdown formatting bar.
- **Markdown:** syntax-highlighted preview, diagram-friendly code blocks, offline LaTeX rendering, PDF and HTML export.
- **GitHub:** public and private repositories with a Personal Access Token, file/folder browsing, recents, favourites and a GitHub filter.
- **History and comfort:** recent files and folders, favourites, search, light/dark theme with a Material 3 blue palette, PL/EN localization.

## Tech stack

| Area | Details |
| --- | --- |
| Language | Kotlin 2.4.21, Jetpack Compose (BOM 2026.08.00), Material 3 |
| Android | `minSdk 26` (Android 8.0+), `targetSdk 36`, `compileSdk 37` |
| Build | Gradle 9.7.1 wrapper, Android Gradle Plugin 9.3.1, JDK 21 |
| Tests | JUnit 4, Robolectric 4.18.1, Roborazzi 1.81.0 (screenshot harness) |
| Data | SharedPreferences, encrypted GitHub token store |

## Build and tests

Point `ANDROID_HOME` or an untracked `local.properties` at the Android SDK.

```bash
export ANDROID_HOME=/workspace/android-sdk
./tools/build-debug.sh
./gradlew :app:testDebugUnitTest
./gradlew :app:testDebugUnitTest --tests com.txtly.app.ScreenScreenshotTest
```

`tools/build-debug.sh` allocates a new Build ID and builds the debug APK at `app/build/outputs/apk/debug/app-debug.apk`. `build-state.json` is the source of truth for the Build ID and phase. Screenshot tests write PNG files to `app/build/screenshots/`.

## Limitations

- All planned features are complete, but the project is in RC — final stabilisation and testing, including APK installation and real-phone verification, remain owner-side before RTM. JVM screenshots do not replace device tests. “All files access” is optional and requires user consent.
- GitHub private repositories need a fine-grained token with Contents + Metadata read access or a classic token with `repo` scope; the token is stored only on the device in Android Keystore-backed encryption.
- Very large files or complex Markdown/LaTeX may be slower on low-end devices; SAF providers can behave differently depending on the device.
- Facebook and X links in the app are inactive placeholders until real profiles exist.

## Documentation

[Project.md](Project.md) · [Release.md](Release.md) · [Structure.md](Structure.md) · [Github.md](Github.md) · [Design.md](Design.md) · [Environment.md](Environment.md) · [docs/screenshots/README.md](docs/screenshots/README.md) · [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)

## License

MIT — see [LICENSE](LICENSE). Third-party libraries and fonts keep their own licenses ([THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).

© 2026 Bartosz Kuźduba · [github.bartku.eu](https://github.bartku.eu)
