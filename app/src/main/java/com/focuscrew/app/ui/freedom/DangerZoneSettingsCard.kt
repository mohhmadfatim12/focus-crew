package com.focuscrew.app.ui.freedom

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuscrew.app.data.model.FreedomVaultState
import com.focuscrew.app.service.FreedomVaultManager
import com.focuscrew.app.ui.theme.AntiqueHoneyBrass
import com.focuscrew.app.ui.theme.BritishRacingSage
import com.focuscrew.app.ui.theme.DaylightPaper
import com.focuscrew.app.ui.theme.MutedCharcoalOlive
import com.focuscrew.app.ui.theme.SoftEspressoInk
import com.focuscrew.app.ui.theme.TerracottaClay
import com.focuscrew.app.ui.theme.WarmLinen
import com.focuscrew.app.ui.theme.WhisperBorder

@Composable
fun DangerZoneSettingsCard(
    state: FreedomVaultState,
    isCurfewActiveNow: Boolean
) {
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)

    val startFormatted = FreedomVaultManager.formatTime12Hour(
        state.dangerZoneStartHour,
        state.dangerZoneStartMinute
    )
    val endFormatted = FreedomVaultManager.formatTime12Hour(
        state.dangerZoneEndHour,
        state.dangerZoneEndMinute
    )
    val durationLabel = formatDuration(
        state.dangerZoneStartHour,
        state.dangerZoneStartMinute,
        state.dangerZoneEndHour,
        state.dangerZoneEndMinute
    )

    val openStartPicker = {
        TimePickerDialog(
            context,
            { _, hour, minute ->
                FreedomVaultManager.setDangerZone(
                    enabled = true,
                    startHour = hour,
                    startMinute = minute,
                    endHour = state.dangerZoneEndHour,
                    endMinute = state.dangerZoneEndMinute
                )
            },
            state.dangerZoneStartHour,
            state.dangerZoneStartMinute,
            is24Hour
        ).show()
    }

    val openEndPicker = {
        TimePickerDialog(
            context,
            { _, hour, minute ->
                FreedomVaultManager.setDangerZone(
                    enabled = true,
                    startHour = state.dangerZoneStartHour,
                    startMinute = state.dangerZoneStartMinute,
                    endHour = hour,
                    endMinute = minute
                )
            },
            state.dangerZoneEndHour,
            state.dangerZoneEndMinute,
            is24Hour
        ).show()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DaylightPaper),
        border = BorderStroke(1.dp, WhisperBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row — weighted left side so Switch never overlaps text
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            if (isCurfewActiveNow) TerracottaClay.copy(alpha = 0.12f)
                            else BritishRacingSage.copy(alpha = 0.12f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isCurfewActiveNow) "🌙" else "⏰", fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Night Curfew",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftEspressoInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.dangerZoneEnabled) "Bedtime lockdown enabled" else "Disabled",
                        fontSize = 11.sp,
                        color = MutedCharcoalOlive,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Switch(
                    checked = state.dangerZoneEnabled,
                    onCheckedChange = { isEnabled ->
                        FreedomVaultManager.setDangerZone(isEnabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BritishRacingSage,
                        uncheckedThumbColor = MutedCharcoalOlive,
                        uncheckedTrackColor = WarmLinen
                    )
                )
            }

            if (state.dangerZoneEnabled) {
                Spacer(modifier = Modifier.height(12.dp))

                // Compact Status Banner
                val accentColor = if (isCurfewActiveNow) TerracottaClay else BritishRacingSage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentColor.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCurfewActiveNow) "● Active now" else "○ Scheduled",
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = durationLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Flexible Custom Time Pickers (tap like setting an alarm/timer)
                Text(
                    text = "Tap a time to adjust",
                    fontSize = 11.sp,
                    color = MutedCharcoalOlive,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))

                TimePickerRow(
                    icon = "🌙",
                    label = "Start time",
                    timeText = startFormatted,
                    onClick = openStartPicker
                )
                Spacer(modifier = Modifier.height(6.dp))
                TimePickerRow(
                    icon = "☀️",
                    label = "End time",
                    timeText = endFormatted,
                    onClick = openEndPicker
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Presets (two short centered lines — never clips)
                Text(
                    text = "Quick presets",
                    fontSize = 11.sp,
                    color = MutedCharcoalOlive,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))

                val presets = listOf(
                    Triple("11 PM" to "to 6 AM", 23 to 0, 6 to 0),
                    Triple("10 PM" to "to 5 AM", 22 to 0, 5 to 0),
                    Triple("12 AM" to "to 7 AM", 0 to 0, 7 to 0)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (lines, startPair, endPair) ->
                        val isSelected =
                            state.dangerZoneStartHour == startPair.first &&
                                state.dangerZoneStartMinute == startPair.second &&
                                state.dangerZoneEndHour == endPair.first &&
                                state.dangerZoneEndMinute == endPair.second

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) AntiqueHoneyBrass.copy(alpha = 0.14f) else WarmLinen
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) AntiqueHoneyBrass else WhisperBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    FreedomVaultManager.setDangerZone(
                                        enabled = true,
                                        startHour = startPair.first,
                                        startMinute = startPair.second,
                                        endHour = endPair.first,
                                        endMinute = endPair.second
                                    )
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = lines.first,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) AntiqueHoneyBrass else SoftEspressoInk,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = lines.second,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) AntiqueHoneyBrass else MutedCharcoalOlive,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Locked Apps Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Curfew lock",
                        modifier = Modifier.weight(1f),
                        fontSize = 11.sp,
                        color = MutedCharcoalOlive,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${state.dangerZoneTriggerPackages.size} browsers & media apps",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BritishRacingSage,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
private fun TimePickerRow(
    icon: String,
    label: String,
    timeText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(WarmLinen)
            .border(1.dp, WhisperBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = icon, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = SoftEspressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .background(DaylightPaper, RoundedCornerShape(8.dp))
                .border(1.dp, BritishRacingSage.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = timeText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = BritishRacingSage,
                maxLines = 1
            )
        }
    }
}

private fun formatDuration(
    startHour: Int,
    startMinute: Int,
    endHour: Int,
    endMinute: Int
): String {
    val startTotal = startHour * 60 + startMinute
    val endTotal = endHour * 60 + endMinute
    val durationMinutes = when {
        startTotal == endTotal -> 0
        startTotal < endTotal -> endTotal - startTotal
        else -> (24 * 60 - startTotal) + endTotal
    }
    if (durationMinutes == 0) return "Same time"
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60
    return when {
        mins == 0 -> "${hours}h"
        hours == 0 -> "${mins}m"
        else -> "${hours}h ${mins}m"
    }
}
