# Txtly

**RC · Build 261218005**

A lightweight text and source code editor for Android, built with Kotlin and Jetpack Compose.

> **Release Candidate (RC)** — all planned features are complete and Txtly is in final stabilization and testing before RTM. Please report issues through the repository issue tracker.

## Usage
- Open text files or folders from the Home screen, or open files from other apps with “Open with” / “Edit”.
- Edit and save with the built-in editor, formatting bar, search/replace and Markdown preview.
- Export Markdown documents to PDF or HTML.
- Connect a GitHub Personal Access Token to browse public and private repositories.

## Features
- Recent files and folders
- Open text files from other apps (“Open with” / “Edit”) straight in the editor
- Open file / folder through Android Storage Access Framework
- Folder tree navigation and sidebar
- Create, rename, move and delete files and folders
- Save, Save as (copy) and unsaved-changes prompt for every file
- Optional “All files access” to save over files opened from other apps
- Markdown preview with syntax highlighting
- Diagram-friendly code blocks (fixed-width box drawing, horizontal scroll)
- Offline LaTeX math rendering in the Markdown preview
- Quick text formatting (bold, italic, underline, color, size)
- Search and replace
- Light and dark themes with blue Material 3 palette
- Polish and English localization
- Export to PDF and HTML
- Open public and private GitHub repositories with a Personal Access Token
- GitHub files and folders in recents, favorites and the GitHub filter

## Requirements
- Android 8.0+ (minSdk 26)
- Android SDK 37 for building
- JDK 21
- Gradle 9.7.1 (wrapper included)

## Build
Use the build script so every build gets a new Build ID:
```bash
export ANDROID_HOME=/path/to/android-sdk
./tools/build-debug.sh
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

`build-state.json` is the source of truth for the Build ID and phase.

## Versioning
- Build ID format: `YYMMDDNNN`
- Current build: `261218005`
- Current phase: `RC`
- Build state: `build-state.json`
- Android `versionName`: `RC-261218005`

## Documentation
- [Release lifecycle](docs/Release.md)
- [GitHub workflow](docs/Github.md)
- [Third-party licenses](THIRD_PARTY_LICENSES.md)

## Repository
Private repository: `baciany/txtly`
