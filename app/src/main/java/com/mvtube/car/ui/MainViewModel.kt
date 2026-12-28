package com.mvtube.car.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mvtube.car.MVtubeApp
import com.mvtube.car.data.local.FavoriteChannelEntity
import com.mvtube.car.data.local.FavoriteEntity
import com.mvtube.car.data.model.CarCategory
import com.mvtube.car.data.model.ChannelDetails
import com.mvtube.car.data.model.ChannelSummary
import com.mvtube.car.data.model.VideoItem
import com.mvtube.car.updater.AppUpdater
import com.mvtube.car.updater.UpdateInfo
import com.mvtube.car.voice.VietnameseVoiceParser
import com.mvtube.car.voice.VoiceCommand
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CarTab {
    HOME, SEARCH, FAVORITES, HISTORY, PLAYER, CHANNEL
}

enum class FavoritesSubTab {
    VIDEOS, CHANNELS
}

data class UpdateUiState(
    val availableUpdate: UpdateInfo? = null,
    val isChecking: Boolean = false,
    val manualMessage: String? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Int = 0,
    val downloadedApk: File? = null,
    val error: String? = null,
    val needsInstallPermissionHint: Boolean = false
)

data class MainUiState(
    val activeTab: CarTab = CarTab.HOME,
    val favoritesSubTab: FavoritesSubTab = FavoritesSubTab.VIDEOS,
    val selectedCategory: CarCategory = CarCategory.FOR_YOU,
    val homeVideos: List<VideoItem> = emptyList(),
    val isLoadingHome: Boolean = false,
    val homeError: String? = null,
    val searchQuery: String = "",
    val searchResults: List<VideoItem> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val currentChannel: ChannelDetails? = null,
    val isLoadingChannel: Boolean = false,
    val isLoadingMoreChannel: Boolean = false,
    val channelError: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MVtubeApp
    private val repository = app.repository
    private val dao = app.database.dao()
    val playerController = app.playerController

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    val historyVideos: StateFlow<List<VideoItem>> = dao.observeHistory()
        .map { list -> list.map { it.toVideoItem() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteVideos: StateFlow<List<VideoItem>> = dao.observeFavorites()
        .map { list -> list.map { it.toVideoItem() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = favoriteVideos
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val favoriteChannels: StateFlow<List<ChannelSummary>> = dao.observeFavoriteChannels()
        .map { list -> list.map { it.toChannelSummary() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteChannelUrls: StateFlow<Set<String>> = favoriteChannels
        .map { list -> list.map { it.url }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private var lastUpdateCheckMillis: Long = 0L
    private var homeLoadJob: Job? = null
    private var searchJob: Job? = null
    private var channelJob: Job? = null
    private var channelLoadMoreJob: Job? = null
    private var previousTabBeforeChannel: CarTab = CarTab.HOME

    init {
        playerController.ensureServiceConnected()
        loadCategory(CarCategory.FOR_YOU)
        checkAppUpdate(manual = false)
    }

    fun checkAppUpdateIfStale() {
        val now = System.currentTimeMillis()
        if (now - lastUpdateCheckMillis >= 30 * 60 * 1000L) {
            checkAppUpdate(manual = false)
        }
    }

    fun checkAppUpdate(manual: Boolean = false) {
        if (_updateState.value.isChecking || _updateState.value.isDownloading) return
        lastUpdateCheckMillis = System.currentTimeMillis()
        if (manual) {
            _updateState.update { it.copy(isChecking = true, manualMessage = null, error = null) }
        }
        viewModelScope.launch {
            AppUpdater.checkForUpdate()
                .onSuccess { info ->
                    if (info != null) {
                        _updateState.update {
                            it.copy(
                                isChecking = false,
                                availableUpdate = info,
                                manualMessage = null,
                                error = null
                            )
                        }
                    } else {
                        _updateState.update {
                            it.copy(
                                isChecking = false,
                                manualMessage = if (manual) "Bạn đang dùng bản mới nhất (v${com.mvtube.car.BuildConfig.VERSION_NAME})" else null
                            )
                        }
                    }
                }
                .onFailure {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            manualMessage = if (manual) "Không kiểm tra được cập nhật. Vui lòng kiểm tra kết nối mạng." else null
                        )
                    }
                }
        }
    }

    fun startUpdateDownload() {
        val info = _updateState.value.availableUpdate ?: return
        val existingApk = _updateState.value.downloadedApk
        if (existingApk != null && existingApk.exists()) {
            val launched = AppUpdater.installApk(app, existingApk)
            _updateState.update { it.copy(needsInstallPermissionHint = !launched) }
            return
        }

        _updateState.update {
            it.copy(isDownloading = true, downloadProgress = 0, error = null, needsInstallPermissionHint = false)
        }
        viewModelScope.launch {
            AppUpdater.downloadApk(app, info.downloadUrl) { progress ->
                _updateState.update { it.copy(downloadProgress = progress) }
            }.onSuccess { apkFile ->
                val launched = AppUpdater.installApk(app, apkFile)
                _updateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadedApk = apkFile,
                        needsInstallPermissionHint = !launched
                    )
                }
            }.onFailure { err ->
                _updateState.update {
                    it.copy(
                        isDownloading = false,
                        error = err.localizedMessage ?: "Lỗi tải bản cập nhật"
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateUiState()
    }

    fun selectTab(tab: CarTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectFavoritesSubTab(subTab: FavoritesSubTab) {
        _uiState.update { it.copy(favoritesSubTab = subTab) }
    }

    fun openChannel(channelUrl: String, fallbackName: String = "Kênh YouTube") {
        if (channelUrl.isBlank()) return
        val currentTab = _uiState.value.activeTab
        if (currentTab != CarTab.CHANNEL) {
            previousTabBeforeChannel = currentTab
        }

        channelJob?.cancel()
        channelLoadMoreJob?.cancel()
        val placeholder = ChannelDetails(
            summary = ChannelSummary(url = channelUrl, name = fallbackName),
            videos = emptyList()
        )
        _uiState.update {
            it.copy(
                activeTab = CarTab.CHANNEL,
                currentChannel = if (it.currentChannel?.summary?.url == channelUrl) it.currentChannel else placeholder,
                isLoadingChannel = true,
                isLoadingMoreChannel = false,
                channelError = null
            )
        }

        channelJob = viewModelScope.launch {
            repository.getChannelDetails(channelUrl)
                .onSuccess { details ->
                    _uiState.update {
                        it.copy(
                            currentChannel = details,
                            isLoadingChannel = false,
                            channelError = if (details.videos.isEmpty()) "Kênh này chưa có video nào" else null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingChannel = false,
                            channelError = "Không tải được kênh: ${err.localizedMessage ?: "Kiểm tra mạng"}"
                        )
                    }
                }
        }
    }

    fun loadMoreChannelVideos() {
        val current = _uiState.value.currentChannel ?: return
        val tabHandler = current.videosTabHandler ?: return
        val nextPage = current.nextPage ?: return
        if (_uiState.value.isLoadingMoreChannel) return

        _uiState.update { it.copy(isLoadingMoreChannel = true) }
        channelLoadMoreJob?.cancel()
        channelLoadMoreJob = viewModelScope.launch {
            repository.loadMoreChannelVideos(current.summary, tabHandler, nextPage)
                .onSuccess { (moreVideos, newNextPage) ->
                    val existingIds = current.videos.map { it.id }.toHashSet()
                    val uniqueNew = moreVideos.filter { it.id !in existingIds }
                    _uiState.update { state ->
                        val updated = state.currentChannel?.copy(
                            videos = state.currentChannel.videos + uniqueNew,
                            nextPage = newNextPage
                        )
                        state.copy(
                            currentChannel = updated,
                            isLoadingMoreChannel = false
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingMoreChannel = false) }
                }
        }
    }

    fun closeChannel() {
        val target = if (previousTabBeforeChannel == CarTab.PLAYER &&
            playerController.uiState.value.currentVideo == null
        ) {
            CarTab.HOME
        } else {
            previousTabBeforeChannel
        }
        _uiState.update { it.copy(activeTab = target) }
    }

    fun toggleFavoriteChannel(summary: ChannelSummary) {
        if (summary.url.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.isFavoriteChannel(summary.url)) {
                dao.removeFavoriteChannel(summary.url)
            } else {
                dao.addFavoriteChannel(
                    FavoriteChannelEntity(
                        channelUrl = summary.url,
                        name = summary.name,
                        avatarUrl = summary.avatarUrl,
                        subscriberCount = summary.subscriberCount,
                        savedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun selectCategory(category: CarCategory) {
        if (_uiState.value.selectedCategory == category && _uiState.value.homeVideos.isNotEmpty()) {
            return
        }
        loadCategory(category)
    }

    fun refreshHome() {
        loadCategory(_uiState.value.selectedCategory)
    }

    private fun loadCategory(category: CarCategory) {
        homeLoadJob?.cancel()
        _uiState.update {
            it.copy(
                selectedCategory = category,
                isLoadingHome = true,
                homeError = null
            )
        }
        homeLoadJob = viewModelScope.launch {
            val seeds = if (category == CarCategory.FOR_YOU) {
                buildPersonalizationSeeds()
            } else {
                emptyList()
            }
            repository.getCategoryVideos(category, personalizationSeeds = seeds)
                .onSuccess { videos ->
                    _uiState.update {
                        it.copy(
                            homeVideos = videos,
                            isLoadingHome = false,
                            homeError = if (videos.isEmpty()) "Không có video nào" else null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingHome = false,
                            homeError = "Lỗi tải danh sách: ${err.localizedMessage ?: "Kiểm tra mạng"}"
                        )
                    }
                }
        }
    }

    private suspend fun buildPersonalizationSeeds(): List<String> = withContext(Dispatchers.IO) {
        val seeds = linkedSetOf<String>()
        runCatching {
            dao.getFavoriteChannelsList(limit = 5).forEach { ch ->
                if (ch.name.isNotBlank() && !ch.name.equals("YouTube", ignoreCase = true)) {
                    seeds.add(ch.name)
                }
            }
            dao.getRecentHistory(limit = 8).forEach { h ->
                val uploader = h.uploaderName.trim()
                if (uploader.isNotBlank() && !uploader.equals("YouTube", ignoreCase = true)) {
                    seeds.add(uploader)
                } else if (h.title.isNotBlank()) {
                    seeds.add(h.title.split(" ").take(4).joinToString(" "))
                }
            }
        }
        seeds.take(2)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun search(query: String, autoPlayFirst: Boolean = false) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return

        searchJob?.cancel()
        _uiState.update {
            it.copy(
                activeTab = if (autoPlayFirst) it.activeTab else CarTab.SEARCH,
                searchQuery = trimmed,
                isSearching = true,
                searchError = null
            )
        }

        searchJob = viewModelScope.launch {
            repository.searchVideos(trimmed)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            searchResults = results,
                            isSearching = false,
                            searchError = if (results.isEmpty()) "Không tìm thấy kết quả" else null
                        )
                    }
                    if (autoPlayFirst && results.isNotEmpty()) {
                        playVideo(results.first())
                    } else if (autoPlayFirst) {
                        _uiState.update {
                            it.copy(activeTab = CarTab.SEARCH)
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            activeTab = if (autoPlayFirst) CarTab.SEARCH else it.activeTab,
                            isSearching = false,
                            searchError = "Lỗi tìm kiếm: ${err.localizedMessage ?: "Kiểm tra mạng"}"
                        )
                    }
                }
        }
    }

    fun playVideo(video: VideoItem) {
        _uiState.update { it.copy(activeTab = CarTab.PLAYER) }
        playerController.playVideo(video)
    }

    fun playUrl(url: String) {
        _uiState.update { it.copy(activeTab = CarTab.PLAYER) }
        playerController.playByUrl(url)
    }

    fun toggleFavorite(video: VideoItem) {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.isFavorite(video.id)) {
                dao.removeFavorite(video.id)
            } else {
                dao.addFavorite(
                    FavoriteEntity(
                        videoId = video.id,
                        url = video.url,
                        title = video.title,
                        uploaderName = video.uploaderName,
                        thumbnailUrl = video.thumbnailUrl,
                        durationSeconds = video.durationSeconds,
                        savedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearHistory()
        }
    }

    fun handleVoiceText(rawText: String, onHideToBackground: () -> Unit) {
        when (val cmd = VietnameseVoiceParser.parse(rawText)) {
            is VoiceCommand.Play -> search(cmd.query, autoPlayFirst = true)
            is VoiceCommand.Search -> search(cmd.query, autoPlayFirst = false)
            VoiceCommand.Next -> playerController.playNext()
            VoiceCommand.Previous -> playerController.playPrevious()
            VoiceCommand.Pause -> playerController.pause()
            VoiceCommand.Resume -> playerController.resume()
            VoiceCommand.HideToBackground -> onHideToBackground()
            is VoiceCommand.SetAudioOnly -> playerController.toggleAudioOnlyMode(cmd.enabled)
            VoiceCommand.OpenAppOnly -> Unit
        }
    }
}
