# SDK Notifications Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Use Mar2SDK for TidyClean's persistent notification and app notifications while preserving the existing notification appearance and click destinations.

**Architecture:** Keep SDK lifecycle and sending APIs as the only notification senders. `SdkInitUtils` initializes Core and installs `CommercialNotificationRouter`, `MainActivity` starts the SDK foreground service after notification permission and on resume, and the router translates media deletions into SDK app-notification scenes. Host notification layouts, colors, icons, and JSON resources remain the SDK resource overrides.

**Tech Stack:** Kotlin, Android SDK 37, Gradle Kotlin DSL, Mar2SDK Core/Impl/Debug, Kotlin coroutines, JUnit.

---

### Task 1: Make the SDK dependency versions consistent

**Files:**
- Modify: `app/build.gradle.kts:1-110`

- [ ] **Step 1: Add a single SDK version constant and use it for core, impl, and debug.**

Use the same Mar2SDK release for all three artifacts so notification APIs and packaged resources come from one version. Keep the existing dependency resolution rule for `adquality-sdk` and do not change unrelated advertising dependencies.

```kotlin
val mar2SdkVersion = "2.0.18"

dependencies {
    // existing dependencies
    implementation("com.mar2game.mar2sdk:core:$mar2SdkVersion")
    implementation("com.mar2game.mar2sdk:impl:$mar2SdkVersion")
    debugImplementation("com.mar2game.mar2sdk:debug:$mar2SdkVersion")
}
```

- [ ] **Step 2: Resolve the app dependencies without compiling application code.**

Run `./gradlew.bat :app:dependencies --configuration debugRuntimeClasspath`.

Expected output includes `com.mar2game.mar2sdk:core:2.0.18`, `impl:2.0.18`, and `debug:2.0.18`, with no 2.0.15 Mar2SDK artifact selected.

### Task 2: Verify the SDK resource override contract

**Files:**
- Test: `app/src/test/java/com/tidyclean/storagecleaner/advertise/CommercialNotificationResourceTest.kt`
- Inspect: `app/src/main/res/layout/notification_1.xml`
- Inspect: `app/src/main/res/layout/notification_1_mini.xml`
- Inspect: `app/src/main/res/layout/common_notification.xml`
- Inspect: `app/src/main/res/layout/common_notification_mini.xml`
- Inspect: `app/src/main/res/raw/notification_config.json`
- Inspect: `app/src/main/res/raw/notification_content.json`

- [ ] **Step 1: Write a failing resource contract test.**

The test should read the source resources as text and assert that every SDK layout variant exposes the IDs used by `AppNotificationUtil`, and that the raw configuration contains the media deletion scenes and app notification enablement required by the requested feature.

```kotlin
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
            assertTrue(xml.contains("@+id/root"), relativePath)
            assertTrue(xml.contains("@+id/iv_push"), relativePath)
            assertTrue(xml.contains("@+id/button"), relativePath)
        }

        val config = File(sourceRoot, "raw/notification_config.json").readText()
        assertTrue(config.contains("\"isSend\":  true"))
        assertTrue(config.contains("\"delete_photos\""))
        assertTrue(config.contains("\"delete_videos\""))
        assertTrue(config.contains("\"delete_files\""))
    }
}
```

- [ ] **Step 2: Run the resource test and confirm the intended failure.**

Run `./gradlew.bat :app:testDebugUnitTest --tests com.tidyclean.storagecleaner.advertise.CommercialNotificationResourceTest`.

Expected result is a failure because the current config disables SDK APP sends with `isSend=false`, which does not satisfy the requested SDK APP notification behavior.

- [ ] **Step 3: Update the local SDK notification config while preserving the existing content and layout resources.**

In `app/src/main/res/raw/notification_config.json`, set `isSend` to `true` and retain the existing trigger limits, styles, and media deletion scene entries. Leave `isForegroundSend` unchanged unless the SDK requires foreground delivery for the existing app behavior. Do not replace `notification_content.json` or the layout XML.

- [ ] **Step 4: Run the resource test and confirm it passes.**

Run `./gradlew.bat :app:testDebugUnitTest --tests com.tidyclean.storagecleaner.advertise.CommercialNotificationResourceTest`.

Expected result is PASS.

### Task 3: Add focused route normalization coverage

**Files:**
- Test: `app/src/test/java/com/tidyclean/storagecleaner/advertise/CommercialNotificationRouterTest.kt`
- Modify: `app/src/main/java/com/tidyclean/storagecleaner/advertise/CommercialNotificationRouter.kt` only if a test exposes a missing route mapping.

- [ ] **Step 1: Write tests for SDK notification extras.**

Cover persistent notification routing, action route normalization, and `Scene` to `id` compatibility without requiring Android media providers.

```kotlin
class CommercialNotificationRouterTest {
    @Test
    fun normalizeIntentMapsSdkPersistentRouteToHome() {
        val intent = Intent().putExtra("Route", "/persistent")

        CommercialNotificationRouter.normalizeIntent(intent)

        assertEquals("home", intent.getStringExtra("Route"))
    }

    @Test
    fun normalizeIntentCopiesSceneToLegacyId() {
        val intent = Intent().putExtra("Scene", "delete_photos")

        CommercialNotificationRouter.normalizeIntent(intent)

        assertEquals("delete_photos", intent.getStringExtra("id"))
    }
}
```

- [ ] **Step 2: Run the tests and verify they fail before any route change.**

Run `./gradlew.bat :app:testDebugUnitTest --tests com.tidyclean.storagecleaner.advertise.CommercialNotificationRouterTest`.

Expected result is PASS if the existing implementation already satisfies the contract. If a test fails, update only the route mapping needed for the SDK's `Route` values and rerun until PASS.

### Task 4: Verify normal entry points and build outputs

**Files:**
- Inspect: `app/src/main/java/com/tidyclean/storagecleaner/utils/SdkInitUtils.kt`
- Inspect: `app/src/main/java/com/tidyclean/storagecleaner/ui/MainActivity.kt`
- Inspect: `app/src/main/AndroidManifest.xml`
- Inspect: `app/src/main/res/values/mar2_notification_colors.xml`
- Inspect: `app/src/main/res/values/commercial_notifications.xml`

- [ ] **Step 1: Confirm normal entry points use SDK APIs.**

Verify that `SdkInitUtils` calls `Core.init` before `CommercialNotificationRouter.install`, that `MainActivity` calls `NotificationUtil.startFGS()` after permission and from `onResume`, and that the router calls `AppNotificationManager.addBatch(scene)` from its coroutine.

- [ ] **Step 2: Confirm the Manifest has the SDK service permissions.**

Verify `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, and `RECEIVE_BOOT_COMPLETED` remain present. Add `WAKE_LOCK` only if the selected SDK version's manifest merge or build verification requires it.

- [ ] **Step 3: Run the complete verification commands.**

Run the following commands in order.

```text
./gradlew.bat :app:testDebugUnitTest
./gradlew.bat :app:assembleDebug
./gradlew.bat :app:assembleRelease
```

Expected result is exit code 0 for all commands, with no resource merge or duplicate resource errors.

- [ ] **Step 4: Review the final diff.**

Run `git diff --check` and `git status --short`. Confirm only notification implementation, notification resources, tests, and the design/plan documents are part of this task's new changes. Preserve unrelated pre-existing workspace changes.
