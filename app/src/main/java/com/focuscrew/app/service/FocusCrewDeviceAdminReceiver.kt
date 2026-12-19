package com.focuscrew.app.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * DeviceAdminReceiver that blocks normal uninstall of FocusCrew while enabled
 * and triggers a 24-hour unlock cooldown when deactivation is attempted.
 */
class FocusCrewDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        UninstallLockManager.setAdminActive(true)
        UninstallLockManager.cancelUnlockCooldown(context)
        Toast.makeText(
            context,
            "🔒 24-Hour Uninstall Protection enabled.",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        UninstallLockManager.startUnlockCooldown(context)
        val now = System.currentTimeMillis()
        val remaining = UninstallLockManager.formatRemaining(UninstallLockManager.getRemainingMs(now))
        return if (UninstallLockManager.isReadyToDisable(now)) {
            "24-hour wait complete. You may now disable uninstall protection."
        } else {
            "🔒 FocusCrew is locked for 24 hours ($remaining left). Stay strong — wait until the timer ends before uninstalling."
        }
    }

    override fun onDisabled(context: Context, intent: Intent) {
        UninstallLockManager.setAdminActive(false)
        UninstallLockManager.cancelUnlockCooldown(context)
        Toast.makeText(
            context,
            "Uninstall protection disabled.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
