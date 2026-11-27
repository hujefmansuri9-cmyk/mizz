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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.grayscroll.app.data.local.AppPrefsSnapshot
import com.grayscroll.app.data.local.ReelApp
import com.grayscroll.app.service.PermissionChecker
import com.grayscroll.app.service.PermissionStatus
import com.grayscroll.app.ui.theme.BgDark
import com.grayscroll.app.ui.theme.BorderSubtle
import com.grayscroll.app.ui.theme.EmeraldOk
import com.grayscroll.app.ui.theme.IndigoAccent
import com.grayscroll.app.ui.theme.RoseAlert
import com.grayscroll.app.ui.theme.SurfaceDark
import com.grayscroll.app.ui.theme.SurfaceElevated
import com.grayscroll.app.ui.theme.TextPrimary
import com.grayscroll.app.ui.theme.TextSecondary

@Composable
fun SetupAndSettingsScreen(
    prefs: AppPrefsSnapshot,
    permissions: PermissionStatus,
    onRefreshPermissions: () -> Unit,
    onTestGrayscale: (Boolean) -> Unit,
    onSetTrustedPin: (pin: String, holder: String, lockLimits: Boolean) -> Unit,
    onClearTrustedPin: () -> Unit,
    onPairDevice: (url: String, code: String) -> Unit,
    onSyncNow: () -> Unit,
    onSimulateSwipe: (ReelApp) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val adbCommand = PermissionChecker.adbGrantCommand(context)

    var backendUrl by remember(prefs.sync.backendUrl) { mutableStateOf(prefs.sync.backendUrl) }
    var pairingCode by remember { mutableStateOf("") }

    var pinValue by remember { mutableStateOf("") }
    var pinHolder by remember { mutableStateOf(prefs.trustedPinName) }
    var lockLimits by remember { mutableStateOf(prefs.lockLimitsWithPin) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Setup, ADB & Sync",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))

        // 1. Guided ADB Monochrome Setup
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, if (permissions.writeSecureSettingsGranted) EmeraldOk else BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "System Grayscale (ADB Setup)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    StatusPill(granted = permissions.writeSecureSettingsGranted, pendingLabel = "Fallback Mode")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enable USB Debugging on your phone, connect via USB, and run this one-time ADB command so GrayScroll can toggle Android's native Monochrome color correction:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = adbCommand,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceElevated, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { clipboard.setText(AnnotatedString(adbCommand)) }) {
                        Text("Copy")
                    }
                    OutlinedButton(onClick = onRefreshPermissions) {
                        Text("Verify")
                    }
                    Button(
                        onClick = { onTestGrayscale(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
                    ) {
                        Text("Test ON")
                    }
                    OutlinedButton(onClick = { onTestGrayscale(false) }) {
                        Text("OFF")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Core Permissions Quick Check
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Permissions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                QuickPermRow("Accessibility Service", permissions.accessibilityEnabled) {
                    PermissionChecker.openAccessibilitySettings(context)
                }
                QuickPermRow("Usage Access", permissions.usageAccessGranted) {
                    PermissionChecker.openUsageAccessSettings(context)
                }
                QuickPermRow("Notifications", permissions.notificationsGranted) {
                    PermissionChecker.openNotificationSettings(context)
                }
                QuickPermRow("Overlay Fallback", permissions.overlayGranted) {
                    PermissionChecker.openOverlaySettings(context)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Trusted-Person PIN
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Trusted-Person PIN",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "Let a friend or parent set a secret PIN to hold the early-unlock code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (prefs.trustedPinEnabled) {
                    Text(
                        text = "Active PIN holder: ${prefs.trustedPinName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldOk
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onClearTrustedPin) {
                        Text("Remove Trusted PIN", color = RoseAlert)
                    }
                } else {
                    OutlinedTextField(
                        value = pinHolder,
                        onValueChange = { pinHolder = it },
                        label = { Text("Friend / Parent Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pinValue,
                        onValueChange = { pinValue = it.filter(Char::isDigit).take(6) },
                        label = { Text("4–6 Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = lockLimits, onCheckedChange = { lockLimits = it })
                        Text(
                            text = "Also require PIN to raise daily limits",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = {
                            if (pinValue.length >= 4) {
                                onSetTrustedPin(pinValue, pinHolder, lockLimits)
                                pinValue = ""
                            }
                        },
                        enabled = pinValue.length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
                    ) {
                        Text("Set Trusted PIN")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Web Dashboard Sync (Strictly Daily Totals)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Web Dashboard Sync",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "Privacy guarantee: only daily reel totals per app are uploaded. Screen content never leaves your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    label = { Text("Backend URL (Emulator: http://10.0.2.2:4000)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (prefs.sync.syncToken.isNotBlank()) {
                    Text(
                        text = "Paired as: ${prefs.sync.userEmail}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldOk
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onSyncNow,
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
                    ) {
                        Text("Sync Daily Totals & Limits Now")
                    }
                } else {
                    OutlinedTextField(
                        value = pairingCode,
                        onValueChange = { pairingCode = it.uppercase().take(8) },
                        label = { Text("Pairing Code from Web Settings") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onPairDevice(backendUrl, pairingCode) },
                        enabled = pairingCode.length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
                    ) {
                        Text("Pair & Sync")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 5. QA & Emulator Test Helpers
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Testing & QA Helpers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "Simulate reel swipes on an emulator without installing social apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSimulateSwipe(ReelApp.INSTAGRAM) }) {
                        Text("+1 IG Reel")
                    }
                    OutlinedButton(onClick = { onSimulateSwipe(ReelApp.YOUTUBE) }) {
                        Text("+1 YT Short")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun QuickPermRow(label: String, granted: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPill(granted = granted)
            if (!granted) {
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(onClick = onFix) { Text("Fix") }
            }
        }
    }
}
