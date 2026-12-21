package app.geckoflow.browser.engine

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebResponse

/**
 * Manages the pool of GeckoSession tabs (normal & private browsing),
 * delegates for navigation/progress/content-blocking/downloads, and find-in-page.
 */
class BrowserTabController(
    private val context: Context,
    private val onHistoryRecorded: (title: String, url: String) -> Unit
) {

    private val runtime = GeckoRuntimeManager.getOrCreate(context)

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _findState = MutableStateFlow(FindInPageState())
    val findState: StateFlow<FindInPageState> = _findState.asStateFlow()

    private val _recentDownloads = MutableStateFlow<List<DownloadNotice>>(emptyList())
    val recentDownloads: StateFlow<List<DownloadNotice>> = _recentDownloads.asStateFlow()

    val activeTab: BrowserTab?
        get() = _tabs.value.firstOrNull { it.id == _activeTabId.value }

    init {
        createTab(url = "", isPrivate = false, select = true)
    }

    fun createTab(url: String = "", isPrivate: Boolean = false, select: Boolean = true): BrowserTab {
        val sessionSettings = GeckoSessionSettings.Builder()
            .usePrivateMode(isPrivate)
            .useTrackingProtection(true)
            .userAgentMode(GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
            .build()

        val session = GeckoSession(sessionSettings)
        val tab = BrowserTab(
            session = session,
            isPrivate = isPrivate,
            url = url,
            title = if (url.isBlank()) "New Tab" else url,
            trackingProtectionEnabled = true
        )

        attachDelegates(tab.id, session, isPrivate)
        session.open(runtime)

        if (url.isNotBlank()) {
            session.loadUri(url)
        }

        _tabs.update { it + tab }
        if (select) {
            _activeTabId.value = tab.id
            clearFindInPage()
        }
        return tab
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.none { it.id == tabId }) return
        _activeTabId.value = tabId
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) it.copy(lastAccessedAt = System.currentTimeMillis()) else it
            }
        }
        clearFindInPage()
    }

    fun switchRelativeTab(direction: Int) {
        val current = activeTab ?: return
        val samePool = _tabs.value.filter { it.isPrivate == current.isPrivate }
        if (samePool.size < 2) return
        val idx = samePool.indexOfFirst { it.id == current.id }
        if (idx == -1) return
        val targetIdx = (idx + direction + samePool.size) % samePool.size
        selectTab(samePool[targetIdx].id)
    }

    fun closeTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        runCatching { target.session.close() }

        val remaining = _tabs.value.filterNot { it.id == tabId }
        _tabs.value = remaining

        if (_activeTabId.value == tabId) {
            val next = remaining.lastOrNull { it.isPrivate == target.isPrivate } ?: remaining.lastOrNull()
            if (next != null) {
                _activeTabId.value = next.id
            } else {
                createTab(url = "", isPrivate = false, select = true)
            }
        }
    }

    fun closeAllPrivateTabs() {
        val privateTabs = _tabs.value.filter { it.isPrivate }
        privateTabs.forEach { runCatching { it.session.close() } }
        val normalTabs = _tabs.value.filterNot { it.isPrivate }
        _tabs.value = normalTabs
        if (_activeTabId.value != null && normalTabs.none { it.id == _activeTabId.value }) {
            val next = normalTabs.lastOrNull()
            if (next != null) {
                _activeTabId.value = next.id
            } else {
                createTab(url = "", isPrivate = false, select = true)
            }
        }
    }

    fun loadUrl(url: String) {
        val tab = activeTab ?: createTab(url = "", isPrivate = false, select = true)
        updateTab(tab.id) {
            it.copy(url = url, isLoading = true, progress = 5, blockedTrackersCount = 0)
        }
        tab.session.loadUri(url)
    }

    fun goHome() {
        val tab = activeTab ?: return
        tab.session.loadUri("about:blank")
        updateTab(tab.id) {
            it.copy(url = "", title = "New Tab", isLoading = false, progress = 0, blockedTrackersCount = 0)
        }
    }

    fun goBack(): Boolean {
        val tab = activeTab ?: return false
        return if (tab.canGoBack) {
            tab.session.goBack()
            true
        } else {
            false
        }
    }

    fun goForward() {
        activeTab?.takeIf { it.canGoForward }?.session?.goForward()
    }

    fun reload() {
        val tab = activeTab ?: return
        if (tab.isLoading) tab.session.stop() else tab.session.reload()
    }

    fun toggleDesktopMode() {
        val tab = activeTab ?: return
        val next = !tab.isDesktopMode
        tab.session.settings.userAgentMode = if (next) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        updateTab(tab.id) { it.copy(isDesktopMode = next) }
        if (!tab.isNewTab) {
            tab.session.reload()
        }
    }

    fun toggleTrackingProtectionForActiveTab() {
        val tab = activeTab ?: return
        val next = !tab.trackingProtectionEnabled
        tab.session.settings.useTrackingProtection = next
        updateTab(tab.id) { it.copy(trackingProtectionEnabled = next) }
        if (!tab.isNewTab) {
            tab.session.reload()
        }
    }

    fun setFindActive(active: Boolean) {
        if (!active) {
            clearFindInPage()
        } else {
            _findState.update { it.copy(isActive = true) }
        }
    }

    fun findInPage(query: String, backwards: Boolean = false) {
        val tab = activeTab ?: return
        _findState.update { it.copy(isActive = true, query = query) }
        if (query.isBlank()) {
            tab.session.finder.clear()
            _findState.update { it.copy(currentIndex = 0, totalMatches = 0) }
            return
        }
        val flags = if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0
        tab.session.finder.find(query, flags).accept(
            { result ->
                if (result != null) {
                    _findState.update {
                        it.copy(
                            currentIndex = result.current,
                            totalMatches = result.total
                        )
                    }
                }
            },
            { /* Ignore transient find errors */ }
        )
    }

    fun clearFindInPage() {
        activeTab?.session?.finder?.clear()
        _findState.value = FindInPageState()
    }

    fun releaseAll() {
        _tabs.value.forEach { runCatching { it.session.close() } }
    }

    private fun attachDelegates(tabId: String, session: GeckoSession, isPrivate: Boolean) {
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                val displayUrl = if (url == "about:blank") "" else url
                updateTab(tabId) {
                    it.copy(
                        url = displayUrl,
                        isLoading = displayUrl.isNotEmpty(),
                        progress = if (displayUrl.isNotEmpty()) 10 else 0,
                        blockedTrackersCount = 0
                    )
                }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                updateTab(tabId) {
                    it.copy(isLoading = false, progress = if (success) 100 else 0)
                }
                if (success && !isPrivate) {
                    val tab = _tabs.value.firstOrNull { it.id == tabId }
                    if (tab != null && !tab.isNewTab) {
                        onHistoryRecorded(tab.title, tab.url)
                    }
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                updateTab(tabId) { it.copy(progress = progress) }
            }

            override fun onSecurityChange(
                session: GeckoSession,
                securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
            ) {
                updateTab(tabId) { it.copy(isSecure = securityInfo.isSecure) }
            }
        }

        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val normalized = if (url.isNullOrBlank() || url == "about:blank") "" else url
                updateTab(tabId) {
                    it.copy(
                        url = normalized,
                        title = if (normalized.isEmpty()) "New Tab" else it.title
                    )
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                updateTab(tabId) { it.copy(canGoBack = canGoBack) }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                updateTab(tabId) { it.copy(canGoForward = canGoForward) }
            }

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny> {
                return GeckoResult.fromValue(AllowOrDeny.ALLOW)
            }

            override fun onNewSession(
                session: GeckoSession,
                uri: String
            ): GeckoResult<GeckoSession> {
                val newTab = createTab(url = uri, isPrivate = isPrivate, select = true)
                return GeckoResult.fromValue(newTab.session)
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                val clean = title?.takeIf { it.isNotBlank() } ?: return
                updateTab(tabId) { it.copy(title = clean) }
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                enqueueDownload(response)
            }
        }

        session.contentBlockingDelegate = object : ContentBlocking.Delegate {
            override fun onContentBlocked(
                session: GeckoSession,
                event: ContentBlocking.BlockEvent
            ) {
                updateTab(tabId) { it.copy(blockedTrackersCount = it.blockedTrackersCount + 1) }
            }
        }
    }

    private fun enqueueDownload(response: WebResponse) {
        val url = response.uri
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val contentDisposition = response.headers["content-disposition"]
        val contentType = response.headers["content-type"]
        val filename = URLUtil.guessFileName(url, contentDisposition, contentType)

        runCatching {
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(filename)
                setDescription("Downloading with Lumen Browser")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            _recentDownloads.update { listOf(DownloadNotice(filename, url)) + it.take(19) }
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) transform(it) else it }
        }
    }
}
