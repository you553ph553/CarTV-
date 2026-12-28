package com.example.car

import android.content.Context
import androidx.car.app.model.Action
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.SearchTemplate
import androidx.car.app.testing.TestCarContext
import androidx.test.core.app.ApplicationProvider
import com.example.car.auto.CartvAutoPlaybackController
import com.example.car.auto.CartvCategoriesScreen
import com.example.car.auto.CartvDetailScreen
import com.example.car.auto.CartvHomeScreen
import com.example.car.auto.CartvSearchScreen
import com.example.car.input.CarRestrictionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CartvCarAppScreensTest {

    private lateinit var testCarContext: TestCarContext

    @Before
    fun setUp() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        testCarContext = TestCarContext.createCarContext(appContext)
        CartvAutoPlaybackController.setChannelsForTest(
            entries = listOf(
                CartvAutoPlaybackController.ChannelEntry("ch_1", "Al Aoula", "Maroc"),
                CartvAutoPlaybackController.ChannelEntry("ch_2", "2M", "Maroc"),
                CartvAutoPlaybackController.ChannelEntry("ch_3", "Arryadia", "Sport"),
                CartvAutoPlaybackController.ChannelEntry("ch_4", "Medi1 TV", "Info"),
                CartvAutoPlaybackController.ChannelEntry("ch_5", "Assadissa", "Culture"),
                CartvAutoPlaybackController.ChannelEntry("ch_6", "Tamazight", "Maroc"),
                CartvAutoPlaybackController.ChannelEntry("ch_7", "Aflam", "Cinéma")
            ),
            currentIndex = 0,
            isPlaying = false
        )
    }

    @Test
    fun `home screen uses APP_ICON header, max 2 actions in ActionStrip, and driving limit`() {
        val screen = CartvHomeScreen(testCarContext)
        screen.updateDrivingState(isDriving = true)

        val template = screen.onGetTemplate() as ListTemplate
        assertEquals(Action.APP_ICON, template.headerAction)
        assertEquals(2, template.actionStrip?.actions?.size)
        val items = template.singleList?.items.orEmpty()
        assertEquals(CarRestrictionPolicy.DEFAULT_DRIVING_LIST_LIMIT, items.size)
    }

    @Test
    fun `categories screen uses SectionedItemList with BACK header`() {
        val screen = CartvCategoriesScreen(
            testCarContext,
            CarRestrictionPolicy.UxState(isDriving = false, hostListLimit = 10)
        )
        val template = screen.onGetTemplate() as ListTemplate
        assertEquals(Action.BACK, template.headerAction)
        assertTrue(template.sectionedLists.size >= 2)
    }

    @Test
    fun `detail screen uses PaneTemplate with BACK header and max 2 actions`() {
        val screen = CartvDetailScreen(testCarContext)
        val template = screen.onGetTemplate() as PaneTemplate
        assertEquals(Action.BACK, template.headerAction)
        assertEquals(2, template.pane.rows.size)
        assertEquals(2, template.pane.actions.size)
    }

    @Test
    fun `search screen filters results when parked and blocks keyboard while driving`() {
        val drivingScreen = CartvSearchScreen(
            testCarContext,
            CarRestrictionPolicy.UxState(isDriving = true)
        )
        assertTrue(drivingScreen.onGetTemplate() is MessageTemplate)

        val parkedScreen = CartvSearchScreen(
            testCarContext,
            CarRestrictionPolicy.UxState(isDriving = false, hostListLimit = 10)
        )
        parkedScreen.updateQuery("sport")
        val searchTemplate = parkedScreen.onGetTemplate() as SearchTemplate
        assertEquals(Action.BACK, searchTemplate.headerAction)
        assertEquals(1, searchTemplate.itemList?.items?.size)
    }
}
