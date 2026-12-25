package com.example.car

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.media.MediaDescription
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.core.content.IntentCompat
import java.lang.ref.WeakReference
import kotlin.math.abs

enum class CarCommand { NEXT, PREVIOUS, SELECT, PLAY, PAUSE, BACK }

/** Activité pouvant traiter directement les commandes du volant / autoradio / molette. */
interface CarCommandTarget {
    /** Indique si le lecteur est actif (commandes piste / molette = zapping / lecture-pause immédiat). */
    fun isPlayerActive(): Boolean = false

    fun onCarCommand(command: CarCommand): Boolean

    /** Optionnel : sélection directe d'une chaîne depuis la liste média voiture (queue AVRCP/Android Auto). */
    fun onCarSelectQueueItem(queueId: Long): Boolean = false
}

/**
 * Simule un lecteur de pistes musicales via une MediaSession Android afin que :
 *  - Le petit écran du tableau de bord (Škoda MaxiDOT / Virtual Cockpit / MIB Swing 3)
 *    affiche le nom de la chaîne en cours comme une piste musicale.
 *  - Les boutons du volant, l'autoradio Bluetooth/USB et la molette de la radio
 *    Škoda Swing 3 pilotent CarTV+ (zapping de chaînes, navigation des menus, validation).
 */
object CarKeys {
    private const val DOUBLE_PRESS_MS = 400L
    private const val ROTARY_THRESHOLD = 0.45f
    private const val ROTARY_DEBOUNCE_MS = 55L
    private const val MAX_QUEUE_WINDOW = 20
    private const val SESSION_TAG = "cartv-car-keys"

    private const val SUPPORTED_ACTIONS =
        PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM or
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
    private var lastQueueItemId: Long = MediaSession.QueueItem.UNKNOWN_ID.toLong()
    private var rotaryAccumulator: Float = 0f
    private var lastRotaryStepMs: Long = 0L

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
                    rotaryAccumulator = 0f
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

    /** Maintient la MediaSession active pendant la lecture audio en arrière-plan. */
    fun setKeepAliveActive(active: Boolean) {
        keepAliveActive = active
        if (active) {
            activate()
        } else if (current.get() == null) {
            runCatching { session?.isActive = false }
        }
    }

    /**
     * Met à jour la "piste" affichée sur l'écran du tableau de bord (Škoda MaxiDOT / Swing 3)
     * et sur Bluetooth / Android Auto pour la chaîne en cours.
     */
    fun updateNowPlaying(
        title: String,
        group: String?,
        index: Int,
        total: Int,
        isPlaying: Boolean,
        isBuffering: Boolean = false,
        queueNames: List<String>? = null
    ) {
        val cleanTitle = title.trim().ifEmpty { "CarTV+" }
        val cleanGroup = group?.trim()?.takeIf { it.isNotEmpty() } ?: "CarTV+"
        val trackNum = (index + 1).coerceAtLeast(1).toLong()
        val totalTracks = total.coerceAtLeast(1).toLong()

        lastTitle = cleanTitle
        lastGroup = cleanGroup
        lastTrackNumber = trackNum
        lastTotalTracks = totalTracks
        lastIsPlaying = isPlaying || isBuffering
        lastQueueItemId = index.coerceAtLeast(0).toLong()

        val s = ensureSession(appRef) ?: return
        runCatching {
            s.setMetadata(buildMetadata(cleanTitle, cleanGroup, trackNum, totalTracks))
            if (!queueNames.isNullOrEmpty()) {
                pushQueueWindow(s, queueNames, index, cleanGroup)
            }
            s.isActive = true
            pushPlaybackState(s, isPlaying = isPlaying, isBuffering = isBuffering)
        }
        sendLegacyAvrcpBroadcast(
            action = "com.android.music.metachanged",
            title = cleanTitle,
            artist = cleanGroup,
            isPlaying = isPlaying || isBuffering,
            trackNum = trackNum,
            totalTracks = totalTracks
        )
    }

    fun updatePlaybackState(isPlaying: Boolean, isBuffering: Boolean = false) {
        lastIsPlaying = isPlaying || isBuffering
        val s = ensureSession(appRef) ?: return
        runCatching {
            pushPlaybackState(s, isPlaying = isPlaying, isBuffering = isBuffering)
        }
        val title = lastTitle ?: return
        sendLegacyAvrcpBroadcast(
            action = "com.android.music.playstatechanged",
            title = title,
            artist = lastGroup ?: "CarTV+",
            isPlaying = isPlaying || isBuffering,
            trackNum = lastTrackNumber,
            totalTracks = lastTotalTracks
        )
    }

    fun clearNowPlaying() {
        lastTitle = null
        lastGroup = null
        lastTrackNumber = 0L
        lastTotalTracks = 0L
        lastIsPlaying = false
        lastQueueItemId = MediaSession.QueueItem.UNKNOWN_ID.toLong()
        val s = session ?: return
        runCatching {
            s.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "cartv_idle")
                    .putString(MediaMetadata.METADATA_KEY_TITLE, "CarTV+")
                    .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, "CarTV+")
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, "Sélectionnez une chaîne")
                    .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, "Sélectionnez une chaîne")
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, "CarTV+")
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, 0L)
                    .build()
            )
            s.setQueue(emptyList())
            s.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(SUPPORTED_ACTIONS)
                    .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                    .build()
            )
        }
    }

    /** À appeler depuis dispatchKeyEvent (volant, autoradio, boutons autour de la molette). */
    fun onKey(event: KeyEvent): Boolean {
        val command = when (event.keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_STEP_FORWARD,
            KeyEvent.KEYCODE_NAVIGATE_NEXT,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_DOWN,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT -> CarCommand.NEXT
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_MEDIA_REWIND,
            KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD,
            KeyEvent.KEYCODE_NAVIGATE_PREVIOUS,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_UP,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT -> CarCommand.PREVIOUS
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

    /**
     * À appeler depuis onGenericMotionEvent : gère la molette rotative de la radio
     * (Škoda Swing 3 / MIB, encodeur rotatif, molette souris/HID).
     */
    fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_SCROLL) return false

        val rawRotary = event.getAxisValue(MotionEvent.AXIS_SCROLL)
        val rawV = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
        val rawH = event.getAxisValue(MotionEvent.AXIS_HSCROLL)

        val delta = when {
            event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER) && abs(rawRotary) > 0.001f -> rawRotary
            abs(rawV) > 0.001f -> -rawV // Molette vers le bas / sens horaire -> chaîne ou élément suivant
            abs(rawH) > 0.001f -> rawH
            abs(rawRotary) > 0.001f -> rawRotary
            else -> return false
        }

        // Réinitialise l'accumulateur si l'utilisateur inverse le sens de rotation.
        if (rotaryAccumulator != 0f && (rotaryAccumulator > 0f) != (delta > 0f)) {
            rotaryAccumulator = 0f
        }
        rotaryAccumulator += delta

        if (abs(rotaryAccumulator) < ROTARY_THRESHOLD) return true

        val now = SystemClock.uptimeMillis()
        if (now - lastRotaryStepMs < ROTARY_DEBOUNCE_MS) return true
        lastRotaryStepMs = now

        val command = if (rotaryAccumulator > 0f) CarCommand.NEXT else CarCommand.PREVIOUS
        rotaryAccumulator = 0f
        press(command)
        return true
    }

    fun dispatchExternalCommand(command: CarCommand) {
        handler.post { run(command) }
    }

    private fun buildMetadata(
        title: String,
        group: String,
        trackNum: Long,
        totalTracks: Long
    ): MediaMetadata {
        val description = "Chaîne $trackNum/$totalTracks"
        return MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "${trackNum}_$title")
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, group)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, group)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "CarTV+")
            .putString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST, "CarTV+")
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION, description)
            .putString(MediaMetadata.METADATA_KEY_GENRE, "TV en direct")
            .putLong(MediaMetadata.METADATA_KEY_TRACK_NUMBER, trackNum)
            .putLong(MediaMetadata.METADATA_KEY_NUM_TRACKS, totalTracks)
            // 0L évite les dépassements de durée (-1L) sur certains combinés Škoda / MIB AVRCP.
            .putLong(MediaMetadata.METADATA_KEY_DURATION, 0L)
            .build()
    }

    private fun pushQueueWindow(
        s: MediaSession,
        queueNames: List<String>,
        currentIndex: Int,
        fallbackGroup: String
    ) {
        val size = queueNames.size
        if (size == 0) return
        val half = MAX_QUEUE_WINDOW / 2
        val start = (currentIndex - half).coerceAtLeast(0)
        val end = (start + MAX_QUEUE_WINDOW).coerceAtMost(size)
        val adjustedStart = (end - MAX_QUEUE_WINDOW).coerceAtLeast(0)
        val items = ArrayList<MediaSession.QueueItem>(end - adjustedStart)
        for (i in adjustedStart until end) {
            val chName = queueNames[i].trim().ifEmpty { "Chaîne ${i + 1}" }
            val desc = MediaDescription.Builder()
                .setMediaId("ch_$i")
                .setTitle(chName)
                .setSubtitle(fallbackGroup)
                .build()
            items.add(MediaSession.QueueItem(desc, i.toLong()))
        }
        s.setQueueTitle("CarTV+")
        s.setQueue(items)
    }

    private fun sendLegacyAvrcpBroadcast(
        action: String,
        title: String,
        artist: String,
        isPlaying: Boolean,
        trackNum: Long,
        totalTracks: Long
    ) {
        val ctx = appRef ?: return
        runCatching {
            val intent = Intent(action).apply {
                putExtra("id", trackNum)
                putExtra("track", title)
                putExtra("artist", artist)
                putExtra("album", "CarTV+")
                putExtra("playing", isPlaying)
                putExtra("duration", 0L)
                putExtra("position", 0L)
                putExtra("listpos", (trackNum - 1L).coerceAtLeast(0L).toInt())
                putExtra("listsize", totalTracks.toInt())
            }
            ctx.sendBroadcast(intent)
        }
    }

    private fun activate() {
        val s = ensureSession(appRef) ?: return
        runCatching {
            s.isActive = true
            val title = lastTitle
            if (title != null) {
                s.setMetadata(
                    buildMetadata(
                        title = title,
                        group = lastGroup ?: "CarTV+",
                        trackNum = lastTrackNumber.coerceAtLeast(1L),
                        totalTracks = lastTotalTracks.coerceAtLeast(1L)
                    )
                )
                pushPlaybackState(s, isPlaying = lastIsPlaying, isBuffering = false)
            }
        }
    }

    private fun ensureSession(app: Application?): MediaSession? {
        session?.let { return it }
        val ctx = app?.applicationContext ?: return null
        return runCatching {
            MediaSession(ctx, SESSION_TAG).also { created ->
                @Suppress("DEPRECATION")
                created.setFlags(
                    MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                        MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
                )
                created.setCallback(object : MediaSession.Callback() {
                    override fun onSkipToNext() = press(CarCommand.NEXT)
                    override fun onSkipToPrevious() = press(CarCommand.PREVIOUS)
                    override fun onFastForward() = press(CarCommand.NEXT)
                    override fun onRewind() = press(CarCommand.PREVIOUS)
                    override fun onPlay() = press(CarCommand.PLAY)
                    override fun onPause() = press(CarCommand.PAUSE)
                    override fun onStop() = press(CarCommand.PAUSE)
                    override fun onSkipToQueueItem(id: Long) {
                        handler.post {
                            val target = current.get() as? CarCommandTarget
                            if (target?.onCarSelectQueueItem(id) != true) {
                                press(CarCommand.NEXT)
                            }
                        }
                    }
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
                        .setState(PlaybackState.STATE_PAUSED, 0L, 0f)
                        .build()
                )
                created.isActive = true
                session = created
            }
        }.getOrNull()
    }

    private fun pushPlaybackState(s: MediaSession, isPlaying: Boolean, isBuffering: Boolean) {
        // Pendant un changement de chaîne en direct, rester en STATE_PLAYING évite que
        // le petit écran Škoda MaxiDOT efface le nom de la nouvelle chaîne.
        val activePlayback = isPlaying || isBuffering
        val state = if (activePlayback) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val speed = if (activePlayback) 1f else 0f
        val builder = PlaybackState.Builder()
            .setActions(SUPPORTED_ACTIONS)
            .setState(state, 0L, speed)
        if (lastQueueItemId != MediaSession.QueueItem.UNKNOWN_ID.toLong()) {
            builder.setActiveQueueItemId(lastQueueItemId)
        }
        s.setPlaybackState(builder.build())
    }

    private fun press(command: CarCommand) {
        val target = current.get() as? CarCommandTarget
        val inPlayer = target?.isPlayerActive() == true

        // Dans le lecteur, toutes les commandes répondent instantanément comme un lecteur musical.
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
