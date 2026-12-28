# Txtly screenshots

Headless Compose renders captured with Robolectric + Roborazzi on the JVM:

```bash
./gradlew :app:testDebugUnitTest --tests com.txtly.app.ScreenScreenshotTest
```

Output is written to `app/build/screenshots/`. Device profile: 411 × 891 dp at xxhdpi, Polish locale. These images are real UI renders from the test harness, but they do not verify system bars, keyboard, TalkBack, real-device rendering or live GitHub traffic.
