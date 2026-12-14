package com.mvtube.car

import android.app.Application
import com.mvtube.car.data.extractor.OkHttpDownloader
import com.mvtube.car.data.extractor.YouTubeRepository
import com.mvtube.car.data.local.MVtubeDatabase
import com.mvtube.car.player.PlayerController
import com.mvtube.car.telemetry.BoxTelemetryReporter
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class MVtubeApp : Application() {

    lateinit var database: MVtubeDatabase
        private set

    lateinit var repository: YouTubeRepository
        private set

    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        NewPipe.init(
            OkHttpDownloader.getInstance(),
            Localization("vi", "VN"),
            ContentCountry("VN")
        )

        database = MVtubeDatabase.getInstance(this)
        repository = YouTubeRepository()
        playerController = PlayerController(
            context = this,
            repository = repository,
            dao = database.dao()
        )

        BoxTelemetryReporter.init(this)
        BoxTelemetryReporter.reportAsync(this)
    }

    companion object {
        lateinit var instance: MVtubeApp
            private set
    }
}
