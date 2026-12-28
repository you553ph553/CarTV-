package com.example.car.auto

import androidx.activity.OnBackPressedCallback
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import com.example.car.input.CarRestrictionPolicy

/**
 * Écran de détail / confirmation en [PaneTemplate] :
 * - Strictement **2 boutons d'action maximum** (`Lire / Pause` et `Suivante`).
 * - Navigation linéaire molette / DPAD sans élément imbriqué piège.
 * - Retour arrière propre via [Action.BACK] et `screenManager.pop()`.
 */
class CartvDetailScreen(
    carContext: CarContext
) : Screen(carContext) {

    init {
        carContext.onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    screenManager.pop()
                }
            }
        )
    }

    override fun onGetTemplate(): Template {
        CartvAutoPlaybackController.ensureLoaded(carContext)
        val snapshot = CartvAutoPlaybackController.state.value
        val current = snapshot.currentChannel
        val title = CarRestrictionPolicy.formatRotaryLabel(
            current?.title ?: carContext.getString(R.string.car_home_title)
        )
        val statusText = if (snapshot.isPlaying) {
            carContext.getString(R.string.car_status_playing)
        } else {
            carContext.getString(R.string.car_status_paused)
        }

        val toggleAction = Action.Builder()
            .setTitle(
                if (snapshot.isPlaying) carContext.getString(R.string.car_action_pause)
                else carContext.getString(R.string.car_action_play)
            )
            .setBackgroundColor(if (snapshot.isPlaying) CarColor.SECONDARY else CarColor.PRIMARY)
            .setOnClickListener {
                CartvAutoPlaybackController.togglePlayPause(carContext)
                invalidate()
            }
            .build()

        val nextAction = Action.Builder()
            .setTitle(carContext.getString(R.string.car_action_next))
            .setOnClickListener {
                CartvAutoPlaybackController.skipNext(carContext)
                invalidate()
            }
            .build()

        val channelIcon = CarIcon.Builder(
            IconCompat.createWithResource(carContext, R.drawable.ic_car_channel)
        ).build()

        val pane = Pane.Builder()
            .setImage(channelIcon)
            .addRow(
                Row.Builder()
                    .setTitle(title)
                    .addText(CarRestrictionPolicy.formatRotaryLabel(current?.group ?: "Direct"))
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle(statusText)
                    .addText("${snapshot.currentIndex + 1} / ${snapshot.channels.size.coerceAtLeast(1)}")
                    .build()
            )
            .addAction(toggleAction)
            .addAction(nextAction)
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle(title)
            .setHeaderAction(Action.BACK)
            .build()
    }
}
