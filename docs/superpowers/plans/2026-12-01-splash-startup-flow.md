# Splash 启动流程 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Align TidyClean's Splash startup coordination with the Mar2SDK reference lifecycle while preserving TidyClean's existing navigation and tracking.

**Architecture:** Keep `SplashActivity` as the startup coordinator and `AdvertisePageMediator` as the Mar2SDK adapter. Add only the missing initialization, consent cancellation, window-focus, and consent-ready gates. Keep all business routing inside the existing `determineNavigationPath` methods.

**Tech Stack:** Kotlin, AndroidX Lifecycle coroutines, Mar2SDK Core/impl, UMP, Gradle.

---

### Task 1: Align startup prerequisites

**Files:**
- Modify `app/src/main/java/com/tidyclean/storagecleaner/ui/SplashActivity.kt`
- Verify `app/src/main/java/com/tidyclean/storagecleaner/utils/SdkInitUtils.kt`

- [ ] **Step 1: Add SDK initialization wait after notification permission**

In `startStartupFlow`, await `SdkInitUtils.awaitInitialization()` after `notificationPermissionFinished.await()` and before `beginEarlyConsentInitialization()`.

- [ ] **Step 2: Make preload wait for SDK initialization**

In `beginEarlyLaunchOpenAdPreload`, await SDK initialization before checking `isInitialized()` and calling `preloadLaunchAds`.

- [ ] **Step 3: Compile the affected code**

Run `.\gradlew.bat :app:compileDebugKotlin` and expect `BUILD SUCCESSFUL`.

### Task 2: Harden UMP and lifecycle coordination

**Files:**
- Modify `app/src/main/java/com/tidyclean/storagecleaner/ui/SplashActivity.kt`

- [ ] **Step 1: Track the active consent form completion**

Store the `consentCompleted` deferred in a nullable activity property while the form request is active, clear it in `finally`, and complete it from `onStop` when the Splash leaves before navigation.

- [ ] **Step 2: Cancel only unsubmitted startup work on background**

Include `isShowingSplashConsent` in the existing `onStop` guard. When cancellation is required, call `Core.endConsentFlow(flow, cancelled = true)`, complete pending consent deferreds, mark the launch as background-interrupted, and suppress one foreground ad opportunity.

- [ ] **Step 3: Keep the real consent gate**

After UMP finishes, call the existing mediator preload path, whose `Core.canRequestAds()` check decides whether a request is made. Keep the shared `ConsentFlow` closed once in `finally`.

- [ ] **Step 4: Compile the affected code**

Run `.\gradlew.bat :app:compileDebugKotlin` and expect `BUILD SUCCESSFUL`.

### Task 3: Match reference foreground and minimum-time behavior

**Files:**
- Modify `app/src/main/java/com/tidyclean/storagecleaner/ui/SplashActivity.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/advertise/AdvertisePageMediator.kt` only if compilation shows the adapter lacks the required behavior

- [ ] **Step 1: Preserve the minimum Splash duration**

Before finishing progress and requesting the open ad, wait for the remaining `STARTUP_PROGRESS_DURATION_MS` measured from `progressStartTime`.

- [ ] **Step 2: Wait for lifecycle and window focus**

Replace polling-only foreground readiness with `lifecycle.withResumed`, a cancellable window-focus wait, and checks for `ProcessLifecycleOwner` started state and `hasWindowFocus()`.

- [ ] **Step 3: Keep AdActivity handoff semantics**

Continue to call `AdvertisePageMediator.showLaunchOpenAd(...).join()` and mark the ad as showing only after the mediator hands off to `AdActivity`.

- [ ] **Step 4: Compile and run focused checks**

Run `.\gradlew.bat :app:compileDebugKotlin` and inspect that the launch area remains the existing OPEN/ENTER area key.

### Task 4: Full verification

**Files:**
- No additional source files.

- [ ] **Step 1: Search for stale or duplicate startup APIs**

Run `rg -n "awaitInitialization|beginConsentFlow|endConsentFlow|showSplashConsent|showLaunchOpenAd|AdActivity.showAd|hasWindowFocus|isShowingSplashConsent" app/src/main/java/com/tidyclean/storagecleaner` and verify every startup path is owned by the current coordinator.

- [ ] **Step 2: Run tests and lint**

Run `.\gradlew.bat test` and `.\gradlew.bat :app:lint`. Expect both commands to finish with `BUILD SUCCESSFUL`.

- [ ] **Step 3: Build both variants**

Run `.\gradlew.bat :app:assembleDebug` and `.\gradlew.bat :app:assembleRelease`. Expect both commands to finish with `BUILD SUCCESSFUL`.

- [ ] **Step 4: Review the final diff**

Run `git diff --check` and inspect only the intended Splash startup changes plus the design and plan documents.
