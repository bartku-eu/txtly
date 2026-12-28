package com.txtly.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.navigation.AppNavHost
import com.txtly.app.ui.screens.settings.SettingsScreen
import com.txtly.app.ui.theme.TxtlyTheme
import com.txtly.app.util.ShortcutActions
import com.txtly.app.util.ShortcutRequest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/** Robolectric's Android 11+ storage-manager check needs a real storage volume; tests have none. */
@Implements(Environment::class)
class ShadowExternalStorageManager {
    companion object {
        @JvmStatic
        @Implementation
        fun isExternalStorageManager(): Boolean = false
    }
}

/**
 * Headless screenshot harness for the README gallery.
 *
 * These are real Compose renders captured by Robolectric + Roborazzi on the JVM.
 * They do not verify system bars, keyboard, TalkBack or live GitHub traffic.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "pl-rPL-w411dp-h891dp-xxhdpi", shadows = [ShadowExternalStorageManager::class])
class ScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<TxtlyApplication>()
        SettingsRepository(app).language = "pl"
        app.applyLocale("pl")
        SettingsRepository(app).darkTheme = null
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    private fun setHome(dark: Boolean, newDocument: Boolean = false) {
        composeRule.setContent {
            TxtlyTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost(
                        pendingShortcut = if (newDocument) {
                            ShortcutRequest(ShortcutActions.NEW_FILE, 1L)
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    @Test
    fun homeLight() {
        setHome(dark = false)
        capture("01-home-light")
    }

    @Test
    fun homeDark() {
        setHome(dark = true)
        capture("02-home-dark")
    }

    @Test
    fun editorNewDocumentLight() {
        setHome(dark = false, newDocument = true)
        capture("03-editor-light")
    }

    @Test
    fun editorNewDocumentDark() {
        setHome(dark = true, newDocument = true)
        capture("04-editor-dark")
    }

    @Test
    fun settingsLight() {
        composeRule.setContent {
            TxtlyTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen(onBack = {})
                }
            }
        }
        capture("05-settings-light")
    }
}
