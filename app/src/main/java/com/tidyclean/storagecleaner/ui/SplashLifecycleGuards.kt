package com.tidyclean.storagecleaner.ui

internal fun shouldReturnEarlyFromSplashOnStop(
    isShowingLaunchOpenAd: Boolean,
    isWaitingForNotificationPermission: Boolean,
    isShowingSplashConsent: Boolean,
): Boolean {
    return isShowingLaunchOpenAd ||
        isWaitingForNotificationPermission ||
        isShowingSplashConsent
}
