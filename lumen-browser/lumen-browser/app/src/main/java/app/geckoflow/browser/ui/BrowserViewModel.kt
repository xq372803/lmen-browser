package app.geckoflow.browser.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.geckoflow.browser.LumenApplication
import app.geckoflow.browser.data.db.BookmarkEntity
import app.geckoflow.browser.data.db.HistoryEntity
import app.geckoflow.browser.data.db.ShortcutEntity
import app.geckoflow.browser.data.settings.BrowserSettings
import app.geckoflow.browser.data.settings.SearchEngine
import app.geckoflow.browser.data.settings.ThemeMode
import app.geckoflow.browser.data.settings.TrackingProtectionLevel
import app.geckoflow.browser.engine.BrowserTab
import app.geckoflow.browser.engine.BrowserTabController
import app.geckoflow.browser.engine.DownloadNotice
import app.geckoflow.browser.engine.FindInPageState
import app.geckoflow.browser.engine.GeckoRuntimeManager
import app.geckoflow.browser.engine.InstalledExtensionInfo
import app.geckoflow.browser.engine.WebExtensionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    BROWSER,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    EXTENSIONS,
    SETTINGS
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LumenApplication
    private val repository = app.repository
    private val settingsRepository = app.settingsRepository

    val tabController = BrowserTabController(
        context = application,
        onHistoryRecorded = { title, url ->
            viewModelScope.launch {
                repository.recordHistory(title, url)
            }
        }
    )

    val extensionManager = WebExtensionManager(application)

    val tabs: StateFlow<List<BrowserTab>> = tabController.tabs
    val activeTabId: StateFlow<String?> = tabController.activeTabId
    val findState: StateFlow<FindInPageState> = tabController.findState
    val recentDownloads: StateFlow<List<DownloadNotice>> = tabController.recentDownloads

    val activeTab: StateFlow<BrowserTab?> = combine(tabs, activeTabId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), tabController.activeTab)

    val settings: StateFlow<BrowserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val extensions: StateFlow<List<InstalledExtensionInfo>> = extensionManager.extensions
    val extensionStatus: StateFlow<String?> = extensionManager.statusMessage
    val extensionBusy: StateFlow<Boolean> = extensionManager.isBusy

    val isCurrentPageBookmarked: StateFlow<Boolean> = combine(activeTab, bookmarks) { tab, list ->
        val url = tab?.url.orEmpty()
        url.isNotBlank() && list.any { it.url == url }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _currentScreen = MutableStateFlow(AppScreen.BROWSER)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _showTabSwitcher = MutableStateFlow(false)
    val showTabSwitcher: StateFlow<Boolean> = _showTabSwitcher.asStateFlow()

    private val _showMenuSheet = MutableStateFlow(false)
    val showMenuSheet: StateFlow<Boolean> = _showMenuSheet.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultShortcuts()
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { current ->
                GeckoRuntimeManager.applyTrackingProtection(current.trackingProtectionLevel)
                GeckoRuntimeManager.applyColorScheme(current.themeMode, current.darkenWebContent)
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _showMenuSheet.value = false
        _showTabSwitcher.value = false
        _currentScreen.value = screen
    }

    fun setTabSwitcherVisible(visible: Boolean) {
        _showTabSwitcher.value = visible
        if (visible) _showMenuSheet.value = false
    }

    fun setMenuSheetVisible(visible: Boolean) {
        _showMenuSheet.value = visible
    }

    fun submitInput(rawInput: String) {
        val input = rawInput.trim()
        if (input.isBlank()) return
        val resolvedUrl = resolveUrlOrSearch(input, settings.value.searchEngine)
        _currentScreen.value = AppScreen.BROWSER
        tabController.loadUrl(resolvedUrl)
    }

    fun openUrlInNewTab(url: String, isPrivate: Boolean = false) {
        _currentScreen.value = AppScreen.BROWSER
        _showTabSwitcher.value = false
        tabController.createTab(url = url, isPrivate = isPrivate, select = true)
    }

    fun createNewTab(isPrivate: Boolean = false) {
        _currentScreen.value = AppScreen.BROWSER
        _showTabSwitcher.value = false
        _showMenuSheet.value = false
        tabController.createTab(url = "", isPrivate = isPrivate, select = true)
    }

    fun selectTab(tabId: String) {
        tabController.selectTab(tabId)
        _showTabSwitcher.value = false
        _currentScreen.value = AppScreen.BROWSER
    }

    fun toggleBookmark() {
        val tab = activeTab.value ?: return
        if (tab.isNewTab) return
        viewModelScope.launch {
            val saved = repository.toggleBookmark(tab.title, tab.url)
            _toastMessage.value = if (saved) "Saved to bookmarks" else "Removed from bookmarks"
        }
    }

    fun removeBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch { repository.removeBookmark(bookmark) }
    }

    fun deleteHistoryItem(item: HistoryEntity) {
        viewModelScope.launch { repository.deleteHistoryItem(item) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _toastMessage.value = "History cleared"
        }
    }

    fun addShortcut(title: String, url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            repository.addShortcut(title, url)
            _toastMessage.value = "Shortcut added"
        }
    }

    fun deleteShortcut(shortcut: ShortcutEntity) {
        viewModelScope.launch { repository.deleteShortcut(shortcut) }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { settingsRepository.setSearchEngine(engine) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDarkenWebContent(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDarkenWebContent(enabled) }
    }

    fun cycleDarkMode() {
        val current = settings.value.themeMode
        val next = when (current) {
            ThemeMode.SYSTEM -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
        _toastMessage.value = "Theme: ${next.label}"
    }

    fun setTrackingProtectionLevel(level: TrackingProtectionLevel) {
        viewModelScope.launch { settingsRepository.setTrackingProtectionLevel(level) }
    }

    fun setShowShortcuts(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowShortcuts(show) }
    }

    fun setSwipeAddressBarToSwitchTabs(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSwipeAddressBarToSwitchTabs(enabled) }
    }

    fun handleExternalIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.dataString?.let { openUrlInNewTab(it, isPrivate = false) }
            }
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!text.isNullOrBlank()) {
                    submitInput(text)
                }
            }
            Intent.ACTION_WEB_SEARCH -> {
                val query = intent.getStringExtra(android.app.SearchManager.QUERY)
                if (!query.isNullOrBlank()) {
                    submitInput(query)
                }
            }
        }
    }

    fun shareCurrentPage(): Intent? {
        val tab = activeTab.value ?: return null
        if (tab.isNewTab) return null
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, tab.title)
            putExtra(Intent.EXTRA_TEXT, tab.url)
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        tabController.releaseAll()
    }

    private fun resolveUrlOrSearch(input: String, engine: SearchEngine): String {
        val trimmed = input.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("about:")) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(" ") &&
            trimmed.contains(".") &&
            !trimmed.startsWith(".") &&
            !trimmed.endsWith(".")
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            engine.buildUrl(trimmed)
        }
    }
}
