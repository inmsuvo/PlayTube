package com.suvo.playtube.player

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import android.os.Build
import android.content.Context
import android.app.NotificationManager
import android.app.NotificationChannel
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.suvo.playtube.MainActivity
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        val app = PlayTubeApp.instance
        val controller = app.playerController

        ensureSleepTimerChannel()
        serviceScope.launch {
            controller.sleepTimerManager.state.collect { sleep ->
                updateSleepTimerNotification(sleep)
            }
        }

        val forwardingPlayer = object : ForwardingPlayer(controller.exoPlayer) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean = true
            override fun hasPreviousMediaItem(): Boolean = true

            override fun seekToNext() = controller.playNextRelated()
            override fun seekToNextMediaItem() = controller.playNextRelated()
            override fun seekToPrevious() = controller.playPrevious()
            override fun seekToPreviousMediaItem() = controller.playPrevious()
        }

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val favCommand = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)

        mediaLibrarySession = MediaLibrarySession.Builder(
            this,
            forwardingPlayer,
            object : MediaLibrarySession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controllerInfo: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                        .buildUpon()
                        .add(favCommand)
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(sessionCommands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controllerInfo: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    if (customCommand.customAction == ACTION_TOGGLE_FAVORITE) {
                        val current = controller.uiState.value.currentVideo
                        if (current != null) {
                            serviceScope.launch { app.preferences.toggleFavorite(current) }
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    return super.onCustomCommand(session, controllerInfo, customCommand, args)
                }
            }
        )
            .setSessionActivity(sessionActivity)
            .setCustomLayout(ImmutableList.of(buildHeartButton(false)))
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply {
                setSmallIcon(R.drawable.ic_launcher_foreground)
            }
        )

        setListener(object : MediaSessionService.Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                // Gracefully post/update media notification without crashing if system restricts FGS start
                mediaLibrarySession?.let { session ->
                    runCatching { super@PlaybackService.onUpdateNotification(session, false) }
                }
            }
        })

        controller.onPlaybackNotificationRefresh = { forceForeground ->
            mediaLibrarySession?.let { session ->
                serviceScope.launch {
                    runCatching {
                        onUpdateNotification(session, forceForeground || controller.hasActiveOrTransitioningPlayback())
                    }
                }
            }
        }

        serviceScope.launch {
            var lastVideoId: String? = null
            var lastPlaying = false
            combine(controller.uiState, app.preferences.favoritesFlow) { playback, favs ->
                Triple(playback.currentVideo?.videoId, playback.isPlaying, playback.currentVideo?.videoId != null && favs.any { it.videoId == playback.currentVideo.videoId })
            }.collect { (curId, isPlaying, isFav) ->
                val session = mediaLibrarySession ?: return@collect
                session.setCustomLayout(ImmutableList.of(buildHeartButton(isFav)))
                if (curId != null && (curId != lastVideoId || (isPlaying && !lastPlaying))) {
                    lastVideoId = curId
                    lastPlaying = isPlaying
                    runCatching {
                        onUpdateNotification(session, isPlaying || controller.hasActiveOrTransitioningPlayback())
                    }
                } else {
                    lastPlaying = isPlaying
                }
            }
        }
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        val controller = PlayTubeApp.instance.playerController
        val keepForeground = startInForegroundRequired || controller.hasActiveOrTransitioningPlayback()
        runCatching {
            super.onUpdateNotification(session, keepForeground)
        }.onFailure {
            // Fallback to non-foreground notification update if background FGS restriction fires
            runCatching { super.onUpdateNotification(session, false) }
        }
    }

    private fun buildHeartButton(isFavorite: Boolean): CommandButton {
        return CommandButton.Builder()
            .setDisplayName(if (isFavorite) "Unlike" else "Favorite")
            .setIconResId(if (isFavorite) R.drawable.ic_fav_filled else R.drawable.ic_fav_outline)
            .setSessionCommand(SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaLibrarySession

    override fun onTaskRemoved(rootIntent: Intent?) {
        // App swiped away from recents: stop playback completely and shut the service down,
        // so music never keeps playing without the app.
        val controller = PlayTubeApp.instance.playerController
        controller.sleepTimerManager.cancel()
        controller.stopAndClear()
        mediaLibrarySession?.player?.pause()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(SLEEP_NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        PlayTubeApp.instance.playerController.onPlaybackNotificationRefresh = null
        serviceScope.cancel()
        mediaLibrarySession?.release()
        mediaLibrarySession = null
        super.onDestroy()
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL_SLEEP_TIMER) {
            PlayTubeApp.instance.playerController.sleepTimerManager.cancel()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun ensureSleepTimerChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(SLEEP_CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    SLEEP_CHANNEL_ID,
                    "Sleep Timer",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Live countdown while sleep timer is active"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun updateSleepTimerNotification(sleep: SleepTimerState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!sleep.active) {
            nm.cancel(SLEEP_NOTIFICATION_ID)
            return
        }
        val text = if (sleep.stopAtEndOfVideo) {
            "Playback will stop after current video"
        } else {
            val mins = sleep.remainingSeconds / 60L
            val secs = sleep.remainingSeconds % 60L
            String.format("%02d:%02d remaining", mins, secs)
        }
        val openIntent = PendingIntent.getActivity(
            this,
            901,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = PendingIntent.getService(
            this,
            902,
            Intent(this, PlaybackService::class.java).setAction(ACTION_CANCEL_SLEEP_TIMER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, SLEEP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("PlayTube Sleep Timer")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, "Cancel", cancelIntent)
            .build()
        runCatching { nm.notify(SLEEP_NOTIFICATION_ID, notif) }
    }

    companion object {
        private const val SLEEP_CHANNEL_ID = "playtube_sleep_timer"
        private const val SLEEP_NOTIFICATION_ID = 4092
        private const val ACTION_CANCEL_SLEEP_TIMER = "com.suvo.playtube.CANCEL_SLEEP_TIMER"
        const val ACTION_TOGGLE_FAVORITE = "com.suvo.playtube.TOGGLE_FAVORITE"
    }
}
