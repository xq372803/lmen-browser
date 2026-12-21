package app.geckoflow.browser

import android.app.Application
import app.geckoflow.browser.data.db.AppDatabase
import app.geckoflow.browser.data.repository.BrowserRepository
import app.geckoflow.browser.data.settings.SettingsRepository

class LumenApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: BrowserRepository by lazy { BrowserRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
}
