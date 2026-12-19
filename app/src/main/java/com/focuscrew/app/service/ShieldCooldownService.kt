package com.focuscrew.app.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the 3-hour Dopamine Shield deactivation
 * cooldown notification live in the background until cancelled or completed.
 */
class ShieldCooldownService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var countdownJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ShieldCooldownManager.ACTION_CANCEL) {
            ShieldCooldownManager.cancel(this)
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        ShieldCooldownManager.loadIfNeeded(this)
        val endTimeMs = ShieldCooldownManager.endTimeMs.value
        val now = System.currentTimeMillis()

        if (endTimeMs <= 0L) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        if (endTimeMs <= now) {
            ShieldCooldownManager.showCompletedNotification(this)
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat(endTimeMs)
        startCountdownLoop(endTimeMs)
        return START_STICKY
    }

    private fun startForegroundCompat(endTimeMs: Long) {
        val notification = ShieldCooldownManager.buildRunningNotification(this, endTimeMs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                ShieldCooldownManager.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(ShieldCooldownManager.NOTIFICATION_ID, notification)
        }
    }

    private fun startCountdownLoop(endTimeMs: Long) {
        countdownJob?.cancel()
        countdownJob = serviceScope.launch {
            while (true) {
                val activeEnd = ShieldCooldownManager.endTimeMs.value
                if (activeEnd <= 0L) {
                    stopForegroundCompat()
                    stopSelf()
                    break
                }

                val remainingMs = activeEnd - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    ShieldCooldownManager.showCompletedNotification(this@ShieldCooldownService)
                    stopForegroundCompat()
                    stopSelf()
                    break
                }

                ShieldCooldownManager.notifyRunning(this@ShieldCooldownService, activeEnd)
                delay(1000L)
            }
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onDestroy() {
        countdownJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
