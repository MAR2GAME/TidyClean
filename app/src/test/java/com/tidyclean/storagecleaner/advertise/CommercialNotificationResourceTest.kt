package com.tidyclean.storagecleaner.advertise

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class CommercialNotificationResourceTest {
    @Test
    fun sdkNotificationResourcesExposeExpectedViewsAndScenes() {
        val sourceRoot = File("src/main/res")
        val layouts = listOf(
            "layout/notification_1.xml",
            "layout/notification_1_mini.xml",
            "layout/notification_2.xml",
            "layout/notification_2_mini.xml",
            "layout/notification_3.xml",
            "layout/notification_3_mini.xml",
            "layout/notification_4.xml",
            "layout/notification_4_mini.xml",
        )

        layouts.forEach { relativePath ->
            val xml = File(sourceRoot, relativePath).readText()
            assertTrue(relativePath, xml.contains("@+id/root"))
            assertTrue(relativePath, xml.contains("@+id/iv_push"))
            assertTrue(relativePath, xml.contains("@+id/tv_title") || xml.contains("@+id/tv_detail"))
            assertTrue(relativePath, xml.contains("@+id/tv_message") || xml.contains("@+id/tv_detail"))
            assertTrue(relativePath, xml.contains("@+id/button"))
        }

        val config = File(sourceRoot, "raw/notification_config.json").readText()
        assertTrue(Regex("\\\"isSend\\\"\\s*:\\s*true").containsMatchIn(config))
        assertTrue(config.contains("\"delete_photos\""))
        assertTrue(config.contains("\"delete_videos\""))
        assertTrue(config.contains("\"delete_files\""))
    }
}
