package com.suvo.playtube

import android.app.Application
import com.suvo.playtube.data.innertube.InnerTubeClient
import com.suvo.playtube.data.innertube.StreamResolver
import com.suvo.playtube.data.prefs.PlayTubePreferences
import com.suvo.playtube.data.repository.PlayTubeRepository
import com.suvo.playtube.player.PlayTubeDownloadHub
import com.suvo.playtube.player.PlayTubePlayerController

class PlayTubeApp : Application() {

    lateinit var innerTubeClient: InnerTubeClient
        private set
    lateinit var streamResolver: StreamResolver
        private set
    lateinit var repository: PlayTubeRepository
        private set
    lateinit var preferences: PlayTubePreferences
        private set
    lateinit var playerController: PlayTubePlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        innerTubeClient = InnerTubeClient()
        streamResolver = StreamResolver(innerTubeClient)
        repository = PlayTubeRepository(innerTubeClient, streamResolver)
        preferences = PlayTubePreferences(this)
        playerController = PlayTubePlayerController(this, repository)
        PlayTubeDownloadHub.getManager(this)
    }

    companion object {
        lateinit var instance: PlayTubeApp
            private set
    }
}
