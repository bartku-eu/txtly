package com.txtly.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.navigation.AppNavHost
import com.txtly.app.ui.theme.TxtlyTheme
import com.txtly.app.util.IntentOpener
import com.txtly.app.util.OpenRequest
import com.txtly.app.util.ShortcutRequest
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var pendingOpen by mutableStateOf<OpenRequest?>(null)
    private var pendingShortcut by mutableStateOf<ShortcutRequest?>(null)

    override fun attachBaseContext(newBase: Context) {
        val lang = SettingsRepository(newBase).language
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        pendingOpen = IntentOpener.requestFrom(this, intent)
        pendingShortcut = IntentOpener.shortcutFrom(intent)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TxtlyTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost(
                        pendingOpen = pendingOpen,
                        pendingShortcut = pendingShortcut,
                        onPendingConsumed = {
                            pendingOpen = null
                            clearLaunchIntent()
                        },
                        onShortcutConsumed = {
                            pendingShortcut = null
                            clearLaunchIntent()
                        }
                    )
                }
            }
        }
    }

    private fun clearLaunchIntent() {
        // Do not reopen the file/shortcut after an activity recreation or a
        // relaunch from recents.
        setIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        IntentOpener.requestFrom(this, intent)?.let { pendingOpen = it }
        IntentOpener.shortcutFrom(intent)?.let { pendingShortcut = it }
    }
}
