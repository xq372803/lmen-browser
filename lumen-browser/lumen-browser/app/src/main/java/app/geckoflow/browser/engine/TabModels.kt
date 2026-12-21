package app.geckoflow.browser.engine

import org.mozilla.geckoview.GeckoSession
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val session: GeckoSession,
    val isPrivate: Boolean = false,
    val url: String = "",
    val title: String = "New Tab",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val isSecure: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val trackingProtectionEnabled: Boolean = true,
    val blockedTrackersCount: Int = 0,
    val lastAccessedAt: Long = System.currentTimeMillis()
) {
    val isNewTab: Boolean
        get() = url.isBlank() || url == "about:blank"

    val displayDomain: String
        get() {
            if (isNewTab) return ""
            return runCatching {
                val uri = java.net.URI(url)
                uri.host?.removePrefix("www.") ?: url
            }.getOrDefault(url)
        }
}

data class FindInPageState(
    val isActive: Boolean = false,
    val query: String = "",
    val currentIndex: Int = 0,
    val totalMatches: Int = 0
)

data class InstalledExtensionInfo(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val isEnabled: Boolean,
    val iconUrl: String? = null
)

data class DownloadNotice(
    val filename: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis()
)
