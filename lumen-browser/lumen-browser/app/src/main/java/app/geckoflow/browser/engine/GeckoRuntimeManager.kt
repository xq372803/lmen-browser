package app.geckoflow.browser.engine

import android.content.Context
import app.geckoflow.browser.data.settings.ThemeMode
import app.geckoflow.browser.data.settings.TrackingProtectionLevel
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

/**
 * Process-wide singleton managing the GeckoRuntime instance.
 * GeckoView strictly permits only one GeckoRuntime per Android process.
 */
object GeckoRuntimeManager {

    @Volatile
    private var runtime: GeckoRuntime? = null

    fun getOrCreate(context: Context): GeckoRuntime {
        return runtime ?: synchronized(this) {
            runtime ?: createRuntime(context.applicationContext).also { runtime = it }
        }
    }

    private fun createRuntime(appContext: Context): GeckoRuntime {
        val contentBlocking = ContentBlocking.Settings.Builder()
            .antiTracking(ContentBlocking.AntiTracking.DEFAULT)
            .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.DEFAULT)
            .build()

        val settings = GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlocking)
            .javaScriptEnabled(true)
            .extensionsWebAPIEnabled(true)
            .extensionsProcessEnabled(true)
            .preferredColorScheme(GeckoRuntimeSettings.COLOR_SCHEME_SYSTEM)
            .consoleOutput(false)
            .aboutConfigEnabled(false)
            .build()

        return GeckoRuntime.create(appContext, settings)
    }

    fun applyTrackingProtection(level: TrackingProtectionLevel) {
        val current = runtime ?: return
        val cb = current.settings.contentBlocking
        when (level) {
            TrackingProtectionLevel.STRICT -> {
                cb.setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
                cb.setAntiTracking(ContentBlocking.AntiTracking.STRICT)
            }
            TrackingProtectionLevel.STANDARD -> {
                cb.setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.DEFAULT)
                cb.setAntiTracking(ContentBlocking.AntiTracking.DEFAULT)
            }
            TrackingProtectionLevel.OFF -> {
                cb.setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.NONE)
                cb.setAntiTracking(ContentBlocking.AntiTracking.NONE)
            }
        }
    }

    fun applyColorScheme(themeMode: ThemeMode, darkenWebContent: Boolean) {
        val current = runtime ?: return
        val scheme = when {
            darkenWebContent -> GeckoRuntimeSettings.COLOR_SCHEME_DARK
            themeMode == ThemeMode.DARK -> GeckoRuntimeSettings.COLOR_SCHEME_DARK
            themeMode == ThemeMode.LIGHT -> GeckoRuntimeSettings.COLOR_SCHEME_LIGHT
            else -> GeckoRuntimeSettings.COLOR_SCHEME_SYSTEM
        }
        current.settings.setPreferredColorScheme(scheme)
    }
}
