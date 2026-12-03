package com.tidyclean.storagecleaner.advertise

import org.junit.Assert.assertEquals
import org.junit.AfterClass
import org.junit.BeforeClass
import org.junit.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CommercialNotificationRouterTest {
    companion object {
        @JvmStatic
        @BeforeClass
        fun installMainDispatcher() {
            Dispatchers.setMain(StandardTestDispatcher())
        }

        @JvmStatic
        @AfterClass
        fun removeMainDispatcher() {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun normalizeRouteMapsSdkRoutesToExistingDestinations() {
        val expectedRoutes = mapOf(
            "/persistent" to "home",
            "/action1" to "junkclean",
            "/action2" to "managelargefiles",
            "/action3" to "appusage",
            "/action4" to "batteryinfo",
        )

        expectedRoutes.forEach { (route, expectedDestination) ->
            assertEquals(expectedDestination, CommercialNotificationRouter.normalizeRoute(route))
        }
    }

    @Test
    fun normalizeRoutePreservesUnknownSdkRoute() {
        assertEquals("/managePhotos", CommercialNotificationRouter.normalizeRoute("/managePhotos"))
    }

    @Test
    fun sceneIdCopiesSdkSceneOnlyWhenLegacyIdIsMissing() {
        assertEquals("delete_photos", CommercialNotificationRouter.sceneId(null, "delete_photos"))
        assertEquals("existing_id", CommercialNotificationRouter.sceneId("existing_id", "delete_files"))
    }
}
