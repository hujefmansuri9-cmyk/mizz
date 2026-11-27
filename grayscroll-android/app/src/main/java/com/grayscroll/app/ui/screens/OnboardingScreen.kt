package com.grayscroll.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grayscroll.app.data.repository.BrainMood
import com.grayscroll.app.service.PermissionChecker
import com.grayscroll.app.service.PermissionStatus
import com.grayscroll.app.ui.components.BrainMascot
import com.grayscroll.app.ui.theme.BgDark
import com.grayscroll.app.ui.theme.BorderSubtle
import com.grayscroll.app.ui.theme.EmeraldOk
import com.grayscroll.app.ui.theme.IndigoAccent
import com.grayscroll.app.ui.theme.SurfaceDark
import com.grayscroll.app.ui.theme.SurfaceElevated
import com.grayscroll.app.ui.theme.TextPrimary
import com.grayscroll.app.ui.theme.TextSecondary

@Composable
fun OnboardingScreen(
    permissions: PermissionStatus,
    onRefreshPermissions: () -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val adbCommand = PermissionChecker.adbGrantCommand(context)

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        BrainMascot(mood = BrainMood.FRESH, size = 96.dp, showCaption = false)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Welcome to GrayScroll",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Break infinite reel loops by fading your screen to black & white when your daily limit is reached. Everything runs strictly on-device.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        PermissionCard(
            title = "1. Accessibility Service",
            why = "Detects vertical swipes inside Instagram Reels, YouTube Shorts, Facebook Reels, and Snapchat Spotlight so 1 swipe = 1 reel. Screen text and video content are never saved or uploaded.",
            granted = permissions.accessibilityEnabled,
            actionLabel = if (permissions.accessibilityEnabled) "Enabled" else "Enable Accessibility",
            onAction = { PermissionChecker.openAccessibilitySettings(context) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        PermissionCard(
            title = "2. Usage Access",
            why = "Identifies which app is currently in the foreground so GrayScroll resets fallback overlays the moment you exit a reel app.",
            granted = permissions.usageAccessGranted,
            actionLabel = if (permissions.usageAccessGranted) "Granted" else "Grant Usage Access",
            onAction = { PermissionChecker.openUsageAccessSettings(context) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        PermissionCard(
            title = "3. Notifications",
            why = "Delivers gentle alerts at 80% of your limit, notifies you at 100%, and keeps the foreground tracker reliable across restarts.",
            granted = permissions.notificationsGranted,
            actionLabel = if (permissions.notificationsGranted) "Allowed" else "Allow Notifications",
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    PermissionChecker.openNotificationSettings(context)
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        PermissionCard(
            title = "4. Display Over Other Apps (Fallback)",
            why = "Optional fallback: renders a muted gray tint over reel apps if system monochrome (ADB) hasn't been enabled yet.",
            granted = permissions.overlayGranted,
            actionLabel = if (permissions.overlayGranted) "Granted" else "Allow Overlay",
            onAction = { PermissionChecker.openOverlaySettings(context) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Guided ADB setup preview
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, if (permissions.writeSecureSettingsGranted) EmeraldOk else BorderSubtle),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "5. System Grayscale (ADB Once)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    StatusPill(granted = permissions.writeSecureSettingsGranted, pendingLabel = "Optional")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Allows GrayScroll to flip Android's native monochrome color filter (Settings.Secure) automatically. Run once from your computer:",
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
                Spacer(modifier = Modifier.height(8.dp))
                Row {
                    OutlinedButton(onClick = { clipboard.setText(AnnotatedString(adbCommand)) }) {
                        Text("Copy ADB Command")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onRefreshPermissions) {
                        Text("Re-check")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = if (permissions.allRequiredGranted) "Start Using GrayScroll" else "Continue to Dashboard",
                fontWeight = FontWeight.Bold
            )
        }
        if (!permissions.allRequiredGranted) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "You can finish granting permissions anytime from the Setup tab.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PermissionCard(
    title: String,
    why: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, if (granted) EmeraldOk.copy(alpha = 0.7f) else BorderSubtle),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                StatusPill(granted = granted)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = why,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onAction,
                enabled = !granted
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun StatusPill(granted: Boolean, pendingLabel: String = "Needed") {
    val bg = if (granted) EmeraldOk.copy(alpha = 0.16f) else SurfaceElevated
    val fg = if (granted) EmeraldOk else TextSecondary
    Text(
        text = if (granted) "Granted" else pendingLabel,
        modifier = Modifier
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = fg
    )
}
