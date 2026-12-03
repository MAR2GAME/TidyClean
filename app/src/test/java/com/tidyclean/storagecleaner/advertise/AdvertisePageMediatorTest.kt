package com.tidyclean.storagecleaner.advertise

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvertisePageMediatorTest {
    @Test
    fun foregroundOpportunity_requires_a_real_background_to_foreground_return() {
        val opportunity = ForegroundAdOpportunity()

        opportunity.onForeground(isShowingAd = false)
        assertFalse(opportunity.take(eligible = true))

        opportunity.onBackground(isShowingAd = false)
        opportunity.onForeground(isShowingAd = false)
        assertTrue(opportunity.take(eligible = true))
        assertFalse(opportunity.take(eligible = true))
    }

    @Test
    fun foregroundOpportunity_can_suppress_the_next_return() {
        val opportunity = ForegroundAdOpportunity()

        opportunity.onBackground(isShowingAd = false)
        opportunity.suppressNextReturn()
        opportunity.onForeground(isShowingAd = false)

        assertFalse(opportunity.take(eligible = true))
    }
}
