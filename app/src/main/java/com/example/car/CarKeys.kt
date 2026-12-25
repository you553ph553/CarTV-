package com.example.car

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import androidx.core.content.IntentCompat
import java.lang.ref.WeakReference

enum class CarCommand { NEXT, PREVIOUS, SELECT, PLAY, PAUSE, BACK }

/** Activité pouvant traiter directement les commandes du volant / autoradio. */
interface CarCommandTarget {
    /** Indique si le lecteur est actif (commandes piste = zapping / lecture-pause immédiat). */
    fun isPlayerActive(): Boolean = false

    fun onCarCommand(command: CarCommand): Boolean
}

/**
 * Simule un lecteur de pistes musicales via une MediaSession Android afin que
 * les boutons du volant / autoradio / Bluetooth pilotent CarTV+ :
 *  - Piste suivante / précédente (⏭ / ⏮) : chaîne suivante / précédente
 *  - Lecture / Pause (⏯) : lecture / pause immédiat dans le lecteur
 *    (et valider / 2× retour dans les menus)
 *  - Métadonnées exposées à la voiture : nom de la chaîne, groupe et numéro.
 */
object CarKeys {
    private const val DOUBLE_PRESS_MS = 400L
    private const val SESSION_TAG = "liveiptv-car-keys"

    private const val SUPPORTED_ACTIONS =
        PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_STOP

    private val handler = Handler(Looper.getMainLooper())
    private var appRef: Application? = null
    private var session: MediaSession? = null
    private var current = WeakReference<Activity>(null)
    private var pendingSelect: Runnable? = null
    private var keepAliveActive: Boolean = false
    private var lastIsPlaying: Boolean = false
    private var lastTitle: String? = null
    private var lastGroup: String? = null
    private var lastTrackNumber: Long = 0L
    private var lastTotalTracks: Long = 0L

    val sessionToken: MediaSession.Token?
        get() = session?.sessionToken

    fun install(app: Application) {
        appRef = app
        ensureSession(app)
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                current = WeakReference(activity)
                activate()
            }

            override fun onActivityPaused(activity: Activity) {
                if (current.get() === activity) {
                    cancelPendingSelect()
                    if (!keepAliveActive) {
                        runCatching { session?.isActive = false }
                    }
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    /** Maintient la MediaSession active pendant la lecture audio en arrière-plan ou PiP. */
    fun setKeepAliveActive(active: Boolean) {
        keepAliveActive = active
        if (active) {
            activate()
        } else if (current.get() == null) {
            runCatching { session?.isActive = false }
        }
    }

    /** Met à jour la "piste" affichée sur l'écran voiture / Bluetooth pour la chaîne en cours. */
    fun updateNowPlaying(
        title: String,
        group: String?,
        index: Int,
        total: Int,
        isPlaying: Boolean,
        isBuffering: Boolean = false
    ) {
        lastTitle = title
        lastGroup = group
        lastTrackNumber = (index + 1).coerceAtLeast(1).toLong()
        lastTotalTracks = total.coerceAtLeast(1).toLong()
        lastIsPlaying = isPlaying

        val s = ensureSession(appRef) ?: return
        runCatching {
            val metadata = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, group?.takeIf { it.isNotBlank() } ?: "CarTV+")
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "CarTV+")
                .putLong(MediaMetadata.METADATA_KEY_TRACK_NUMBER, lastTrackNumber)
                .putLong(MediaMetadata.METADATA_KEY_NUM_TRACKS, lastTotalTracks)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, -1L)
                .build()
            s.setMetadata(metadata)
            s.isActive = true
            pushPlaybackState(s, isPlaying = isPlaying, isBuffering = isBuffering)
        }
    }

    fun updatePlaybackState(isPlaying: Boolean, isBuffering: Boolean = false) {
        lastIsPlaying = isPlaying
        val s = ensureSession(appRef) ?: return
        pushPlaybackState(s, isPlaying = isPlaying, isBuffering = isBuffering)
    }

    fun clearNowPlaying() {
        lastTitle = null
        lastGroup = null
        lastTrackNumber = 0L
        lastTotalTracks = 0L
        lastIsPlaying = false
        val s = session ?: return
        runCatching {
            s.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, "CarTV+")
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, "Sélectionnez une chaîne")
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, "CarTV+")
                    .build()
            )
            s.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(SUPPORTED_ACTIONS)
                    .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                    .build()
            )
        }
    }

    /** À appeler depuis dispatchKeyEvent. Les flèches et OK restent gérés par Android. */
    fun onKey(event: KeyEvent): Boolean {
        val command = when (event.keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_STEP_FORWARD -> CarCommand.NEXT
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_MEDIA_REWIND,
            KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD -> CarCommand.PREVIOUS
            KeyEvent.KEYCODE_MEDIA_PLAY -> CarCommand.PLAY
            KeyEvent.KEYCODE_MEDIA_PAUSE -> CarCommand.PAUSE
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK -> CarCommand.SELECT
            else -> return false
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            press(command)
        }
        return true
    }

    fun dispatchExternalCommand(command: CarCommand) {
        handler.post { run(command) }
    }

    private fun activate() {
        val s = ensureSession(appRef) ?: return
        runCatching {
            s.isActive = true
            if (lastTitle != null) {
                pushPlaybackState(s, isPlaying = lastIsPlaying, isBuffering = false)
            }
        }
    }

    private fun ensureSession(app: Application?): MediaSession? {
        session?.let { return it }
        val ctx = app?.applicationContext ?: return null
        return runCatching {
            MediaSession(ctx, SESSION_TAG).also { created ->
                created.setCallback(object : MediaSession.Callback() {
                    override fun onSkipToNext() = press(CarCommand.NEXT)
                    override fun onSkipToPrevious() = press(CarCommand.PREVIOUS)
                    override fun onFastForward() = press(CarCommand.NEXT)
                    override fun onRewind() = press(CarCommand.PREVIOUS)
                    override fun onPlay() = press(CarCommand.PLAY)
                    override fun onPause() = press(CarCommand.PAUSE)
                    override fun onStop() = press(CarCommand.PAUSE)
                    override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                        val event = IntentCompat.getParcelableExtra(
                            mediaButtonIntent,
                            Intent.EXTRA_KEY_EVENT,
                            KeyEvent::class.java
                        ) ?: return false
                        return onKey(event)
                    }
                }, handler)
                created.setPlaybackState(
                    PlaybackState.Builder()
                        .setActions(SUPPORTED_ACTIONS)
                        .setState(PlaybackState.STATE_PAUSED, 0L, 1f)
                        .build()
                )
                created.isActive = true
                session = created
            }
        }.getOrNull()
    }

    private fun pushPlaybackState(s: MediaSession, isPlaying: Boolean, isBuffering: Boolean) {
        val state = when {
            isBuffering -> PlaybackState.STATE_BUFFERING
            isPlaying -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        val speed = if (isPlaying) 1f else 0f
        runCatching {
            s.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(SUPPORTED_ACTIONS)
                    .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, speed)
                    .build()
            )
        }
    }

    private fun press(command: CarCommand) {
        val target = current.get() as? CarCommandTarget
        val inPlayer = target?.isPlayerActive() == true

        // Dans le lecteur, toutes les commandes média répondent instantanément comme un lecteur musical.
        if (inPlayer || command != CarCommand.SELECT) {
            cancelPendingSelect()
            run(command)
            return
        }

        // Dans les menus : 1× ⏯ = valider, 2× ⏯ = retour.
        if (pendingSelect != null) {
            cancelPendingSelect()
            run(CarCommand.BACK)
        } else {
            val select = Runnable {
                pendingSelect = null
                run(CarCommand.SELECT)
            }
            pendingSelect = select
            handler.postDelayed(select, DOUBLE_PRESS_MS)
        }
    }

    private fun cancelPendingSelect() {
        pendingSelect?.let(handler::removeCallbacks)
        pendingSelect = null
    }

    private fun run(command: CarCommand) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { run(command) }
            return
        }
        val activity = current.get() ?: return
        if (activity.isFinishing || activity.isDestroyed) return
        val handled = runCatching {
            (activity as? CarCommandTarget)?.onCarCommand(command) == true
        }.getOrDefault(false)
        if (handled) return
        when (command) {
            CarCommand.NEXT -> moveFocus(activity, forward = true)
            CarCommand.PREVIOUS -> moveFocus(activity, forward = false)
            CarCommand.SELECT, CarCommand.PLAY, CarCommand.PAUSE ->
                send(activity, KeyEvent.KEYCODE_DPAD_CENTER)
            CarCommand.BACK -> runCatching {
                @Suppress("DEPRECATION") activity.onBackPressed()
            }
        }
    }

    private fun moveFocus(activity: Activity, forward: Boolean) {
        runCatching {
            val decor = activity.window?.decorView ?: return
            if (!decor.isAttachedToWindow) return
            if (decor.isInTouchMode) decor.requestFocusFromTouch()
            if (activity.currentFocus == null) {
                decor.findViewById<View>(android.R.id.content)?.requestFocus()
            }

            val meta = if (forward) 0 else KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
            if (!send(activity, KeyEvent.KEYCODE_TAB, meta)) {
                val direction = if (forward) View.FOCUS_FORWARD else View.FOCUS_BACKWARD
                activity.currentFocus?.focusSearch(direction)?.requestFocus()
            }
        }
    }

    private fun send(activity: Activity, keyCode: Int, meta: Int = 0): Boolean {
        return runCatching {
            if (activity.isFinishing || activity.isDestroyed) return false
            val down = activity.dispatchKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
            val up = activity.dispatchKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_UP, keyCode, 0, meta))
            down || up
        }.getOrDefault(false)
    }
}
