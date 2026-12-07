package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.domain.model.StremioAddonEntity
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AddonSourceType {
    STANDARD,
    TORRENT
}

@HiltViewModel
class AddonsViewModel @Inject constructor(
    private val addonRepository: StremioAddonRepository
) : ViewModel() {

    val addons: StateFlow<List<StremioAddonEntity>> = addonRepository.observeAllAddons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedSourceType = MutableStateFlow(AddonSourceType.STANDARD)
    val selectedSourceType: StateFlow<AddonSourceType> = _selectedSourceType.asStateFlow()

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _isInstalling = MutableStateFlow(false)
    val isInstalling: StateFlow<Boolean> = _isInstalling.asStateFlow()

    private val _refreshingBaseUrl = MutableStateFlow<String?>(null)
    val refreshingBaseUrl: StateFlow<String?> = _refreshingBaseUrl.asStateFlow()

    private val _removingBaseUrl = MutableStateFlow<String?>(null)
    val removingBaseUrl: StateFlow<String?> = _removingBaseUrl.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            addonRepository.ensureSeeded()
        }
    }

    fun selectSourceType(type: AddonSourceType) {
        _selectedSourceType.value = type
        _errorMessage.value = null
        _statusMessage.value = null
    }

    fun updateUrlInput(value: String) {
        _urlInput.value = value
        _errorMessage.value = null
        _statusMessage.value = null
    }

    fun installAddon(
        rawUrl: String = _urlInput.value,
        forceTorrentSource: Boolean = _selectedSourceType.value == AddonSourceType.TORRENT
    ) {
        val strings = AppStrings.current()
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            _errorMessage.value = strings.addonsUrlRequiredError
            return
        }
        viewModelScope.launch {
            _isInstalling.value = true
            _errorMessage.value = null
            _statusMessage.value = null
            val result = addonRepository.installAddon(trimmed, asTorrentSource = forceTorrentSource)
            result.onSuccess { installed ->
                _urlInput.value = ""
                val channelCount = addonRepository.liveCatalogState.value.channels
                    .count { it.addonBaseUrl == installed.baseUrl }
                _statusMessage.value = if (strings.isRtl) {
                    if (channelCount > 0) {
                        "تم تثبيت ${installed.name} (v${installed.version}) وجلب $channelCount قناة مباشرة"
                    } else {
                        "تم تثبيت ${installed.name} (v${installed.version}) بنجاح"
                    }
                } else {
                    if (channelCount > 0) {
                        "Installed ${installed.name} (v${installed.version}) with $channelCount live channels"
                    } else {
                        "Installed ${installed.name} (v${installed.version}) successfully"
                    }
                }
            }.onFailure { error ->
                _errorMessage.value = error.message ?: strings.addonsManifestError
            }
            _isInstalling.value = false
        }
    }

    fun toggleAddon(baseUrl: String, enabled: Boolean) {
        viewModelScope.launch {
            addonRepository.setAddonEnabled(baseUrl, enabled)
        }
    }

    fun removeAddon(baseUrl: String) {
        if (_removingBaseUrl.value == baseUrl) return
        viewModelScope.launch {
            _removingBaseUrl.value = baseUrl
            _errorMessage.value = null
            try {
                addonRepository.removeAddon(baseUrl)
                _statusMessage.value = AppStrings.current().addonsRemovedStatus
            } finally {
                _removingBaseUrl.value = null
            }
        }
    }

    fun refreshAddon(baseUrl: String) {
        val strings = AppStrings.current()
        viewModelScope.launch {
            _refreshingBaseUrl.value = baseUrl
            _errorMessage.value = null
            addonRepository.refreshAddon(baseUrl)
                .onSuccess { updated ->
                    val channelCount = addonRepository.liveCatalogState.value.channels
                        .count { it.addonBaseUrl == updated.baseUrl }
                    _statusMessage.value = if (strings.isRtl) {
                        if (channelCount > 0) {
                            "تم تحديث ${updated.name} ($channelCount قناة مباشرة)"
                        } else {
                            "تم تحديث ${updated.name}"
                        }
                    } else {
                        if (channelCount > 0) {
                            "Updated ${updated.name} ($channelCount live channels)"
                        } else {
                            "Updated ${updated.name}"
                        }
                    }
                }
                .onFailure { error ->
                    _errorMessage.value = error.message ?: strings.addonsRefreshFailedError
                }
            _refreshingBaseUrl.value = null
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _statusMessage.value = null
    }
}
