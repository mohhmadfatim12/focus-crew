package com.focuscrew.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.focuscrew.app.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Manages persistent state and notifications for the 3-hour Dopamine Shield
 * deactivation cooldown timer. Runs in the background via ShieldCooldownService.
 */
object ShieldCooldownManager {

    const val COOLDOWN_DURATION_MS = 3L * 60L * 60L * 1000L // 3 hours

    const val CHANNEL_ID = "focuscrew_shield_cooldown"
    const val NOTIFICATION_ID = 2005
    const val COMPLETION_NOTIFICATION_ID = 2006

    const val ACTION_START = "com.focuscrew.app.action.SHIELD_COOLDOWN_START"
    const val ACTION_CANCEL = "com.focuscrew.app.action.SHIELD_COOLDOWN_CANCEL"

    private const val PREFS_NAME = "focuscrew_shield_cooldown"
    private const val KEY_END_TIME_MS = "shield_cooldown_end_time_ms"

    private val _endTimeMs = MutableStateFlow(0L)
    val endTimeMs: StateFlow<Long> = _endTimeMs.asStateFlow()

    @Volatile
    private var initialized = false

    fun loadIfNeeded(context: Context) {
        val appContext = context.applicationContext
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    _endTimeMs.value = prefs.getLong(KEY_END_TIME_MS, 0L)
                    initialized = true
                }
            }
        }
    }

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        loadIfNeeded(appContext)
        if (_endTimeMs.value > System.currentTimeMillis()) {
            startService(appContext)
        }
    }

    /**
     * Starts a new 3-hour cooldown if none is active, or resumes the existing
     * cooldown (including ensuring the foreground notification service is running).
     */
    fun startOrResume(context: Context): Long {
        val appContext = context.applicationContext
        initialize(appContext)
        val currentEnd = _endTimeMs.value
        val now = System.currentTimeMillis()
        if (currentEnd > 0L) {
            if (currentEnd > now) {
                startService(appContext)
            }
            return currentEnd
        }

        val newEnd = now + COOLDOWN_DURATION_MS
        persistEndTime(appContext, newEnd)
        cancelNotification(appContext, COMPLETION_NOTIFICATION_ID)
        startService(appContext)
        return newEnd
    }

    /**
     * Cancels any active or completed cooldown and clears its notifications.
     */
    fun cancel(context: Context) {
        val appContext = context.applicationContext
        persistEndTime(appContext, 0L)
        initialized = true
        stopService(appContext)
        cancelNotification(appContext, NOTIFICATION_ID)
        cancelNotification(appContext, COMPLETION_NOTIFICATION_ID)
    }

    fun getRemainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        val end = _endTimeMs.value
        if (end <= 0L) return 0L
        return (end - nowMs).coerceAtLeast(0L)
    }

    fun formatRemaining(remainingMs: Long): String {
        val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Shield Cooldown Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows the live 3-hour countdown while turning off Dopamine Shield"
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun buildRunningNotification(context: Context, endTimeMs: Long): Notification {
        createNotificationChannel(context)
        val remainingMs = (endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val formatted = formatRemaining(remainingMs)

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            20,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelPendingIntent = PendingIntent.getService(
            context,
            21,
            Intent(context, ShieldCooldownService::class.java).apply {
                action = ACTION_CANCEL
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("🛡️ Shield Cooldown Running")
            .setContentText("Pause and breathe: $formatted remaining")
            .setSubText("Dopamine Shield stays ON")
            .setWhen(endTimeMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Keep On", cancelPendingIntent)
            .build()
    }

    fun showCompletedNotification(context: Context) {
        createNotificationChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            22,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelPendingIntent = PendingIntent.getService(
            context,
            23,
            Intent(context, ShieldCooldownService::class.java).apply {
                action = ACTION_CANCEL
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("⏳ 3-Hour Shield Cooldown Complete")
            .setContentText("Open FocusCrew if you still want to turn off Dopamine Shield.")
            .setSubText("Dopamine Shield is still ON")
            .setOngoing(false)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Keep On", cancelPendingIntent)
            .build()

        try {
            manager.notify(COMPLETION_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }

    fun notifyRunning(context: Context, endTimeMs: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        try {
            manager.notify(NOTIFICATION_ID, buildRunningNotification(context, endTimeMs))
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }

    private fun startService(context: Context) {
        val intent = Intent(context, ShieldCooldownService::class.java).apply {
            action = ACTION_START
        }
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
            // Avoid crashing if background launch is restricted
        }
    }

    private fun stopService(context: Context) {
        try {
            context.stopService(Intent(context, ShieldCooldownService::class.java))
        } catch (_: Exception) {
        }
    }

    private fun cancelNotification(context: Context, notificationId: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        manager.cancel(notificationId)
    }

    private fun persistEndTime(context: Context, endTimeMs: Long) {
        _endTimeMs.value = endTimeMs
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_END_TIME_MS, endTimeMs)
            .apply()
    }
}
