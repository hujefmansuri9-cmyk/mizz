package com.grayscroll.app.ui.screens

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grayscroll.app.GrayScrollApp
import com.grayscroll.app.data.local.AppPrefsSnapshot
import com.grayscroll.app.data.repository.BrainMood
import com.grayscroll.app.service.GrayscaleController
import com.grayscroll.app.ui.components.BrainMascot
import com.grayscroll.app.ui.theme.BgDark
import com.grayscroll.app.ui.theme.GrayScrollTheme
import com.grayscroll.app.ui.theme.IndigoAccent
import com.grayscroll.app.ui.theme.TextPrimary
import com.grayscroll.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Full-screen "Limit Reached" screen shown when daily reels cross 100%.
 */
class LimitReachedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as GrayScrollApp
        val repo = app.repository

        setContent {
            GrayScrollTheme {
                val prefs by repo.prefs.prefsFlow.collectAsState(initial = AppPrefsSnapshot())
                val scope = rememberCoroutineScope()
                var showUnlockDialog by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgDark)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BrainMascot(mood = BrainMood.OVERLOADED, size = 140.dp, showCaption = false)
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Daily Reel Limit Reached",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "GrayScroll switched your display to grayscale to give your brain a break. Colors restore automatically at midnight.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(28.dp))

                    Button(
                        onClick = {
                            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(homeIntent)
                            finish()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Close Reel App & Go Home", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showUnlockDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Emergency Unlock Challenge")
                    }
                }

                if (showUnlockDialog) {
                    UnlockChallengeDialog(
                        trustedPinEnabled = prefs.trustedPinEnabled,
                        trustedPinHolder = prefs.trustedPinName,
                        onVerifyPin = { repo.prefs.verifyTrustedPin(it) },
                        onUnlocked = {
                            scope.launch {
                                repo.prefs.markUnlockedForDate(repo.todayString())
                                GrayscaleController.disableGrayscale(this@LimitReachedActivity)
                                finish()
                            }
                        },
                        onDismiss = { showUnlockDialog = false }
                    )
                }
            }
        }
    }
}
