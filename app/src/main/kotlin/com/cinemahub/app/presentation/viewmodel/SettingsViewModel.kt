package com.cinemahub.app.presentation.viewmodel

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import com.cinemahub.app.data.local.dao.WatchHistoryDao
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.data.preferences.PlaybackPositionStore
import com.cinemahub.app.player.DvrRecorder
import com.cinemahub.app.player.DvrRecording
import com.cinemahub.app.torrent.TorrentStreamer
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject

sealed class ServerConnectionStatus {
    data object Idle : ServerConnectionStatus()
    data object Testing : ServerConnectionStatus()
    data class Reachable(val httpCode: Int) : ServerConnectionStatus()
    data class Unreachable(val detail: String) : ServerConnectionStatus()
    data object InvalidUrl : ServerConnectionStatus()
}

data class SettingsStorageStats(
    val cacheBytes: Long = 0L,
    val formattedCacheSize: String = "0 B",
    val watchHistoryCount: Int = 0,
    val resumePositionsCount: Int = 0,
    val dvrRecordings: List<DvrRecording> = emptyList(),
    val dvrTotalBytes: Long = 0L,
    val formattedDvrSize: String = "0 B",
    val isClearingCache: Boolean = false,
    val isClearingHistory: Boolean = false
)

data class SettingsUiState(
    val storageStats: SettingsStorageStats = SettingsStorageStats(),
    val serverConnectionStatus: ServerConnectionStatus = ServerConnectionStatus.Idle,
    val appVersionName: String = "1.0.0",
    val feedbackMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val watchHistoryDao: WatchHistoryDao,
    private val okHttpClient: OkHttpClient
) : ViewModel() {

    private val dvrRecorder = DvrRecorder(context)

    private val _uiState = MutableStateFlow(
        SettingsUiState(appVersionName = resolveAppVersionName())
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = computeStorageStats()
            _uiState.update { current ->
                current.copy(
                    storageStats = stats.copy(
                        isClearingCache = current.storageStats.isClearingCache,
                        isClearingHistory = current.storageStats.isClearingHistory
                    )
                )
            }
        }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun resetServerConnectionStatus() {
        _uiState.update { it.copy(serverConnectionStatus = ServerConnectionStatus.Idle) }
    }

    fun testStreamingServerConnection(rawUrl: String) {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            _uiState.update { it.copy(serverConnectionStatus = ServerConnectionStatus.InvalidUrl) }
            return
        }

        _uiState.update { it.copy(serverConnectionStatus = ServerConnectionStatus.Testing) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val probeClient = okHttpClient.newBuilder()
                        .connectTimeout(3500, TimeUnit.MILLISECONDS)
                        .readTimeout(3500, TimeUnit.MILLISECONDS)
                        .writeTimeout(3500, TimeUnit.MILLISECONDS)
                        .build()
                    val request = Request.Builder()
                        .url(trimmed)
                        .get()
                        .build()
                    probeClient.newCall(request).execute().use { response ->
                        response.code
                    }
                }
            }
            val nextStatus = result.fold(
                onSuccess = { code -> ServerConnectionStatus.Reachable(code) },
                onFailure = { err ->
                    val detail = err.localizedMessage?.take(64)?.ifBlank { null }
                        ?: err::class.java.simpleName
                    ServerConnectionStatus.Unreachable(detail)
                }
            )
            _uiState.update { it.copy(serverConnectionStatus = nextStatus) }
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearImageAndAppCache() {
        if (_uiState.value.storageStats.isClearingCache) return
        _uiState.update {
            it.copy(storageStats = it.storageStats.copy(isClearingCache = true))
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val loader = Coil.imageLoader(context)
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                }
                runCatching { TorrentStreamer.cleanCache(context.cacheDir) }
                deleteDirContents(context.cacheDir)
                context.externalCacheDir?.let { deleteDirContents(it) }
            }
            val updated = computeStorageStats()
            _uiState.update {
                it.copy(
                    storageStats = updated.copy(isClearingCache = false),
                    feedbackMessage = AppStrings.current().settingsCacheClearedToast
                )
            }
        }
    }

    fun clearWatchHistoryAndResume() {
        if (_uiState.value.storageStats.isClearingHistory) return
        _uiState.update {
            it.copy(storageStats = it.storageStats.copy(isClearingHistory = true))
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                watchHistoryDao.clearHistory()
                PlaybackPositionStore.clearAll(context)
            }
            val updated = computeStorageStats()
            _uiState.update {
                it.copy(
                    storageStats = updated.copy(isClearingHistory = false),
                    feedbackMessage = AppStrings.current().settingsHistoryClearedToast
                )
            }
        }
    }

    fun deleteDvrRecording(file: File) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                dvrRecorder.deleteRecording(file)
            }
            val updated = computeStorageStats()
            _uiState.update {
                it.copy(
                    storageStats = updated,
                    feedbackMessage = if (deleted) AppStrings.current().settingsDvrDeletedToast else it.feedbackMessage
                )
            }
        }
    }

    fun clearAllDvrRecordings() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val files = dvrRecorder.listRecordings()
                files.forEach { dvrRecorder.deleteRecording(it.file) }
            }
            val updated = computeStorageStats()
            _uiState.update {
                it.copy(
                    storageStats = updated,
                    feedbackMessage = AppStrings.current().settingsDvrDeletedToast
                )
            }
        }
    }

    fun setFamilyModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            CinemaHubPreferences.setFamilyModeEnabled(context, enabled)
        }
    }

    fun setParentalPin(pin: String) {
        viewModelScope.launch {
            CinemaHubPreferences.setParentalPin(context, pin)
            _uiState.update { it.copy(feedbackMessage = AppStrings.current().pinSavedMessage) }
        }
    }

    fun clearParentalPin() {
        viewModelScope.launch {
            CinemaHubPreferences.clearParentalPin(context)
            _uiState.update { it.copy(feedbackMessage = AppStrings.current().pinRemovedMessage) }
        }
    }

    suspend fun verifyParentalPin(pin: String): Boolean =
        CinemaHubPreferences.verifyParentalPin(context, pin)

    private suspend fun computeStorageStats(): SettingsStorageStats = withContext(Dispatchers.IO) {
        val cacheBytes = calculateDirectorySize(context.cacheDir) +
            (context.externalCacheDir?.let(::calculateDirectorySize) ?: 0L)
        val historyCount = runCatching { watchHistoryDao.getWatchHistory().first().size }.getOrDefault(0)
        val resumeCount = runCatching { PlaybackPositionStore.countSavedPositions(context) }.getOrDefault(0)
        val recordings = runCatching { dvrRecorder.listRecordings() }.getOrDefault(emptyList())
        val dvrBytes = recordings.sumOf { it.sizeBytes }
        SettingsStorageStats(
            cacheBytes = cacheBytes,
            formattedCacheSize = DvrRecorder.formatBytes(cacheBytes),
            watchHistoryCount = historyCount,
            resumePositionsCount = resumeCount,
            dvrRecordings = recordings,
            dvrTotalBytes = dvrBytes,
            formattedDvrSize = DvrRecorder.formatBytes(dvrBytes)
        )
    }

    private fun calculateDirectorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (child.isDirectory) {
                    stack.addLast(child)
                } else {
                    total += child.length()
                }
            }
        }
        return total
    }

    private fun deleteDirContents(dir: File?) {
        if (dir == null || !dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }

    private fun resolveAppVersionName(): String = runCatching {
        val packageManager = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.takeIf(String::isNotBlank) ?: "1.0.0"
    }.getOrDefault("1.0.0")
}
