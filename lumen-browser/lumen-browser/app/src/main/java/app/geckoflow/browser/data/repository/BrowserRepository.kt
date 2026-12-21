package app.geckoflow.browser.data.repository

import app.geckoflow.browser.data.db.AppDatabase
import app.geckoflow.browser.data.db.BookmarkEntity
import app.geckoflow.browser.data.db.HistoryEntity
import app.geckoflow.browser.data.db.ShortcutEntity
import kotlinx.coroutines.flow.Flow

class BrowserRepository(private val db: AppDatabase) {

    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeRecent()
    val shortcuts: Flow<List<ShortcutEntity>> = db.shortcutDao().observeAll()

    fun observeIsBookmarked(url: String): Flow<Boolean> =
        db.bookmarkDao().observeIsBookmarked(url)

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        if (url.isBlank() || url == "about:blank") return false
        val existing = db.bookmarkDao().findByUrl(url)
        return if (existing != null) {
            db.bookmarkDao().delete(existing)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    title = title.ifBlank { url },
                    url = url
                )
            )
            true
        }
    }

    suspend fun removeBookmark(bookmark: BookmarkEntity) {
        db.bookmarkDao().delete(bookmark)
    }

    suspend fun recordHistory(title: String, url: String) {
        if (url.isBlank() || url == "about:blank" || url.startsWith("moz-extension://")) return
        db.historyDao().insert(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url
            )
        )
    }

    suspend fun deleteHistoryItem(item: HistoryEntity) {
        db.historyDao().delete(item)
    }

    suspend fun clearHistory() {
        db.historyDao().clearAll()
    }

    suspend fun ensureDefaultShortcuts() {
        if (db.shortcutDao().count() == 0) {
            db.shortcutDao().insertAll(defaultShortcuts())
        }
    }

    suspend fun addShortcut(title: String, url: String) {
        val palette = listOf(
            0xFF4A6680L,
            0xFF5D766EL,
            0xFF7D6B63L,
            0xFF606980L,
            0xFF57737AL,
            0xFF776C7AL
        )
        val normalizedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val color = palette[db.shortcutDao().count() % palette.size]
        db.shortcutDao().insert(
            ShortcutEntity(
                title = title.ifBlank { normalizedUrl },
                url = normalizedUrl,
                colorHex = color,
                sortOrder = db.shortcutDao().count()
            )
        )
    }

    suspend fun deleteShortcut(shortcut: ShortcutEntity) {
        db.shortcutDao().delete(shortcut)
    }

    private fun defaultShortcuts(): List<ShortcutEntity> = listOf(
        ShortcutEntity(title = "Google", url = "https://www.google.com", colorHex = 0xFF4A6680L, sortOrder = 0),
        ShortcutEntity(title = "GitHub", url = "https://github.com", colorHex = 0xFF3E4C59L, sortOrder = 1),
        ShortcutEntity(title = "Wikipedia", url = "https://en.wikipedia.org", colorHex = 0xFF5B6B76L, sortOrder = 2),
        ShortcutEntity(title = "Reddit", url = "https://www.reddit.com", colorHex = 0xFF8C5B4AL, sortOrder = 3),
        ShortcutEntity(title = "YouTube", url = "https://m.youtube.com", colorHex = 0xFF8F4E4EL, sortOrder = 4),
        ShortcutEntity(title = "MDN", url = "https://developer.mozilla.org", colorHex = 0xFF4A687AL, sortOrder = 5),
        ShortcutEntity(title = "Hacker News", url = "https://news.ycombinator.com", colorHex = 0xFF9C6B43L, sortOrder = 6),
        ShortcutEntity(title = "Firefox AMO", url = "https://addons.mozilla.org/android/", colorHex = 0xFF5A6C8AL, sortOrder = 7)
    )
}
