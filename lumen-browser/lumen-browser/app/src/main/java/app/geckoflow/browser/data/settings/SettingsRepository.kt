package app.geckoflow.browser.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lumen_settings")

enum class SearchEngine(val label: String, val searchUrlTemplate: String, val homeUrl: String) {
    GOOGLE("Google", "https://www.google.com/search?q=%s", "https://www.google.com"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
    BING("Bing", "https://www.bing.com/search?q=%s", "https://www.bing.com"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s", "https://search.brave.com"),
    KAGI("Kagi", "https://kagi.com/search?q=%s", "https://kagi.com");

    fun buildUrl(query: String): String {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return String.format(searchUrlTemplate, encoded)
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class TrackingProtectionLevel(val label: String, val description: String) {
    STANDARD("Standard", "Balances privacy protection and site compatibility"),
    STRICT("Strict", "Stronger blocking of trackers and fingerprinters"),
    OFF("Off", "Disables enhanced tracking protection")
}

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val darkenWebContent: Boolean = false,
    val trackingProtectionLevel: TrackingProtectionLevel = TrackingProtectionLevel.STANDARD,
    val showShortcutsOnNewTab: Boolean = true,
    val swipeAddressBarToSwitchTabs: Boolean = true
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DARKEN_WEB = booleanPreferencesKey("darken_web")
        val TRACKING_LEVEL = stringPreferencesKey("tracking_level")
        val SHOW_SHORTCUTS = booleanPreferencesKey("show_shortcuts")
        val SWIPE_TABS = booleanPreferencesKey("swipe_tabs")
    }

    val settings: Flow<BrowserSettings> = context.dataStore.data.map { prefs ->
        BrowserSettings(
            searchEngine = prefs[Keys.SEARCH_ENGINE]
                ?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() }
                ?: SearchEngine.GOOGLE,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            darkenWebContent = prefs[Keys.DARKEN_WEB] ?: false,
            trackingProtectionLevel = prefs[Keys.TRACKING_LEVEL]
                ?.let { runCatching { TrackingProtectionLevel.valueOf(it) }.getOrNull() }
                ?: TrackingProtectionLevel.STANDARD,
            showShortcutsOnNewTab = prefs[Keys.SHOW_SHORTCUTS] ?: true,
            swipeAddressBarToSwitchTabs = prefs[Keys.SWIPE_TABS] ?: true
        )
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.dataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDarkenWebContent(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARKEN_WEB] = enabled }
    }

    suspend fun setTrackingProtectionLevel(level: TrackingProtectionLevel) {
        context.dataStore.edit { it[Keys.TRACKING_LEVEL] = level.name }
    }

    suspend fun setShowShortcuts(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SHORTCUTS] = show }
    }

    suspend fun setSwipeAddressBarToSwitchTabs(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SWIPE_TABS] = enabled }
    }
}
