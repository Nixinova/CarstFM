package com.nixinova.carstfm.shared.handler

import android.os.Handler
import android.os.Looper
import com.nixinova.carstfm.shared.model.CurrentTrack
import com.nixinova.carstfm.shared.model.Result
import com.nixinova.carstfm.shared.model.Settings
import com.nixinova.carstfm.shared.repository.LastFmRepository
import java.time.Duration
import java.time.Instant

// mutable state
data class HandlerData(
    var currentTrackResult: Result<CurrentTrack>? = null,
    var playsResult: Result<LastFmRepository.TrackPlaysDto>? = null,
    var tagsResult: Result<List<String>>? = null,
    var curTrackStartPlayTime: Instant? = null,
)

class UiHandler(
    repository: LastFmRepository,
    settings: Settings,
    invalidate: () -> Unit,
    data: HandlerData,
) {
    // Interval to refetch current track info
    val refetchTime: Duration = Duration.ofSeconds(10)

    private val handler = Handler(Looper.getMainLooper())

    private val refreshRunnable = object : Runnable {
        // Refresh UI every 0.1min
        override fun run() {
            handler.postDelayed(this, 6_000)
            invalidate()
        }
    }

    private val fetchTrackRunnable = object : Runnable {
        // Fetch current track
        override fun run() {
            Thread {
                var lastCurrentTrack = data.currentTrackResult?.valueOrNull?.track
                val username = settings.username
                if (username != null) {
                    data.currentTrackResult = repository.getCurrentTrack(username)
                    val newCurPlay = data.currentTrackResult?.valueOrNull
                    val newCurrentTrack = newCurPlay?.track
                    if (newCurrentTrack != null && newCurrentTrack != lastCurrentTrack) {
                        // Set now-playing start time
                        data.curTrackStartPlayTime = if (newCurPlay.time == null) Instant.now() else null
                        invalidate()
                        // (Re)fetch these
                        data.playsResult = null
                        Thread {
                            data.playsResult = repository.getTrackPlays(username, newCurrentTrack.artist, newCurrentTrack.song)
                            invalidate()
                        }.start()
                        data.tagsResult = null
                        Thread {
                            data.tagsResult = repository.getTrackTags(username, newCurrentTrack)
                            invalidate()
                        }.start()
                    }
                }
            }.start()
            handler.postDelayed(this, refetchTime.toMillis())
        }
    }

    init {
        handler.post(refreshRunnable)
        handler.post(fetchTrackRunnable)
    }
}
