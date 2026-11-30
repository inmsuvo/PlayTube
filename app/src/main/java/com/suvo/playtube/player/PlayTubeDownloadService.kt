package com.suvo.playtube.player

import android.app.Notification
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import com.suvo.playtube.R
import com.suvo.playtube.data.model.DownloadRecord
import com.suvo.playtube.data.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
object PlayTubeDownloadHub {
    const val CHANNEL_ID = "playtube_downloads"

    @Volatile
    private var downloadManager: DownloadManager? = null

    private val _downloads = MutableStateFlow<List<DownloadRecord>>(emptyList())
    val downloads: StateFlow<List<DownloadRecord>> = _downloads.asStateFlow()

    fun getManager(context: Context): DownloadManager {
        return downloadManager ?: synchronized(this) {
            downloadManager ?: run {
                val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
                val cacheDir = File(context.applicationContext.getExternalFilesDir(null), "playtube_downloads")
                val cache = SimpleCache(cacheDir, NoOpCacheEvictor(), dbProvider)
                val httpFactory = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
                DownloadManager(
                    context.applicationContext,
                    dbProvider,
                    cache,
                    httpFactory,
                    Executors.newFixedThreadPool(3)
                ).apply {
                    maxParallelDownloads = 3
                    addListener(object : DownloadManager.Listener {
                        override fun onDownloadChanged(
                            downloadManager: DownloadManager,
                            download: Download,
                            finalException: Exception?
                        ) {
                            refreshList(downloadManager)
                        }

                        override fun onDownloadRemoved(
                            downloadManager: DownloadManager,
                            download: Download
                        ) {
                            refreshList(downloadManager)
                        }
                    })
                    refreshList(this)
                }.also { downloadManager = it }
            }
        }
    }

    fun enqueueDownload(context: Context, video: VideoItem, streamUrl: String) {
        val meta = "${video.title}||${video.channelName}||${video.thumbnailUrl}".toByteArray()
        val request = DownloadRequest.Builder(video.videoId, Uri.parse(streamUrl))
            .setData(meta)
            .build()
        DownloadService.sendAddDownload(
            context,
            PlayTubeDownloadService::class.java,
            request,
            false
        )
    }

    fun removeDownload(context: Context, videoId: String) {
        DownloadService.sendRemoveDownload(
            context,
            PlayTubeDownloadService::class.java,
            videoId,
            false
        )
    }

    private fun refreshList(manager: DownloadManager) {
        val items = mutableListOf<DownloadRecord>()
        manager.downloadIndex.getDownloads().use { cursor ->
            while (cursor.moveToNext()) {
                val dl = cursor.download
                val parts = dl.request.data.decodeToString().split("||")
                items += DownloadRecord(
                    videoId = dl.request.id,
                    title = parts.getOrElse(0) { dl.request.id },
                    channelName = parts.getOrElse(1) { "YouTube" },
                    thumbnailUrl = parts.getOrElse(2) { "https://i.ytimg.com/vi/${dl.request.id}/hqdefault.jpg" },
                    streamUrl = dl.request.uri.toString(),
                    state = dl.state,
                    percentDownloaded = dl.percentDownloaded.coerceIn(0f, 100f),
                    bytesDownloaded = dl.bytesDownloaded
                )
            }
        }
        _downloads.value = items
    }
}

@OptIn(UnstableApi::class)
class PlayTubeDownloadService : DownloadService(
    NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    PlayTubeDownloadHub.CHANNEL_ID,
    R.string.download_channel_name,
    0
) {
    override fun getDownloadManager(): DownloadManager = PlayTubeDownloadHub.getManager(this)

    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        val helper = DownloadNotificationHelper(this, PlayTubeDownloadHub.CHANNEL_ID)
        return helper.buildProgressNotification(
            this,
            android.R.drawable.stat_sys_download,
            null,
            "Downloading ${downloads.size} item(s)",
            downloads,
            notMetRequirements
        )
    }

    companion object {
        private const val NOTIFICATION_ID = 4022
    }
}
