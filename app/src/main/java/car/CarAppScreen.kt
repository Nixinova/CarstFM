package com.nixinova.carstfm.app.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.nixinova.carstfm.shared.repository.LastFmRepository
import com.nixinova.carstfm.shared.model.CurrentTrack
import com.nixinova.carstfm.shared.model.Result
import com.nixinova.carstfm.shared.model.Settings
import com.nixinova.carstfm.R
import com.nixinova.carstfm.app.adaptor.FileReader
import com.nixinova.carstfm.shared.adaptor.GenrhizomeAdaptor
import com.nixinova.carstfm.shared.display.GlanceDisplay
import com.nixinova.carstfm.shared.display.TrackDisplay
import com.nixinova.carstfm.shared.handler.HandlerData
import com.nixinova.carstfm.shared.handler.UiHandler
import com.nixinova.carstfm.shared.model.settings.BookmarkType
import com.nixinova.carstfm.shared.model.settings.BookmarksSetting

class CarAppScreen(
    carContext: CarContext,
    repository: LastFmRepository,
    private val settings: Settings
) : Screen(carContext) {
    private val data = HandlerData() // mutable contents
    private val fileReader = FileReader(carContext)

    private var genrhizome = GenrhizomeAdaptor { path: String -> fileReader.readFile(path) }

    init {
        UiHandler(repository, settings, ::invalidate, data)
    }

    override fun onGetTemplate(): Template {
        return createTemplate(data.currentTrackResult, data.playsResult, data.tagsResult)
    }

    private fun createTemplate(
        currentTrackResult: Result<CurrentTrack>?,
        playsResult: Result<LastFmRepository.TrackPlaysDto>?,
        tagsResult: Result<List<String>>?,
    ): Template {
        val username = settings.username
        val pane =
            if (username == null) {
                createNoUsernamePane()
            }
            else if (currentTrackResult == null) {
                Pane.Builder().setLoading(true).build()
            }
            else if (currentTrackResult.isError) {
                createErrorPane(currentTrackResult.error)
            }
            else {
                createTrackPane(currentTrackResult.value, playsResult, tagsResult)
            }

        return PaneTemplate.Builder(pane)
            .setHeaderAction(Action.APP_ICON)
            .setTitle("CarstFM")
            .build()
    }

    private fun createNoUsernamePane(): Pane {
        return Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle("Username not specified")
                    .addText("Please enter your Last.fm username in the mobile app")
                    .build()
            )
            .build()
    }

    private fun createErrorPane(error: String): Pane {
        return Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle("An error has occurred")
                    .addText(error)
                    .build()
            )
            .build()
    }

    private fun createTrackPane(
        currentTrack: CurrentTrack,
        playsResult: Result<LastFmRepository.TrackPlaysDto>?,
        tagsResult: Result<List<String>>?,
    ): Pane {
        val albumArt = currentTrack.albumArt

        val trackDisplay = TrackDisplay()
        val glanceDisplay = GlanceDisplay()

        return Pane.Builder()
            .apply {
                if (albumArt != null)
                    setImage(
                        CarIcon.Builder(albumArt)
                            .build()
                    )
            }
            .addRow(
                Row.Builder()
                    .setTitle(currentTrack.track.song)
                    .addText(trackDisplay.trackSubtitle(currentTrack))
                    .addText(trackDisplay.trackTime(currentTrack, data.curTrackStartPlayTime))
                    .addAction(
                        getBookmarkAction(
                            BookmarksSetting(currentTrack.track, BookmarkType.TRACK_INFO),
                            R.drawable.bookmark_icon to R.drawable.unbookmark_icon,
                        )
                    )
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("At a glance")
                    .addText(
                        glanceDisplay.plays(playsResult) +
                        "\n" +
                        glanceDisplay.uniqueAlbums(playsResult)
                    )
                    .addText(glanceDisplay.tags(tagsResult, genrhizome))
                    .addAction(
                        getBookmarkAction(
                            BookmarksSetting(currentTrack.track, BookmarkType.PLAYS_OR_TAGS),
                            R.drawable.tag_icon to R.drawable.untag_icon,
                        )
                    )
                    .build()
            )
            .build()
    }

    private fun getBookmarkAction(setting: BookmarksSetting, icons: Pair<Int, Int>): Action {
        return Action.Builder()
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(
                        carContext,
                        if (settings.bookmarks.contains(setting))
                            icons.second
                        else
                            icons.first
                    )
                ).build()
            )
            .setOnClickListener {
                if (settings.bookmarks.contains(setting))
                    settings.bookmarks -= setting
                else
                    settings.bookmarks += setting
                invalidate() // refresh UI
            }
            .build()
    }

}
