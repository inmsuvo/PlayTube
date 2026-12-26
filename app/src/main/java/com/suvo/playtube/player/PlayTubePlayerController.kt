package com.suvo.playtube.player

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.MimeTypes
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
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import com.suvo.playtube.data.foryou.ForYouFeedMixer
import com.suvo.playtube.data.model.ResolvedStream
import com.suvo.playtube.data.model.StreamOption
import com.suvo.playtube.data.extras.LyricsResult
import com.suvo.playtube.data.extras.SponsorSegment
import com.suvo.playtube.data.extras.SuvoExtrasClient
import com.suvo.playtube.data.model.CaptionTrack
import com.suvo.playtube.data.model.RepeatModeOption
import com.suvo.playtube.data.model.SpatialAudioMode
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
    val dislikeCount: Long = -1L,
    val sponsorSegments: List<SponsorSegment> = emptyList(),
    val lastSkippedSponsorLabel: String? = null,
    val lyricsResult: LyricsResult? = null,
    val isLyricsLoading: Boolean = false,
    val captionsEnabled: Boolean = false,
    val selectedCaption: CaptionTrack? = null,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val playbackPitch: Float = 1f,
    val slowedReverbActive: Boolean = false,
    val resumedFromMs: Long? = null,
    val manualQueueCount: Int = 0,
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
    private var playbackRequestSeq: Long = 0L
    @Volatile
    var isTransitioningTrack: Boolean = false
        private set
    private var fallbackAttempted = false
    private val historyStack = ArrayDeque<VideoItem>()
    private val manualQueue = ArrayDeque<VideoItem>()
    private val sessionPlayedIds = LinkedHashSet<String>()
    @Volatile var upNextExtrasProvider: (() -> List<VideoItem>)? = null

    val equalizerController = EqualizerController(appContext)
    val beatAnalyzer = BeatAnalyzer()
    val extrasClient = SuvoExtrasClient()
    @Volatile var sponsorBlockEnabled: Boolean = true
    @Volatile var returnYouTubeDislikeEnabled: Boolean = true
    @Volatile var deArrowEnabled: Boolean = false
    @Volatile var crossfadeSeconds: Int = 0
    @Volatile var preferredWifiQualityHeight: Int = 1080
    @Volatile var preferredMobileQualityHeight: Int = 480
    private var videoSpeed: Float = 1f
    private var audioSpeed: Float = 1f
    private var crossfadeOutStarted: Boolean = false
    @Volatile var autoplayEnabled: Boolean = true
    @Volatile var repeatModeOption: RepeatModeOption = RepeatModeOption.OFF

    fun setSpatialAudioMode(mode: SpatialAudioMode) {
        equalizerController.processor.spatialMode = when (mode) {
            SpatialAudioMode.OFF -> 0
            SpatialAudioMode.STUDIO -> 1
            SpatialAudioMode.CINEMA -> 2
        }
    }

    fun setReverbAmount(amount: Float) {
        equalizerController.processor.reverbAmount = amount.coerceIn(0f, 1f)
    }

    fun setHeadphoneProfile(id: String) {
        equalizerController.processor.headphoneCorrectionDb = SuvoHeadphoneProfiles.byId(id).bandsDb
    }

    fun setSkipSilence(enabled: Boolean) {
        exoPlayer.skipSilenceEnabled = enabled
    }

    fun setRepeatMode(mode: RepeatModeOption) {
        repeatModeOption = mode
        exoPlayer.repeatMode = if (mode == RepeatModeOption.REPEAT_ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _uiState.value = _uiState.value.copy(repeatMode = mode)
    }

    fun toggleSlowedReverb() {
        val next = !_uiState.value.slowedReverbActive
        if (next) {
            setPlaybackSpeedAndPitch(0.85f, 0.88f)
            setReverbAmount(0.48f)
        } else {
            setPlaybackSpeedAndPitch(1.0f, 1.0f)
            setReverbAmount(0f)
        }
        _uiState.value = _uiState.value.copy(slowedReverbActive = next)
    }

    fun setPlaybackSpeedAndPitch(speed: Float, pitch: Float) {
        val clampedSpeed = speed.coerceIn(0.25f, 4.0f)
        val clampedPitch = pitch.coerceIn(0.5f, 2.0f)
        if (_uiState.value.isAudioOnlyMode) audioSpeed = clampedSpeed else videoSpeed = clampedSpeed
        exoPlayer.playbackParameters = PlaybackParameters(clampedSpeed, clampedPitch)
        _uiState.value = _uiState.value.copy(playbackSpeed = clampedSpeed, playbackPitch = clampedPitch)
    }

    fun cycleAbLoop(): String {
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val st = _uiState.value
        return when {
            st.abLoopStartMs == null -> {
                _uiState.value = st.copy(abLoopStartMs = pos, abLoopEndMs = null)
                "Loop A set"
            }
            st.abLoopEndMs == null -> {
                val endPos = maxOf(pos, st.abLoopStartMs + 1000L)
                _uiState.value = st.copy(abLoopEndMs = endPos)
                "A-B Loop active"
            }
            else -> {
                _uiState.value = st.copy(abLoopStartMs = null, abLoopEndMs = null)
                "A-B Loop off"
            }
        }
    }

    fun selectCaptionTrack(track: CaptionTrack?) {
        val current = _uiState.value.currentVideo ?: return
        val stream = _uiState.value.resolvedStream ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        _uiState.value = _uiState.value.copy(
            captionsEnabled = track != null,
            selectedCaption = track
        )
        prepareMediaSource(current, stream, _uiState.value.selectedQuality, startPositionMs = pos)
    }

    fun toggleCaptions(): String {
        val stream = _uiState.value.resolvedStream ?: return "No captions"
        val tracks = stream.captionTracks
        if (tracks.isEmpty()) return "No captions available"
        return if (_uiState.value.captionsEnabled) {
            selectCaptionTrack(null)
            "CC Off"
        } else {
            val preferred = tracks.firstOrNull { it.languageCode.startsWith("en", ignoreCase = true) } ?: tracks.first()
            selectCaptionTrack(preferred)
            "CC: ${preferred.label}"
        }
    }

    fun setVocalRemover(enabled: Boolean) {
        equalizerController.processor.vocalRemoverEnabled = enabled
    }

    fun isVocalRemoverEnabled(): Boolean = equalizerController.processor.vocalRemoverEnabled

    fun effectivePreferredQualityHeight(): Int {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        return if (isWifi) preferredWifiQualityHeight else preferredMobileQualityHeight
    }
    private val skippedSegmentKeys = HashSet<String>()
    var onWatchProgress: ((VideoItem, Long, Long) -> Unit)? = null
    var onPlaybackNotificationRefresh: ((forceForeground: Boolean) -> Unit)? = null
    private var telemetryTickCount = 0

    fun hasActiveOrTransitioningPlayback(): Boolean {
        return isTransitioningTrack || _uiState.value.currentVideo != null &&
            (exoPlayer.isPlaying || exoPlayer.playWhenReady || _uiState.value.isBuffering)
    }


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
                if (playbackState == Player.STATE_ENDED) {
                    if (!sleepTimerManager.onVideoEnded()) {
                        when {
                            repeatModeOption == RepeatModeOption.REPEAT_ONE -> {
                                seekTo(0L)
                                exoPlayer.play()
                            }
                            autoplayEnabled || repeatModeOption == RepeatModeOption.REPEAT_ALL -> {
                                playNextRelated()
                            }
                        }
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
                    _uiState.value = _uiState.value.copy(
                        positionMs = posMs,
                        bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L),
                        durationMs = durMs,
                        cacheBytesUsed = 0L
                    )
                    telemetryTickCount++
                    val abStart = _uiState.value.abLoopStartMs
                    val abEnd = _uiState.value.abLoopEndMs
                    if (abStart != null && abEnd != null && exoPlayer.isPlaying && posMs >= abEnd) {
                        seekTo(abStart)
                    }
                    val cfSec = crossfadeSeconds
                    if (cfSec > 0 && exoPlayer.isPlaying && durMs > (cfSec * 2000L + 2000L)) {
                        val remainingMs = durMs - posMs
                        val cfMs = cfSec * 1000L
                        if (remainingMs in 1L..cfMs) {
                            crossfadeOutStarted = true
                            val vol = (remainingMs.toFloat() / cfMs.toFloat()).coerceIn(0.05f, 1f)
                            if (!sleepTimerManager.state.value.active) exoPlayer.volume = vol
                        } else if (posMs < cfMs && crossfadeOutStarted) {
                            val vol = (posMs.toFloat() / cfMs.toFloat()).coerceIn(0.15f, 1f)
                            if (!sleepTimerManager.state.value.active) exoPlayer.volume = vol
                            if (posMs >= cfMs - 400L) {
                                crossfadeOutStarted = false
                                if (!sleepTimerManager.state.value.active) exoPlayer.volume = 1f
                            }
                        } else if (!sleepTimerManager.state.value.active && exoPlayer.volume < 0.99f && !crossfadeOutStarted) {
                            exoPlayer.volume = 1f
                        }
                    }
                    if (sponsorBlockEnabled && exoPlayer.isPlaying) {
                        val segments = _uiState.value.sponsorSegments
                        val hit = segments.firstOrNull { seg ->
                            val key = "${_uiState.value.currentVideo?.videoId}_${seg.startMs}_${seg.endMs}"
                            key !in skippedSegmentKeys && posMs >= seg.startMs && posMs < (seg.endMs - 400L)
                        }
                        if (hit != null) {
                            val key = "${_uiState.value.currentVideo?.videoId}_${hit.startMs}_${hit.endMs}"
                            skippedSegmentKeys.add(key)
                            seekTo(hit.endMs)
                            _uiState.value = _uiState.value.copy(lastSkippedSponsorLabel = "Skipped ${hit.displayLabel}")
                        }
                    }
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
        playVideo(
            video = videos[startIndex.coerceIn(videos.indices)],
            preferredQualityHeight = preferredQualityHeight,
            clearManualQueue = false
        )
    }

    fun playVideo(
        video: VideoItem,
        preferredQualityHeight: Int = 720,
        forceRefresh: Boolean = false,
        pushHistory: Boolean = true,
        clearManualQueue: Boolean = true,
        isAutoTransition: Boolean = false,
        initialSeekMs: Long = 0L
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
                if (prev.videoId.isNotBlank()) sessionPlayedIds.add(prev.videoId)
            }
        }
        if (video.videoId.isNotBlank()) {
            sessionPlayedIds.add(video.videoId)
            if (sessionPlayedIds.size > 150) {
                val keep = sessionPlayedIds.toList().takeLast(100)
                sessionPlayedIds.clear()
                sessionPlayedIds.addAll(keep)
            }
        }
        if (clearManualQueue) {
            manualQueue.clear()
        }

        val reqId = ++playbackRequestSeq
        playJob?.cancel()
        fallbackAttempted = false
        isTransitioningTrack = true

        // IMPORTANT: Do NOT call exoPlayer.stop() during track switches!
        // Entering STATE_IDLE during async stream resolution causes Media3's MediaNotificationManager
        // to stopForeground and dismiss the media notification while in the background, and Android 12+
        // then blocks restarting foreground notification when the next song begins playing.
        if (!isAutoTransition && exoPlayer.isPlaying) {
            exoPlayer.pause()
        }

        skippedSegmentKeys.clear()
        val safeResumeMs = initialSeekMs.coerceAtLeast(0L)
        val initialUpNext = if (manualQueue.isNotEmpty()) manualQueue.toList() else emptyList()
        _uiState.value = _uiState.value.copy(
            currentVideo = video,
            resolvedStream = null,
            relatedVideos = initialUpNext,
            isBuffering = true,
            isRelatedLoading = manualQueue.isEmpty(),
            canPlayPrevious = historyStack.isNotEmpty(),
            positionMs = safeResumeMs,
            bufferedMs = 0L,
            durationMs = 0L,
            dislikeCount = -1L,
            sponsorSegments = emptyList(),
            lastSkippedSponsorLabel = null,
            resumedFromMs = if (safeResumeMs >= 15_000L) safeResumeMs else null,
            manualQueueCount = manualQueue.size,
            lyricsResult = null,
            isLyricsLoading = false,
            abLoopStartMs = null,
            abLoopEndMs = null,
            selectedCaption = null,
            errorMessage = null
        )

        // Lazily fetch SponsorBlock segments & Return YouTube Dislike count in parallel
        scope.launch {
            if (sponsorBlockEnabled) {
                val segs = extrasClient.fetchSponsorSegments(video.videoId)
                if (reqId == playbackRequestSeq) {
                    _uiState.value = _uiState.value.copy(sponsorSegments = segs)
                }
            }
        }
        scope.launch {
            if (returnYouTubeDislikeEnabled) {
                val dislikes = extrasClient.fetchDislikeCount(video.videoId)
                if (reqId == playbackRequestSeq && dislikes >= 0L) {
                    _uiState.value = _uiState.value.copy(dislikeCount = dislikes)
                }
            }
        }
        scope.launch {
            if (deArrowEnabled) {
                val cleanTitle = extrasClient.fetchDeArrowTitle(video.videoId)
                if (reqId == playbackRequestSeq && !cleanTitle.isNullOrBlank()) {
                    val cur = _uiState.value.currentVideo
                    if (cur != null && cur.videoId == video.videoId) {
                        _uiState.value = _uiState.value.copy(currentVideo = cur.copy(title = cleanTitle))
                    }
                }
            }
        }
        onPlaybackNotificationRefresh?.invoke(true)

        playJob = scope.launch {
            var streamRelated: List<VideoItem> = emptyList()
            runCatching {
                val stream = repository.resolveStream(video.videoId, forceRefresh = forceRefresh)
                if (reqId != playbackRequestSeq) return@launch
                streamRelated = stream.relatedVideos
                    .filter { it.videoId.isNotBlank() && it.videoId != video.videoId }
                    .distinctBy { it.videoId }
                val mixedStreamRelated = if (manualQueue.isNotEmpty()) {
                    manualQueue.toList()
                } else {
                    ForYouFeedMixer.mixUpNextQueue(
                        currentVideoId = video.videoId,
                        youtubeRelated = streamRelated,
                        spotifyTracks = upNextExtrasProvider?.invoke().orEmpty(),
                        sessionPlayedIds = sessionPlayedIds.toSet()
                    )
                }
                val chosen = stream.videoOptions.firstOrNull { it.height <= preferredQualityHeight }
                    ?: stream.videoOptions.firstOrNull { it.isMuxed }
                    ?: stream.videoOptions.lastOrNull()

                _uiState.value = _uiState.value.copy(
                    resolvedStream = stream,
                    selectedQuality = chosen,
                    relatedVideos = mixedStreamRelated
                )
                prepareMediaSource(video, stream, chosen, startPositionMs = safeResumeMs)
            }.onFailure { err ->
                if (reqId != playbackRequestSeq) return@launch
                isTransitioningTrack = false
                _uiState.value = _uiState.value.copy(
                    isBuffering = false,
                    errorMessage = err.message ?: "Unable to resolve YouTube stream"
                )
            }

            if (reqId != playbackRequestSeq) return@launch

            if (manualQueue.isEmpty()) {
                runCatching {
                    val related = repository.loadRelatedVideos(video, streamRelated)
                    if (reqId != playbackRequestSeq) return@launch
                    val mixedRelated = ForYouFeedMixer.mixUpNextQueue(
                        currentVideoId = video.videoId,
                        youtubeRelated = related,
                        spotifyTracks = upNextExtrasProvider?.invoke().orEmpty(),
                        sessionPlayedIds = sessionPlayedIds.toSet()
                    )
                    _uiState.value = _uiState.value.copy(
                        relatedVideos = mixedRelated,
                        isRelatedLoading = false
                    )
                }.onFailure {
                    if (reqId != playbackRequestSeq) return@launch
                    _uiState.value = _uiState.value.copy(isRelatedLoading = false)
                }
            } else {
                _uiState.value = _uiState.value.copy(isRelatedLoading = false)
            }
        }
    }

    fun clearSponsorSkipToast() {
        _uiState.value = _uiState.value.copy(lastSkippedSponsorLabel = null)
    }

    fun clearResumeToast() {
        _uiState.value = _uiState.value.copy(resumedFromMs = null)
    }

    fun enqueuePlayNext(video: VideoItem) {
        if (video.videoId.isBlank() || video.videoId == _uiState.value.currentVideo?.videoId) return
        manualQueue.removeAll { it.videoId == video.videoId }
        manualQueue.addFirst(video)
        val remaining = _uiState.value.relatedVideos.filter { it.videoId != video.videoId }
        _uiState.value = _uiState.value.copy(
            relatedVideos = (listOf(video) + remaining).distinctBy { it.videoId },
            manualQueueCount = manualQueue.size
        )
    }

    fun enqueueLast(video: VideoItem) {
        if (video.videoId.isBlank() || video.videoId == _uiState.value.currentVideo?.videoId) return
        if (manualQueue.none { it.videoId == video.videoId }) {
            manualQueue.addLast(video)
        }
        val currentList = _uiState.value.relatedVideos
        val updated = if (currentList.any { it.videoId == video.videoId }) currentList else currentList + video
        _uiState.value = _uiState.value.copy(
            relatedVideos = updated.distinctBy { it.videoId },
            manualQueueCount = manualQueue.size
        )
    }

    fun removeFromQueue(videoId: String) {
        manualQueue.removeAll { it.videoId == videoId }
        _uiState.value = _uiState.value.copy(
            relatedVideos = _uiState.value.relatedVideos.filterNot { it.videoId == videoId },
            manualQueueCount = manualQueue.size
        )
    }

    fun shuffleUpNext() {
        if (manualQueue.size > 1) {
            val shuffled = manualQueue.toList().shuffled()
            manualQueue.clear()
            shuffled.forEach { manualQueue.addLast(it) }
        }
        val shuffledRel = _uiState.value.relatedVideos.shuffled()
        _uiState.value = _uiState.value.copy(
            relatedVideos = shuffledRel,
            manualQueueCount = manualQueue.size
        )
    }

    fun clearManualQueue() {
        manualQueue.clear()
        _uiState.value = _uiState.value.copy(manualQueueCount = 0)
    }

    fun loadLyricsForCurrent() {
        val cur = _uiState.value.currentVideo ?: return
        if (_uiState.value.lyricsResult != null || _uiState.value.isLyricsLoading) return
        val reqId = playbackRequestSeq
        _uiState.value = _uiState.value.copy(isLyricsLoading = true)
        scope.launch {
            val durSec = exoPlayer.duration.coerceAtLeast(0L) / 1000L
            val res = extrasClient.fetchLyrics(cur.videoId, cur.title, cur.channelName, durSec)
            if (reqId == playbackRequestSeq) {
                _uiState.value = _uiState.value.copy(lyricsResult = res, isLyricsLoading = false)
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
        val targetSpeed = if (enabled) audioSpeed else videoSpeed
        exoPlayer.playbackParameters = PlaybackParameters(targetSpeed)
        _uiState.value = _uiState.value.copy(
            isAudioOnlyMode = enabled,
            playbackSpeed = targetSpeed,
            errorMessage = null
        )
        prepareMediaSource(current, stream, _uiState.value.selectedQuality, startPositionMs = pos)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        if (_uiState.value.isAudioOnlyMode) audioSpeed = clamped else videoSpeed = clamped
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _uiState.value = _uiState.value.copy(playbackSpeed = clamped)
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
        _uiState.value = _uiState.value.copy(positionMs = clamped)
    }

    fun seekBy(deltaMs: Long) = seekTo(exoPlayer.currentPosition + deltaMs)

    fun playPrevious() {
        if (exoPlayer.currentPosition > 4000L) {
            seekTo(0L)
            return
        }
        val prev = historyStack.removeLastOrNull() ?: return
        playVideo(
            video = prev,
            preferredQualityHeight = _uiState.value.selectedQuality?.height ?: 720,
            pushHistory = false,
            clearManualQueue = false,
            isAutoTransition = true
        )
    }

    fun playNextRelated() {
        val currentId = _uiState.value.currentVideo?.videoId.orEmpty()
        var queued: VideoItem? = null
        while (manualQueue.isNotEmpty() && queued == null) {
            val cand = manualQueue.removeFirstOrNull()
            if (cand != null && cand.videoId.isNotBlank() && cand.videoId != currentId) {
                queued = cand
            }
        }
        val next = queued
            ?: _uiState.value.relatedVideos.firstOrNull {
                it.videoId.isNotBlank() && it.videoId != currentId && it.videoId !in sessionPlayedIds
            }
            ?: upNextExtrasProvider?.invoke().orEmpty().firstOrNull {
                it.videoId.isNotBlank() && it.videoId != currentId && it.videoId !in sessionPlayedIds
            }
            ?: _uiState.value.relatedVideos.firstOrNull {
                it.videoId.isNotBlank() && it.videoId != currentId
            }
            ?: return

        // Immediately advance the visible queue so pressing Next rapidly never repeats slot 0
        val remaining = if (queued != null) {
            manualQueue.toList()
        } else {
            _uiState.value.relatedVideos.filter { it.videoId != next.videoId && it.videoId != currentId }
        }
        _uiState.value = _uiState.value.copy(
            relatedVideos = remaining,
            manualQueueCount = manualQueue.size
        )

        playVideo(
            video = next,
            preferredQualityHeight = _uiState.value.selectedQuality?.height ?: 720,
            pushHistory = true,
            clearManualQueue = false,
            isAutoTransition = true
        )
    }

    fun stopAndClear() {
        flushWatchProgress()
        playbackRequestSeq++
        isTransitioningTrack = false
        playJob?.cancel()
        manualQueue.clear()
        sessionPlayedIds.clear()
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
        isTransitioningTrack = false
        onPlaybackNotificationRefresh?.invoke(true)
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

        val activeCaption = if (_uiState.value.captionsEnabled) {
            _uiState.value.selectedCaption
                ?: stream.captionTracks.firstOrNull { it.languageCode.startsWith("en", ignoreCase = true) }
                ?: stream.captionTracks.firstOrNull()
        } else null
        val finalSource = if (activeCaption != null && !audioOnly) {
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(activeCaption.baseUrl))
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLanguage(activeCaption.languageCode)
                .setLabel(activeCaption.label)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            val subSource = SingleSampleMediaSource.Factory(cachedFactory)
                .createMediaSource(subConfig, C.TIME_UNSET)
            MergingMediaSource(mediaSource, subSource)
        } else {
            mediaSource
        }
        exoPlayer.setMediaSource(finalSource, startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        isTransitioningTrack = false
        onPlaybackNotificationRefresh?.invoke(true)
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
