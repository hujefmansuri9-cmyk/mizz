package com.grayscroll.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.grayscroll.app.ui.theme.IndigoAccent
import com.grayscroll.app.ui.theme.RoseAlert
import com.grayscroll.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REQUIRED_PHRASE = "I choose to scroll mindfully"

@Composable
fun UnlockChallengeDialog(
    trustedPinEnabled: Boolean,
    trustedPinHolder: String,
    onVerifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tabs = if (trustedPinEnabled) {
        listOf("PIN ($trustedPinHolder)", "30s Wait", "Phrase")
    } else {
        listOf("30s Wait", "Phrase")
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(30) }
    var phraseInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab, trustedPinEnabled) {
        val waitTabIdx = if (trustedPinEnabled) 1 else 0
        if (selectedTab == waitTabIdx) {
            secondsLeft = 30
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft--
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unlock Challenge", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                val mode = tabs[selectedTab]
                when {
                    mode.startsWith("PIN") -> {
                        Text(
                            text = "Ask $trustedPinHolder to enter the secret PIN to restore color until midnight.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                pinError = false
                                pinInput = it.filter(Char::isDigit).take(6)
                            },
                            label = { Text("Trusted PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (pinError) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Incorrect PIN", color = RoseAlert, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    mode == "30s Wait" -> {
                        Text(
                            text = if (secondsLeft > 0) {
                                "Take a slow breath. Screen unlocks in $secondsLeft seconds..."
                            } else {
                                "Mindful pause complete. You may restore colors now."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (30 - secondsLeft) / 30f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        Text(
                            text = "Type this exact phrase to confirm:",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"$REQUIRED_PHRASE\"",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = phraseInput,
                            onValueChange = { phraseInput = it },
                            placeholder = { Text(REQUIRED_PHRASE) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            val mode = tabs[selectedTab]
            val canConfirm = when {
                mode.startsWith("PIN") -> pinInput.length >= 4
                mode == "30s Wait" -> secondsLeft == 0
                else -> phraseInput.trim().equals(REQUIRED_PHRASE, ignoreCase = false)
            }
            Button(
                onClick = {
                    if (mode.startsWith("PIN")) {
                        scope.launch {
                            if (onVerifyPin(pinInput)) onUnlocked() else pinError = true
                        }
                    } else {
                        onUnlocked()
                    }
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
            ) {
                Text("Restore Colors")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Stay Grayscale") }
        }
    )
}
