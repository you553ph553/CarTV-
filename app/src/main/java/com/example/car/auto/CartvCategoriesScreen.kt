package com.example.car.auto

import androidx.activity.OnBackPressedCallback
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.SectionedItemList
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import com.example.car.input.CarRestrictionPolicy

/**
 * Sous-menu structuré avec [ListTemplate] et [SectionedItemList] :
 * - Catégories claires et lisibles à la molette rotative / DPAD.
 * - Chaque [Row] comporte une icône, un titre court et un sous-titre optionnel.
 * - Retour arrière propre via [Action.BACK] et `screenManager.pop()`.
 */
class CartvCategoriesScreen(
    carContext: CarContext,
    private val uxState: CarRestrictionPolicy.UxState = CarRestrictionPolicy.UxState()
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
        val channels = CartvAutoPlaybackController.ensureLoaded(carContext)
        val clamped = CarRestrictionPolicy.clampItems(channels, uxState)
        val grouped = clamped.groupBy { entry ->
            entry.group.trim().ifEmpty { carContext.getString(R.string.car_default_category) }
        }

        val channelIcon = CarIcon.Builder(
            IconCompat.createWithResource(carContext, R.drawable.ic_car_channel)
        ).build()

        val templateBuilder = ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.car_menu_categories))
            .setHeaderAction(Action.BACK)

        if (grouped.isEmpty()) {
            templateBuilder.setSingleList(
                ItemList.Builder()
                    .setNoItemsMessage(carContext.getString(R.string.car_no_results))
                    .build()
            )
            return templateBuilder.build()
        }

        grouped.forEach { (categoryName, entries) ->
            val sectionItems = ItemList.Builder()
            entries.forEach { channel ->
                sectionItems.addItem(
                    Row.Builder()
                        .setImage(channelIcon, Row.IMAGE_TYPE_ICON)
                        .setTitle(CarRestrictionPolicy.formatRotaryLabel(channel.title))
                        .addText(CarRestrictionPolicy.formatRotaryLabel(categoryName))
                        .setBrowsable(true)
                        .setOnClickListener {
                            CartvAutoPlaybackController.selectById(carContext, channel.id, autoPlay = true)
                            screenManager.push(CartvDetailScreen(carContext))
                        }
                        .build()
                )
            }
            templateBuilder.addSectionedList(
                SectionedItemList.create(
                    sectionItems.build(),
                    CarRestrictionPolicy.formatRotaryLabel(categoryName)
                )
            )
        }

        return templateBuilder.build()
    }
}
