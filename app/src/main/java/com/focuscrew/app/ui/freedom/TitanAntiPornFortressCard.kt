package com.focuscrew.app.ui.freedom

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuscrew.app.service.AntiPornDefenderManager
import com.focuscrew.app.service.BlockerManager
import com.focuscrew.app.service.FocusCrewVpnService
import com.focuscrew.app.service.FreedomVaultManager
import com.focuscrew.app.service.ShieldCooldownManager
import com.focuscrew.app.service.UlyssesLockManager
import com.focuscrew.app.ui.theme.AntiqueHoneyBrass
import com.focuscrew.app.ui.theme.BritishRacingSage
import com.focuscrew.app.ui.theme.CashmereCream
import com.focuscrew.app.ui.theme.DaylightPaper
import com.focuscrew.app.ui.theme.MutedCharcoalOlive
import com.focuscrew.app.ui.theme.SoftEspressoInk
import com.focuscrew.app.ui.theme.TerracottaClay
import com.focuscrew.app.ui.theme.WarmLinen
import com.focuscrew.app.ui.theme.WhisperBorder
import kotlinx.coroutines.delay

@Composable
fun TitanAntiPornFortressCard() {
    val context = LocalContext.current
    val isVpnRunning by FocusCrewVpnService.isVpnRunning.collectAsState()
    val isDefenderActive by AntiPornDefenderManager.isDefenderEnabled.collectAsState()

    val isFortressActive = isVpnRunning || isDefenderActive
    val ulyssesState by UlyssesLockManager.state.collectAsState()
    val cooldownEndTimeMs by ShieldCooldownManager.endTimeMs.collectAsState()

    var showDeactivateDialog by remember { mutableStateOf(false) }
    var showUlyssesCoolDownDialog by remember { mutableStateOf(false) }
    var cardCooldownRemainingMs by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        UlyssesLockManager.initialize(context)
        ShieldCooldownManager.initialize(context)
    }

    LaunchedEffect(cooldownEndTimeMs) {
        if (cooldownEndTimeMs <= 0L) {
            cardCooldownRemainingMs = 0L
            return@LaunchedEffect
        }
        while (true) {
            val remaining = (cooldownEndTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            cardCooldownRemainingMs = remaining
            if (remaining <= 0L) break
            delay(1000L)
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            armAllDefenses(context)
            val vpnIntent = Intent(context, FocusCrewVpnService::class.java)
            context.startService(vpnIntent)
            Toast.makeText(context, "🛡️ Shield Armed: Protection Active!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "VPN activation cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    val trigger1ClickMasterActivation: () -> Unit = {
        ShieldCooldownManager.cancel(context)
        armAllDefenses(context)
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            val vpnIntent = Intent(context, FocusCrewVpnService::class.java)
            context.startService(vpnIntent)
            Toast.makeText(context, "🛡️ Shield Armed: Protection Active!", Toast.LENGTH_SHORT).show()
        }
    }

    val executeDeactivation: () -> Unit = {
        ShieldCooldownManager.cancel(context)
        disarmAllDefenses(context)
        val vpnIntent = Intent(context, FocusCrewVpnService::class.java).apply {
            action = "STOP_VPN"
        }
        context.startService(vpnIntent)
        Toast.makeText(context, "Dopamine Shield deactivated.", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(isFortressActive, isVpnRunning) {
        if (isFortressActive && !isVpnRunning) {
            val prepareIntent = VpnService.prepare(context)
            if (prepareIntent == null) {
                val vpnIntent = Intent(context, FocusCrewVpnService::class.java)
                context.startService(vpnIntent)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DaylightPaper),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isFortressActive) BritishRacingSage.copy(alpha = 0.4f) else WhisperBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Master Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(
                                if (isFortressActive) BritishRacingSage.copy(alpha = 0.12f)
                                else TerracottaClay.copy(alpha = 0.1f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isFortressActive) "🛡️" else "⚡",
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val isWaiting = isFortressActive && cooldownEndTimeMs > 0L && cardCooldownRemainingMs > 0L
                        val isCooldownDone = isFortressActive && cooldownEndTimeMs > 0L && cardCooldownRemainingMs <= 0L
                        val statusColor = when {
                            isWaiting || isCooldownDone -> TerracottaClay
                            isFortressActive -> BritishRacingSage
                            else -> MutedCharcoalOlive
                        }
                        val statusText = when {
                            isWaiting -> "Wait Mode: ${ShieldCooldownManager.formatRemaining(cardCooldownRemainingMs)}"
                            isCooldownDone -> "Cooldown done — tap switch"
                            isFortressActive -> "Active & Enforcing"
                            else -> "Disarmed"
                        }

                        Text(
                            text = "Dopamine Shield",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SoftEspressoInk
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(statusColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = statusText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Switch(
                    checked = isFortressActive,
                    onCheckedChange = { shouldEnable ->
                        if (shouldEnable) {
                            trigger1ClickMasterActivation()
                        } else {
                            if (ulyssesState.isEnabled) {
                                if (UlyssesLockManager.isEligibleToDeactivate()) {
                                    showDeactivateDialog = true
                                } else {
                                    showUlyssesCoolDownDialog = true
                                }
                            } else {
                                showDeactivateDialog = true
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BritishRacingSage,
                        uncheckedThumbColor = MutedCharcoalOlive,
                        uncheckedTrackColor = WarmLinen
                    )
                )
            }

            if (!isFortressActive) {
                Spacer(modifier = Modifier.height(10.dp))
                // OFF STATE: 1-Click Compact Button
                Button(
                    onClick = trigger1ClickMasterActivation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BritishRacingSage),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "⚡ Arm Dopamine Shield (1-Click)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Locks SafeSearch, blocks 1000+ adult domains & filters incognito mode.",
                    fontSize = 11.sp,
                    color = MutedCharcoalOlive,
                    lineHeight = 15.sp
                )
            } else if (!isVpnRunning) {
                Spacer(modifier = Modifier.height(10.dp))
                // Alert if VPN drops while shield is enabled
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerracottaClay.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .border(1.dp, TerracottaClay.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⚠️", fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "VPN Shield Disarmed",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TerracottaClay
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = trigger1ClickMasterActivation,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaClay),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Arm", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Deactivation Reflection Challenge Dialog
    if (showDeactivateDialog) {
        DeactivateFortressDialog(
            onConfirmDeactivate = {
                showDeactivateDialog = false
                executeDeactivation()
            },
            onCancelCooldown = {
                ShieldCooldownManager.cancel(context)
                showDeactivateDialog = false
                Toast.makeText(context, "Cooldown cancelled. Shield stays ON. 🛡️", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showDeactivateDialog = false }
        )
    }

    // 24-Hour Ulysses Cool-Down Dialog
    if (showUlyssesCoolDownDialog) {
        val remainingMs = UlyssesLockManager.getRemainingCoolDownMs()
        val isPending = ulyssesState.isPendingDeactivation
        val hours = remainingMs / (3600 * 1000)
        val mins = (remainingMs % (3600 * 1000)) / (60 * 1000)

        AlertDialog(
            onDismissRequest = { showUlyssesCoolDownDialog = false },
            title = {
                Text(
                    text = "⏳ 24-Hour Ulysses Lock",
                    fontWeight = FontWeight.Bold,
                    color = TerracottaClay
                )
            },
            text = {
                Text(
                    text = if (isPending) {
                        "Deactivation in progress. Time left: ${hours}h ${mins}m.\nShield stays active until tomorrow to prevent impulsive relapse."
                    } else {
                        "Ulysses Lock is active. A 24-hour waiting period is required before turning off the shield."
                    },
                    fontSize = 13.sp,
                    color = SoftEspressoInk
                )
            },
            confirmButton = {
                if (isPending) {
                    Button(
                        onClick = {
                            UlyssesLockManager.cancelDeactivation()
                            showUlyssesCoolDownDialog = false
                            Toast.makeText(context, "Cancelled! Shield unbroken. 🛡️", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BritishRacingSage)
                    ) {
                        Text("Stay Strong", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            UlyssesLockManager.requestDeactivation()
                            showUlyssesCoolDownDialog = false
                            Toast.makeText(context, "24-Hour Countdown Started.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaClay)
                    ) {
                        Text("Start 24h Delay", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showUlyssesCoolDownDialog = false }) {
                    Text("Cancel", color = MutedCharcoalOlive)
                }
            },
            containerColor = DaylightPaper
        )
    }

}

@Composable
private fun DeactivateFortressDialog(
    onConfirmDeactivate: () -> Unit,
    onCancelCooldown: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val endTimeMs by ShieldCooldownManager.endTimeMs.collectAsState()
    var remainingMs by remember { mutableStateOf(0L) }
    var isCountdownComplete by remember { mutableStateOf(false) }

    val hasStartedWaitMode = endTimeMs > 0L

    LaunchedEffect(Unit) {
        ShieldCooldownManager.initialize(context)
    }

    LaunchedEffect(endTimeMs) {
        if (endTimeMs <= 0L) {
            remainingMs = 0L
            isCountdownComplete = false
            return@LaunchedEffect
        }
        while (true) {
            val remaining = (endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingMs = remaining
            if (remaining <= 0L) {
                isCountdownComplete = true
                break
            }
            isCountdownComplete = false
            delay(1000L)
        }
    }

    val formattedCountdown = ShieldCooldownManager.formatRemaining(
        if (hasStartedWaitMode) remainingMs else ShieldCooldownManager.COOLDOWN_DURATION_MS
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "⚠️ Turn Off Shield?",
                fontWeight = FontWeight.Bold,
                color = TerracottaClay
            )
        },
        text = {
            Column {
                Text(
                    text = "Disabling will remove SafeSearch and adult content filters.",
                    fontSize = 12.sp,
                    color = SoftEspressoInk
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        !hasStartedWaitMode ->
                            "A 3-hour wait mode is required before turning off the shield."
                        !isCountdownComplete ->
                            "Pause and breathe: $formattedCountdown...\nTimer keeps running in the background."
                        else ->
                            "Are you sure you want to proceed?"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCountdownComplete) MutedCharcoalOlive else TerracottaClay
                )
            }
        },
        confirmButton = {
            when {
                !hasStartedWaitMode -> {
                    Button(
                        onClick = {
                            val activeEnd = ShieldCooldownManager.startOrResume(context)
                            remainingMs = (activeEnd - System.currentTimeMillis()).coerceAtLeast(0L)
                            isCountdownComplete = remainingMs <= 0L
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaClay)
                    ) {
                        Text(
                            text = "Get in Wait Mode",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                isCountdownComplete -> {
                    Button(
                        onClick = onConfirmDeactivate,
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaClay)
                    ) {
                        Text(
                            text = "Turn Off",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TerracottaClay,
                            disabledContainerColor = WarmLinen
                        )
                    ) {
                        Text(
                            text = "Wait $formattedCountdown",
                            color = MutedCharcoalOlive,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = if (hasStartedWaitMode) onCancelCooldown else onDismiss
            ) {
                Text("Keep On", color = BritishRacingSage, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = DaylightPaper
    )
}

private fun armAllDefenses(context: Context) {
    FocusCrewVpnService.setVpnEnabled(true)
    AntiPornDefenderManager.setDefenderEnabled(true)
    AntiPornDefenderManager.setSafeSearchEnforced(true)
    FreedomVaultManager.setBlockIncognito(true)
}

private fun disarmAllDefenses(context: Context) {
    FocusCrewVpnService.setVpnEnabled(false)
    AntiPornDefenderManager.setDefenderEnabled(false)
    AntiPornDefenderManager.setSafeSearchEnforced(true) // SafeSearch is permanently locked
    FreedomVaultManager.setBlockIncognito(false)
}
