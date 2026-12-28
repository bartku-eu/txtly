# Structure.md — Repository and Distribution Layout

## 1. Purpose

This document defines the repository layout and the application package
layout for the supported stacks. Adapt it to the real application; do not
create empty folders mechanically.

The selected stack profile refines these layouts with exact commands and
framework-specific details.

## 2. Repository root

Every application repository contains the rule documents, the project
specification, the build state and the source tree.

```text
ApplicationName/
├── AGENTS.md
├── Project.md
├── Release.md
├── Structure.md
├── Github.md
├── Design.md
├── Environment.md
├── profiles/
│   ├── avalonia.md
│   ├── maui.md
│   └── kotlin-android.md
├── README.md
├── .gitignore
├── build-state.json
├── src/                     # Avalonia and MAUI
├── app/                     # Kotlin Android
├── tests/
├── assets/
├── tools/
├── docs/
└── Releases/                # created only for approved milestones
```

Rules:

- Use `src/` for Avalonia and MAUI projects, and `app/` for Kotlin
  Android. Do not create both in one project.
- The rule documents stay at the repository root unless the owner
  approves another location.
- `build-state.json` is tracked in Git and contains no secrets.
- `Releases/` is created only when the first approved milestone package
  is prepared. Do not create empty milestone folders.
- Keep only the folders the project actually needs.

## 3. Stack layouts

### 3.1 Avalonia desktop (.NET)

```text
ApplicationName/
├── src/
│   └── ApplicationName/
│       ├── ApplicationName.csproj
│       ├── App.axaml
│       ├── App.axaml.cs
│       ├── Program.cs
│       ├── Views/
│       ├── ViewModels/
│       ├── Models/
│       ├── Services/
│       ├── Controls/
│       ├── Converters/
│       ├── Resources/
│       └── Assets/
├── tests/
│   ├── ApplicationName.Tests/
│   └── ApplicationName.UiTests/       # headless screenshot harness
├── assets/
│   ├── images/
│   ├── icons/
│   ├── fonts/
│   └── audio/                          # only if used
├── tools/
│   └── Build.ps1                       # only if a wrapper is needed
├── docs/
└── Releases/
```

- Keep application source under `src/`.
- Keep unit tests and the headless UI harness under `tests/`.
- Keep supplied branding and reusable assets under `assets/`.
- Keep localization resources in framework-native `.resx` locations and
  verify the generated satellite assemblies.
- Add `Directory.Build.props`, `Directory.Packages.props` or
  `global.json` only when they serve a real purpose.

### 3.2 MAUI Android

```text
ApplicationName/
├── src/
│   └── ApplicationName/
│       ├── ApplicationName.csproj
│       ├── MauiProgram.cs
│       ├── App.xaml
│       ├── App.xaml.cs
│       ├── Views/
│       ├── ViewModels/
│       ├── Models/
│       ├── Services/
│       ├── Resources/
│       │   ├── AppIcon/
│       │   ├── Fonts/
│       │   ├── Images/
│       │   └── Raw/
│       └── Platforms/
│           └── Android/
├── tests/
│   └── ApplicationName.Tests/
├── assets/
├── tools/
└── Releases/
```

- MAUI projects in this rule set target Android only.
- Do not add Windows, iOS or Mac Catalyst platform folders unless the
  owner explicitly changes the scope.
- Keep Android-specific resources and manifest changes under
  `Platforms/Android/`.
- Keep shared logic testable in a separate class library or in the app
  project with xUnit.

### 3.3 Kotlin Android (Jetpack Compose)

The Gradle project is the repository root.

```text
ApplicationName/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── gradle/
│   └── wrapper/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── java/ (or kotlin/)
│       │   │   └── com/example/app/
│       │   ├── res/
│       │   │   ├── values/strings.xml
│       │   │   ├── values-pl/strings.xml
│       │   │   ├── drawable/
│       │   │   └── mipmap-*/
│       │   └── AndroidManifest.xml
│       ├── test/                    # JVM tests, Robolectric
│       └── androidTest/             # instrumented tests; no emulator in this environment
├── assets/
├── tools/
└── Releases/
```

- Keep the Gradle wrapper committed.
- Do not commit `local.properties`; it contains the machine-specific
  Android SDK path.
- Keep `namespace` and `applicationId` stable; changing `applicationId`
  creates a different application.
- Keep Compose UI in feature packages, not one large file.
- Put `build-state.json` at the repository root so both Gradle and the
  build scripts can read it.

## 4. Ordinary build output

Ordinary development builds stay in the framework's normal output
directories:

```text
# .NET / Avalonia / MAUI
src/ApplicationName/bin/
src/ApplicationName/obj/

# Kotlin / Gradle
app/build/
.gradle/
```

- Do not copy every build to a separate `Dev Build/` directory.
- Do not put ordinary builds in `Releases/`.
- Do not commit generated output.
- Preserve current outputs needed for active testing; clean only when
  safe.
- Pre-Alpha has no official distributable package.

## 5. Milestone package layout

Every approved milestone is a complete folder tree:

```text
Releases/<ApplicationName>-<Phase>-<BuildID>/
Releases/<ApplicationName>-<RTMVersion>/
```

Do not add an extra `App/` wrapper unless a project-specific approved
decision requires it.

### 5.1 Single-target and multi-target milestones

- Single-target milestone: put the artifact files at the package root.
- Multi-target milestone: use one subfolder per platform:
  `windows-x64/`, `linux-x64/`, `android/`.

Example multi-target RTM:

```text
Releases/Notes-1.0.0/
├── windows-x64/
│   ├── Notes.exe
│   ├── Notes.dll
│   ├── Notes.deps.json
│   ├── Notes.runtimeconfig.json
│   └── assets/
├── Notes-1.0.0-windows-x64.zip
├── Notes-1.0.0-setup.exe          # only if an installer was produced
├── android/
│   ├── Notes-1.0.0.apk
│   └── Notes-1.0.0.aab            # optional
├── linux-x64/
│   ├── Notes
│   └── ...
├── Notes-1.0.0-linux-x64.tar.gz
├── Notes-1.0.0-amd64.deb
├── Notes-1.0.0-x86_64.rpm
└── Notes-1.0.0.flatpak
```

The example shows conventions, not folders to create in advance.

### 5.2 Avalonia Windows package

1. The main `.exe` is at the package root (or in `windows-x64/` for a
   multi-target milestone).
2. Keep files required by the .NET host and normal dependency probing
   beside the EXE unless a tested publish configuration proves another
   layout works.
3. Keep the application assembly, `.deps.json` and `.runtimeconfig.json`
   where the host expects them.
4. Put content assets in named subfolders only when the application is
   explicitly configured to load them.
5. Keep language resources in framework-native satellite-resource
   locations unless a tested custom setup is used.
6. Put application-owned configuration templates/defaults in `config/`
   if appropriate.
7. Use `lib/` for DLLs only if the application and publish configuration
   explicitly support loading dependencies from it.
8. A working, verifiable package takes priority over visual neatness.

### 5.3 Android package

- The APK is a file, not a folder tree.
- Name the APK `<ApplicationName>-<Phase>-<BuildID>.apk` before RTM and
  `<ApplicationName>-<RTMVersion>.apk` at RTM.
- Keep `versionCode`, `versionName` and signing status in the release
  report.
- An AAB is optional and is never the only milestone artifact when the
  owner needs to install it directly.

### 5.4 Linux package

- Pre-RTM: a self-contained `linux-x64` folder plus a `.tar.gz` archive.
- RTM: `.deb`, `.rpm` and/or Flatpak according to the owner's selection,
  plus a portable archive.
- Flatpak builds require user namespaces; if unavailable in the agent
  container, build on the host or in CI.

### 5.5 DLL relocation (Avalonia only)

For every Avalonia project, investigate rather than assume:

1. Identify application-owned managed DLLs, third-party managed DLLs,
   .NET host files, native libraries and satellite resource assemblies.
2. Determine how the .NET host resolves dependencies for the selected
   deployment mode.
3. Check `.deps.json`, runtime probing, reflection, P/Invoke and any
   custom `AssemblyLoadContext`.
4. Check whether Avalonia expects particular resource paths.
5. If considering `lib/`, implement an explicit supported
   publish/loading configuration instead of moving files after publish.
6. Test launch, major views, localization, native dependencies and a
   clean-machine run where possible.
7. Test framework-dependent and self-contained outputs independently.
8. If any uncertainty remains, keep files in their original publish
   locations.

The default safe outcome is to leave runtime DLLs beside the EXE.

## 6. Configuration and user data

Distinguish between:

- application defaults and packaged templates;
- installation files;
- user preferences and mutable user data;
- secrets and credentials.

Do not assume the installation or package directory is writable.

- Desktop: store mutable settings in the OS-specific per-user
  application-data directory unless the project requires portable mode.
- Android: use internal app storage, DataStore or SharedPreferences;
  never write to the APK or external storage without a documented need.
- Keep secrets out of source control and logs.
- Document portable mode, custom data directories and import/export
  behaviour in `Project.md`.

## 7. Build state and Git exclusions

`build-state.json` is the authoritative Build ID and `versionCode` state.
It is tracked in Git. It must contain only non-secret build metadata.

Recommended shape:

```json
{
  "date": "2026-12-09",
  "sequence": 1,
  "buildId": "261209001",
  "versionCode": 1,
  "phase": "Alpha",
  "lastResult": "allocated"
}
```

### 7.1 `.gitignore` matrix

| Entry | Avalonia | MAUI | Kotlin |
|---|---|---|---|
| `bin/`, `obj/` | ignore | ignore | — |
| `app/build/`, `.gradle/` | — | — | ignore |
| `.vs/`, `.idea/`, `*.user`, `*.iml` | ignore | ignore | ignore |
| `local.properties` | — | — | ignore |
| `keystore.properties`, `*.jks`, `*.keystore` | ignore | ignore | ignore |
| `google-services.json` | — | ignore unless the owner approves | ignore unless the owner approves |
| publish / package output | ignore | ignore | ignore |
| `TestResults/`, screenshot captures | ignore temporary output | ignore temporary output | ignore temporary output |
| `__pycache__/`, `*.pyc` | ignore | ignore | ignore |
| `Releases/` | ignore by default | ignore by default | ignore by default |
| `build-state.json` | **track** | **track** | **track** |

Do not blindly ignore source assets, configuration templates, tests,
project documents or third-party notices.

Do not commit `Releases/` packages by default unless the owner explicitly
requests it. If milestone packages are tracked, document the reason and
consider repository size.

## 8. Naming and consistency

- Use the actual application name consistently in project, assembly,
  package and `applicationId` names unless technically constrained.
- Use phase plus Build ID for Alpha, Beta and RC package folders.
- Use the semantic version for RTM package folders.
- Prefer clear, stable, descriptive folder names.
- Avoid duplicate copies of the same asset.
- Keep paths and casing compatible with target operating systems.
- Verify relative asset paths from the published application, not only
  from the development working directory.

## 9. Structure changes

If a project needs a materially different layout, explain why, show the
proposed tree and obtain owner approval before a disruptive migration.
Do not reorganise an existing working repository destructively without a
migration plan.
