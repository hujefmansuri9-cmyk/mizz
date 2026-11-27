package com.grayscroll.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.grayscroll.app.data.local.AppPrefsSnapshot
import com.grayscroll.app.data.local.FocusScheduleEntity
import com.grayscroll.app.data.local.UserLimits
import com.grayscroll.app.ui.theme.AmberWarn
import com.grayscroll.app.ui.theme.BgDark
import com.grayscroll.app.ui.theme.BorderSubtle
import com.grayscroll.app.ui.theme.IndigoAccent
import com.grayscroll.app.ui.theme.RoseAlert
import com.grayscroll.app.ui.theme.SurfaceDark
import com.grayscroll.app.ui.theme.TextPrimary
import com.grayscroll.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun LimitsScreen(
    prefs: AppPrefsSnapshot,
    schedules: List<FocusScheduleEntity>,
    onSaveLimits: (UserLimits) -> Unit,
    onSaveSchedule: (FocusScheduleEntity) -> Unit,
    onDeleteSchedule: (FocusScheduleEntity) -> Unit,
    onVerifyPin: suspend (String) -> Boolean
) {
    val scope = rememberCoroutineScope()
    var globalText by remember { mutableStateOf(prefs.limits.globalDailyLimit.toString()) }
    var perAppEnabled by remember { mutableStateOf(prefs.limits.perAppEnabled) }
    var igText by remember { mutableStateOf(prefs.limits.instagramLimit.toString()) }
    var ytText by remember { mutableStateOf(prefs.limits.youtubeLimit.toString()) }
    var fbText by remember { mutableStateOf(prefs.limits.facebookLimit.toString()) }
    var snapText by remember { mutableStateOf(prefs.limits.snapchatLimit.toString()) }

    var pinUnlockedSession by remember { mutableStateOf(false) }
    var showPinPrompt by remember { mutableStateOf(false) }
    var showAddSchedule by remember { mutableStateOf(false) }

    LaunchedEffect(prefs.limits) {
        globalText = prefs.limits.globalDailyLimit.toString()
        perAppEnabled = prefs.limits.perAppEnabled
        igText = prefs.limits.instagramLimit.toString()
        ytText = prefs.limits.youtubeLimit.toString()
        fbText = prefs.limits.facebookLimit.toString()
        snapText = prefs.limits.snapchatLimit.toString()
    }

    val isLocked = prefs.trustedPinEnabled && prefs.lockLimitsWithPin && !pinUnlockedSession

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Daily Limits & Focus",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = "Changes sync automatically with your Web Dashboard.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (isLocked) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, AmberWarn),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Locked by ${prefs.trustedPinName}'s PIN",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberWarn
                    )
                    OutlinedButton(onClick = { showPinPrompt = true }) {
                        Text("Enter PIN")
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Global Limit Card (Slider + Number Input)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Global Daily Reel Limit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val sliderVal = (globalText.toIntOrNull() ?: 30).coerceIn(5, 200).toFloat()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Slider(
                        value = sliderVal,
                        onValueChange = { if (!isLocked) globalText = it.toInt().toString() },
                        valueRange = 5f..200f,
                        enabled = !isLocked,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedTextField(
                        value = globalText,
                        onValueChange = { v ->
                            if (!isLocked && v.all { it.isDigit() } && v.length <= 3) {
                                globalText = v
                            }
                        },
                        enabled = !isLocked,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(84.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Optional Per-App Limits",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Trigger grayscale when any individual app crosses its cap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = perAppEnabled,
                        onCheckedChange = { if (!isLocked) perAppEnabled = it },
                        enabled = !isLocked
                    )
                }

                if (perAppEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AppLimitRow("Instagram Reels", igText, !isLocked) { igText = it }
                    AppLimitRow("YouTube Shorts", ytText, !isLocked) { ytText = it }
                    AppLimitRow("Facebook Reels", fbText, !isLocked) { fbText = it }
                    AppLimitRow("Snapchat Spotlight", snapText, !isLocked) { snapText = it }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onSaveLimits(
                            UserLimits(
                                globalDailyLimit = (globalText.toIntOrNull() ?: 30).coerceIn(1, 500),
                                perAppEnabled = perAppEnabled,
                                instagramLimit = (igText.toIntOrNull() ?: 15).coerceIn(1, 300),
                                youtubeLimit = (ytText.toIntOrNull() ?: 15).coerceIn(1, 300),
                                facebookLimit = (fbText.toIntOrNull() ?: 10).coerceIn(1, 300),
                                snapchatLimit = (snapText.toIntOrNull() ?: 10).coerceIn(1, 300)
                            )
                        )
                    },
                    enabled = !isLocked,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
                ) {
                    Text("Save Limits", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Scheduled Focus Modes (Study, Sleep, Custom)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scheduled Focus Modes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Force grayscale during study or sleep hours.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = { showAddSchedule = true },
                        enabled = !isLocked
                    ) {
                        Text("+ Add")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                schedules.forEach { schedule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = schedule.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = "${schedule.modeType} • ${schedule.formattedRange()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isLocked && schedule.modeType == "CUSTOM") {
                                TextButton(onClick = { onDeleteSchedule(schedule) }) {
                                    Text("Del", color = RoseAlert)
                                }
                            }
                            Switch(
                                checked = schedule.enabled,
                                onCheckedChange = { checked ->
                                    if (!isLocked) onSaveSchedule(schedule.copy(enabled = checked))
                                },
                                enabled = !isLocked
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPinPrompt) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPinPrompt = false },
            title = { Text("Enter ${prefs.trustedPinName}'s PIN") },
            text = {
                Column {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("4–6 digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    if (pinError) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Incorrect PIN", color = RoseAlert, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        if (onVerifyPin(pinInput)) {
                            pinUnlockedSession = true
                            showPinPrompt = false
                        } else {
                            pinError = true
                        }
                    }
                }) {
                    Text("Verify")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinPrompt = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddSchedule) {
        AddScheduleDialog(
            onSave = {
                onSaveSchedule(it)
                showAddSchedule = false
            },
            onDismiss = { showAddSchedule = false }
        )
    }
}

@Composable
private fun AppLimitRow(
    label: String,
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit
) {
    val sliderVal = (value.toIntOrNull() ?: 15).coerceIn(1, 100).toFloat()
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            OutlinedTextField(
                value = value,
                onValueChange = { v -> if (v.all(Char::isDigit) && v.length <= 3) onChange(v) },
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.width(76.dp)
            )
        }
        Slider(
            value = sliderVal,
            onValueChange = { onChange(it.toInt().toString()) },
            valueRange = 1f..100f,
            enabled = enabled
        )
    }
}

@Composable
private fun AddScheduleDialog(
    onSave: (FocusScheduleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("Deep Work") }
    var startHour by remember { mutableStateOf("14") }
    var startMin by remember { mutableStateOf("00") }
    var endHour by remember { mutableStateOf("17") }
    var endMin by remember { mutableStateOf("00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Focus Schedule") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Mode Name") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("Start Hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMin,
                        onValueChange = { startMin = it.filter(Char::isDigit).take(2) },
                        label = { Text("Start Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("End Hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endMin,
                        onValueChange = { endMin = it.filter(Char::isDigit).take(2) },
                        label = { Text("End Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    FocusScheduleEntity(
                        name = name.ifBlank { "Custom Focus" },
                        modeType = "CUSTOM",
                        startHour = (startHour.toIntOrNull() ?: 14).coerceIn(0, 23),
                        startMinute = (startMin.toIntOrNull() ?: 0).coerceIn(0, 59),
                        endHour = (endHour.toIntOrNull() ?: 17).coerceIn(0, 23),
                        endMinute = (endMin.toIntOrNull() ?: 0).coerceIn(0, 59),
                        enabled = true
                    )
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
