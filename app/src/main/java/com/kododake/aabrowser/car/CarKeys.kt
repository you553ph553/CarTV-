package com.kododake.aabrowser.car

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import androidx.core.content.IntentCompat
import java.lang.ref.WeakReference

enum class CarCommand { NEXT, PREVIOUS, SELECT, BACK }

/** Une activité qui veut traiter elle-même certaines commandes. */
interface CarCommandTarget {
    fun onCarCommand(command: CarCommand): Boolean
}

/**
 * Boutons du volant / autoradio :
 *  - Suivant / Précédent : élément suivant / précédent (chaîne dans le lecteur)
 *  - Lecture/Pause : valider
 *  - Lecture/Pause deux fois rapidement : retour
 *
 * Les boutons arrivent soit comme touches à l'activité, soit via une MediaSession.
 */
object CarKeys {
    private const val DOUBLE_PRESS_MS = 400L

    private val handler = Handler(Looper.getMainLooper())
    private var session: MediaSession? = null
    private var current = WeakReference<Activity>(null)
    private var pendingSelect: Runnable? = null

    /** Utilisé par l'écran d'accueil pour afficher le dernier bouton reçu (test en voiture). */
    var onButtonReceived: ((String) -> Unit)? = null

    fun install(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                current = WeakReference(activity)
                activate(activity)
            }

            override fun onActivityPaused(activity: Activity) {
                if (current.get() === activity) {
                    cancelPendingSelect()
                    session?.isActive = false
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    private fun activate(activity: Activity) {
        val s = session ?: MediaSession(activity.applicationContext, "car-keys").also { created ->
            created.setCallback(object : MediaSession.Callback() {
                override fun onSkipToNext() = press(CarCommand.NEXT)
                override fun onSkipToPrevious() = press(CarCommand.PREVIOUS)
                override fun onPlay() = press(CarCommand.SELECT)
                override fun onPause() = press(CarCommand.SELECT)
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
                    .setActions(
                        PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    )
                    .setState(PlaybackState.STATE_PLAYING, 0L, 1f)
                    .build()
            )
            session = created
        }
        s.isActive = true
    }

    /** À appeler depuis dispatchKeyEvent. Les flèches et OK restent gérés par Android. */
    fun onKey(event: KeyEvent): Boolean {
        val command = when (event.keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT -> CarCommand.NEXT
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> CarCommand.PREVIOUS
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK -> CarCommand.SELECT
            else -> return false
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) press(command)
        return true
    }

    private fun press(command: CarCommand) {
        onButtonReceived?.invoke(command.name)
        if (command != CarCommand.SELECT) {
            cancelPendingSelect()
            run(command)
            return
        }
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
        val activity = current.get() ?: return
        if ((activity as? CarCommandTarget)?.onCarCommand(command) == true) return
        when (command) {
            CarCommand.NEXT -> moveFocus(activity, forward = true)
            CarCommand.PREVIOUS -> moveFocus(activity, forward = false)
            CarCommand.SELECT -> send(activity, KeyEvent.KEYCODE_DPAD_CENTER)
            CarCommand.BACK -> @Suppress("DEPRECATION") activity.onBackPressed()
        }
    }

    private fun moveFocus(activity: Activity, forward: Boolean) {
        val decor = activity.window.decorView
        if (decor.isInTouchMode) decor.requestFocusFromTouch()
        if (activity.currentFocus == null) decor.findViewById<View>(android.R.id.content)?.requestFocus()

        val meta = if (forward) 0 else KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        if (!send(activity, KeyEvent.KEYCODE_TAB, meta)) {
            val direction = if (forward) View.FOCUS_FORWARD else View.FOCUS_BACKWARD
            activity.currentFocus?.focusSearch(direction)?.requestFocus()
        }
    }

    private fun send(activity: Activity, keyCode: Int, meta: Int = 0): Boolean {
        val down = activity.dispatchKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        val up = activity.dispatchKeyEvent(KeyEvent(0L, 0L, KeyEvent.ACTION_UP, keyCode, 0, meta))
        return down || up
    }
}
