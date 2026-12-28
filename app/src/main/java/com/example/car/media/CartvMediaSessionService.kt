package com.example.car.media

import android.app.PendingIntent
import android.content.Intent
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.car.auto.CartvAutoPlaybackController
import com.example.car.input.MediaControlNormalizer
import com.example.data.BufferPreset
import com.example.player.PlayerHolder

/**
 * Service média officiel Jetpack Media3 ([MediaSessionService]).
 * Normalise les boutons au volant et commandes autoradio même en arrière-plan,
 * sans API cachée ni `AccessibilityService`.
 */
@OptIn(UnstableApi::class)
class CartvMediaSessionService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val debouncer = MediaControlNormalizer.Debouncer()

    override fun onCreate() {
        super.onCreate()
        CartvAutoPlaybackController.ensureLoaded(this)

        val basePlayer = PlayerHolder.getOrCreate(
            context = this,
            bufferPreset = BufferPreset.NORMAL,
            userAgent = "CarTV+",
            referrer = null
        )

        val carPlayer = object : ForwardingPlayer(basePlayer) {

            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_PLAY_PAUSE)
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                    .build()
            }

            override fun play() {
                if (accept(MediaControlNormalizer.TransportAction.PLAY)) {
                    CartvAutoPlaybackController.setPlaying(this@CartvMediaSessionService, true)
                    super.play()
                }
            }

            override fun pause() {
                if (accept(MediaControlNormalizer.TransportAction.PAUSE)) {
                    CartvAutoPlaybackController.setPlaying(this@CartvMediaSessionService, false)
                    super.pause()
                }
            }

            override fun seekToNext() {
                if (accept(MediaControlNormalizer.TransportAction.NEXT)) {
                    CartvAutoPlaybackController.skipNext(this@CartvMediaSessionService)
                }
            }

            override fun seekToNextMediaItem() = seekToNext()

            override fun seekToPrevious() {
                if (accept(MediaControlNormalizer.TransportAction.PREVIOUS)) {
                    CartvAutoPlaybackController.skipPrevious(this@CartvMediaSessionService)
                }
            }

            override fun seekToPreviousMediaItem() = seekToPrevious()

            override fun seekTo(positionMs: Long) {
                val normalized = MediaControlNormalizer.normalizeSeek(
                    requestedPositionMs = positionMs,
                    durationMs = duration.coerceAtLeast(0L)
                )
                if (normalized.action == MediaControlNormalizer.TransportAction.SEEK) {
                    super.seekTo(normalized.positionMs)
                }
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, carPlayer)
            .setId("cartv_media3_session")
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        debouncer.reset()
        super.onDestroy()
    }

    private fun accept(action: MediaControlNormalizer.TransportAction): Boolean {
        return debouncer.filter(action, SystemClock.elapsedRealtime()) !=
            MediaControlNormalizer.TransportAction.IGNORED
    }
}
