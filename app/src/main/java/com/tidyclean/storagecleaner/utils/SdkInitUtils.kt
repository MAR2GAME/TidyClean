package com.tidyclean.storagecleaner.utils

import android.app.Application
import android.util.Log
import com.mar2sdk.core.AppMod
import com.mar2sdk.core.Core
import com.mar2sdk.impl.AppOpenAdManager
import com.tidyclean.storagecleaner.advertise.CommercialNotificationRouter
import com.tidyclean.storagecleaner.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

object SdkInitUtils {
    private const val TAG = "SdkInit"
    private val initializing = AtomicBoolean(false)
    private val initialized = AtomicBoolean(false)
    private var initializationJob: CompletableJob? = null

    fun initSDK(context: Application) {
        val job = synchronized(this) {
            initializationJob?.let { return }
            Job().also { initializationJob = it }
        }
        if (!initializing.compareAndSet(false, true)) return
        try {
            Core.init(context, if (BuildConfig.DEBUG) AppMod.DEBUG else AppMod.RELEASE)
            CommercialNotificationRouter.install(context)
            AppOpenAdManager.init(context)
            initialized.set(true)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            initialized.set(false)
            Log.e(TAG, "Mar2SDK initialization failed; continuing app startup", exception)
        } finally {
            initializing.set(false)
            job.complete()
        }
    }

    suspend fun awaitInitialization(timeoutMs: Long? = null) {
        val job = synchronized(this) { initializationJob } ?: return
        if (timeoutMs == null) {
            job.join()
        } else {
            withTimeoutOrNull(timeoutMs) { job.join() }
        }
    }

    fun isInitialized(): Boolean = initialized.get()

    fun cleanup() {
        initialized.set(false)
        initializing.set(false)
        synchronized(this) {
            initializationJob?.cancel()
            initializationJob = null
        }
    }
}
