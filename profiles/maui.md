# MAUI Android Profile

## 1. Scope

Use this profile when `Project.md` selects .NET MAUI.

- Target: Android only.
- Framework: `net10.0-android`.
- UI: .NET MAUI with XAML and/or C#.
- Tests: xUnit for shared logic.
- UI verification: no automated UI rendering on Linux; owner verifies the
  APK on a real device.

Do not add Windows, iOS or Mac Catalyst targets under this profile.

## 2. Prerequisites

| Tool | Check |
|---|---|
| .NET SDK 10 | `dotnet --version` |
| MAUI Android workload | `dotnet workload list` shows `maui-android` |
| Android SDK | `ANDROID_HOME` or `AndroidSdkDirectory` points to a valid SDK |
| Java | JDK 21 |
| `adb` | `adb version` (only for a connected device) |

Set the SDK path explicitly when it is not in the environment:

```bash
export ANDROID_HOME=/path/to/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"
```

## 3. Restore, build and test

```bash
dotnet restore
dotnet build -f net10.0-android -c Release
```

Shared-logic tests:

```bash
dotnet test tests/ApplicationName.Tests -c Release
```

Keep testable logic in a separate `net10.0` library or in a test project
that does not require an Android device. MAUI UI code is not unit-tested
on Linux.

## 4. Build ID and Android versioning

Allocate the ID first:

```bash
BUILD_ID="$(python3 tools/allocate_build_id.py)"
```

Read `versionCode` from `build-state.json` and pass both values:

```bash
dotnet publish src/ApplicationName/ApplicationName.csproj \
  -f net10.0-android -c Release \
  -p:BuildId="$BUILD_ID" \
  -p:Phase="Alpha" \
  -p:ApplicationDisplayVersion="Alpha-$BUILD_ID" \
  -p:ApplicationVersion="<versionCode>"
```

Rules:

- `ApplicationVersion` is the Android `versionCode`; it must increase for
  every installable artifact.
- `ApplicationDisplayVersion` is the human-readable `versionName`.
- Pre-RTM: `Alpha-<BuildID>`, `Beta-<BuildID>`, `RC-<BuildID>`.
- RTM: the production version, for example `1.0.0`.
- Expose `BuildId` and `Phase` to the app through generated constants or
  `ApplicationDisplayVersion`; do not duplicate the values by hand.

## 5. Package the APK

Debug build for local testing:

```bash
dotnet build -f net10.0-android -c Debug
# APK under src/ApplicationName/bin/Debug/net10.0-android/
```

Release APK:

```bash
dotnet publish src/ApplicationName/ApplicationName.csproj \
  -f net10.0-android -c Release \
  -p:AndroidPackageFormat=apk \
  -p:BuildId="$BUILD_ID" \
  -p:Phase="Alpha" \
  -p:ApplicationDisplayVersion="Alpha-$BUILD_ID" \
  -p:ApplicationVersion="<versionCode>" \
  -o "Releases/ApplicationName-Alpha-$BUILD_ID/android"
```

AAB, only when store distribution is required:

```bash
dotnet publish ... -p:AndroidPackageFormat=aab
```

Rename or copy the artifact to
`ApplicationName-<Phase>-<BuildID>.apk` inside the milestone folder.

## 6. Signing

- Debug builds use the debug keystore and are acceptable for Alpha/Beta
  owner testing.
- RC and RTM require a release keystore.
- Supply signing values through environment variables or an untracked
  properties file:

```bash
-p:AndroidKeyStore=true \
-p:AndroidSigningKeyStore=/secure/path/release.keystore \
-p:AndroidSigningKeyAlias=... \
-p:AndroidSigningKeyPass=env:ANDROID_KEY_PASS \
-p:AndroidSigningStorePass=env:ANDROID_STORE_PASS
```

- Never commit the keystore, passwords or `keystore.properties`.
- If the release key is unavailable, produce the unsigned artifact and
  report RC/RTM signing as blocked.

## 7. Localization

- Use `.resx` resources with Polish and English cultures.
- Keep Android-specific strings and manifest labels in
  `Platforms/Android/Resources/values/` and `values-pl/` where needed.
- Set the neutral language explicitly.
- Test language switching and a cold start in the selected language.

## 8. Common pitfalls

- The Windows target cannot be built on Linux. Do not add it.
- The MAUI workload is large; verify it before planning.
- The Android SDK path is machine-specific; do not commit
  `local.properties` or hard-coded paths.
- The emulator is not available in this environment. Do not design a
  workflow around it.
- Trimming and AOT can break reflection-based code; test the release
  build, not only Debug.
- A successful compile does not prove the APK installs or runs.

## 9. Verification handoff

Agent:

1. builds the release APK;
2. runs shared-logic tests;
3. reports `versionCode`, `versionName`, `minSdk`, `targetSdk`, signing
   status and the APK path;
4. marks it `built on linux, not executed on android`.

Owner:

1. installs the APK on a real device;
2. checks startup, navigation, theme, language and one representative
   workflow;
3. reports a short result in chat.

The agent records the owner's confirmation. Do not claim Android
verification before it.
