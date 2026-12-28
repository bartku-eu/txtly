# Environment.md — Toolchain, Preflight and Capability Matrix

## 1. Purpose

This document defines the expected toolchain, the preflight the agent
must run before claiming a target can be built, and the honest limits of
the environment.

It does not replace the stack profiles. The profiles contain the exact
build and test commands; this document defines what must exist and what
must be reported when something is missing.

## 2. Roles

| Role | Typical machine | Responsibility |
|---|---|---|
| Build and automated-test host | Linux container or Linux PC | Restore, build, unit tests, headless/JVM screenshots |
| Owner verification host | Windows PC | Runs the published `.exe`, checks real desktop behaviour |
| Owner Android device | Physical phone | Installs the APK, checks real device behaviour |
| Optional packaging host | Debian/Ubuntu host or CI | `.deb`, `.rpm`, Flatpak when user namespaces are required |

The agent normally works on the build host. It must not assume that
tools available on the owner's host are available to it, or the reverse.

## 3. Preflight

Run this before planning a stage and before claiming a platform is
buildable or verifiable.

```bash
{
  . /etc/os-release
  echo "os=$ID $VERSION_ID arch=$(dpkg --print-architecture 2>/dev/null)"
  echo "user=$(id -un) uid=$(id -u) container=$(test -f /.dockerenv && echo yes || echo no)"
  for t in dotnet java javac adb sdkmanager gradle \
           zip unzip tar xz zstd \
           rpm rpmbuild rpmlint lintian patchelf \
           flatpak flatpak-builder appstreamcli desktop-file-validate \
           fakeroot dpkg-deb git gh python3; do
    printf '%-22s %s\n' "$t" "$(command -v "$t" 2>/dev/null || echo MISSING)"
  done
  echo "ANDROID_HOME=${ANDROID_HOME:-unset} ANDROID_SDK_ROOT=${ANDROID_SDK_ROOT:-unset}"
  echo "userns=$(unshare -Ur true 2>/dev/null && echo ok || echo blocked)"
  echo "kvm=$(test -e /dev/kvm && echo yes || echo no) usb=$(test -d /dev/bus/usb && echo yes || echo no) display=${DISPLAY:-none}"
}
```

Record the result in the stage report when it affects the plan.

## 4. Baseline toolchains

### 4.1 Avalonia desktop

| Item | Baseline |
|---|---|
| .NET SDK | .NET 10 (10.0.4xx) |
| Target framework | `net10.0` |
| UI framework | Avalonia 11.3.x |
| Unit tests | xUnit |
| UI verification | Avalonia.Headless + Skia |
| Packaging | `dotnet publish` (`win-x64`, `linux-x64`) |

### 4.2 MAUI Android

| Item | Baseline |
|---|---|
| .NET SDK | .NET 10 |
| Workload | `maui-android` |
| Target framework | `net10.0-android` |
| Android SDK | platform 36 or 37, build-tools 36 |
| Java | JDK 21 |
| Unit tests | xUnit for shared logic |
| UI verification | None on Linux; owner device |
| Packaging | `dotnet publish -f net10.0-android` → APK |

### 4.3 Kotlin Android

| Item | Baseline |
|---|---|
| Java | JDK 21 |
| Gradle | 9.7.1 (wrapper committed) |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| Compose | BOM 2026.08.00 |
| SDK | compileSdk 37, minSdk 26, targetSdk 36 |
| Unit tests | JUnit |
| UI verification | Robolectric + Roborazzi on the JVM |
| Packaging | `assembleRelease` / `bundleRelease` → APK/AAB |

Exact versions are pinned in the project and in
`profiles/kotlin-android.md`. Do not upgrade a stack silently.

### 4.4 Shared tools

- Python 3.10+ for `tools/allocate_build_id.py`.
- Git and, when available, GitHub CLI.
- `zip` and `tar` for packaging.
- A network connection for NuGet, Maven and the Android SDK.

## 5. Capability matrix

| Capability | Avalonia | MAUI Android | Kotlin Android |
|---|---|---|---|
| Restore and compile | Yes, Linux | Yes, Linux with Android SDK | Yes, Linux with Android SDK |
| Unit tests | xUnit | xUnit | JUnit |
| Automated UI screenshots | Headless + Skia | No | Robolectric + Roborazzi |
| Run the app | Linux only on Linux; Windows requires Windows | Requires a device/emulator | Requires a device/emulator |
| Produce milestone package | Windows folder; Linux tar/deb/rpm; Flatpak on host/CI | APK/AAB | APK/AAB |
| Real verification | Owner on Windows | Owner on Android | Owner on Android |

## 6. Missing-tool policy

A missing tool is a blocker, not a reason to skip a step.

When a required tool is missing:

1. Report the exact tool and the affected target.
2. Provide the exact install command for the detected OS.
3. Ask the owner to install it or approve a different environment.
4. Mark the affected artifact as blocked.
5. Do not substitute a different format silently.
6. Do not claim the target is supported.

The agent must not install system packages without owner approval.

### 6.1 Linux RTM gate

Linux is an optional target. When the owner requests a Linux RTM, the
agent must run the preflight and compare it with this table:

| Artifact | Required tools |
|---|---|
| `.deb` | `dpkg-deb`, `fakeroot` |
| `.rpm` | `rpm` (provides `rpmbuild`) |
| `.rpm` validation | `rpmlint` |
| Flatpak | `flatpak`, `flatpak-builder`, `appstream`, `desktop-file-utils` |
| Metadata / ELF fixes | `patchelf`, `zstd` |
| `.deb` lint | `lintian` |

If any required tool is missing, the agent must present the list and a
command such as:

```bash
sudo apt-get update
sudo apt-get install -y --no-install-recommends \
  rpm rpmlint flatpak flatpak-builder appstream desktop-file-utils \
  patchelf zstd lintian fakeroot dpkg-dev
```

It must then wait for the owner. Flatpak additionally requires user
namespaces; if they are blocked, build Flatpak on the Debian host or in
CI.

### 6.2 Android

- Do not install the emulator in the standard workflow. The available
  environment has no KVM.
- If a project truly needs instrumented tests, report that a physical
  device or a CI device farm is required and ask the owner.
- `bundletool` is needed only for testing an AAB locally; it is not part
  of the default toolchain.

## 7. Container and Docker rules

The agent may run inside a container.

- The container filesystem may be ephemeral. System packages installed
  at runtime can disappear when the container is recreated.
- Prefer a Dockerfile change or a committed install script, for example
  `tools/install-toolchain.sh`.
- If a package was installed only in the running container, say so in
  the report.
- Do not assume a tool installed on the host is visible in the
  container.
- Do not assume a tool installed in the container is available on the
  host.
- Installing system packages requires owner approval.

## 8. Current environment snapshot

This snapshot is a reference from 2026-12-09. Re-run the preflight; do
not treat it as permanent.

### 8.1 Agent container

| Item | Value |
|---|---|
| OS | Ubuntu 24.04.5 LTS, `amd64` |
| User | `root` |
| .NET SDK | 10.0.404 |
| Java | OpenJDK 21.0.13 |
| Android SDK | `/workspace/android-sdk`, platforms 36 and 37.0, build-tools 34.0.0 and 36.0.0 |
| Gradle | 9.7.1 via wrapper |
| Installed extras | `zip` 3.0, `shellcheck` 0.9.0, `file` 5.45 |
| User namespaces | Blocked |
| KVM / USB / display | None / none / none |
| Persistence | Ephemeral container filesystem |

### 8.2 Owner host

| Item | Value |
|---|---|
| OS | Debian 13 (trixie), `amd64` |
| User | `bartku` with `sudo` |
| .NET / Java / Android SDK | Not installed |
| User namespaces | Available |
| KVM / USB / display | None / available / none |
| Persistence | Normal host persistence |

## 9. Verification handoff

The agent produces:

- a build;
- unit-test results;
- automated screenshots where the stack supports them;
- a package in the agreed location;
- a report stating exactly what was and was not executed.

The owner provides a short confirmation after running the `.exe` on
Windows or installing the APK on Android. The agent records that
confirmation in the stage report and keeps the artifact marked
`not executed on <platform>` until then.

Do not claim Windows or Android behaviour from a Linux build, a headless
screenshot or a JVM screenshot.

## 10. What this environment cannot verify

- Native Windows window chrome, DPI scaling and compositor behaviour.
- Windows installer install/update/uninstall behaviour.
- Real Android device rendering, touch input, performance, TalkBack and
  OEM behaviour.
- Android emulator behaviour (no KVM).
- Flatpak runtime behaviour inside the agent container (user namespaces
  blocked).
- GPU-specific rendering.

Report these as unverified unless the owner or CI actually checks them.

## 11. Maintenance

- Update the snapshot when the container image or host toolchain changes.
- Keep the baseline versions aligned with the stack profiles.
- Record toolchain changes in `Project.md` or the relevant profile.
- Do not add a tool to the mandatory set without a concrete purpose.
