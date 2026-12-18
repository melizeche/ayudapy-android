package org.ayudapy.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.edit
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Flexible in-app updates: downloads in the background and calls [onDownloaded]
 * so the UI can offer a restart. Each available version is offered only once.
 * Must be created before the activity is started.
 */
class InAppUpdater(
    private val activity: ComponentActivity,
    private val onDownloaded: () -> Unit
) : DefaultLifecycleObserver {

    companion object {
        private const val PREFS = "in_app_updates"
        private const val KEY_OFFERED_VERSION = "offered_version_code"
    }

    // lazy: the activity has no context yet when this is constructed
    private val manager by lazy { AppUpdateManagerFactory.create(activity) }
    private val prefs by lazy { activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val launcher =
        activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    private val listener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) onDownloaded()
    }

    init {
        activity.lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        manager.registerListener(listener)
        manager.appUpdateInfo.addOnSuccessListener { info ->
            if (shouldOffer(info)) {
                prefs.edit { putInt(KEY_OFFERED_VERSION, info.availableVersionCode()) }
                manager.startUpdateFlowForResult(
                    info,
                    launcher,
                    AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                )
            }
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        // the download may have finished while the app was in background
        manager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) onDownloaded()
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        manager.unregisterListener(listener)
    }

    fun completeUpdate() {
        manager.completeUpdate()
    }

    private fun shouldOffer(info: AppUpdateInfo): Boolean {
        return info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) &&
            prefs.getInt(KEY_OFFERED_VERSION, 0) != info.availableVersionCode()
    }
}
