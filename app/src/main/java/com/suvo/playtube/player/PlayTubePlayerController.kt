package com.suvo.playtube.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.suvo.playtube.data.model.ResolvedStream
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.model.VideoItem
import com.suvo.playtube.data.repository.PlayTubeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentVideo: VideoItem? = null,
    val resolvedStream: ResolvedStream? = null,
    val selectedQuality: StreamOption? = null,
    val relatedVideos: List<VideoItem> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isAudioOnlyMode: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class PlayTubePlayerController(
    context: Context,
    private val repository: PlayTubeRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val httpFactory = DefaultHttpDataSource.Factory()
        .setAllowCrossProtocolRedirects(true)
        .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/133.0.0.0 Safari/537.36")

    val equalizerController = EqualizerController()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    val sleepTimerManager = SleepTimerManager(
        scope = scope,
        onFadeVolume = { vol -> exoPlayer.volume = vol },
        onTimerElapsed = { exoPlayer.pause() }
    )

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                _uiState.value = _uiState.value.copy(
                    isBuffering = buffering,
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                )
                if (playbackState == Player.STATE_READY) {
                    equalizerController.attachToSession(exoPlayer.audioSessionId)
                }
                if (playbackState == Player.STATE_ENDED) {
                    if (!sleepTimerManager.onVideoEnded()) {
                        playNextRelated()
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                equalizerController.attachToSession(audioSessionId)
            }
        })

        scope.launch {
            while (true) {
                if (exoPlayer.isPlaying) {
                    _uiState.value = _uiState.value.copy(
                        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                        durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    )
                }
                delay(500L)
            }
        }
    }

    fun playVideo(video: VideoItem, preferredQualityHeight: Int = 720) {
        _uiState.value = _uiState.value.copy(
            currentVideo = video,
            isBuffering = true,
            errorMessage = null
        )

        scope.launch {
            runCatching {
                val stream = repository.resolveStream(video.videoId)
                val chosen = stream.videoOptions.firstOrNull { it.height <= preferredQualityHeight }
                    ?: stream.videoOptions.lastOrNull()

                _uiState.value = _uiState.value.copy(
                    resolvedStream = stream,
                    selectedQuality = chosen
                )
                prepareMediaSource(video, stream, chosen, startPositionMs = 0L)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isBuffering = false,
                    errorMessage = err.message ?: "Unable to resolve stream"
                )
            }

            runCatching {
                val related = repository.loadRelatedVideos(video.videoId)
                _uiState.value = _uiState.value.copy(relatedVideos = related)
            }
        }
    }

    fun selectQuality(option: StreamOption) {
        val current = _uiState.value.currentVideo ?: return
        val stream = _uiState.value.resolvedStream ?: return
        val pos = exoPlayer.currentPosition
        _uiState.value = _uiState.value.copy(selectedQuality = option, isAudioOnlyMode = false)
        prepareMediaSource(current, stream, option, startPositionMs = pos)
    }

    fun toggleAudioOnlyMode(enabled: Boolean) {
        val current = _uiState.value.currentVideo ?: return
        val stream = _uiState.value.resolvedStream ?: return
        val pos = exoPlayer.currentPosition
        _uiState.value = _uiState.value.copy(isAudioOnlyMode = enabled)
        prepareMediaSource(current, stream, _uiState.value.selectedQuality, startPositionMs = pos)
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        _uiState.value = _uiState.value.copy(playbackSpeed = speed)
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
        _uiState.value = _uiState.value.copy(positionMs = positionMs)
    }

    fun playNextRelated() {
        val next = _uiState.value.relatedVideos.firstOrNull() ?: return
        playVideo(next, _uiState.value.selectedQuality?.height ?: 720)
    }

    private fun prepareMediaSource(
        video: VideoItem,
        stream: ResolvedStream,
        option: StreamOption?,
        startPositionMs: Long
    ) {
        val metadata = MediaMetadata.Builder()
            .setTitle(video.title)
            .setArtist(video.channelName)
            .setArtworkUri(Uri.parse(video.thumbnailUrl))
            .build()

        val audioOnly = _uiState.value.isAudioOnlyMode && !stream.audioOnlyUrl.isNullOrBlank()
        val mediaSource = when {
            audioOnly -> {
                val item = MediaItem.Builder()
                    .setUri(stream.audioOnlyUrl!!)
                    .setMediaId(video.videoId)
                    .setMediaMetadata(metadata)
                    .build()
                ProgressiveMediaSource.Factory(httpFactory).createMediaSource(item)
            }
            stream.isLive && !stream.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setUri(stream.hlsUrl)
                    .setMediaId(video.videoId)
                    .setMediaMetadata(metadata)
                    .build()
                HlsMediaSource.Factory(httpFactory).createMediaSource(item)
            }
            option != null && !option.isMuxed && !option.audioUrl.isNullOrBlank() -> {
                val videoItem = MediaItem.Builder()
                    .setUri(option.videoUrl)
                    .setMediaId(video.videoId)
                    .setMediaMetadata(metadata)
                    .build()
                val audioItem = MediaItem.fromUri(option.audioUrl)
                val vSource = ProgressiveMediaSource.Factory(httpFactory).createMediaSource(videoItem)
                val aSource = ProgressiveMediaSource.Factory(httpFactory).createMediaSource(audioItem)
                MergingMediaSource(vSource, aSource)
            }
            option != null -> {
                val item = MediaItem.Builder()
                    .setUri(option.videoUrl)
                    .setMediaId(video.videoId)
                    .setMediaMetadata(metadata)
                    .build()
                ProgressiveMediaSource.Factory(httpFactory).createMediaSource(item)
            }
            !stream.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setUri(stream.hlsUrl)
                    .setMediaId(video.videoId)
                    .setMediaMetadata(metadata)
                    .build()
                HlsMediaSource.Factory(httpFactory).createMediaSource(item)
            }
            else -> return
        }

        exoPlayer.setMediaSource(mediaSource, startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun release() {
        sleepTimerManager.cancel()
        equalizerController.release()
        exoPlayer.release()
    }
}
