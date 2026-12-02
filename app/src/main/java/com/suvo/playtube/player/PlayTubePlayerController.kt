package com.suvo.playtube.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackProgress(
    val positionMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val durationMs: Long = 0L
)

data class PlaybackUiState(
    val currentVideo: VideoItem? = null,
    val resolvedStream: ResolvedStream? = null,
    val selectedQuality: StreamOption? = null,
    val relatedVideos: List<VideoItem> = emptyList(),
    val isRelatedLoading: Boolean = false,
    val canPlayPrevious: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isAudioOnlyMode: Boolean = false,
    val positionMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val cacheBytesUsed: Long = 0L,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class PlayTubePlayerController(
    context: Context,
    private val repository: PlayTubeRepository
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var playJob: Job? = null
    private var fallbackAttempted = false
    private val historyStack = ArrayDeque<VideoItem>()
    private val manualQueue = ArrayDeque<VideoItem>()

    val equalizerController = EqualizerController(appContext)
    val beatAnalyzer = BeatAnalyzer()
    var onWatchProgress: ((VideoItem, Long, Long) -> Unit)? = null
    private var telemetryTickCount = 0


    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(30_000, 90_000, 1_500, 3_000)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    // Custom renderers factory: inserts the 12-band EQ / limiter DSP into the audio pipeline.
    private val renderersFactory = object : DefaultRenderersFactory(appContext) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean
        ): AudioSink = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
            .setAudioProcessors(arrayOf<AudioProcessor>(equalizerController.processor))
            .build()
    }

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext, renderersFactory)
        .setLoadControl(loadControl)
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

    private val _progressState = MutableStateFlow(PlaybackProgress())
    val progressState: StateFlow<PlaybackProgress> = _progressState.asStateFlow()

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _uiState.value = _uiState.value.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                )
                _progressState.value = _progressState.value.copy(durationMs = exoPlayer.duration.coerceAtLeast(0L))
                if (playbackState == Player.STATE_ENDED) {
                    if (!sleepTimerManager.onVideoEnded()) {
                        playNextRelated()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val current = _uiState.value.currentVideo
                val stream = _uiState.value.resolvedStream
                if (!fallbackAttempted && current != null && stream != null) {
                    fallbackAttempted = true
                    val muxed = stream.videoOptions.firstOrNull { it.isMuxed }
                    if (muxed != null && muxed != _uiState.value.selectedQuality) {
                        _uiState.value = _uiState.value.copy(selectedQuality = muxed, errorMessage = null)
                        prepareMediaSource(current, stream, muxed, exoPlayer.currentPosition.coerceAtLeast(0L))
                        return
                    }
                    if (!stream.hlsUrl.isNullOrBlank()) {
                        prepareHlsOnly(current, stream, exoPlayer.currentPosition.coerceAtLeast(0L))
                        return
                    }
                    if (!stream.audioOnlyUrl.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(isAudioOnlyMode = true, errorMessage = null)
                        prepareMediaSource(current, stream, null, exoPlayer.currentPosition.coerceAtLeast(0L))
                        return
                    }
                }
                _uiState.value = _uiState.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Playback failed (${error.errorCodeName}). Tap Retry."
                )
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                beatAnalyzer.onSessionChanged(audioSessionId)
            }
        })

        scope.launch {
            while (true) {
                if (_uiState.value.currentVideo != null) {
                    val posMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val durMs = exoPlayer.duration.coerceAtLeast(0L)
                    _progressState.value = PlaybackProgress(
                        positionMs = posMs,
                        bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L),
                        durationMs = durMs
                    )
                    telemetryTickCount++
                    if (exoPlayer.isPlaying && telemetryTickCount % 12 == 0) {
                        _uiState.value.currentVideo?.let { cur ->
                            onWatchProgress?.invoke(cur, durMs / 1000L, posMs / 1000L)
                        }
                    }
                }
                delay(400L)
            }
        }
    }

    fun playPlaylist(videos: List<VideoItem>, startIndex: Int = 0, preferredQualityHeight: Int = 720) {
        if (videos.isEmpty()) return
        manualQueue.clear()
        videos.drop(startIndex + 1).forEach { manualQueue.addLast(it) }
        playVideo(videos[startIndex.coerceIn(videos.indices)], preferredQualityHeight)
    }

    fun playVideo(
        video: VideoItem,
        preferredQualityHeight: Int = 720,
        forceRefresh: Boolean = false,
        pushHistory: Boolean = true
    ) {
        _uiState.value.currentVideo?.let { prev ->
            val pDur = exoPlayer.duration.coerceAtLeast(0L) / 1000L
            val pPos = exoPlayer.currentPosition.coerceAtLeast(0L) / 1000L
            onWatchProgress?.invoke(prev, pDur, pPos)
        }
        if (pushHistory) {
            _uiState.value.currentVideo?.takeIf { it.videoId != video.videoId }?.let { prev ->
                historyStack.addLast(prev)
                if (historyStack.size > 30) historyStack.removeFirst()
            }
        }

        playJob?.cancel()
        fallbackAttempted = false
        exoPlayer.stop()
        val hasManualQueue = manualQueue.isNotEmpty()
        _progressState.value = PlaybackProgress()
        _uiState.value = _uiState.value.copy(
            currentVideo = video,
            isBuffering = true,
            isRelatedLoading = !hasManualQueue,
            relatedVideos = if (hasManualQueue) manualQueue.toList() else emptyList(),
            canPlayPrevious = historyStack.isNotEmpty(),
            positionMs = 0L,
            bufferedMs = 0L,
            durationMs = 0L,
            errorMessage = null
        )

        playJob = scope.launch {
            var streamRelated: List<VideoItem> = emptyList()
            runCatching {
                val stream = repository.resolveStream(video.videoId, forceRefresh = forceRefresh)
                streamRelated = stream.relatedVideos
                val chosen = stream.videoOptions.firstOrNull { it.height <= preferredQualityHeight }
                    ?: stream.videoOptions.firstOrNull { it.isMuxed }
                    ?: stream.videoOptions.lastOrNull()

                _uiState.value = _uiState.value.copy(
                    resolvedStream = stream,
                    selectedQuality = chosen,
                    relatedVideos = if (manualQueue.isNotEmpty()) manualQueue.toList() else streamRelated
                )
                prepareMediaSource(video, stream, chosen, startPositionMs = 0L)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isBuffering = false,
                    errorMessage = err.message ?: "Unable to resolve YouTube stream"
                )
            }

            if (manualQueue.isEmpty()) {
                runCatching {
                    val related = repository.loadRelatedVideos(video, streamRelated)
                    _uiState.value = _uiState.value.copy(
                        relatedVideos = related,
                        isRelatedLoading = false
                    )
                }.onFailure {
                    _uiState.value = _uiState.value.copy(isRelatedLoading = false)
                }
            } else {
                _uiState.value = _uiState.value.copy(isRelatedLoading = false)
            }
        }
    }

    fun retryCurrent() {
        val video = _uiState.value.currentVideo ?: return
        playVideo(video, _uiState.value.selectedQuality?.height ?: 720, forceRefresh = true, pushHistory = false)
    }

    fun selectQuality(option: StreamOption) {
        val current = _uiState.value.currentVideo ?: return
        val stream = _uiState.value.resolvedStream ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        fallbackAttempted = false
        _uiState.value = _uiState.value.copy(selectedQuality = option, isAudioOnlyMode = false, errorMessage = null)
        prepareMediaSource(current, stream, option, startPositionMs = pos)
    }

    fun toggleAudioOnlyMode(enabled: Boolean) {
        val current = _uiState.value.currentVideo ?: return
        val stream = _uiState.value.resolvedStream ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        _uiState.value = _uiState.value.copy(isAudioOnlyMode = enabled, errorMessage = null)
        prepareMediaSource(current, stream, _uiState.value.selectedQuality, startPositionMs = pos)
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        _uiState.value = _uiState.value.copy(playbackSpeed = speed)
    }


    fun flushWatchProgress() {
        val cur = _uiState.value.currentVideo ?: return
        val durSec = exoPlayer.duration.coerceAtLeast(0L) / 1000L
        val posSec = exoPlayer.currentPosition.coerceAtLeast(0L) / 1000L
        onWatchProgress?.invoke(cur, durSec, posSec)
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) { flushWatchProgress(); exoPlayer.pause() } else exoPlayer.play()
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(clamped)
        _progressState.value = _progressState.value.copy(
            positionMs = clamped,
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
        )
    }

    fun seekBy(deltaMs: Long) = seekTo(exoPlayer.currentPosition + deltaMs)

    fun playPrevious() {
        if (exoPlayer.currentPosition > 4000L) {
            seekTo(0L)
            return
        }
        val prev = historyStack.removeLastOrNull() ?: return
        playVideo(prev, _uiState.value.selectedQuality?.height ?: 720, pushHistory = false)
    }

    fun playNextRelated() {
        val queued = manualQueue.removeFirstOrNull()
        val next = queued ?: _uiState.value.relatedVideos.firstOrNull() ?: return
        playVideo(next, _uiState.value.selectedQuality?.height ?: 720, pushHistory = true)
    }

    fun stopAndClear() {
        flushWatchProgress()
        playJob?.cancel()
        manualQueue.clear()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _uiState.value = PlaybackUiState()
    }

    private fun buildCachedFactory(userAgent: String): DataSource.Factory {
        val upstream = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(true)
        return DataSource.Factory { YoutubeChunkedDataSource(upstream.createDataSource()) }
    }

    private fun prepareHlsOnly(video: VideoItem, stream: ResolvedStream, startPositionMs: Long) {
        val hls = stream.hlsUrl ?: return
        val factory = buildCachedFactory(stream.userAgent)
        val metadata = MediaMetadata.Builder()
            .setTitle(video.title)
            .setArtist(video.channelName)
            .setArtworkUri(Uri.parse(video.thumbnailUrl))
            .build()
        val item = MediaItem.Builder().setUri(hls).setMediaId(video.videoId).setMediaMetadata(metadata).build()
        exoPlayer.setMediaSource(HlsMediaSource.Factory(factory).createMediaSource(item), startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    private fun prepareMediaSource(
        video: VideoItem,
        stream: ResolvedStream,
        option: StreamOption?,
        startPositionMs: Long
    ) {
        val ua = option?.userAgent?.ifBlank { stream.userAgent } ?: stream.userAgent
        val cachedFactory = buildCachedFactory(ua)
        val metadata = MediaMetadata.Builder()
            .setTitle(video.title)
            .setArtist(video.channelName)
            .setArtworkUri(Uri.parse(video.thumbnailUrl))
            .build()

        val audioOnlyUrl = stream.audioOnlyUrl
        val audioOnly = _uiState.value.isAudioOnlyMode && !audioOnlyUrl.isNullOrBlank()
        val mediaSource = when {
            audioOnly && !audioOnlyUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setUri(audioOnlyUrl)
                    .setMediaId(video.videoId)
                    .setCustomCacheKey("${video.videoId}_audio")
                    .setMediaMetadata(metadata)
                    .build()
                ProgressiveMediaSource.Factory(cachedFactory).createMediaSource(item)
            }
            stream.isLive && !stream.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder().setUri(stream.hlsUrl).setMediaId(video.videoId).setMediaMetadata(metadata).build()
                HlsMediaSource.Factory(cachedFactory).createMediaSource(item)
            }
            option != null && !option.isMuxed && !option.audioUrl.isNullOrBlank() -> {
                val videoItem = MediaItem.Builder()
                    .setUri(option.videoUrl)
                    .setMediaId(video.videoId)
                    .setCustomCacheKey("${video.videoId}_v_${option.height}")
                    .setMediaMetadata(metadata)
                    .build()
                val audioItem = MediaItem.Builder()
                    .setUri(option.audioUrl)
                    .setCustomCacheKey("${video.videoId}_audio")
                    .build()
                val vSource = ProgressiveMediaSource.Factory(cachedFactory).createMediaSource(videoItem)
                val aSource = ProgressiveMediaSource.Factory(cachedFactory).createMediaSource(audioItem)
                MergingMediaSource(vSource, aSource)
            }
            option != null -> {
                val item = MediaItem.Builder()
                    .setUri(option.videoUrl)
                    .setMediaId(video.videoId)
                    .setCustomCacheKey("${video.videoId}_m_${option.height}")
                    .setMediaMetadata(metadata)
                    .build()
                ProgressiveMediaSource.Factory(cachedFactory).createMediaSource(item)
            }
            !stream.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder().setUri(stream.hlsUrl).setMediaId(video.videoId).setMediaMetadata(metadata).build()
                HlsMediaSource.Factory(cachedFactory).createMediaSource(item)
            }
            else -> {
                _uiState.value = _uiState.value.copy(isBuffering = false, errorMessage = "No playable format available.")
                return
            }
        }

        exoPlayer.setMediaSource(mediaSource, startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun release() {
        sleepTimerManager.cancel()
        exoPlayer.release()
    }
}


@OptIn(UnstableApi::class)
private class YoutubeChunkedDataSource(
    private val upstream: DataSource,
    private val chunkSizeBytes: Long = 2L * 1024L * 1024L
) : BaseDataSource(/* isNetwork = */ true) {

    private var baseSpec: DataSpec? = null
    private var currentPos: Long = 0L
    private var totalRemaining: Long = C.LENGTH_UNSET.toLong()
    private var chunkRemaining: Long = 0L
    private var isChunkedMode: Boolean = false
    private var upstreamOpened: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        val uriStr = dataSpec.uri.toString()
        val isGoogleVideo = uriStr.contains("googlevideo.com", ignoreCase = true) && !uriStr.contains(".m3u8", ignoreCase = true)
        if (!isGoogleVideo) {
            isChunkedMode = false
            upstreamOpened = true
            return upstream.open(dataSpec)
        }

        isChunkedMode = true
        baseSpec = dataSpec
        currentPos = dataSpec.position
        totalRemaining = dataSpec.length
        openNextChunk()
        return totalRemaining
    }

    private fun openNextChunk(): Boolean {
        if (upstreamOpened) {
            runCatching { upstream.close() }
            upstreamOpened = false
        }
        val spec = baseSpec ?: return false
        if (totalRemaining == 0L) return false

        val requestLen = if (totalRemaining == C.LENGTH_UNSET.toLong()) {
            chunkSizeBytes
        } else {
            minOf(chunkSizeBytes, totalRemaining)
        }
        val chunkSpec = spec.buildUpon()
            .setPosition(currentPos)
            .setLength(requestLen)
            .build()

        val openedLen = upstream.open(chunkSpec)
        upstreamOpened = true
        chunkRemaining = if (openedLen == C.LENGTH_UNSET.toLong()) requestLen else openedLen
        return chunkRemaining > 0L
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (!isChunkedMode) return upstream.read(buffer, offset, length)
        if (length == 0) return 0
        if (totalRemaining == 0L) return C.RESULT_END_OF_INPUT

        if (chunkRemaining <= 0L) {
            if (!openNextChunk()) return C.RESULT_END_OF_INPUT
        }

        val toRead = minOf(length.toLong(), chunkRemaining).toInt()
        val bytesRead = upstream.read(buffer, offset, toRead)
        if (bytesRead == C.RESULT_END_OF_INPUT) {
            if (chunkRemaining > 0L && totalRemaining == C.LENGTH_UNSET.toLong()) {
                totalRemaining = 0L
                return C.RESULT_END_OF_INPUT
            }
            if (!openNextChunk()) return C.RESULT_END_OF_INPUT
            val retryRead = upstream.read(buffer, offset, minOf(length.toLong(), chunkRemaining).toInt())
            if (retryRead <= 0) return C.RESULT_END_OF_INPUT
            advance(retryRead)
            return retryRead
        }
        if (bytesRead > 0) {
            advance(bytesRead)
        }
        return bytesRead
    }

    private fun advance(bytesRead: Int) {
        currentPos += bytesRead
        chunkRemaining -= bytesRead
        if (totalRemaining != C.LENGTH_UNSET.toLong()) {
            totalRemaining = (totalRemaining - bytesRead).coerceAtLeast(0L)
        }
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): MutableMap<String, MutableList<String>> = upstream.responseHeaders

    override fun close() {
        if (upstreamOpened) {
            runCatching { upstream.close() }
            upstreamOpened = false
        }
        baseSpec = null
    }
}
