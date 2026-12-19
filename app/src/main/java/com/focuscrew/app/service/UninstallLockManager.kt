package com.focuscrew.app.service

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Manages the app-level 24-hour Uninstall Protection lock using Android Device Admin.
 * Does not require any changes to LOCKED_MODULES.md files.
 */
object UninstallLockManager {

    const val UNLOCK_COOLDOWN_MS = 24L * 60L * 60L * 1000L // 24 hours

    private const val PREFS_NAME = "focuscrew_uninstall_lock"
    private const val KEY_UNLOCK_END_TIME_MS = "uninstall_unlock_end_time_ms"

    private val _unlockEndTimeMs = MutableStateFlow(0L)
    val unlockEndTimeMs: StateFlow<Long> = _unlockEndTimeMs.asStateFlow()

    private val _isAdminActive = MutableStateFlow(false)
    val isAdminActiveState: StateFlow<Boolean> = _isAdminActive.asStateFlow()

    @Volatile
    private var initialized = false

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    _unlockEndTimeMs.value = prefs.getLong(KEY_UNLOCK_END_TIME_MS, 0L)
                    initialized = true
                }
            }
        }
        refreshAdminState(appContext)
    }

    fun getComponentName(context: Context): ComponentName {
        return ComponentName(context.applicationContext, FocusCrewDeviceAdminReceiver::class.java)
    }

    fun isAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return dpm.isAdminActive(getComponentName(context))
    }

    fun refreshAdminState(context: Context): Boolean {
        val active = isAdminActive(context)
        _isAdminActive.value = active
        return active
    }

    fun setAdminActive(active: Boolean) {
        _isAdminActive.value = active
    }

    fun buildActivateIntent(context: Context): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, getComponentName(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Prevents accidental or impulsive uninstall of FocusCrew. Disabling protection requires a 24-hour wait period inside the app."
            )
        }
    }

    fun startUnlockCooldown(context: Context): Long {
        val appContext = context.applicationContext
        initialize(appContext)
        val currentEnd = _unlockEndTimeMs.value
        if (currentEnd > 0L) return currentEnd

        val newEnd = System.currentTimeMillis() + UNLOCK_COOLDOWN_MS
        persistEndTime(appContext, newEnd)
        return newEnd
    }

    fun cancelUnlockCooldown(context: Context) {
        persistEndTime(context.applicationContext, 0L)
    }

    fun getRemainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        val end = _unlockEndTimeMs.value
        if (end <= 0L) return 0L
        return (end - nowMs).coerceAtLeast(0L)
    }

    fun isReadyToDisable(nowMs: Long = System.currentTimeMillis()): Boolean {
        val end = _unlockEndTimeMs.value
        return end > 0L && nowMs >= end
    }

    /**
     * Removes Device Admin only after the 24-hour cooldown has elapsed.
     */
    fun removeDeviceAdminIfUnlocked(context: Context): Boolean {
        val appContext = context.applicationContext
        initialize(appContext)
        if (!isReadyToDisable()) return false

        val dpm = appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        if (dpm.isAdminActive(getComponentName(appContext))) {
            dpm.removeActiveAdmin(getComponentName(appContext))
        }
        _isAdminActive.value = dpm.isAdminActive(getComponentName(appContext))
        persistEndTime(appContext, 0L)
        return true
    }

    fun formatRemaining(remainingMs: Long): String {
        val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun persistEndTime(context: Context, endTimeMs: Long) {
        _unlockEndTimeMs.value = endTimeMs
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_UNLOCK_END_TIME_MS, endTimeMs)
            .apply()
    }
}
