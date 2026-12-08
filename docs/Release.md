# Release.md — Txtly Android Lifecycle, Build IDs and Releases

## 1. Purpose
Defines build identity, development phases, versioning, approval and release packaging for the Android application Txtly.

## 2. Lifecycle phases
| Phase | Meaning | Package in `Releases/` |
|---|---|---|
| Pre-Alpha | Initial shell | No |
| Alpha | Initial functional application | Yes, after owner approval |
| Beta | Feature-complete and stabilising | Yes, after owner approval |
| RC | Production test candidate | Yes, after owner approval |
| RTM | Final production release | Yes, after owner approval |

A build is not labelled Alpha/Beta/RC/RTM merely because it compiles. The owner approves the phase.

## 3. Build ID
Format: `YYMMDDNNN`.
- `YY` — two-digit year.
- `MM` — month.
- `DD` — day.
- `NNN` — project-wide daily sequence, starting at `001`.

Rules:
1. Allocate before compilation.
2. Persist the counter before invoking the compiler.
3. Never reuse an ID, including failed/cancelled builds.
4. Use one authoritative `build-state.json` tracked in Git.
5. Include the state in the next coherent checkpoint, not every build.
6. Stop and investigate if the state is missing or malformed.
7. If the daily sequence reaches `999`, ask the owner.

## 4. Android version metadata
Use valid Android version values:
- `versionCode` — integer, incremented for published builds.
- `versionName` — for development: `Alpha-<BuildID>` (e.g. `Alpha-261208067`).
- Expose `BUILD_ID` and `PHASE` via `buildConfigField`.

The production version is assigned only at RTM. The first RTM is `1.0.0`; later releases use semantic versioning.

## 5. Ordinary builds
- Output stays in `app/build/` and `build/`; these directories are not committed.
- Do not copy every build to `Releases/`.
- Do not create ZIP archives for ordinary development builds.
- Report Build ID, configuration, APK path and test result.

## 6. Milestone packages
`Releases/` contains only owner-approved Alpha/Beta/RC/RTM packages.

Naming:
- `Releases/Txtly-Alpha-<BuildID>/`
- `Releases/Txtly-Beta-<BuildID>/`
- `Releases/Txtly-RC-<BuildID>/`
- `Releases/Txtly-<RTMVersion>/`

Each approved milestone is immutable and is never overwritten.

## 7. Android package contents
Default Alpha/Beta package:
- Debug or release APK as selected by the owner.
- `README.txt` with version, Build ID, install instructions and known issues.
- Optional mapping file for release builds.

RC/RTM packaging (owner selects):
- APK (universal or per-ABI).
- AAB for Play distribution where applicable.
- Release notes and checksums.

Do not upload binaries to GitHub Releases without separate owner approval.

## 8. RTM
RTM requires explicit owner approval. Before RTM:
1. Confirm agreed features and acceptance criteria.
2. Run available tests and manual regression checks.
3. Verify startup, settings persistence, localization, themes, export and GitHub integration.
4. Prepare release notes, prerequisites and known issues.
5. Obtain explicit approval before publishing a GitHub Release or changing visibility.

## 9. Release report
Every completed stage report includes:
- phase and Build ID;
- RTM version, if applicable;
- implemented work summary;
- acceptance criteria and status;
- build/test results;
- screenshots inspected;
- known issues and unverified behaviour;
- package path or why no package was created;
- Git status and checkpoint/tag information.

## 10. Build workflow (Android)
- `build-state.json` is the authoritative source for `buildId` and `phase`.
- Every build must allocate a new Build ID before compilation:
  - `./tools/build-debug.sh`
  - `./tools/build-release.sh`
- Each script locks `build-state.lock`, increments the daily sequence, updates `build-state.json`, then invokes Gradle.
- `app/build.gradle.kts` reads `buildId`/`phase` from `build-state.json`; do not hardcode them.
- Running `./gradlew assembleDebug` directly reuses the last allocated ID; use the scripts for official builds.
