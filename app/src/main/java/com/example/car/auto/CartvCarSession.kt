package com.example.car.auto

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Session Android Auto purement basée sur les templates officiels Jetpack Car App Library.
 * Le thème jour / nuit est géré automatiquement par l'hôte Android Auto (phares véhicule).
 */
class CartvCarSession : Session() {

    override fun onCreateScreen(intent: Intent): Screen {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) {
                CartvAutoPlaybackController.ensureLoaded(carContext)
            }
        })
        return CartvHomeScreen(carContext)
    }
}
