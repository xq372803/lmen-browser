package app.geckoflow.browser

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.geckoflow.browser.ui.AppScreen
import app.geckoflow.browser.ui.BrowserViewModel
import app.geckoflow.browser.ui.components.BrowserMenuSheet
import app.geckoflow.browser.ui.components.TabSwitcherOverlay
import app.geckoflow.browser.ui.screens.BookmarksScreen
import app.geckoflow.browser.ui.screens.BrowserScreen
import app.geckoflow.browser.ui.screens.DownloadsScreen
import app.geckoflow.browser.ui.screens.ExtensionsScreen
import app.geckoflow.browser.ui.screens.HistoryScreen
import app.geckoflow.browser.ui.screens.SettingsScreen
import app.geckoflow.browser.ui.theme.LumenBrowserTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            viewModel.handleExternalIntent(intent)
        }

        setContent {
            val settings by viewModel.settings.collectAsState()
            val tabs by viewModel.tabs.collectAsState()
            val activeTab by viewModel.activeTab.collectAsState()
            val activeTabId by viewModel.activeTabId.collectAsState()
            val currentScreen by viewModel.currentScreen.collectAsState()
            val showTabSwitcher by viewModel.showTabSwitcher.collectAsState()
            val showMenuSheet by viewModel.showMenuSheet.collectAsState()
            val bookmarks by viewModel.bookmarks.collectAsState()
            val history by viewModel.history.collectAsState()
            val shortcuts by viewModel.shortcuts.collectAsState()
            val downloads by viewModel.recentDownloads.collectAsState()
            val extensions by viewModel.extensions.collectAsState()
            val extensionStatus by viewModel.extensionStatus.collectAsState()
            val extensionBusy by viewModel.extensionBusy.collectAsState()
            val findState by viewModel.findState.collectAsState()
            val isBookmarked by viewModel.isCurrentPageBookmarked.collectAsState()
            val toastMessage by viewModel.toastMessage.collectAsState()

            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(toastMessage) {
                toastMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.consumeToast()
                }
            }

            BackHandler(enabled = showTabSwitcher || currentScreen != AppScreen.BROWSER || findState.isActive || activeTab?.canGoBack == true) {
                when {
                    showTabSwitcher -> viewModel.setTabSwitcherVisible(false)
                    currentScreen != AppScreen.BROWSER -> viewModel.navigateTo(AppScreen.BROWSER)
                    findState.isActive -> viewModel.tabController.clearFindInPage()
                    else -> viewModel.tabController.goBack()
                }
            }

            LumenBrowserTheme(themeMode = settings.themeMode) {
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            AppScreen.BROWSER -> {
                                BrowserScreen(
                                    activeTab = activeTab,
                                    tabCount = tabs.count { it.isPrivate == (activeTab?.isPrivate == true) },
                                    shortcuts = shortcuts,
                                    showShortcuts = settings.showShortcutsOnNewTab,
                                    swipeToSwitchEnabled = settings.swipeAddressBarToSwitchTabs,
                                    findState = findState,
                                    onSubmitUrl = viewModel::submitInput,
                                    onToggleShield = {
                                        viewModel.tabController.toggleTrackingProtectionForActiveTab()
                                    },
                                    onReload = { viewModel.tabController.reload() },
                                    onOpenExtensions = { viewModel.navigateTo(AppScreen.EXTENSIONS) },
                                    onOpenTabs = { viewModel.setTabSwitcherVisible(true) },
                                    onOpenMenu = { viewModel.setMenuSheetVisible(true) },
                                    onSwipeTab = { dir -> viewModel.tabController.switchRelativeTab(dir) },
                                    onAddShortcut = viewModel::addShortcut,
                                    onDeleteShortcut = viewModel::deleteShortcut,
                                    onFindQueryChange = { viewModel.tabController.findInPage(it) },
                                    onFindNext = { viewModel.tabController.findInPage(findState.query, backwards = false) },
                                    onFindPrev = { viewModel.tabController.findInPage(findState.query, backwards = true) },
                                    onCloseFind = { viewModel.tabController.clearFindInPage() }
                                )
                            }

                            AppScreen.BOOKMARKS -> {
                                BookmarksScreen(
                                    bookmarks = bookmarks,
                                    onOpenUrl = { url -> viewModel.submitInput(url) },
                                    onDelete = viewModel::removeBookmark,
                                    onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                                )
                            }

                            AppScreen.HISTORY -> {
                                HistoryScreen(
                                    history = history,
                                    onOpenUrl = { url -> viewModel.submitInput(url) },
                                    onDeleteItem = viewModel::deleteHistoryItem,
                                    onClearAll = viewModel::clearHistory,
                                    onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                                )
                            }

                            AppScreen.DOWNLOADS -> {
                                DownloadsScreen(
                                    downloads = downloads,
                                    onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                                )
                            }

                            AppScreen.EXTENSIONS -> {
                                ExtensionsScreen(
                                    extensions = extensions,
                                    isBusy = extensionBusy,
                                    statusMessage = extensionStatus,
                                    onInstallFromUrl = viewModel.extensionManager::installFromUrl,
                                    onToggleEnabled = viewModel.extensionManager::setEnabled,
                                    onUninstall = viewModel.extensionManager::uninstall,
                                    onRefresh = viewModel.extensionManager::refreshExtensions,
                                    onOpenAmo = { viewModel.submitInput("https://addons.mozilla.org/android/") },
                                    onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                                )
                            }

                            AppScreen.SETTINGS -> {
                                SettingsScreen(
                                    settings = settings,
                                    onSelectSearchEngine = viewModel::setSearchEngine,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onToggleDarkenWeb = viewModel::setDarkenWebContent,
                                    onSelectTrackingLevel = viewModel::setTrackingProtectionLevel,
                                    onToggleShortcuts = viewModel::setShowShortcuts,
                                    onToggleSwipeTabs = viewModel::setSwipeAddressBarToSwitchTabs,
                                    onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                                )
                            }
                        }

                        if (showTabSwitcher) {
                            TabSwitcherOverlay(
                                tabs = tabs,
                                activeTabId = activeTabId,
                                extensions = extensions,
                                onSelectTab = viewModel::selectTab,
                                onCloseTab = viewModel.tabController::closeTab,
                                onNewTab = viewModel::createNewTab,
                                onCloseAllPrivate = viewModel.tabController::closeAllPrivateTabs,
                                onToggleDarkMode = viewModel::cycleDarkMode,
                                onToggleShield = {
                                    viewModel.tabController.toggleTrackingProtectionForActiveTab()
                                },
                                onOpenExtensionsScreen = { viewModel.navigateTo(AppScreen.EXTENSIONS) },
                                onDismiss = { viewModel.setTabSwitcherVisible(false) }
                            )
                        }

                        if (showMenuSheet) {
                            BrowserMenuSheet(
                                isBookmarked = isBookmarked,
                                isDesktopMode = activeTab?.isDesktopMode == true,
                                canInteractWithPage = activeTab?.isNewTab == false,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onShare = {
                                    viewModel.shareCurrentPage()?.let { shareIntent ->
                                        startActivity(Intent.createChooser(shareIntent, "Share page"))
                                    }
                                },
                                onFindInPage = { viewModel.tabController.setFindActive(true) },
                                onToggleDesktopMode = viewModel.tabController::toggleDesktopMode,
                                onCycleDarkMode = viewModel::cycleDarkMode,
                                onNewPrivateTab = { viewModel.createNewTab(isPrivate = true) },
                                onOpenBookmarks = { viewModel.navigateTo(AppScreen.BOOKMARKS) },
                                onOpenHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                                onOpenDownloads = { viewModel.navigateTo(AppScreen.DOWNLOADS) },
                                onOpenExtensions = { viewModel.navigateTo(AppScreen.EXTENSIONS) },
                                onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                                onDismiss = { viewModel.setMenuSheetVisible(false) }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleExternalIntent(intent)
    }
}
