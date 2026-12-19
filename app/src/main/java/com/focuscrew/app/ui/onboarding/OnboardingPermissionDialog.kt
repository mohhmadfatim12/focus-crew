package com.focuscrew.app.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.focuscrew.app.service.BlockerManager
import com.focuscrew.app.service.FocusCrewVpnService
import com.focuscrew.app.service.UninstallLockManager
import com.focuscrew.app.util.RestrictedSettingsHelper

object OnboardingPreferences {
    private const val PREFS_NAME = "focuscrew_onboarding_prefs"
    private const val KEY_COMPLETED = "has_completed_onboarding"
    private const val KEY_NEURO_AUDIT_COMPLETED = "has_completed_neuro_audit_v3"

    fun hasCompleted(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_COMPLETED, false)
    }

    fun markCompleted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_COMPLETED, true).apply()
    }

    fun hasCompletedNeuroAudit(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_NEURO_AUDIT_COMPLETED, false)
    }

    fun markNeuroAuditCompleted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_NEURO_AUDIT_COMPLETED, true).apply()
    }

    fun resetNeuroAudit(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_NEURO_AUDIT_COMPLETED, false).apply()
    }
}

@Composable
fun OnboardingPermissionDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isAccessibilityGranted by BlockerManager.isServiceConnected.collectAsState()
    val isUninstallLockGranted by UninstallLockManager.isAdminActiveState.collectAsState()

    var isNotificationGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var isOverlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var isVpnGranted by remember { mutableStateOf(VpnService.prepare(context) == null) }

    LaunchedEffect(Unit) {
        UninstallLockManager.initialize(context)
        isNotificationGranted = hasNotificationPermission(context)
        isOverlayGranted = Settings.canDrawOverlays(context)
        isVpnGranted = VpnService.prepare(context) == null
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationGranted = granted || hasNotificationPermission(context)
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val granted = result.resultCode == Activity.RESULT_OK || VpnService.prepare(context) == null
        isVpnGranted = granted
        if (granted) {
            FocusCrewVpnService.setVpnEnabled(true)
            context.startService(Intent(context, FocusCrewVpnService::class.java))
            Toast.makeText(context, "🛡️ VPN Shield enabled", Toast.LENGTH_SHORT).show()
        }
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        UninstallLockManager.refreshAdminState(context)
    }

    val overlayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isOverlayGranted = Settings.canDrawOverlays(context)
    }

    val accessibilityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // BlockerManager.isServiceConnected updates automatically when service binds
    }

    val allGranted = isNotificationGranted &&
        isVpnGranted &&
        isOverlayGranted &&
        isAccessibilityGranted &&
        isUninstallLockGranted

    Dialog(
        onDismissRequest = {
            OnboardingPreferences.markCompleted(context)
            onDismiss()
        },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Welcome Icon Badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🛡️", fontSize = 26.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Welcome to FocusCrew",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Grant these permissions once so blocking, timers, and 24h uninstall protection all work properly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Notifications (Android 13+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PermissionItemRow(
                        icon = "🔔",
                        title = "Notifications",
                        description = "Live 3h Wait Mode & focus timer alerts",
                        isGranted = isNotificationGranted,
                        onGrantClick = {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // 2. VPN SafeSearch & Adult Shield
                PermissionItemRow(
                    icon = "🌐",
                    title = "VPN Shield",
                    description = "SafeSearch & adult domain blocking",
                    isGranted = isVpnGranted,
                    onGrantClick = {
                        val prepareIntent = VpnService.prepare(context)
                        if (prepareIntent != null) {
                            vpnLauncher.launch(prepareIntent)
                        } else {
                            isVpnGranted = true
                            FocusCrewVpnService.setVpnEnabled(true)
                            context.startService(Intent(context, FocusCrewVpnService::class.java))
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 3. Display Over Other Apps
                PermissionItemRow(
                    icon = "🪟",
                    title = "Display Over Apps",
                    description = "Show focus reminders & overlays",
                    isGranted = isOverlayGranted,
                    onGrantClick = {
                        try {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            overlayLauncher.launch(intent)
                        } catch (_: Exception) {
                            overlayLauncher.launch(Intent(Settings.ACTION_SETTINGS))
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 4. Accessibility Service
                PermissionItemRow(
                    icon = "♿",
                    title = "Accessibility Service",
                    description = "Detect & block distracting apps",
                    isGranted = isAccessibilityGranted,
                    onGrantClick = {
                        try {
                            accessibilityLauncher.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        } catch (_: Exception) {
                            accessibilityLauncher.launch(Intent(Settings.ACTION_SETTINGS))
                        }
                    }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isAccessibilityGranted) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            RestrictedSettingsHelper.openAppInfoForRestrictedSettings(context)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "🔓 Android 13+: Unlock Restricted Setting",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 5. 24-Hour Uninstall Protection (Device Admin)
                PermissionItemRow(
                    icon = "🔒",
                    title = "24h Uninstall Lock",
                    description = "Blocks normal uninstall (24h unlock wait)",
                    isGranted = isUninstallLockGranted,
                    onGrantClick = {
                        deviceAdminLauncher.launch(UninstallLockManager.buildActivateIntent(context))
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "100% Offline & Private: We never read your messages or personal data.",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        OnboardingPreferences.markCompleted(context)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (allGranted) "All Set — Start FocusCrew" else "Continue",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = Color.White
                    )
                }

                if (!allGranted) {
                    TextButton(
                        onClick = {
                            OnboardingPreferences.markCompleted(context)
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = "I'll Enable the Rest Later",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionItemRow(
    icon: String,
    title: String,
    description: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGranted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        border = BorderStroke(
            1.dp,
            if (isGranted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isGranted) {
                Text(
                    text = "✓ On",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            } else {
                Button(
                    onClick = onGrantClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = "Allow",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}
