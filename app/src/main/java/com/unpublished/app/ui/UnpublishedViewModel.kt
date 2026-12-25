package com.unpublished.app.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.unpublished.app.data.ApkExporter
import com.unpublished.app.data.ApkFileNaming
import com.unpublished.app.data.AppEntry
import com.unpublished.app.data.AppRepository
import com.unpublished.app.share.InstructionTemplates
import com.unpublished.app.share.LocalNetworkUtils
import com.unpublished.app.share.LocalShareServer
import com.unpublished.app.share.QrCodeGenerator
import com.unpublished.app.share.ShareIntentHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppFilter {
    CUSTOM_ONLY,
    ALL_USER,
    HIDDEN
}

data class WifiShareSession(
    val url: String? = null,
    val qrBitmap: Bitmap? = null,
    val isStarting: Boolean = false,
    val downloadCount: Int = 0,
    val error: String? = null
)

data class UnpublishedUiState(
    val isLoading: Boolean = true,
    val installedApps: List<AppEntry> = emptyList(),
    val pickedApps: List<AppEntry> = emptyList(),
    val pinnedIds: Set<String> = emptySet(),
    val hiddenIds: Set<String> = emptySet(),
    val filter: AppFilter = AppFilter.CUSTOM_ONLY,
    val searchQuery: String = "",
    val selectedApp: AppEntry? = null,
    val customInstructions: String? = null,
    val isExporting: Boolean = false,
    val wifiSession: WifiShareSession = WifiShareSession(),
    val snackbarMessage: String? = null
) {
    val combinedApps: List<AppEntry>
        get() = pickedApps + installedApps

    val customCount: Int
        get() = combinedApps.count { it.installSource.isCustom && it.id !in hiddenIds }

    val allVisibleCount: Int
        get() = combinedApps.count { it.id !in hiddenIds }

    val hiddenCount: Int
        get() = combinedApps.count { it.id in hiddenIds }

    val visibleApps: List<AppEntry>
        get() {
            val base = when (filter) {
                AppFilter.CUSTOM_ONLY -> combinedApps.filter { it.installSource.isCustom && it.id !in hiddenIds }
                AppFilter.ALL_USER -> combinedApps.filter { it.id !in hiddenIds }
                AppFilter.HIDDEN -> combinedApps.filter { it.id in hiddenIds }
            }
            val query = searchQuery.trim().lowercase()
            val searched = if (query.isEmpty()) {
                base
            } else {
                base.filter {
                    it.name.lowercase().contains(query) ||
                        it.packageName.lowercase().contains(query)
                }
            }
            return searched.sortedWith(
                compareByDescending<AppEntry> { it.id in pinnedIds }
                    .thenByDescending { it.lastUpdatedTime }
                    .thenBy { it.name.lowercase() }
            )
        }
}

class UnpublishedViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val exporter = ApkExporter(application)

    private val _uiState = MutableStateFlow(
        UnpublishedUiState(
            pinnedIds = repository.getPinnedIds(),
            hiddenIds = repository.getHiddenIds(),
            customInstructions = repository.getCustomInstructions()
        )
    )
    val uiState: StateFlow<UnpublishedUiState> = _uiState.asStateFlow()

    private var activeServer: LocalShareServer? = null

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val apps = repository.loadInstalledApps()
            _uiState.update { it.copy(isLoading = false, installedApps = apps) }
        }
    }

    fun setFilter(filter: AppFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun togglePinned(app: AppEntry) {
        val updated = repository.togglePinned(app.id)
        _uiState.update { it.copy(pinnedIds = updated) }
    }

    fun toggleHidden(app: AppEntry) {
        val updated = repository.toggleHidden(app.id)
        val msg = if (app.id in updated) "Hidden ${app.name}" else "Restored ${app.name}"
        _uiState.update { it.copy(hiddenIds = updated, snackbarMessage = msg) }
    }

    fun importPickedApk(uri: Uri) {
        viewModelScope.launch {
            val entry = repository.importPickedApk(uri)
            if (entry != null) {
                _uiState.update { state ->
                    val deduped = state.pickedApps.filterNot { it.id == entry.id }
                    state.copy(
                        pickedApps = listOf(entry) + deduped,
                        selectedApp = entry,
                        snackbarMessage = "Added ${entry.name}"
                    )
                }
            } else {
                _uiState.update { it.copy(snackbarMessage = "Could not read that APK file") }
            }
        }
    }

    fun openShareSheet(app: AppEntry) {
        stopWifiShare()
        _uiState.update { it.copy(selectedApp = app, wifiSession = WifiShareSession()) }
    }

    fun openSelfShare() {
        val selfApp = _uiState.value.installedApps.firstOrNull { it.isSelf }
        if (selfApp != null) {
            openShareSheet(selfApp)
        } else {
            _uiState.update { it.copy(snackbarMessage = "Could not locate this app's APK") }
        }
    }

    fun closeShareSheet() {
        stopWifiShare()
        _uiState.update { it.copy(selectedApp = null, wifiSession = WifiShareSession()) }
    }

    fun saveCustomInstructions(template: String?) {
        repository.saveCustomInstructions(template)
        _uiState.update {
            it.copy(
                customInstructions = template?.takeIf { t -> t.isNotBlank() },
                snackbarMessage = if (template.isNullOrBlank()) "Reset to default instructions" else "Saved install instructions"
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun buildInstructionsFor(app: AppEntry): String {
        val fileName = ApkFileNaming.buildFileName(app.name, app.versionName)
        return InstructionTemplates.buildPlainText(
            appName = app.name,
            versionName = app.versionName,
            fileName = fileName,
            customTemplate = _uiState.value.customInstructions
        )
    }

    fun shareFileViaSystemSheet(context: Context, app: AppEntry) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val exported = exporter.exportForSharing(app)
                val instructions = buildInstructionsFor(app)
                ShareIntentHelper.launchApkShare(
                    context = context,
                    app = app,
                    exportedApk = exported,
                    instructions = instructions,
                    autoCopyInstructions = true
                )
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        snackbarMessage = "Instructions also copied to clipboard"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        snackbarMessage = "Export failed: ${e.message ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    fun copyInstructions(context: Context, app: AppEntry) {
        ShareIntentHelper.copyInstructionsToClipboard(context, buildInstructionsFor(app))
        _uiState.update { it.copy(snackbarMessage = "Install instructions copied") }
    }

    fun shareInstructionsOnly(context: Context, app: AppEntry) {
        ShareIntentHelper.launchInstructionsOnlyShare(context, app, buildInstructionsFor(app))
    }

    fun startWifiShare(app: AppEntry) {
        stopWifiShare()
        viewModelScope.launch {
            _uiState.update { it.copy(wifiSession = WifiShareSession(isStarting = true)) }
            try {
                val ip = withContext(Dispatchers.IO) { LocalNetworkUtils.getLocalIpv4Address() }
                if (ip == null) {
                    _uiState.update {
                        it.copy(
                            wifiSession = WifiShareSession(
                                error = "No Wi-Fi or hotspot connection detected. Connect both phones to the same Wi-Fi (or turn on Mobile Hotspot) and tap Retry."
                            )
                        )
                    }
                    return@launch
                }

                val exported = exporter.exportForSharing(app)
                val iconBytes = withContext(Dispatchers.IO) {
                    LocalShareServer.drawableToPngBytes(app.icon)
                }

                val server = LocalShareServer(
                    app = app,
                    apkFile = exported.file,
                    fileName = exported.fileName,
                    customInstructions = _uiState.value.customInstructions,
                    iconPngBytes = iconBytes,
                    onDownloadStarted = {
                        _uiState.update { state ->
                            state.copy(
                                wifiSession = state.wifiSession.copy(
                                    downloadCount = state.wifiSession.downloadCount + 1
                                )
                            )
                        }
                    }
                )

                withContext(Dispatchers.IO) {
                    server.start(fi.iki.elonen.NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                }

                val port = server.listeningPort
                val url = "http://$ip:$port"
                val qrBitmap = withContext(Dispatchers.Default) {
                    QrCodeGenerator.generate(url, 640)
                }

                activeServer = server
                _uiState.update {
                    it.copy(
                        wifiSession = WifiShareSession(
                            url = url,
                            qrBitmap = qrBitmap,
                            isStarting = false,
                            downloadCount = 0
                        )
                    )
                }
            } catch (e: Exception) {
                stopWifiShare()
                _uiState.update {
                    it.copy(
                        wifiSession = WifiShareSession(
                            error = "Could not start local server: ${e.message ?: "Unknown error"}"
                        )
                    )
                }
            }
        }
    }

    fun stopWifiShare() {
        activeServer?.let { server ->
            runCatching { server.stop() }
        }
        activeServer = null
    }

    override fun onCleared() {
        stopWifiShare()
        super.onCleared()
    }
}
