package com.example.car.auto

import android.content.Intent
import androidx.activity.OnBackPressedCallback
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.ParkedOnlyOnClickListener
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.car.input.CarRestrictionPolicy

/**
 * Écran principal Android Auto façon Google Maps (menus épurés, sans carte ni SurfaceCallback) :
 * - En-tête : `Action.APP_ICON`.
 * - `ActionStrip` limité à **2 actions maximum** : Recherche et Paramètres (protégé `ParkedOnlyOnClickListener`).
 * - Liste plate 100 % navigable à la molette rotative / pavé DPAD.
 * - Thème jour / nuit géré automatiquement par le système Android Auto.
 */
class CartvHomeScreen(
    carContext: CarContext
) : Screen(carContext) {

    private var lastDrivingState: Boolean = false

    init {
        carContext.onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (screenManager.stackSize > 1) {
                        screenManager.pop()
                    } else {
                        carContext.finishCarApp()
                    }
                }
            }
        )
    }

    override fun onGetTemplate(): Template {
        val channels = CartvAutoPlaybackController.ensureLoaded(carContext)
        val snapshot = CartvAutoPlaybackController.state.value
        val hostLimit = resolveHostListLimit()
        val uxState = CarRestrictionPolicy.UxState(
            isDriving = lastDrivingState,
            hostListLimit = hostLimit
        )

        val categoriesIcon = CarIcon.Builder(
            IconCompat.createWithResource(carContext, R.drawable.ic_car_categories)
        ).build()
        val channelIcon = CarIcon.Builder(
            IconCompat.createWithResource(carContext, R.drawable.ic_car_channel)
        ).build()

        val listBuilder = ItemList.Builder()

        // Entrée 1 : accès aux sous-menus organisés par catégories (SectionedItemList).
        listBuilder.addItem(
            Row.Builder()
                .setImage(categoriesIcon, Row.IMAGE_TYPE_ICON)
                .setTitle(carContext.getString(R.string.car_menu_categories))
                .addText(carContext.getString(R.string.car_menu_categories_subtitle))
                .setBrowsable(true)
                .setOnClickListener {
                    screenManager.push(CartvCategoriesScreen(carContext, uxState))
                }
                .build()
        )

        // Entrées rapides : chaînes les plus accessibles (plafonnées selon les restrictions).
        val quickSlotCount = (CarRestrictionPolicy.effectiveListLimit(uxState) - 1).coerceAtLeast(1)
        channels.take(quickSlotCount).forEachIndexed { idx, channel ->
            val isCurrent = idx == snapshot.currentIndex
            val subtitle = when {
                isCurrent && snapshot.isPlaying -> carContext.getString(R.string.car_status_playing)
                isCurrent -> carContext.getString(R.string.car_status_paused)
                else -> CarRestrictionPolicy.formatRotaryLabel(channel.group)
            }
            listBuilder.addItem(
                Row.Builder()
                    .setImage(channelIcon, Row.IMAGE_TYPE_ICON)
                    .setTitle(CarRestrictionPolicy.formatRotaryLabel(channel.title))
                    .addText(subtitle)
                    .setBrowsable(true)
                    .setOnClickListener {
                        CartvAutoPlaybackController.selectIndex(carContext, idx, autoPlay = true)
                        screenManager.push(CartvDetailScreen(carContext))
                    }
                    .build()
            )
        }

        // ActionStrip strictement limité à 2 actions : Recherche / Paramètres.
        val searchAction = Action.Builder()
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, R.drawable.ic_car_search)
                ).build()
            )
            .setOnClickListener {
                screenManager.push(CartvSearchScreen(carContext, uxState))
            }
            .build()

        val settingsAction = Action.Builder()
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, R.drawable.ic_car_settings)
                ).build()
            )
            .setOnClickListener(
                ParkedOnlyOnClickListener.create {
                    CarToast.makeText(
                        carContext,
                        carContext.getString(R.string.car_settings_opened),
                        CarToast.LENGTH_SHORT
                    ).show()
                    val intent = Intent(carContext, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    runCatching { carContext.startActivity(intent) }
                }
            )
            .build()

        val actionStrip = ActionStrip.Builder()
            .addAction(searchAction)
            .addAction(settingsAction)
            .build()

        return ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.car_home_title))
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(actionStrip)
            .setSingleList(listBuilder.build())
            .build()
    }

    /** Met à jour l'état de conduite (restriction anti-distraction / tests unitaires). */
    fun updateDrivingState(isDriving: Boolean) {
        lastDrivingState = isDriving
        invalidate()
    }

    private fun resolveHostListLimit(): Int {
        return runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrDefault(CarRestrictionPolicy.DEFAULT_DRIVING_LIST_LIMIT)
    }
}
