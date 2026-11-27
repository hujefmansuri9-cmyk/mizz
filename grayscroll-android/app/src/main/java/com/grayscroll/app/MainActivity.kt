package com.grayscroll.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.grayscroll.app.service.TrackingForegroundService
import com.grayscroll.app.ui.MainViewModel
import com.grayscroll.app.ui.screens.HomeScreen
import com.grayscroll.app.ui.screens.LimitsScreen
import com.grayscroll.app.ui.screens.OnboardingScreen
import com.grayscroll.app.ui.screens.SetupAndSettingsScreen
import com.grayscroll.app.ui.theme.BgDark
import com.grayscroll.app.ui.theme.GrayScrollTheme
import com.grayscroll.app.ui.theme.SurfaceDark

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GrayScrollTheme {
                val dashboard by viewModel.dashboardState.collectAsState()
                val prefs by viewModel.prefsState.collectAsState()
                val schedules by viewModel.focusSchedules.collectAsState()
                val permissions by viewModel.permissions.collectAsState()
                val banner by viewModel.statusBanner.collectAsState()

                val snackbarHostState = remember { SnackbarHostState() }
                var selectedTab by remember { mutableIntStateOf(0) }

                LaunchedEffect(banner) {
                    banner?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearBanner()
                    }
                }

                LaunchedEffect(prefs.onboardingDone) {
                    if (prefs.onboardingDone) {
                        TrackingForegroundService.start(this@MainActivity)
                    }
                }

                if (!prefs.onboardingDone) {
                    OnboardingScreen(
                        permissions = permissions,
                        onRefreshPermissions = { viewModel.refreshPermissions() },
                        onContinue = { viewModel.completeOnboarding() }
                    )
                } else {
                    Scaffold(
                        containerColor = BgDark,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            NavigationBar(containerColor = SurfaceDark) {
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                                    label = { Text("Home") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.Rounded.Tune, contentDescription = "Limits") },
                                    label = { Text("Limits") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Setup") },
                                    label = { Text("Setup") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(innerPadding)) {
                            when (selectedTab) {
                                0 -> HomeScreen(
                                    state = dashboard,
                                    prefs = prefs,
                                    permissions = permissions,
                                    onUnlockConfirmed = { viewModel.unlockUntilMidnight() },
                                    onVerifyPin = { viewModel.verifyTrustedPin(it) }
                                )
                                1 -> LimitsScreen(
                                    prefs = prefs,
                                    schedules = schedules,
                                    onSaveLimits = { viewModel.updateLimits(it) },
                                    onSaveSchedule = { viewModel.saveFocusSchedule(it) },
                                    onDeleteSchedule = { viewModel.deleteFocusSchedule(it) },
                                    onVerifyPin = { viewModel.verifyTrustedPin(it) }
                                )
                                else -> SetupAndSettingsScreen(
                                    prefs = prefs,
                                    permissions = permissions,
                                    onRefreshPermissions = { viewModel.refreshPermissions() },
                                    onTestGrayscale = { viewModel.toggleTestGrayscale(it) },
                                    onSetTrustedPin = { pin, holder, lock ->
                                        viewModel.setTrustedPin(pin, holder, lock)
                                    },
                                    onClearTrustedPin = { viewModel.clearTrustedPin() },
                                    onPairDevice = { url, code -> viewModel.pairWithWebDashboard(url, code) },
                                    onSyncNow = { viewModel.syncNow() },
                                    onSimulateSwipe = { viewModel.simulateReelSwipe(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}
