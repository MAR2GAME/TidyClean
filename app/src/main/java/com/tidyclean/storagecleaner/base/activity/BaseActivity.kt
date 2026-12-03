package com.tidyclean.storagecleaner.base.activity


import android.os.Bundle
import com.tidyclean.storagecleaner.advertise.AdvertiseUserAttributes
import com.tidyclean.storagecleaner.advertise.AdvertisePageMediator
import com.tidyclean.storagecleaner.base.command.checkNotificationPermission
import com.tidyclean.storagecleaner.base.command.hasStoragePermission
import com.tidyclean.storagecleaner.utils.ActivityManagerUtils
import com.tidyclean.storagecleaner.view.ProgressDialog


open class BaseActivity : com.mar2sdk.impl.BaseActivity() {


    var progressDialog: ProgressDialog? = null

    fun handleLoadingState(showLoading: Boolean) {
        if (progressDialog == null) {
            progressDialog = ProgressDialog(this)
        }
        if (showLoading) {
            progressDialog?.showProgress()
        } else {
            progressDialog?.hideProgress()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActivityManagerUtils.addActivity(this)
    }

    override fun onResume() {
        super.onResume()
        AdvertisePageMediator.updateForegroundHostState(this, isResumed = true)
    }

    override fun onPause() {
        AdvertisePageMediator.updateForegroundHostState(this, isResumed = false)
        super.onPause()
    }

    override fun onDestroy() {
        AdvertiseUserAttributes.setUser(
            mapOf("has_notification_permission" to checkNotificationPermission(this)),
            "user_set",
        )
        AdvertiseUserAttributes.setUser(
            mapOf("has_allfile_permission" to hasStoragePermission()),
            "user_set",
        )
        progressDialog?.hideProgress()
        progressDialog = null
        ActivityManagerUtils.removeActivity(this)
        super.onDestroy()
    }

}
