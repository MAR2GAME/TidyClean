package com.tidyclean.storagecleaner.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class SplashLifecycleGuardsTest {
    @Test
    fun onStop_returnsEarly_whileSplashConsentIsShowing() {
        assertTrue(
            shouldReturnEarlyFromSplashOnStop(
                isShowingLaunchOpenAd = false,
                isWaitingForNotificationPermission = false,
                isShowingSplashConsent = true,
            ),
        )
    }
}
