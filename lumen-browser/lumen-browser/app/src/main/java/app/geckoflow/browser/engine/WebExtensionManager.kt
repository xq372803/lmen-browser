package app.geckoflow.browser.engine

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

/**
 * Helper around GeckoView's WebExtensionController for installing, listing,
 * enabling/disabling, and uninstalling Firefox WebExtensions from AMO / XPI URLs.
 */
class WebExtensionManager(context: Context) {

    private val controller: WebExtensionController =
        GeckoRuntimeManager.getOrCreate(context).webExtensionController

    private val rawExtensions = mutableMapOf<String, WebExtension>()

    private val _extensions = MutableStateFlow<List<InstalledExtensionInfo>>(emptyList())
    val extensions: StateFlow<List<InstalledExtensionInfo>> = _extensions.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        controller.promptDelegate = object : WebExtensionController.PromptDelegate {
            override fun onInstallPromptRequest(
                extension: WebExtension,
                permissions: Array<out String>,
                origins: Array<out String>,
                dataCollectionPermissions: Array<out String>
            ): GeckoResult<WebExtension.PermissionPromptResponse> {
                return GeckoResult.fromValue(
                    WebExtension.PermissionPromptResponse(true, false, false)
                )
            }
        }
        refreshExtensions()
    }

    fun refreshExtensions() {
        controller.list().accept(
            { list ->
                rawExtensions.clear()
                val mapped = list.orEmpty().map { ext ->
                    rawExtensions[ext.id] = ext
                    ext.toInfo()
                }.sortedBy { it.name.lowercase() }
                _extensions.value = mapped
            },
            { error ->
                _statusMessage.value = "Failed to load extensions: ${error?.localizedMessage ?: "unknown error"}"
            }
        )
    }

    fun installFromUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            _statusMessage.value = "Please enter a valid XPI or addons.mozilla.org URL."
            return
        }
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }

        _isBusy.value = true
        _statusMessage.value = null
        controller.install(normalized).accept(
            { ext ->
                _isBusy.value = false
                if (ext != null) {
                    _statusMessage.value = "Installed ${ext.metaData.name ?: ext.id}"
                }
                refreshExtensions()
            },
            { error ->
                _isBusy.value = false
                _statusMessage.value = "Install failed: ${error?.localizedMessage ?: "Check that the URL points to a signed .xpi package."}"
            }
        )
    }

    fun setEnabled(id: String, enabled: Boolean) {
        val ext = rawExtensions[id] ?: return
        val result = if (enabled) {
            controller.enable(ext, WebExtensionController.EnableSource.USER)
        } else {
            controller.disable(ext, WebExtensionController.EnableSource.USER)
        }
        result.accept(
            {
                _statusMessage.value = if (enabled) "Enabled extension" else "Disabled extension"
                refreshExtensions()
            },
            { error ->
                _statusMessage.value = "Could not update extension: ${error?.localizedMessage ?: "unknown error"}"
            }
        )
    }

    fun uninstall(id: String) {
        val ext = rawExtensions[id] ?: return
        controller.uninstall(ext).accept(
            {
                _statusMessage.value = "Removed extension"
                refreshExtensions()
            },
            { error ->
                _statusMessage.value = "Uninstall failed: ${error?.localizedMessage ?: "unknown error"}"
            }
        )
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun WebExtension.toInfo(): InstalledExtensionInfo {
        val meta = this.metaData
        return InstalledExtensionInfo(
            id = id,
            name = meta.name?.ifBlank { id } ?: id,
            version = meta.version.orEmpty(),
            description = meta.description.orEmpty(),
            isEnabled = meta.enabled
        )
    }
}
