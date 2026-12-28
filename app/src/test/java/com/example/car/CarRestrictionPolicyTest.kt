package com.example.car

import com.example.car.input.CarRestrictionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarRestrictionPolicyTest {

    @Test
    fun `effectiveListLimit clamps to driving limit when moving`() {
        val state = CarRestrictionPolicy.UxState(isDriving = true, hostListLimit = 25)
        assertEquals(CarRestrictionPolicy.DEFAULT_DRIVING_LIST_LIMIT, CarRestrictionPolicy.effectiveListLimit(state))
    }

    @Test
    fun `effectiveListLimit respects smaller host limit`() {
        val state = CarRestrictionPolicy.UxState(isDriving = false, hostListLimit = 4)
        assertEquals(4, CarRestrictionPolicy.effectiveListLimit(state))
    }

    @Test
    fun `clampItems limits returned channel rows safely`() {
        val items = (1..15).map { "Chaîne $it" }
        val driving = CarRestrictionPolicy.UxState(isDriving = true, hostListLimit = 20)
        assertEquals(6, CarRestrictionPolicy.clampItems(items, driving).size)
    }

    @Test
    fun `keyboard is blocked when driving or host restricts keyboard`() {
        assertTrue(CarRestrictionPolicy.canShowKeyboard(CarRestrictionPolicy.UxState(isDriving = false, keyboardRestricted = false)))
        assertFalse(CarRestrictionPolicy.canShowKeyboard(CarRestrictionPolicy.UxState(isDriving = true, keyboardRestricted = false)))
        assertFalse(CarRestrictionPolicy.canShowKeyboard(CarRestrictionPolicy.UxState(isDriving = false, keyboardRestricted = true)))
    }

    @Test
    fun `formatRotaryLabel trims whitespace and truncates cleanly`() {
        assertEquals("—", CarRestrictionPolicy.formatRotaryLabel("   "))
        assertEquals("Al Aoula HD", CarRestrictionPolicy.formatRotaryLabel("  Al   Aoula  HD "))
        val longTitle = "Chaîne d'information continue internationale en direct HD"
        val formatted = CarRestrictionPolicy.formatRotaryLabel(longTitle, maxLength = 20)
        assertTrue(formatted.length <= 20)
        assertTrue(formatted.endsWith("…"))
    }
}
