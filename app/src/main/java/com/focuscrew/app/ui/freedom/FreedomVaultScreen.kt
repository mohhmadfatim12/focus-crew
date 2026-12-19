package com.focuscrew.app.ui.freedom

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuscrew.app.service.AntiPornDefenderManager
import com.focuscrew.app.service.FreedomVaultManager
import com.focuscrew.app.ui.security.SecuritySettingsCard
import com.focuscrew.app.ui.theme.AntiqueHoneyBrass
import com.focuscrew.app.ui.theme.BritishRacingSage
import com.focuscrew.app.ui.theme.CashmereCream
import com.focuscrew.app.ui.theme.DaylightPaper
import com.focuscrew.app.ui.theme.MutedCharcoalOlive
import com.focuscrew.app.ui.theme.SoftEspressoInk
import com.focuscrew.app.ui.theme.TerracottaClay
import com.focuscrew.app.ui.theme.WarmLinen
import com.focuscrew.app.ui.theme.WhisperBorder

@Composable
fun FreedomVaultScreen(
    initialOpenUrgeBreaker: Boolean = false,
    modifier: Modifier = Modifier
) {
    val state by FreedomVaultManager.state.collectAsState()
    val isCurfewActive = remember(state) {
        FreedomVaultManager.isCurrentTimeInDangerZone()
    }

    var showUrgeBreaker by remember(initialOpenUrgeBreaker) { mutableStateOf(initialOpenUrgeBreaker) }
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CashmereCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Freedom Vault",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SoftEspressoInk
                )
                Text(
                    text = "Dopamine Detox & Privacy Hub",
                    fontSize = 11.sp,
                    color = MutedCharcoalOlive
                )
            }

            // Clean pill badge with single-line no-wrap protection
            Box(
                modifier = Modifier
                    .background(BritishRacingSage.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "🔒 Private",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BritishRacingSage,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Component 1: DOPAMINE DETOX SHIELD (Compact Master Blocker)
        TitanAntiPornFortressCard()

        Spacer(modifier = Modifier.height(10.dp))

        // Component 2: Night Danger Zone Scheduler
        DangerZoneSettingsCard(
            state = state,
            isCurfewActiveNow = isCurfewActive
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Component 7: Security & Anti-Tamper Passcode Protection
        SecuritySettingsCard()

        Spacer(modifier = Modifier.height(10.dp))

        // Reset Streak Button (Compact)
        TextButton(
            onClick = { showResetDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Had a slip? Debrief and reset streak",
                fontSize = 11.sp,
                color = MutedCharcoalOlive
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Dialogs
    if (showUrgeBreaker) {
        UrgeBreakerDialog(
            whyIStartedNote = state.whyIStartedNote,
            onDismiss = { showUrgeBreaker = false },
            onUrgeOvercome = { showUrgeBreaker = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "Compassionate Debrief",
                    fontWeight = FontWeight.Bold,
                    color = SoftEspressoInk
                )
            },
            text = {
                Text(
                    text = "A slip is a moment, not your identity. Your previous clean days are never erased—they rewired your brain.\n\nTake 3 deep breaths, forgive yourself, learn what triggered the slip, and let's begin anew.",
                    fontSize = 12.sp,
                    color = MutedCharcoalOlive,
                    lineHeight = 17.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        FreedomVaultManager.resetStreak()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BritishRacingSage)
                ) {
                    Text("Reset & Rebuild", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = MutedCharcoalOlive)
                }
            },
            containerColor = DaylightPaper
        )
    }
}
