package com.example.car.auto

import androidx.activity.OnBackPressedCallback
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.SearchTemplate
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import com.example.car.input.CarRestrictionPolicy

/**
 * Écran de recherche officiel [SearchTemplate] :
 * - À l'arrêt : relie la saisie clavier (ou vocale) à une liste de résultats filtrée.
 * - En conduite / clavier restreint : bloque la saisie via [MessageTemplate].
 * - Retour arrière propre via [Action.BACK] et `screenManager.pop()`.
 */
class CartvSearchScreen(
    carContext: CarContext,
    private val uxState: CarRestrictionPolicy.UxState = CarRestrictionPolicy.UxState()
) : Screen(carContext) {

    var currentQuery: String = ""
        private set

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

    /** Permet de mettre à jour la requête (saisie clavier/vocale ou tests unitaires). */
    fun updateQuery(query: String) {
        currentQuery = query
        invalidate()
    }

    override fun onGetTemplate(): Template {
        if (!CarRestrictionPolicy.canShowKeyboard(uxState)) {
            return MessageTemplate.Builder(carContext.getString(R.string.car_search_driving_blocked))
                .setTitle(carContext.getString(R.string.car_action_search))
                .setHeaderAction(Action.BACK)
                .build()
        }

        val allChannels = CartvAutoPlaybackController.ensureLoaded(carContext)
        val filtered = if (currentQuery.isBlank()) {
            allChannels
        } else {
            val q = currentQuery.trim().lowercase()
            allChannels.filter {
                it.title.lowercase().contains(q) || it.group.lowercase().contains(q)
            }
        }
        val safeResults = CarRestrictionPolicy.clampItems(filtered, uxState)

        val channelIcon = CarIcon.Builder(
            IconCompat.createWithResource(carContext, R.drawable.ic_car_channel)
        ).build()

        val itemListBuilder = ItemList.Builder()
            .setNoItemsMessage(carContext.getString(R.string.car_no_results))
        safeResults.forEach { channel ->
            itemListBuilder.addItem(
                Row.Builder()
                    .setImage(channelIcon, Row.IMAGE_TYPE_ICON)
                    .setTitle(CarRestrictionPolicy.formatRotaryLabel(channel.title))
                    .addText(CarRestrictionPolicy.formatRotaryLabel(channel.group))
                    .setBrowsable(true)
                    .setOnClickListener {
                        CartvAutoPlaybackController.selectById(carContext, channel.id, autoPlay = true)
                        screenManager.push(CartvDetailScreen(carContext))
                    }
                    .build()
            )
        }

        val callback = object : SearchTemplate.SearchCallback {
            override fun onSearchTextChanged(searchText: String) {
                updateQuery(searchText)
            }

            override fun onSearchSubmitted(searchText: String) {
                updateQuery(searchText)
            }
        }

        return SearchTemplate.Builder(callback)
            .setHeaderAction(Action.BACK)
            .setSearchHint(carContext.getString(R.string.car_search_hint))
            .setInitialSearchText(currentQuery)
            .setShowKeyboardByDefault(true)
            .setItemList(itemListBuilder.build())
            .build()
    }
}
