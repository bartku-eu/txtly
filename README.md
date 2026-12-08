# Txtly

**Alpha · Build 261208067**

A lightweight text and source code editor for Android, built with Kotlin and Jetpack Compose.

## Features
- Recent files and folders
- Open file / folder through Android Storage Access Framework
- Folder tree navigation and sidebar
- Create, rename, move and delete files and folders
- Markdown preview with syntax highlighting
- Quick text formatting (bold, italic, underline, color, size)
- Search and replace
- Light and dark themes with blue Material 3 palette
- Polish and English localization
- Export to PDF and HTML
- Open public and private GitHub repositories with a Personal Access Token

## Requirements
- Android 8.0+ (minSdk 26)
- Android SDK 37 for building
- JDK 21
- Gradle 9.7.1 (wrapper included)

## Build
```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Versioning
- Build ID format: `YYMMDDNNN`
- Current build: `261208067`
- Current phase: `Alpha`
- Build state: `build-state.json`
- Android `versionName`: `Alpha-261208067`

## Documentation
- [Release lifecycle](docs/Release.md)
- [GitHub workflow](docs/Github.md)

## Repository
Private repository: `baciany/txtly`
