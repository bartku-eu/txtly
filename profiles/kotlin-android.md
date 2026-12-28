# Kotlin Android Profile

## 1. Scope

Use this profile when `Project.md` selects Kotlin with Jetpack Compose.

- Target: Android only.
- Language: Kotlin.
- UI: Jetpack Compose with Material 3.
- Tests: JUnit, Robolectric and Roborazzi on the JVM.
- UI verification: JVM screenshot tests; owner verifies the APK on a real
  device.

## 2. Baseline

| Item | Value |
|---|---|
| Java | JDK 21 |
| Gradle | 9.7.1, wrapper committed |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| Compose BOM | 2026.08.00 |
| compileSdk | 37 |
| minSdk | 26 |
| targetSdk | 36 |

Pin exact versions in `gradle/libs.versions.toml` or in
`app/build.gradle.kts`. Do not use dynamic versions such as `+` or
`latest.release`.

## 3. Layout

```text
ApplicationName/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradle/wrapper/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/java|kotlin/com/example/app/
│       ├── main/res/values/strings.xml
│       ├── main/res/values-pl/strings.xml
│       ├── test/
│       └── androidTest/
├── build-state.json
└── tools/
```

Set `ANDROID_HOME` or create an untracked `local.properties` with
`sdk.dir=/path/to/android-sdk`.

## 4. Build ID and version fields

`build-state.json` is the source of truth. Read it in Gradle instead of
hard-coding values:

```kotlin
@Suppress("UNCHECKED_CAST")
fun buildState(): Map<String, Any> {
    val file = rootProject.file("build-state.json")
    if (!file.exists()) return emptyMap()
    return groovy.json.JsonSlurper().parse(file) as Map<String, Any>
}

val state = buildState()
val buildId = (project.findProperty("buildId") as String?)
    ?: (state["buildId"] as String? ?: "000000000")
val versionCodeValue = (project.findProperty("versionCode") as String?)?.toInt()
    ?: ((state["versionCode"] as? Number)?.toInt() ?: 1)
val phase = (project.findProperty("phase") as String?)
    ?: (state["phase"] as String? ?: "Alpha")
val versionNameValue =
    if (phase == "RTM") (project.findProperty("versionName") as String? ?: "1.0.0")
    else "$phase-$buildId"

android {
    defaultConfig {
        versionCode = versionCodeValue
        versionName = versionNameValue
        buildConfigField("String", "BUILD_ID", "\"$buildId\"")
        buildConfigField("String", "PHASE", "\"$phase\"")
    }
    buildFeatures { buildConfig = true }
}
```

Rules:

- `versionCode` must increase for every installable artifact.
- Never hard-code `versionCode = 1`.
- Pre-RTM `versionName` is `<Phase>-<BuildID>`.
- RTM `versionName` is the production version.
- CI may override `buildId`, `versionCode` and `phase` with `-P` flags,
  but the committed state file remains the default.

## 5. Build and test

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew assembleRelease
./gradlew bundleRelease        # only when an AAB is requested
```

For a milestone:

```bash
./gradlew assembleRelease
cp app/build/outputs/apk/release/app-release.apk \
   "Releases/ApplicationName-Alpha-$BUILD_ID/ApplicationName-Alpha-$BUILD_ID.apk"
```

Use the actual output path reported by Gradle; it can include a flavor or
build-type suffix.

## 6. JVM screenshot tests

Add to `app/build.gradle.kts`:

```kotlin
android {
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    testImplementation("junit:junit:<version>")
    testImplementation("org.robolectric:robolectric:<version>")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:<version>")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:<version>")
    testImplementation("androidx.compose.ui:ui-test-junit4:<version>")
}
```

A screenshot test:

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScreenScreenshotTest {
    @Test
    fun mainScreen_light() {
        captureRoboImage("build/screenshots/main-light.png") {
            AppTheme(darkTheme = false) { MainScreen() }
        }
    }
}
```

Run:

```bash
./gradlew testDebugUnitTest -Proborazzi.test.record=true
./gradlew testDebugUnitTest -Proborazzi.test.verify=true
```

Capture Light and Dark themes and important states. Keep the verifier
task in the normal test workflow.

Robolectric/Roborazzi verify rendering and layout, not real device
behaviour, system bars, touch input, performance or TalkBack.

## 7. Signing

- Debug builds use the debug keystore and are acceptable for Alpha/Beta
  owner testing.
- RC and RTM require a release keystore.
- Keep signing values outside the repository, for example in
  `~/.config/application/keystore.properties` or environment variables.
- Never commit `keystore.properties`, `*.jks` or passwords.
- If the release key is unavailable, report RC/RTM signing as blocked.

## 8. Localization

- Keep user-facing strings in `res/values/strings.xml` and
  `res/values-pl/strings.xml`.
- Do not hard-code strings in Compose code.
- Test language switching and a cold start in the selected language.
- Check that long Polish and English strings do not clip.

## 9. Common pitfalls

- Hard-coded `versionCode` blocks updates. Read it from
  `build-state.json`.
- Changing `applicationId` creates a different application and loses the
  update path.
- `local.properties` is machine-specific; never commit it.
- The Compose compiler plugin must match the Kotlin version.
- Gradle needs enough memory for Compose builds; keep
  `org.gradle.jvmargs` sane.
- The emulator is not available in this environment. Do not design a
  workflow around it.
- An AAB is not directly installable; use `bundletool` if it must be
  tested.
- A successful compile does not prove the APK installs or runs.

## 10. Verification handoff

Agent:

1. builds the release APK;
2. runs unit tests and the Roborazzi suite;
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
