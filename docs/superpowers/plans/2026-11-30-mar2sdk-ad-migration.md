# Mar2SDK 广告接入替换 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 用 Mar2SDK 2.0.15 替换旧广告 SDK，实现 AdActivity 全屏开屏和插屏展示，保留现有广告位及业务埋点，并暂时停用 Banner 与原生广告。

**Architecture:** 保留 `AdvertisePageMediator` 作为业务侧稳定门面。内部通过 `ScreenAdContext` 和 `AdActivity.showAd` 统一发起广告请求，通过宿主生命周期完成返回回调。`SdkInitUtils` 负责 Mar2SDK 初始化和预加载入口，业务 Activity 继续使用现有广告位 key 和调用方式。

**Tech Stack:** Kotlin, Android Gradle Plugin, Mar2SDK core/impl/debug 2.0.15, Kotlin coroutines, AndroidX Lifecycle.

---

### Task 1: Replace SDK repositories and dependencies

**Files:**
- Modify `settings.gradle.kts`
- Modify `app/build.gradle.kts`
- Modify `app/src/main/AndroidManifest.xml`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/advertise/AdvertiseRuntimeCapabilities.kt`

- [ ] **Step 1: Remove old advertising repository entries and add the Mar2SDK GitHub Packages repository with credentials from `gpr.user`/`gpr.key`, `GITHUB_ACTOR`/`GITHUB_TOKEN`, or `GH_TOKEN`.**
- [ ] **Step 2: Replace `com.pdffox:advertise:1.0.12` with `com.mar2game.mar2sdk:core:2.0.15`, `impl:2.0.15`, and debug-only `debug:2.0.15`. Remove the direct UMP dependency and old AdMob build fields.
- [ ] **Step 3: Remove `com.google.android.gms.ads.APPLICATION_ID` and its manifest placeholder. Keep Firebase, Play Integrity, and other non-advertising dependencies.
- [ ] **Step 4: Set the old AdMob capability flag to false while preserving the capability object for callers that still inspect it.

### Task 2: Replace SDK initialization and attribution adapters

**Files:**
- Modify `app/src/main/java/com/tidyclean/storagecleaner/utils/SdkInitUtils.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/advertise/AdvertiseUserAttributes.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/base/MyApp.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/base/command/AppCommandExt.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/utils/SafeChecker.kt`

- [ ] **Step 1: Add a failing unit test for initialization state transitions and safe repeated initialization.**
- [ ] **Step 2: Run the focused test and confirm it fails because the Mar2SDK-backed implementation is absent.
- [ ] **Step 3: Implement `Core.init(context, AppMod.DEBUG/RELEASE)`, install the commercial notification router if available in the SDK, initialize `AppOpenAdManager`, and expose `awaitInitialization`, `isInitialized`, and `cleanup`.
- [ ] **Step 4: Replace old `AdvertiseSdk.logEvent` and ThinkingAttr imports with Mar2SDK `LogUtil`/`Core` equivalents while preserving event names and parameter maps.
- [ ] **Step 5: Make `MyApp.onCreate` invoke the synchronous or asynchronous Mar2SDK initialization entry used by the current startup flow.
- [ ] **Step 6: Run the focused test and confirm it passes.

### Task 3: Replace the advertisement mediator with AdActivity full-screen flow

**Files:**
- Modify `app/src/main/java/com/tidyclean/storagecleaner/advertise/AdvertisePageMediator.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/ui/SplashActivity.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/base/activity/BaseActivity.kt`
- Modify `app/src/main/java/com/tidyclean/storagecleaner/advertise/AdvertiseConfigFactory.kt`

- [ ] **Step 1: Add failing tests for empty area keys, unavailable hosts, and a successful `AdActivity.showAd` handoff that completes after `ON_PAUSE` then `ON_RESUME`.
- [ ] **Step 2: Run the focused tests and confirm they fail against the old mediator implementation.
- [ ] **Step 3: Replace old `AdvertiseSdk`, `AdPool`, `ShowOpenAd`, `AdPolicyManager`, and UMP calls with Mar2SDK `AdLoader`, `AdActivity`, `ScreenAdContext`, `AdConfig`, `AdFormat`, `ScreenAdTrigger`, and `LogAdParam`.
- [ ] **Step 4: Keep `showLaunchOpenAd`, `showInterstitial`, feature-entry mapping, uninstall methods, foreground suppression, and existing area keys. Use `OPEN + ENTER` for launch and `INTER + LEAVE` for interstitials. Use `OPEN + RETURN` for foreground opportunities.
- [ ] **Step 5: Keep the existing splash preload and timeout event names. Make `preloadLaunchAds` call `AdLoader.fillAd(LogAdParam.scene_open_app)` and treat the SDK policy as the source of truth for cache/request decisions.
- [ ] **Step 6: Forward `onResume` and `onPause` host state from `BaseActivity` to `AdvertisePageMediator.updateForegroundHostState` and retain existing activity bookkeeping.
- [ ] **Step 7: Remove obsolete consent and old SDK configuration paths from `AdvertiseConfigFactory`, leaving only configuration still required by Firebase, notifications, or business analytics.
- [ ] **Step 8: Run focused mediator tests and confirm they pass.

### Task 4: Disable Banner and native ad presentation and remove old imports

**Files:**
- Modify any Kotlin files reported by `rg -n "com\\.pdffox|com\\.google\\.android\\.gms\\.ads|com\\.google\\.android\\.ump" app/src/main`
- Modify `app/proguard-rules.pro`

- [ ] **Step 1: Add a repository check that fails when old advertising SDK imports or dependencies remain in source, manifest, or Gradle files.
- [ ] **Step 2: Run the check and record the remaining old references.
- [ ] **Step 3: Remove obsolete imports and calls. Keep banner/native configuration comments or disabled branches without invoking their APIs.
- [ ] **Step 4: Replace old SDK keep rules with Mar2SDK consumer-rule reliance and retain only required analytics/notification rules.
- [ ] **Step 5: Run the repository check and confirm no old SDK references remain outside historical documentation or explicitly disabled comments.

### Task 5: Full verification

**Files:**
- No source changes expected.

- [ ] **Step 1: Run `./gradlew.bat test`.
- [ ] **Step 2: Run `./gradlew.bat :app:lint`.
- [ ] **Step 3: Run `./gradlew.bat :app:assembleDebug`.
- [ ] **Step 4: Run `./gradlew.bat :app:assembleRelease`.
- [ ] **Step 5: Inspect `git diff` and rerun repository searches for old SDK classes, Banner/native presentation calls, preserved area keys, and preserved event names.
