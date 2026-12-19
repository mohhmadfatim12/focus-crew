package com.focuscrew.app.ui.security

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuscrew.app.service.AppSecurityManager
import com.focuscrew.app.service.UninstallLockManager
import com.focuscrew.app.ui.theme.*
import kotlinx.coroutines.delay

/**
 * SecuritySettingsCard — Manage PIN Passcode, Settings Anti-Tamper, and Clock Guard.
 */
@Composable
fun SecuritySettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPinSet by remember { mutableStateOf(AppSecurityManager.isPinEnabled()) }
    var antiTamperEnabled by remember { mutableStateOf(AppSecurityManager.isSettingsAntiTamperActive.value) }
    var showSetPinDialog by remember { mutableStateOf(false) }

    val isUninstallAdminActive by UninstallLockManager.isAdminActiveState.collectAsState()
    val uninstallUnlockEndTimeMs by UninstallLockManager.unlockEndTimeMs.collectAsState()
    var tickNowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        UninstallLockManager.refreshAdminState(context)
    }

    LaunchedEffect(Unit) {
        UninstallLockManager.initialize(context)
        tickNowMs = System.currentTimeMillis()
    }

    LaunchedEffect(uninstallUnlockEndTimeMs) {
        if (uninstallUnlockEndTimeMs <= 0L) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            tickNowMs = now
            if (now >= uninstallUnlockEndTimeMs) break
            delay(1000L)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DaylightPaper),
        border = BorderStroke(1.dp, WhisperBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(BritishRacingSage.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🛡️", fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "App Privacy & Security Lock",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftEspressoInk
                    )
                    Text(
                        text = "PIN Passcode & Android Settings Anti-Tamper",
                        fontSize = 11.sp,
                        color = MutedCharcoalOlive
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Row 1: Passcode Protection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "4-Digit PIN Passcode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftEspressoInk
                    )
                    Text(
                        text = if (isPinSet) "Passcode is active. App is locked on exit." else "Lock FocusCrew with a secret 4-digit code",
                        fontSize = 11.sp,
                        color = if (isPinSet) BritishRacingSage else MutedCharcoalOlive
                    )
                }

                Switch(
                    checked = isPinSet,
                    onCheckedChange = { enable ->
                        if (enable) {
                            showSetPinDialog = true
                        } else {
                            AppSecurityManager.clearPin()
                            isPinSet = false
                            Toast.makeText(context, "Passcode lock disabled", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                        checkedTrackColor = BritishRacingSage,
                        uncheckedThumbColor = MutedCharcoalOlive,
                        uncheckedTrackColor = WarmLinen
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Row 2: Android Settings Anti-Tamper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings Anti-Tamper Guard",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftEspressoInk
                    )
                    Text(
                        text = "Prevents Force-Stop & Uninstall in phone settings during active focus",
                        fontSize = 11.sp,
                        color = MutedCharcoalOlive
                    )
                }

                Switch(
                    checked = antiTamperEnabled,
                    onCheckedChange = { enable ->
                        AppSecurityManager.setSettingsAntiTamper(enable)
                        antiTamperEnabled = enable
                        Toast.makeText(
                            context,
                            if (enable) "🛡️ Settings Anti-Tamper ON" else "Anti-Tamper OFF",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                        checkedTrackColor = BritishRacingSage,
                        uncheckedThumbColor = MutedCharcoalOlive,
                        uncheckedTrackColor = WarmLinen
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = WhisperBorder)
            Spacer(modifier = Modifier.height(14.dp))

            // Row 3: 24-Hour Uninstall Protection (Device Admin)
            val uninstallRemainingMs = if (uninstallUnlockEndTimeMs > 0L) {
                (uninstallUnlockEndTimeMs - tickNowMs).coerceAtLeast(0L)
            } else {
                0L
            }
            val isCooldownRunning = uninstallUnlockEndTimeMs > 0L && uninstallRemainingMs > 0L
            val isCooldownComplete = uninstallUnlockEndTimeMs > 0L && uninstallRemainingMs <= 0L

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "24-Hour Uninstall Protection",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftEspressoInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        !isUninstallAdminActive ->
                            "Enable Device Admin to block normal uninstall. Unlocking requires a 24-hour wait."
                        isCooldownRunning ->
                            "Unlock cooldown running: ${UninstallLockManager.formatRemaining(uninstallRemainingMs)} left"
                        isCooldownComplete ->
                            "24-hour wait complete. You can now disable protection and uninstall."
                        else ->
                            "Protected — Uninstall is blocked. Request a 24h unlock to remove."
                    },
                    fontSize = 11.sp,
                    color = when {
                        !isUninstallAdminActive -> MutedCharcoalOlive
                        isCooldownRunning -> TerracottaClay
                        else -> BritishRacingSage
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                when {
                    !isUninstallAdminActive -> {
                        Button(
                            onClick = {
                                deviceAdminLauncher.launch(UninstallLockManager.buildActivateIntent(context))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = BritishRacingSage),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "🔒 Enable 24h Uninstall Lock",
                                color = androidx.compose.ui.graphics.Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    isCooldownRunning -> {
                        OutlinedButton(
                            onClick = {
                                UninstallLockManager.cancelUnlockCooldown(context)
                                Toast.makeText(context, "Cooldown cancelled. App stays protected. 🔒", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BritishRacingSage.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Keep Protected (${UninstallLockManager.formatRemaining(uninstallRemainingMs)})",
                                color = BritishRacingSage,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    isCooldownComplete -> {
                        Button(
                            onClick = {
                                val removed = UninstallLockManager.removeDeviceAdminIfUnlocked(context)
                                if (removed) {
                                    Toast.makeText(context, "Uninstall protection disabled.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaClay),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Disable Protection (Now Allowed)",
                                color = androidx.compose.ui.graphics.Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = {
                                tickNowMs = System.currentTimeMillis()
                                UninstallLockManager.startUnlockCooldown(context)
                                Toast.makeText(context, "24-hour unlock timer started.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TerracottaClay.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Request 24h Unlock",
                                color = TerracottaClay,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Set PIN Dialog
    if (showSetPinDialog) {
        var tempPin by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = {
                Text("Set 4-Digit Passcode", fontWeight = FontWeight.Bold, color = SoftEspressoInk)
            },
            text = {
                Column {
                    Text(
                        "Enter a 4-digit PIN to lock FocusCrew from unauthorized eyes.",
                        fontSize = 12.sp,
                        color = MutedCharcoalOlive
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempPin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) tempPin = it },
                        label = { Text("4 Digits") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BritishRacingSage,
                            unfocusedBorderColor = WhisperBorder
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempPin.length == 4) {
                            AppSecurityManager.setPin(tempPin)
                            isPinSet = true
                            showSetPinDialog = false
                            Toast.makeText(context, "✅ PIN Passcode Set!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Must be exactly 4 digits", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BritishRacingSage)
                ) {
                    Text("Save PIN", color = androidx.compose.ui.graphics.Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) {
                    Text("Cancel", color = MutedCharcoalOlive)
                }
            },
            containerColor = DaylightPaper
        )
    }
}
