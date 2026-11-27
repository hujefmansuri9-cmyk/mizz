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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grayscroll.app.data.local.AppPrefsSnapshot
import com.grayscroll.app.data.local.ReelApp
import com.grayscroll.app.data.repository.DailyDashboardState
import com.grayscroll.app.service.PermissionStatus
import com.grayscroll.app.ui.components.BrainMascot
import com.grayscroll.app.ui.components.ReelProgressRing
import com.grayscroll.app.ui.components.WeeklyBarChart
import com.grayscroll.app.ui.theme.AmberWarn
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
fun HomeScreen(
    state: DailyDashboardState,
    prefs: AppPrefsSnapshot,
    permissions: PermissionStatus,
    onUnlockConfirmed: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean
) {
    var showUnlockModal by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header + Streak badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GrayScroll",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "On-device reel guard",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "Streak: ${state.streakDays}d",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AmberWarn
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Active Grayscale / Warning banner
        if (state.grayscaleEnforced || state.activeFocusName != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.activeFocusName != null) {
                                "Focus Active: ${state.activeFocusName}"
                            } else {
                                "Grayscale Enforced"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Screen stays monochrome until midnight.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showUnlockModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
                    ) {
                        Text("Unlock")
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        } else if (state.progressFraction >= 0.8f) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AmberWarn.copy(alpha = 0.12f)),
                border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Gentle heads-up: you've crossed 80% of today's reel limit.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberWarn
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Main Hero Card: Progress Ring + Brain Mascot
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReelProgressRing(
                        totalToday = state.totalToday,
                        limit = state.limits.globalDailyLimit,
                        grayscaleActive = state.grayscaleEnforced
                    )
                    BrainMascot(
                        mood = state.mood,
                        size = 112.dp,
                        showCaption = false
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val moodSubtitle = when {
                    state.grayscaleEnforced -> "Grayscale is keeping dopamine spikes low."
                    state.progressFraction >= 0.8f -> "Almost at your daily limit — slow down!"
                    state.progressFraction >= 0.4f -> "Staying mindful. Keep an eye on swipes."
                    else -> "Brain is fresh & clear today."
                }
                Text(
                    text = moodSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                val enforcementModeText = when {
                    permissions.writeSecureSettingsGranted -> "Mode: System Monochrome (ADB)"
                    permissions.overlayGranted -> "Mode: Fallback Gray Overlay"
                    else -> "Grayscale permission pending in Setup"
                }
                Text(
                    text = enforcementModeText,
                    modifier = Modifier
                        .background(SurfaceElevated, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (permissions.writeSecureSettingsGranted) EmeraldOk else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Per-App Breakdown
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Today by App",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                ReelApp.entries.forEach { app ->
                    val count = state.countsByApp[app] ?: 0
                    val cap = if (state.limits.perAppEnabled) {
                        "/ ${state.limits.limitFor(app)}"
                    } else {
                        "reels"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(10.dp)
                                    .background(Color(app.accentHex), RoundedCornerShape(5.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = app.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "$count $cap",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Weekly Bar Chart
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderSubtle),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Last 7 Days",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Limit: ${state.limits.globalDailyLimit}/day",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberWarn
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                WeeklyBarChart(
                    weeklyTotals = state.weeklyTotals,
                    dailyLimit = state.limits.globalDailyLimit
                )
            }
        }
    }

    if (showUnlockModal) {
        UnlockChallengeDialog(
            trustedPinEnabled = prefs.trustedPinEnabled,
            trustedPinHolder = prefs.trustedPinName,
            onVerifyPin = onVerifyPin,
            onUnlocked = {
                showUnlockModal = false
                onUnlockConfirmed()
            },
            onDismiss = { showUnlockModal = false }
        )
    }
}
