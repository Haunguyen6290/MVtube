package com.mvtube.car.ui

import android.view.LayoutInflater
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.mvtube.car.BuildConfig
import com.mvtube.car.R
import com.mvtube.car.data.model.CarCategory
import com.mvtube.car.data.model.ChannelDetails
import com.mvtube.car.data.model.ChannelSummary
import com.mvtube.car.data.model.QualityOption
import com.mvtube.car.data.model.VideoItem
import com.mvtube.car.player.PlayerUiState
import com.mvtube.car.telemetry.BoxTelemetryReporter
import com.mvtube.car.ui.theme.CarAccentGreen
import com.mvtube.car.ui.theme.CarAccentRed
import com.mvtube.car.ui.theme.CarBg
import com.mvtube.car.ui.theme.CarSurface
import com.mvtube.car.ui.theme.CarSurfaceVariant
import com.mvtube.car.ui.theme.CarTextPrimary
import com.mvtube.car.ui.theme.CarTextSecondary
import com.mvtube.car.ui.theme.LocalCarDimens
import com.mvtube.car.ui.theme.computeCarDimens
import com.mvtube.car.voice.VoiceUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

@Composable
fun CarAppScreen(
    viewModel: MainViewModel,
    voiceState: VoiceUiState,
    isInPipMode: Boolean,
    isFullscreen: Boolean,
    onSetFullscreen: (Boolean) -> Unit,
    onVoiceClick: () -> Unit,
    onCancelVoice: () -> Unit,
    onHideToBackground: () -> Unit,
    onEnterPip: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerController.uiState.collectAsStateWithLifecycle()
    val exoPlayer by viewModel.playerController.exoPlayerFlow.collectAsStateWithLifecycle()
    val surfaceAttachTick by viewModel.playerController.surfaceAttachTick.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteVideos.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val favoriteChannelUrls by viewModel.favoriteChannelUrls.collectAsStateWithLifecycle()
    val history by viewModel.historyVideos.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val isBoxSuspended by BoxTelemetryReporter.isSuspended.collectAsStateWithLifecycle()
    val isCheckingAccess by BoxTelemetryReporter.isCheckingAccess.collectAsStateWithLifecycle()
    val accessCheckError by BoxTelemetryReporter.accessCheckError.collectAsStateWithLifecycle()

    if (isBoxSuspended) {
        val context = androidx.compose.ui.platform.LocalContext.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CarBg)
                .safeDrawingPadding()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CarAccentRed.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = CarAccentRed,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Text(
                    text = "Không có quyền sử dụng",
                    color = CarTextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Android Box này không có quyền sử dụng phần mềm MVtube.",
                    color = CarTextSecondary,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                if (!accessCheckError.isNullOrBlank()) {
                    Text(
                        text = accessCheckError!!,
                        color = Color(0xFFFF8080),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    enabled = !isCheckingAccess,
                    onClick = { BoxTelemetryReporter.reportAsync(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isCheckingAccess) "Đang kiểm tra..." else "Kiểm tra lại",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    if (isInPipMode) {
        PipVideoView(exoPlayer = exoPlayer, playerState = playerState)
        return
    }

    val hasVoiceOverlay = voiceState.isListening || !voiceState.statusMessage.isNullOrBlank()
    val showFullscreen = isFullscreen &&
        uiState.activeTab == CarTab.PLAYER &&
        playerState.currentVideo != null

    val onRetryCurrentStream: () -> Unit = {
        playerState.currentVideo?.let { video ->
            viewModel.playerController.playVideo(video, addToBackStack = false)
        }
    }

    BackHandler(enabled = hasVoiceOverlay) {
        onCancelVoice()
    }
    BackHandler(enabled = !hasVoiceOverlay && showFullscreen) {
        onSetFullscreen(false)
    }
    BackHandler(enabled = !hasVoiceOverlay && !showFullscreen && uiState.activeTab == CarTab.CHANNEL) {
        viewModel.closeChannel()
    }
    BackHandler(enabled = !hasVoiceOverlay && !showFullscreen && uiState.activeTab != CarTab.HOME && uiState.activeTab != CarTab.CHANNEL) {
        viewModel.selectTab(CarTab.HOME)
    }

    if (showFullscreen) {
        FullscreenPlayerView(
            playerState = playerState,
            positionMsFlow = viewModel.playerController.positionMsFlow,
            exoPlayer = exoPlayer,
            surfaceAttachTick = surfaceAttachTick,
            onExitFullscreen = { onSetFullscreen(false) },
            onTogglePlayPause = viewModel.playerController::togglePlayPause,
            onSeekTo = viewModel.playerController::seekTo,
            onSeekRelative = viewModel.playerController::seekRelative,
            onNext = viewModel.playerController::playNext,
            onPrevious = viewModel.playerController::playPrevious,
            onRetryStream = onRetryCurrentStream
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CarBg)
            .safeDrawingPadding()
    ) {
        val rootMaxWidth = maxWidth
        val carDimens = remember(maxWidth, maxHeight) {
            computeCarDimens(maxWidth, maxHeight)
        }
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        CompositionLocalProvider(LocalCarDimens provides carDimens) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Car Navigation Rail
            CarNavigationRail(
                activeTab = uiState.activeTab,
                hasActivePlayback = playerState.currentVideo != null,
                isListening = voiceState.isListening,
                isCheckingUpdate = updateState.isChecking,
                onSelectTab = { tab ->
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    if (isFullscreen) onSetFullscreen(false)
                    viewModel.selectTab(tab)
                },
                onVoiceClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onVoiceClick()
                },
                onHideToBackground = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onHideToBackground()
                },
                onCheckUpdate = { viewModel.checkAppUpdate(manual = true) }
            )

            // Main Content + Persistent Mini Player
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val showCornerMiniPlayer = uiState.activeTab != CarTab.PLAYER &&
                    playerState.currentVideo != null &&
                    rootMaxWidth >= 620.dp
                val bottomOverlayPadding = if (showCornerMiniPlayer) 220.dp else 16.dp

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (uiState.activeTab) {
                        CarTab.HOME -> HomeContent(
                            uiState = uiState,
                            bottomPadding = bottomOverlayPadding,
                            onSelectCategory = viewModel::selectCategory,
                            onRefresh = viewModel::refreshHome,
                            onVideoClick = viewModel::playVideo
                        )

                        CarTab.SEARCH -> SearchContent(
                            uiState = uiState,
                            bottomPadding = bottomOverlayPadding,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSearch = { viewModel.search(it, autoPlayFirst = false) },
                            onVoiceClick = onVoiceClick,
                            onVideoClick = viewModel::playVideo
                        )

                        CarTab.FAVORITES -> FavoritesContent(
                            selectedSubTab = uiState.favoritesSubTab,
                            favoriteVideos = favorites,
                            favoriteChannels = favoriteChannels,
                            bottomPadding = bottomOverlayPadding,
                            onSelectSubTab = viewModel::selectFavoritesSubTab,
                            onVideoClick = viewModel::playVideo,
                            onChannelClick = { ch -> viewModel.openChannel(ch.url, ch.name) },
                            onRemoveFavoriteChannel = viewModel::toggleFavoriteChannel
                        )

                        CarTab.HISTORY -> CollectionContent(
                            title = "Lịch sử",
                            emptyText = "Chưa có lịch sử",
                            videos = history,
                            bottomPadding = bottomOverlayPadding,
                            onVideoClick = viewModel::playVideo,
                            onClearAll = if (history.isNotEmpty()) viewModel::clearHistory else null
                        )

                        CarTab.CHANNEL -> ChannelContent(
                            channel = uiState.currentChannel,
                            isLoading = uiState.isLoadingChannel,
                            isLoadingMore = uiState.isLoadingMoreChannel,
                            errorMessage = uiState.channelError,
                            isFavoriteChannel = uiState.currentChannel?.summary?.url in favoriteChannelUrls,
                            bottomPadding = bottomOverlayPadding,
                            onBack = viewModel::closeChannel,
                            onToggleFavoriteChannel = {
                                uiState.currentChannel?.summary?.let(viewModel::toggleFavoriteChannel)
                            },
                            onVideoClick = viewModel::playVideo,
                            onLoadMore = viewModel::loadMoreChannelVideos,
                            onRetry = {
                                uiState.currentChannel?.summary?.let {
                                    viewModel.openChannel(it.url, it.name)
                                }
                            }
                        )

                        CarTab.PLAYER -> PlayerContent(
                            playerState = playerState,
                            positionMsFlow = viewModel.playerController.positionMsFlow,
                            exoPlayer = exoPlayer,
                            surfaceAttachTick = surfaceAttachTick,
                            isFavorite = playerState.currentVideo?.id in favoriteIds,
                            onTogglePlayPause = viewModel.playerController::togglePlayPause,
                            onSeekTo = viewModel.playerController::seekTo,
                            onSeekRelative = viewModel.playerController::seekRelative,
                            onNext = viewModel.playerController::playNext,
                            onPrevious = viewModel.playerController::playPrevious,
                            onToggleAudioOnly = { viewModel.playerController.toggleAudioOnlyMode() },
                            onSelectQuality = viewModel.playerController::selectQuality,
                            onToggleFavorite = {
                                playerState.currentVideo?.let(viewModel::toggleFavorite)
                            },
                            onOpenChannel = { url, name -> viewModel.openChannel(url, name) },
                            onEnterFullscreen = { onSetFullscreen(true) },
                            onEnterPip = onEnterPip,
                            onSelectUpNext = viewModel::playVideo,
                            onRetryStream = onRetryCurrentStream
                        )
                    }

                    // YouTube-style live mini-video pinned to bottom-right corner on normal/wide car screens
                    if (showCornerMiniPlayer) {
                        CornerMiniVideoPlayer(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp),
                            playerState = playerState,
                            exoPlayer = exoPlayer,
                            surfaceAttachTick = surfaceAttachTick,
                            onExpand = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                viewModel.selectTab(CarTab.PLAYER)
                            },
                            onTogglePlayPause = viewModel.playerController::togglePlayPause,
                            onNext = viewModel.playerController::playNext,
                            onClose = viewModel.playerController::stopAndClear
                        )
                    }
                }

                // Fallback slim Mini-Player bar only on narrow split-screen (< 620dp)
                if (uiState.activeTab != CarTab.PLAYER &&
                    playerState.currentVideo != null &&
                    rootMaxWidth < 620.dp
                ) {
                    MiniPlayerBar(
                        playerState = playerState,
                        onOpenPlayer = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            viewModel.selectTab(CarTab.PLAYER)
                        },
                        onTogglePlayPause = viewModel.playerController::togglePlayPause,
                        onNext = viewModel.playerController::playNext
                    )
                }
            }
        }

        // Voice Listening Overlay
        if (voiceState.isListening || !voiceState.statusMessage.isNullOrBlank()) {
            VoiceOverlay(
                voiceState = voiceState,
                onStopOrDismiss = onCancelVoice,
                onRetry = onVoiceClick
            )
        }

        // Auto-Update Dialog (GitHub Releases)
        val availableUpdate = updateState.availableUpdate
        if (availableUpdate != null) {
            AlertDialog(
                onDismissRequest = {
                    if (!updateState.isDownloading) viewModel.dismissUpdateDialog()
                },
                containerColor = CarSurface,
                title = {
                    Text(
                        text = "Có bản MVtube v${availableUpdate.versionName}",
                        color = CarTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (availableUpdate.releaseNotes.isNotBlank()) {
                            Text(
                                text = availableUpdate.releaseNotes,
                                color = CarTextSecondary,
                                fontSize = 14.sp
                            )
                        }
                        if (updateState.isDownloading) {
                            LinearProgressIndicator(
                                progress = { updateState.downloadProgress / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = CarAccentRed
                            )
                            Text(
                                text = "Đang tải ${updateState.downloadProgress}%...",
                                color = CarAccentGreen,
                                fontSize = 14.sp
                            )
                        }
                        if (updateState.needsInstallPermissionHint) {
                            Text(
                                text = "Hãy bật Cho phép cài đặt từ MVtube rồi bấm Cài đặt lại.",
                                color = CarAccentGreen,
                                fontSize = 14.sp
                            )
                        }
                        if (!updateState.error.isNullOrBlank()) {
                            Text(
                                text = updateState.error!!,
                                color = Color(0xFFFF8080),
                                fontSize = 14.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !updateState.isDownloading,
                        onClick = viewModel::startUpdateDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed)
                    ) {
                        Text(
                            text = if (updateState.downloadedApk != null) "Cài đặt" else "Cập nhật",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    if (!updateState.isDownloading) {
                        TextButton(onClick = viewModel::dismissUpdateDialog) {
                            Text("Để sau", color = CarTextSecondary)
                        }
                    }
                }
            )
        } else if (!updateState.manualMessage.isNullOrBlank()) {
            AlertDialog(
                onDismissRequest = viewModel::dismissUpdateDialog,
                containerColor = CarSurface,
                title = {
                    Text(
                        text = "Cập nhật MVtube",
                        color = CarTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = updateState.manualMessage!!,
                        color = CarTextSecondary,
                        fontSize = 15.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::dismissUpdateDialog,
                        colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed)
                    ) {
                        Text("Đóng")
                    }
                }
            )
        }
        }
    }
}

@Composable
private fun CarNavigationRail(
    activeTab: CarTab,
    hasActivePlayback: Boolean,
    isListening: Boolean,
    isCheckingUpdate: Boolean,
    onSelectTab: (CarTab) -> Unit,
    onVoiceClick: () -> Unit,
    onHideToBackground: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    val dimens = LocalCarDimens.current
    Column(
        modifier = Modifier
            .width(dimens.railWidth)
            .fillMaxHeight()
            .background(CarSurface)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 10.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Brand Badge
            Box(
                modifier = Modifier
                    .size(dimens.brandSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CarAccentRed),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "MV",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            RailNavItem(
                icon = Icons.Default.Home,
                label = "Trang chủ",
                selected = activeTab == CarTab.HOME,
                onClick = { onSelectTab(CarTab.HOME) }
            )
            RailNavItem(
                icon = Icons.Default.Search,
                label = "Tìm kiếm",
                selected = activeTab == CarTab.SEARCH,
                onClick = { onSelectTab(CarTab.SEARCH) }
            )
            RailNavItem(
                icon = Icons.Default.Favorite,
                label = "Yêu thích",
                selected = activeTab == CarTab.FAVORITES,
                onClick = { onSelectTab(CarTab.FAVORITES) }
            )
            RailNavItem(
                icon = Icons.Default.History,
                label = "Lịch sử",
                selected = activeTab == CarTab.HISTORY,
                onClick = { onSelectTab(CarTab.HISTORY) }
            )
            if (hasActivePlayback) {
                RailNavItem(
                    icon = Icons.Default.GraphicEq,
                    label = "Đang phát",
                    selected = activeTab == CarTab.PLAYER,
                    accent = CarAccentGreen,
                    onClick = { onSelectTab(CarTab.PLAYER) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Prominent Voice Button for Car Driver
            FilledIconButton(
                onClick = onVoiceClick,
                modifier = Modifier.size(dimens.micButtonSize),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isListening) CarAccentGreen else CarAccentRed,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Giọng nói",
                    modifier = Modifier.size(dimens.railIconSize + 2.dp)
                )
            }

            // Hide to Background button (keeps playing music!)
            RailNavItem(
                icon = Icons.Default.VisibilityOff,
                label = "Ẩn nền",
                selected = false,
                onClick = onHideToBackground
            )

            // Manual Update Check button (shows current version)
            RailNavItem(
                icon = Icons.Default.SystemUpdate,
                label = if (isCheckingUpdate) "..." else "v${BuildConfig.VERSION_NAME}",
                selected = false,
                onClick = onCheckUpdate
            )
        }
    }
}

@Composable
private fun RailNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color = CarAccentGreen,
    onClick: () -> Unit
) {
    val dimens = LocalCarDimens.current
    val bgColor = if (selected) accent.copy(alpha = 0.2f) else Color.Transparent
    val contentColor = if (selected) accent else CarTextSecondary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(dimens.railIconSize)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = dimens.railLabelSize,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeContent(
    uiState: MainUiState,
    bottomPadding: Dp = 16.dp,
    onSelectCategory: (CarCategory) -> Unit,
    onRefresh: () -> Unit,
    onVideoClick: (VideoItem) -> Unit
) {
    val dimens = LocalCarDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimens.contentPaddingH, vertical = dimens.contentPaddingV)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(CarCategory.entries) { category ->
                    val selected = uiState.selectedCategory == category
                    CarCategoryChip(
                        label = category.label,
                        selected = selected,
                        onClick = { onSelectCategory(category) }
                    )
                }
            }

            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Làm mới",
                    tint = CarTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            uiState.isLoadingHome -> LoadingBox()
            uiState.homeError != null -> ErrorBox(uiState.homeError, onRetry = onRefresh)
            else -> VideoGrid(
                videos = uiState.homeVideos,
                bottomPadding = bottomPadding,
                onVideoClick = onVideoClick
            )
        }
    }
}

@Composable
private fun SearchContent(
    uiState: MainUiState,
    bottomPadding: Dp = 16.dp,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onVideoClick: (VideoItem) -> Unit
) {
    val dimens = LocalCarDimens.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hideKeyboard = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    val quickTags = listOf("Nhạc Bolero", "Remix lái xe", "Sơn Tùng", "Lệ Quyên", "Lofi chill", "Karaoke")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { hideKeyboard() })
            }
            .padding(horizontal = dimens.contentPaddingH, vertical = dimens.contentPaddingV)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Tìm kiếm...", color = CarTextSecondary) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = CarTextSecondary)
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Xóa", tint = CarTextSecondary)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        hideKeyboard()
                        onSearch(uiState.searchQuery)
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CarAccentRed,
                    unfocusedBorderColor = CarSurfaceVariant,
                    focusedContainerColor = CarSurface,
                    unfocusedContainerColor = CarSurface,
                    focusedTextColor = CarTextPrimary,
                    unfocusedTextColor = CarTextPrimary
                )
            )

            Button(
                onClick = {
                    hideKeyboard()
                    onSearch(uiState.searchQuery)
                },
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed)
            ) {
                Text("Tìm", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            FilledIconButton(
                onClick = {
                    hideKeyboard()
                    onVoiceClick()
                },
                modifier = Modifier.size(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = CarSurfaceVariant,
                    contentColor = CarAccentRed
                )
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Tìm bằng giọng nói", modifier = Modifier.size(28.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickTags) { tag ->
                CarCategoryChip(
                    label = tag,
                    selected = false,
                    onClick = {
                        hideKeyboard()
                        onSearch(tag)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            uiState.isSearching -> LoadingBox()
            uiState.searchError != null -> ErrorBox(
                uiState.searchError,
                onRetry = {
                    hideKeyboard()
                    onSearch(uiState.searchQuery)
                }
            )
            uiState.searchResults.isEmpty() -> Spacer(modifier = Modifier.fillMaxSize())
            else -> VideoGrid(
                videos = uiState.searchResults,
                bottomPadding = bottomPadding,
                onVideoClick = { video ->
                    hideKeyboard()
                    onVideoClick(video)
                }
            )
        }
    }
}

@Composable
private fun CollectionContent(
    title: String,
    emptyText: String,
    videos: List<VideoItem>,
    bottomPadding: Dp = 16.dp,
    onVideoClick: (VideoItem) -> Unit,
    onClearAll: (() -> Unit)?
) {
    val dimens = LocalCarDimens.current
    var showConfirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimens.contentPaddingH, vertical = dimens.contentPaddingV)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = CarTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (onClearAll != null) {
                TextButton(onClick = { showConfirmClear = true }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CarAccentRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Xóa tất cả", color = CarAccentRed, fontSize = 15.sp)
                }
            }
        }

        if (showConfirmClear && onClearAll != null) {
            AlertDialog(
                onDismissRequest = { showConfirmClear = false },
                containerColor = CarSurface,
                title = { Text("Xóa toàn bộ lịch sử?", color = CarTextPrimary, fontWeight = FontWeight.Bold) },
                text = { Text("Thao tác này sẽ xóa toàn bộ danh sách đã nghe gần đây.", color = CarTextSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            showConfirmClear = false
                            onClearAll()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed)
                    ) {
                        Text("Xóa", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmClear = false }) {
                        Text("Hủy", color = CarTextSecondary)
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (videos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = emptyText, color = CarTextSecondary, fontSize = 16.sp)
            }
        } else {
            VideoGrid(videos = videos, bottomPadding = bottomPadding, onVideoClick = onVideoClick)
        }
    }
}

@Composable
private fun VideoGrid(
    videos: List<VideoItem>,
    bottomPadding: Dp = 16.dp,
    onVideoClick: (VideoItem) -> Unit
) {
    val dimens = LocalCarDimens.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = dimens.gridMinCardWidth),
        horizontalArrangement = Arrangement.spacedBy(dimens.gridSpacing),
        verticalArrangement = Arrangement.spacedBy(dimens.gridSpacing),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        items(videos, key = { it.id + it.url }) { video ->
            VideoCard(video = video, onClick = { onVideoClick(video) })
        }
    }
}

@Composable
private fun VideoCard(
    video: VideoItem,
    onClick: () -> Unit
) {
    val dimens = LocalCarDimens.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarSurface)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (video.isLive || video.durationSeconds > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (video.isLive) CarAccentRed else Color.Black.copy(alpha = 0.8f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (video.isLive) "TRỰC TIẾP" else formatDuration(video.durationSeconds * 1000L),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(dimens.cardPadding)) {
                Text(
                    text = video.title,
                    color = CarTextPrimary,
                    fontSize = dimens.cardTitleSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = video.uploaderName,
                    color = CarTextSecondary,
                    fontSize = dimens.cardSubtitleSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerContent(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    exoPlayer: ExoPlayer?,
    surfaceAttachTick: Int,
    isFavorite: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onSelectQuality: (QualityOption) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onEnterFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onSelectUpNext: (VideoItem) -> Unit,
    onRetryStream: () -> Unit
) {
    val current = playerState.currentVideo
    if (current == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Chọn video để phát", color = CarTextSecondary, fontSize = 18.sp)
        }
        return
    }

    val dimens = LocalCarDimens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimens.contentPaddingH, vertical = dimens.contentPaddingV)
    ) {
        if (dimens.showUpNextSidebar) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(dimens.gridSpacing)
            ) {
                PlayerMainColumn(
                    modifier = Modifier
                        .weight(dimens.playerWeight)
                        .fillMaxHeight(),
                    playerState = playerState,
                    positionMsFlow = positionMsFlow,
                    exoPlayer = exoPlayer,
                    surfaceAttachTick = surfaceAttachTick,
                    isFavorite = isFavorite,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekTo = onSeekTo,
                    onSeekRelative = onSeekRelative,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onToggleAudioOnly = onToggleAudioOnly,
                    onSelectQuality = onSelectQuality,
                    onToggleFavorite = onToggleFavorite,
                    onOpenChannel = onOpenChannel,
                    onEnterFullscreen = onEnterFullscreen,
                    onEnterPip = onEnterPip,
                    onRetryStream = onRetryStream
                )

                UpNextSidebar(
                    modifier = Modifier
                        .weight(dimens.upNextWeight)
                        .fillMaxHeight(),
                    upNext = playerState.upNextQueue,
                    onSelect = onSelectUpNext
                )
            }
        } else {
            // Split-screen mode (compact width alongside Vietmap / Google Maps)
            PlayerMainColumn(
                modifier = Modifier.fillMaxSize(),
                playerState = playerState,
                positionMsFlow = positionMsFlow,
                exoPlayer = exoPlayer,
                surfaceAttachTick = surfaceAttachTick,
                isFavorite = isFavorite,
                onTogglePlayPause = onTogglePlayPause,
                onSeekTo = onSeekTo,
                onSeekRelative = onSeekRelative,
                onNext = onNext,
                onPrevious = onPrevious,
                onToggleAudioOnly = onToggleAudioOnly,
                onSelectQuality = onSelectQuality,
                onToggleFavorite = onToggleFavorite,
                onOpenChannel = onOpenChannel,
                onEnterFullscreen = onEnterFullscreen,
                onEnterPip = onEnterPip,
                onRetryStream = onRetryStream
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerMainColumn(
    modifier: Modifier,
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    exoPlayer: ExoPlayer?,
    surfaceAttachTick: Int,
    isFavorite: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onSelectQuality: (QualityOption) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onEnterFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onRetryStream: () -> Unit
) {
    val current = playerState.currentVideo ?: return
    var showQualityMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Video / Audio-Only Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 120.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (playerState.audioOnlyMode) {
                AudioOnlyViewport(video = current, isPlaying = playerState.isPlaying)
            } else if (exoPlayer != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.view_car_player, null) as PlayerView).apply {
                            tag = surfaceAttachTick
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer || view.tag != surfaceAttachTick) {
                            view.player = null
                            view.player = exoPlayer
                            view.tag = surfaceAttachTick
                        }
                    },
                    onRelease = { view ->
                        view.player = null
                    }
                )
            }

            if (playerState.isLoadingStream || playerState.isBuffering) {
                CircularProgressIndicator(color = CarAccentRed, modifier = Modifier.size(48.dp))
            }

            if (!playerState.audioOnlyMode) {
                FilledIconButton(
                    onClick = onEnterFullscreen,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.65f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Full màn hình",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            if (!playerState.errorMessage.isNullOrBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = playerState.errorMessage,
                            color = Color(0xFFFF8080),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRetryStream,
                            colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                        ) {
                            Text("Thử lại", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val dimens = LocalCarDimens.current
        // Video Title & Clickable Channel Pill
        Text(
            text = current.title,
            color = CarTextPrimary,
            fontSize = dimens.playerTitleSize,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val hasChannelUrl = current.uploaderUrl.isNotBlank()
        Surface(
            onClick = {
                if (hasChannelUrl) {
                    onOpenChannel(current.uploaderUrl, current.uploaderName)
                }
            },
            enabled = hasChannelUrl,
            shape = RoundedCornerShape(10.dp),
            color = if (hasChannelUrl) CarSurfaceVariant.copy(alpha = 0.7f) else Color.Transparent,
            modifier = Modifier
                .padding(top = 4.dp)
                .heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (hasChannelUrl) 10.dp else 0.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = if (hasChannelUrl) CarAccentRed else CarTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = current.uploaderName,
                    color = if (hasChannelUrl) CarTextPrimary else CarTextSecondary,
                    fontSize = dimens.cardSubtitleSize,
                    fontWeight = if (hasChannelUrl) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (hasChannelUrl) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Xem kênh",
                        tint = CarTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Isolated Seekbar (only recomposes itself every 500ms, only seeks on release!)
        PlayerSeekBar(
            positionMsFlow = positionMsFlow,
            durationMs = playerState.durationMs,
            isLive = current.isLive,
            onSeekTo = onSeekTo,
            textColor = CarTextSecondary,
            inactiveTrackColor = CarSurfaceVariant
        )

        // Large Car Transport Controls
        val canSeek = !current.isLive
        val hasNext = playerState.upNextQueue.isNotEmpty()
        val disabledTint = CarTextSecondary.copy(alpha = 0.35f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(dimens.transportBtnSize)) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Bài trước", tint = CarTextPrimary, modifier = Modifier.size(dimens.transportIconSize))
            }
            IconButton(
                onClick = { onSeekRelative(-10_000L) },
                enabled = canSeek,
                modifier = Modifier.size(dimens.transportBtnSize)
            ) {
                Icon(
                    Icons.Default.Replay10,
                    contentDescription = "Lùi 10s",
                    tint = if (canSeek) CarTextPrimary else disabledTint,
                    modifier = Modifier.size(dimens.transportIconSize - 2.dp)
                )
            }
            FilledIconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(dimens.playButtonSize),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = CarAccentRed,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Phát / Tạm dừng",
                    modifier = Modifier.size(dimens.playIconSize)
                )
            }
            IconButton(
                onClick = { onSeekRelative(10_000L) },
                enabled = canSeek,
                modifier = Modifier.size(dimens.transportBtnSize)
            ) {
                Icon(
                    Icons.Default.Forward10,
                    contentDescription = "Tua 10s",
                    tint = if (canSeek) CarTextPrimary else disabledTint,
                    modifier = Modifier.size(dimens.transportIconSize - 2.dp)
                )
            }
            IconButton(
                onClick = onNext,
                enabled = hasNext,
                modifier = Modifier.size(dimens.transportBtnSize)
            ) {
                Icon(
                    Icons.Default.SkipNext,
                    contentDescription = "Bài tiếp theo",
                    tint = if (hasNext) CarTextPrimary else disabledTint,
                    modifier = Modifier.size(dimens.transportIconSize)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Quick Car Action Buttons (gọn, không trùng lặp với thanh trái)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ActionPill(
                    icon = Icons.Default.Fullscreen,
                    label = "Full màn",
                    highlighted = false,
                    onClick = onEnterFullscreen
                )
            }
            item {
                ActionPill(
                    icon = if (playerState.audioOnlyMode) Icons.Default.Videocam else Icons.Default.Headphones,
                    label = if (playerState.audioOnlyMode) "Bật hình" else "Chỉ nghe nhạc",
                    highlighted = playerState.audioOnlyMode,
                    onClick = onToggleAudioOnly
                )
            }
            item {
                Box {
                    ActionPill(
                        icon = Icons.Default.Settings,
                        label = playerState.selectedQuality?.label ?: "Tự động",
                        highlighted = false,
                        onClick = { showQualityMenu = true }
                    )
                    DropdownMenu(
                        expanded = showQualityMenu,
                        onDismissRequest = { showQualityMenu = false }
                    ) {
                        val options = playerState.streamDetails?.qualities.orEmpty()
                        if (options.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Đang dùng chất lượng tự động", color = CarTextSecondary) },
                                enabled = false,
                                onClick = { showQualityMenu = false }
                            )
                        } else {
                            options.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        showQualityMenu = false
                                        onSelectQuality(option)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            item {
                ActionPill(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = if (isFavorite) "Đã thích" else "Yêu thích",
                    highlighted = isFavorite,
                    onClick = onToggleFavorite
                )
            }
            item {
                ActionPill(
                    icon = Icons.Default.PictureInPictureAlt,
                    label = "Cửa sổ nhỏ",
                    highlighted = false,
                    onClick = onEnterPip
                )
            }
        }
    }
}

@Composable
private fun CarCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val dimens = LocalCarDimens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CarAccentRed else CarSurfaceVariant
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else CarTextPrimary,
            fontSize = dimens.chipFontSize,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = dimens.chipPadH, vertical = dimens.chipPadV)
        )
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) CarAccentGreen.copy(alpha = 0.22f) else CarSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) CarAccentGreen else CarTextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (highlighted) CarAccentGreen else CarTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AudioOnlyViewport(video: VideoItem, isPlaying: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CarSurface)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .weight(1f, fill = false)
                .sizeIn(maxWidth = 140.dp, maxHeight = 140.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            color = CarAccentGreen.copy(alpha = 0.2f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Headphones, contentDescription = null, tint = CarAccentGreen, modifier = Modifier.size(18.dp))
                Text(
                    text = "Chỉ nghe nhạc",
                    color = CarAccentGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UpNextSidebar(
    modifier: Modifier,
    upNext: List<VideoItem>,
    onSelect: (VideoItem) -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CarSurface)
            .padding(12.dp)
    ) {
        Text(
            text = "Tiếp theo",
            color = CarTextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (upNext.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Chưa có bài gợi ý", color = CarTextSecondary, fontSize = 14.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(upNext, key = { it.id + it.url }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CarSurfaceVariant.copy(alpha = 0.6f))
                            .clickable { onSelect(item) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(92.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = CarTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.uploaderName,
                                color = CarTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    playerState: PlayerUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val current = playerState.currentVideo ?: return

    Surface(
        color = CarSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onOpenPlayer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = current.thumbnailUrl,
                contentDescription = current.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = current.title,
                    color = CarTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (playerState.audioOnlyMode) "${current.uploaderName} • Chỉ nghe nhạc" else current.uploaderName,
                    color = CarTextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Phát / Tạm dừng",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            val hasNext = playerState.upNextQueue.isNotEmpty()
            IconButton(onClick = onNext, enabled = hasNext, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Bài tiếp theo",
                    tint = if (hasNext) Color.White else CarTextSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerSeekBar(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isLive: Boolean,
    onSeekTo: (Long) -> Unit,
    textColor: Color,
    inactiveTrackColor: Color,
    modifier: Modifier = Modifier
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val duration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableStateOf(0f) }

    val displayedPosition = if (isDragging) {
        dragPosition.toLong().coerceIn(0L, duration)
    } else {
        positionMs.coerceIn(0L, duration)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isLive) "TRỰC TIẾP" else formatDuration(displayedPosition),
            color = if (isLive) CarAccentRed else textColor,
            fontSize = 13.sp,
            fontWeight = if (isLive) FontWeight.Bold else FontWeight.Normal
        )
        Slider(
            value = if (isLive) 1f else displayedPosition.toFloat(),
            onValueChange = {
                if (!isLive) {
                    isDragging = true
                    dragPosition = it
                }
            },
            onValueChangeFinished = {
                if (!isLive && isDragging) {
                    onSeekTo(dragPosition.toLong())
                }
                isDragging = false
            },
            enabled = !isLive,
            valueRange = 0f..(if (isLive) 1f else duration.toFloat()),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(
                thumbColor = CarAccentRed,
                activeTrackColor = CarAccentRed,
                inactiveTrackColor = inactiveTrackColor
            )
        )
        Text(
            text = if (isLive) "" else formatDuration(duration),
            color = textColor,
            fontSize = 13.sp
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun FullscreenPlayerView(
    playerState: PlayerUiState,
    positionMsFlow: StateFlow<Long>,
    exoPlayer: ExoPlayer?,
    surfaceAttachTick: Int,
    onExitFullscreen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetryStream: () -> Unit
) {
    val current = playerState.currentVideo ?: return
    var showControls by remember { mutableStateOf(true) }

    LaunchedEffect(showControls, playerState.isPlaying) {
        if (showControls && playerState.isPlaying) {
            delay(3_000L)
            showControls = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showControls = !showControls
            },
        contentAlignment = Alignment.Center
    ) {
        if (playerState.audioOnlyMode) {
            AudioOnlyViewport(video = current, isPlaying = playerState.isPlaying)
        } else if (exoPlayer != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.view_car_player, null) as PlayerView).apply {
                        tag = surfaceAttachTick
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer || view.tag != surfaceAttachTick) {
                        view.player = null
                        view.player = exoPlayer
                        view.tag = surfaceAttachTick
                    }
                },
                onRelease = { view ->
                    view.player = null
                }
            )
        }

        if (playerState.isLoadingStream || playerState.isBuffering) {
            CircularProgressIndicator(color = CarAccentRed, modifier = Modifier.size(54.dp))
        }

        if (!playerState.errorMessage.isNullOrBlank()) {
            Surface(
                color = Color.Black.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = playerState.errorMessage,
                        color = Color(0xFFFF8080),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetryStream,
                        colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Thử lại", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .safeDrawingPadding()
                    .padding(20.dp)
            ) {
                // Top bar: Title + Exit Fullscreen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = current.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    FilledIconButton(
                        onClick = onExitFullscreen,
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.65f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "Thu nhỏ",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Center large transport controls
                val canSeek = !current.isLive
                val hasNext = playerState.upNextQueue.isNotEmpty()
                val disabledWhite = Color.White.copy(alpha = 0.35f)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Bài trước", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                    IconButton(
                        onClick = { onSeekRelative(-10_000L) },
                        enabled = canSeek,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(Icons.Default.Replay10, contentDescription = "Lùi 10s", tint = if (canSeek) Color.White else disabledWhite, modifier = Modifier.size(34.dp))
                    }
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.size(72.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = CarAccentRed,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Phát / Tạm dừng",
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    IconButton(
                        onClick = { onSeekRelative(10_000L) },
                        enabled = canSeek,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(Icons.Default.Forward10, contentDescription = "Tua 10s", tint = if (canSeek) Color.White else disabledWhite, modifier = Modifier.size(34.dp))
                    }
                    IconButton(
                        onClick = onNext,
                        enabled = hasNext,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Bài tiếp theo", tint = if (hasNext) Color.White else disabledWhite, modifier = Modifier.size(38.dp))
                    }
                }

                // Bottom isolated seekbar
                PlayerSeekBar(
                    positionMsFlow = positionMsFlow,
                    durationMs = playerState.durationMs,
                    isLive = current.isLive,
                    onSeekTo = onSeekTo,
                    textColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun VoiceOverlay(
    voiceState: VoiceUiState,
    onStopOrDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onStopOrDismiss),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CarSurface),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.92f)
                .padding(20.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(if (voiceState.isListening) CarAccentRed else CarSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = voiceState.statusMessage ?: "Đang nghe...",
                    color = CarTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (voiceState.partialText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "\"${voiceState.partialText}\"",
                        color = CarAccentGreen,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!voiceState.isListening) {
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed)
                        ) {
                            Text("Nói lại")
                        }
                    }
                    TextButton(onClick = onStopOrDismiss) {
                        Text("Đóng", color = CarTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesContent(
    selectedSubTab: FavoritesSubTab,
    favoriteVideos: List<VideoItem>,
    favoriteChannels: List<ChannelSummary>,
    bottomPadding: Dp = 16.dp,
    onSelectSubTab: (FavoritesSubTab) -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onChannelClick: (ChannelSummary) -> Unit,
    onRemoveFavoriteChannel: (ChannelSummary) -> Unit
) {
    val dimens = LocalCarDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimens.contentPaddingH, vertical = dimens.contentPaddingV)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Yêu thích",
                color = CarTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            FilterChip(
                selected = selectedSubTab == FavoritesSubTab.VIDEOS,
                onClick = { onSelectSubTab(FavoritesSubTab.VIDEOS) },
                modifier = Modifier.heightIn(min = 48.dp),
                label = {
                    Text(
                        text = "Video (${favoriteVideos.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CarAccentRed,
                    selectedLabelColor = Color.White,
                    containerColor = CarSurfaceVariant,
                    labelColor = CarTextSecondary
                ),
                border = null
            )
            FilterChip(
                selected = selectedSubTab == FavoritesSubTab.CHANNELS,
                onClick = { onSelectSubTab(FavoritesSubTab.CHANNELS) },
                modifier = Modifier.heightIn(min = 48.dp),
                label = {
                    Text(
                        text = "Kênh (${favoriteChannels.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CarAccentRed,
                    selectedLabelColor = Color.White,
                    containerColor = CarSurfaceVariant,
                    labelColor = CarTextSecondary
                ),
                border = null
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedSubTab) {
            FavoritesSubTab.VIDEOS -> {
                if (favoriteVideos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Chưa có video yêu thích.\nBấm biểu tượng trái tim khi đang phát để lưu.",
                            color = CarTextSecondary,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    VideoGrid(videos = favoriteVideos, bottomPadding = bottomPadding, onVideoClick = onVideoClick)
                }
            }

            FavoritesSubTab.CHANNELS -> {
                if (favoriteChannels.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Chưa có kênh yêu thích.\nBấm vào tên kênh bên dưới video để mở và lưu kênh.",
                            color = CarTextSecondary,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 260.dp),
                        horizontalArrangement = Arrangement.spacedBy(dimens.gridSpacing),
                        verticalArrangement = Arrangement.spacedBy(dimens.gridSpacing),
                        contentPadding = PaddingValues(bottom = bottomPadding)
                    ) {
                        items(favoriteChannels, key = { it.url }) { channel ->
                            FavoriteChannelCard(
                                channel = channel,
                                onClick = { onChannelClick(channel) },
                                onRemove = { onRemoveFavoriteChannel(channel) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteChannelCard(
    channel: ChannelSummary,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CarSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CarSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (channel.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.avatarUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = CarTextSecondary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    color = CarTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subText = formatSubscriberCount(channel.subscriberCount)
                if (subText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subText,
                        color = CarTextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Bỏ yêu thích kênh",
                    tint = CarAccentRed
                )
            }
        }
    }
}

@Composable
private fun ChannelContent(
    channel: ChannelDetails?,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String?,
    isFavoriteChannel: Boolean,
    bottomPadding: Dp = 24.dp,
    onBack: () -> Unit,
    onToggleFavoriteChannel: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    val dimens = LocalCarDimens.current
    val summary = channel?.summary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimens.contentPaddingH, vertical = dimens.contentPaddingV)
    ) {
        // Channel Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CarSurface)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = CarTextPrimary
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(CarSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (!summary?.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = summary?.avatarUrl,
                        contentDescription = summary?.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = CarTextSecondary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary?.name?.ifBlank { "Đang tải kênh..." } ?: "Kênh YouTube",
                    color = CarTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subText = formatSubscriberCount(summary?.subscriberCount ?: -1L)
                if (subText.isNotBlank()) {
                    Text(
                        text = subText,
                        color = CarTextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isLoading && summary != null && summary.url.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onToggleFavoriteChannel,
                    shape = RoundedCornerShape(24.dp),
                    color = if (isFavoriteChannel) CarAccentRed else CarSurfaceVariant,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavoriteChannel) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isFavoriteChannel) "Đã thích kênh" else "Yêu thích kênh",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoading -> LoadingBox()
            !errorMessage.isNullOrBlank() -> ErrorBox(message = errorMessage, onRetry = onRetry)
            channel == null || channel.videos.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Kênh này chưa có video công khai.",
                        color = CarTextSecondary,
                        fontSize = 16.sp
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = dimens.gridMinCardWidth),
                    horizontalArrangement = Arrangement.spacedBy(dimens.gridSpacing),
                    verticalArrangement = Arrangement.spacedBy(dimens.gridSpacing),
                    contentPadding = PaddingValues(bottom = bottomPadding)
                ) {
                    items(channel.videos, key = { it.id + it.url }) { video ->
                        VideoCard(video = video, onClick = { onVideoClick(video) })
                    }

                    if (channel.nextPage != null || isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(
                                        color = CarAccentRed,
                                        modifier = Modifier.size(36.dp)
                                    )
                                } else {
                                    Button(
                                        onClick = onLoadMore,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CarSurfaceVariant),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "Tải thêm video",
                                            color = CarTextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CornerMiniVideoPlayer(
    modifier: Modifier = Modifier,
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer?,
    surfaceAttachTick: Int,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val current = playerState.currentVideo ?: return
    val hasNext = playerState.upNextQueue.isNotEmpty()
    Surface(
        modifier = modifier.width(296.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141821),
        border = BorderStroke(1.5.dp, Color(0xFF3A455A)),
        shadowElevation = 12.dp
    ) {
        Column {
            // Live video preview (16:9), tap to expand back to Player
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
                    .clickable(onClick = onExpand),
                contentAlignment = Alignment.Center
            ) {
                if (playerState.audioOnlyMode || exoPlayer == null) {
                    AsyncImage(
                        model = current.thumbnailUrl,
                        contentDescription = current.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.view_car_player, null) as PlayerView).apply {
                                tag = surfaceAttachTick
                                player = exoPlayer
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer || view.tag != surfaceAttachTick) {
                                view.player = null
                                view.player = exoPlayer
                                view.tag = surfaceAttachTick
                            }
                        },
                        onRelease = { view ->
                            view.player = null
                        }
                    )
                }

                if (playerState.isLoadingStream || playerState.isBuffering) {
                    CircularProgressIndicator(
                        color = CarAccentRed,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Compact title + Car touch controls strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarSurface)
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onExpand)
                ) {
                    Text(
                        text = current.title,
                        color = CarTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = current.uploaderName,
                        color = CarTextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Tạm dừng" else "Phát",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onNext,
                    enabled = hasNext,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Bài tiếp",
                        tint = if (hasNext) CarTextPrimary else CarTextSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Đóng video thu nhỏ",
                        tint = CarTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

private fun formatSubscriberCount(count: Long): String {
    if (count < 0L) return ""
    return when {
        count >= 1_000_000L -> String.format("%.1f Tr người đăng ký", count / 1_000_000.0)
            .replace(".0 ", " ")
            .replace(",0 ", " ")
        count >= 1_000L -> String.format("%.1f N người đăng ký", count / 1_000.0)
            .replace(".0 ", " ")
            .replace(",0 ", " ")
        else -> "$count người đăng ký"
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PipVideoView(exoPlayer: ExoPlayer?, playerState: PlayerUiState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (playerState.audioOnlyMode && playerState.currentVideo != null) {
            AsyncImage(
                model = playerState.currentVideo.thumbnailUrl,
                contentDescription = playerState.currentVideo.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (exoPlayer != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                onRelease = { view ->
                    view.player = null
                }
            )
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = CarAccentRed)
    }
}

@Composable
private fun ErrorBox(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = Color(0xFFFF8080), fontSize = 16.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = CarAccentRed)
            ) {
                Text("Thử lại")
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    if (millis <= 0L) return "0:00"
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
