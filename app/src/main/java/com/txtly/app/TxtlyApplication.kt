package com.txtly.app

import android.app.Application
import android.content.res.Configuration
import com.txtly.app.data.repository.SettingsRepository
import com.txtly.app.ui.theme.AppearanceManager
import com.txtly.app.ui.theme.ThemeManager
import java.util.Locale

class TxtlyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        val settings = SettingsRepository(this)
        ThemeManager.override.value = when (settings.themeMode) {
            "dark" -> true
            "light" -> false
            else -> null
        }
        AppearanceManager.themeMode.value = settings.themeMode
        AppearanceManager.fontSize.value = settings.fontSize
        AppearanceManager.fixDiagrams.value = settings.fixDiagrams
        AppearanceManager.renderMath.value = settings.renderMath
        applyLocale(settings.language)
    }

    fun applyLocale(language: String) {
        val locale = Locale(language)
        Locale.setDefault(locale)
        val config = resources.configuration
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    companion object {
        lateinit var instance: TxtlyApplication
            private set
    }
}
