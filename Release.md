# Release.md — Development Phases, Build IDs and Releases

## 1. Purpose

This document defines the application lifecycle, build identity,
production versioning, stage approval, local development output,
milestone packages and final RTM distribution.

- `Structure.md` defines repository and package layout.
- `Github.md` defines source checkpoints, commits, tags and publication.
- `Environment.md` defines the toolchain and the missing-tool policy.
- The selected stack profile defines the exact build and package
  commands.

The owner chooses target platforms and package formats for RC and RTM.
The agent must ask at the appropriate stage and must not silently change
the approved release scope.

## 2. Lifecycle phases

| Phase | Meaning | Package in `Releases/` |
|---|---|---|
| Pre-Alpha | Initial visual template and application shell | No |
| Alpha | Initial functional application | Yes, after owner approval |
| Beta | Broad feature implementation and stabilisation | Yes, after owner approval |
| RC | Production testing candidate | Yes, after owner approval |
| RTM | Final approved production release | Yes, after owner approval |

A project may have multiple development stages and multiple builds
within one phase. Do not label a build Alpha, Beta, RC or RTM merely
because it compiles. The owner may approve a different phase assignment
when justified.

## 3. Build identity

Every build attempt receives a unique Build ID:

`YYMMDDNNN`

- `YY`: two-digit local calendar year.
- `MM`: month.
- `DD`: day.
- `NNN`: project-wide sequence for that local date, from `001` to `999`.

Examples: `261209001`, `261209002`, `261210001`.

The sequence is shared across phases, stacks and configurations within
the project. It resets to `001` on the next local calendar day.

### 3.1 Allocation rules

1. Allocate the ID before compilation begins.
2. Persist the new counter value before invoking the compiler.
3. Never reuse an allocated ID, including after a failed or cancelled
   build.
4. Protect allocation with an exclusive lock so parallel builds cannot
   receive the same ID.
5. Use one authoritative project-level `build-state.json`.
6. Track the state file in Git so a checkpoint preserves the latest
   counter.
7. Do not commit the state file after every build; include it in the next
   coherent checkpoint.
8. If state is missing, malformed or inconsistent with repository
   history, stop and investigate. Do not silently reset it.
9. If the daily sequence reaches `999`, stop and ask the owner before
   changing the format.
10. A local counter cannot guarantee uniqueness across disconnected
    clones or build machines. If multiple machines build the same
    project, agree on a shared allocation mechanism or owner-managed
    policy first.

The build script must record the ID and build result in logs or a
manifest. A failed build consumes its ID; gaps are expected.

Reference implementation: `tools/allocate_build_id.py`.

### 3.2 .NET metadata

Do not use the nine-digit Build ID as an `AssemblyVersion` or
`AssemblyFileVersion`; those fields accept limited numeric components.

Use valid assembly/file version values and expose the Build ID through
`AssemblyInformationalVersion`, a generated metadata class, a dedicated
property or another suitable string field. Keep one authoritative source
where practical.

Recommended pattern:

- `AssemblyVersion` / `FileVersion`: a valid technical version, fixed
  for the development line (for example `1.0.0.0`).
- `InformationalVersion`: `<Phase> Build <BuildID>` before RTM,
  `<SemVer> Build <BuildID>` after RTM.
- A generated `BuildInfo` class or project property exposes the same
  values to the About screen.

### 3.3 Android metadata

Android has two independent version fields:

- `versionCode`: a positive 32-bit integer used by the platform to order
  installations. It must increase for every artifact that may be
  installed over another.
- `versionName`: a human-readable string shown to users.

Rules:

- Store the current `versionCode` in `build-state.json` and increment it
  together with each allocated Build ID.
- Pre-RTM `versionName`: `<Phase>-<BuildID>` (for example
  `Alpha-261209001`).
- RTM `versionName`: the production version (for example `1.0.0`).
- Expose the Build ID to the application through a build constant
  (`BuildConfig.BUILD_ID` in Kotlin, a generated constant in MAUI) so the
  About screen can display both values.
- Never hard-code a constant `versionCode`; it blocks APK updates.
- Never use the nine-digit Build ID as `versionCode`.

### 3.4 Display

Before RTM, display phase and Build ID:

- `Pre-Alpha · Build 261209001`
- `Alpha · Build 261209014`
- `Beta · Build 261215006`
- `RC · Build 261220003`

After RTM, display production version and Build ID:

- `Version 1.0.0 · Build 270101001`

The production version is not replaced by the Build ID.

## 4. Production versioning

There are no `0.x.x` semantic product versions for Pre-Alpha, Alpha,
Beta or RC. Those phases use their phase label and Build ID.

The first approved RTM is `1.0.0` unless the owner explicitly approves
another starting version. Later approved RTMs use semantic versioning:

- PATCH (`1.0.1`): backward-compatible bug fixes.
- MINOR (`1.1.0`): backward-compatible functionality.
- MAJOR (`2.0.0`): incompatible changes or major product evolution.

A production version is assigned only when an RTM is approved and
prepared. A development build, Alpha, Beta or RC does not consume a
production version. If an RTM candidate is rejected, fix it and issue a
new RC Build ID; do not increment the production version.

## 5. Ordinary builds and local output

Ordinary development builds are not release packages.

- Keep normal compiler output in the stack's standard output directories:
  `bin/` and `obj/` for .NET, `app/build/` for Kotlin/Gradle.
- Do not copy every build to `Releases/`.
- Do not create a mandatory `Dev Build/` archive directory.
- Do not ZIP ordinary development builds.
- Pre-Alpha does not create a distributable package.
- Keep the current local build output available for testing; clean only
  when safe.
- A developer may make an explicitly requested temporary copy for a
  specific test, but it is not an official release.

For ordinary builds, report the Build ID, stack, configuration, target
framework, result and relevant test outcome.

## 6. Milestone package approval

`Releases/` contains only owner-approved Alpha, Beta, RC and RTM
packages.

The agent may recommend a milestone when its criteria appear satisfied.
It must present:

- phase and proposed Build ID/version;
- stack, targets and package formats;
- scope and acceptance criteria;
- build, test and screenshot evidence;
- known issues and unverified checks;
- proposed package contents and signing status.

Then ask the owner for explicit approval to prepare the milestone
package. Do not prepare or label an official milestone package before
approval.

Approval to create a local package is not approval to publish a GitHub
Release, upload binaries publicly or change repository visibility.

## 7. Package naming and retention

Use:

- `Releases/<ApplicationName>-Alpha-<BuildID>/`
- `Releases/<ApplicationName>-Beta-<BuildID>/`
- `Releases/<ApplicationName>-RC-<BuildID>/`
- `Releases/<ApplicationName>-<RTMVersion>/`

Examples:

- `Notes-Alpha-261209014`
- `Notes-Beta-261215006`
- `Notes-RC-261220003`
- `Notes-1.0.0`

Platform layout inside a milestone folder:

- Single-target milestone: artifact files at the package root.
- Multi-target milestone: one subfolder per selected platform:
  `windows-x64/`, `linux-x64/`, `android/`.

Never overwrite an existing milestone package. Each approved milestone is
a separate immutable snapshot. Keep previous releases unless the owner
explicitly approves cleanup.

## 8. Phase-specific packages

### 8.1 Avalonia — Alpha and Beta

For an approved, launchable Alpha or Beta milestone, the default package
is:

- Windows x64;
- Release configuration;
- framework-dependent;
- no ZIP archive by default;
- package folder follows `Structure.md`.

The package must include the `.exe`, application assemblies,
`.deps.json`, `.runtimeconfig.json`, required native libraries and
content assets in the locations expected by the .NET host. Do not move
runtime files merely to make the folder look tidy.

State the runtime prerequisite. If the package is framework-dependent,
the owner needs the matching .NET Desktop Runtime on the test machine.
If the owner prefers a package that runs without installing .NET, use a
self-contained folder or ZIP and record that choice.

### 8.2 Avalonia — RC

RC is a candidate, not an automatic final release. Feature scope should
be frozen. Critical or high-impact defects must be resolved and retested.
Additional RC packages use new Build IDs and separate folders.

For the selected targets, prepare:

- Windows x64: framework-dependent and self-contained variants.
- Linux x64 (optional): framework-dependent and self-contained variants.

Run the Avalonia.Headless screenshot suite and inspect the output before
presenting the RC.

### 8.3 Android — Alpha, Beta and RC

For MAUI and Kotlin Android projects, the milestone artifact is an
installable APK:

- `Releases/<App>-<Phase>-<BuildID>/<App>-<Phase>-<BuildID>.apk`
  for a single-target milestone;
- `Releases/<App>-<Phase>-<BuildID>/android/<App>-<Phase>-<BuildID>.apk`
  when the milestone also contains other platforms.

Rules:

- Alpha/Beta: a debug-signed APK is acceptable for owner testing if no
  release keystore is available. Label it clearly as debug-signed.
- RC/RTM: a release-signed APK is required.
- AAB is optional and is produced only when store distribution is
  required. An AAB is not directly installable; use `bundletool` to test
  it.
- Report `versionCode`, `versionName`, `minSdk`, `targetSdk`, signing
  status and the exact APK path.
- Never commit a keystore, `keystore.properties` or signing passwords.
- The owner installs the APK on a real device and reports the result.

### 8.4 Linux — optional pre-RTM

Linux is optional. When the owner selects it before RTM, prepare a
package that is easy to run on Debian:

- self-contained `linux-x64` publish;
- package folder plus a `.tar.gz` archive;
- no installer by default.

Place it in `linux-x64/` when the milestone is multi-target, or at the
package root for a Linux-only milestone.

## 9. RC platform selection

When entering RC, ask the owner which test package set to prepare:

1. Windows only — Avalonia, Windows x64, framework-dependent and
   self-contained.
2. Android only — APK for the selected Android stack.
3. Linux only — Avalonia, Debian x64, framework-dependent and
   self-contained.
4. Windows and Android.
5. Full set — Windows, Android and Linux.

Build only the selected option. If a selected target cannot be built or
tested in the available environment, explain the limitation and do not
silently substitute another target.

RC packages are folders, not ZIP archives by default. Android APKs are
the exception: the APK is a file inside the folder.

## 10. RTM — final production release

RTM requires explicit owner approval.

### 10.1 Selection

Before preparing RTM, ask the owner to select the platforms included in
this RTM:

- Windows;
- Android;
- Linux;
- any combination of the above.

An unselected platform is not implied to be released. One platform may
be released while another continues testing; the later platform can
receive its own separately approved RTM.

### 10.2 Windows (Avalonia)

If Windows is selected, ask which installer format to prepare:

1. `.exe` installer.
2. `.msi` installer.
3. Both.

Normally a Windows RTM includes at least one installer selected by the
owner; a portable ZIP is not a substitute. The installer cannot be built
in the Linux agent container without Windows tooling or CI.

If no Windows build environment or CI is available, the agent must:

1. report that the installer cannot be produced;
2. ask the owner whether to approve a portable-only Windows RTM;
3. record the exception in `Project.md` and in the release report.

Also prepare a self-contained Windows x64 portable ZIP. Clearly label
OS, architecture, version and deployment mode.

### 10.3 Android

If Android is selected:

- build a release-signed APK;
- optionally build an AAB when store distribution is required;
- verify `versionCode` is greater than the previous published build;
- report signing status and the exact artifact path;
- ask the owner to install the APK on a real device before RTM approval.

### 10.4 Linux (optional)

If Linux is selected, ask which package scope to prepare:

1. Flatpak only — default and recommended.
2. Debian only — `.deb`.
3. Fedora only — `.rpm`.
4. Full Linux — `.deb`, `.rpm` and Flatpak.

Also prepare a self-contained portable archive for the selected Linux
scope. Before building, follow the preflight in section 12.

### 10.5 RTM validation

Before declaring RTM ready:

1. Confirm agreed features and acceptance criteria are complete.
2. Run the full available test suite and regression checks.
3. Run and inspect the automated UI screenshot suite for each selected
   stack.
4. Verify startup, shutdown, settings persistence, localization, themes,
   About information and error handling.
5. Verify selected platforms in suitable environments where available;
   identify unverified environments.
6. Build the selected installers and portable packages.
7. Verify packages in clean target environments where possible.
8. Test install, update and uninstall behaviour where applicable.
9. Confirm user settings and data are preserved on uninstall.
10. Prepare final release notes, prerequisites and known issues.
11. Prepare the GitHub presentation following `Github.md`.
12. Obtain explicit owner approval before publishing a GitHub Release or
    changing repository visibility.

The first RTM is `1.0.0` unless the owner approves another initial
version.

## 11. Installer behaviour and validation

Use a simple, basic installation experience. Where supported, installers
should provide:

- user-selected destination folder;
- Start menu entry on Windows;
- optional desktop shortcut on Windows;
- proper uninstall mechanism;
- preservation of user settings and data during uninstall;
- installation of a newer version over an existing installation.

Do not add unnecessary screens, bundled offers, telemetry, launchers or
unrelated components.

For every RTM installer and portable variant, report:

- application version and Build ID;
- OS and architecture;
- package format and deployment mode;
- package contents and executable/launcher;
- runtime and native prerequisites;
- install, update and uninstall results where applicable;
- data preservation result;
- launch result, if tested;
- test environment and limitations.

Do not claim Debian or Fedora support based solely on a successful build.
Verify the actual package and runtime requirements. Flatpak packaging and
runtime requirements must be verified for the real artifact.

## 12. Linux RTM preflight and missing tools

Linux RTM is conditional on toolchain availability.

Before preparing any Linux RTM artifact, the agent must:

1. Run the preflight from `Environment.md`.
2. Compare the result with the required package table in
   `Environment.md`.
3. List every missing package and the exact install command.
4. Ask the owner to install the packages or approve a CI/host build.
5. Mark the Linux artifacts as blocked until the tools are available.
6. Not silently skip a selected format and not claim Linux support.

Minimum tools for Linux packaging:

| Artifact | Required tools |
|---|---|
| `.deb` | `dpkg-deb`, `fakeroot` |
| `.rpm` | `rpm` (provides `rpmbuild`) |
| `.rpm` validation | `rpmlint` |
| Flatpak | `flatpak`, `flatpak-builder`, `appstream`, `desktop-file-utils` |
| Metadata / ELF fixes | `patchelf`, `zstd` |
| `.deb` lint | `lintian` |

Flatpak builds require user namespaces. If they are blocked in the agent
container, build Flatpak on the Debian host or in CI.

The agent must not install system packages without owner approval.

## 13. Cleanup

Clean conservatively.

- Remove only regenerable temporary files and stale outputs not needed
  for active work.
- Preserve source, assets, configuration, tests, useful screenshots,
  user data and third-party notices.
- Keep the latest useful local test output.
- Never delete the current package under test.
- Do not delete global SDKs, package caches or files outside the
  repository as routine cleanup.
- Use a preview or dry-run for broad cleanup.
- Preserve final RTM installers, portable ZIPs and prior releases the
  owner wants retained.

## 14. Release report

Every completed stage report must include:

- phase and Build ID;
- RTM version, if applicable;
- stack, selected targets and package formats;
- summary of implemented work;
- acceptance criteria and status;
- build and test results;
- screenshots generated and inspected;
- known issues and unverified behaviour;
- package path for an approved milestone, or why no package was created;
- signing status for Android;
- Linux preflight result, when Linux was requested;
- owner real-platform verification status;
- Git status and checkpoint/acceptance status.

Do not mark a stage accepted on the owner's behalf.
