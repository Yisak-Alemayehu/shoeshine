package com.shinebot.app.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shinebot.app.bluetooth.AndroidBluetoothGateway
import com.shinebot.app.protocol.MachineState
import com.shinebot.app.ui.components.AlertIcon
import com.shinebot.app.ui.components.BluetoothIcon
import com.shinebot.app.ui.components.OverlayCard
import com.shinebot.app.ui.components.ShoeIcon
import com.shinebot.app.ui.screens.ConnectScreen
import com.shinebot.app.ui.screens.DoneScreen
import com.shinebot.app.ui.screens.HistoryScreen
import com.shinebot.app.ui.screens.HomeScreen
import com.shinebot.app.ui.screens.OnboardingScreen
import com.shinebot.app.ui.screens.SettingsScreen
import com.shinebot.app.ui.screens.ShiningScreen
import com.shinebot.app.ui.screens.SplashScreen
import com.shinebot.app.ui.theme.OverlayScrim
import com.shinebot.app.ui.theme.ShineBotTheme
import com.shinebot.app.ui.theme.ShineTheme
import com.shinebot.app.ui.theme.StopText

@Composable
fun ShineBotRoot(viewModel: ShineViewModel) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        viewModel.setPermissionsGranted(result.values.all { it })
    }
    val enableBtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.refreshBluetooth() }

    LaunchedEffect(Unit) {
        val granted = AndroidBluetoothGateway.requiredPermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        viewModel.setPermissionsGranted(granted)
    }

    LaunchedEffect(state.machineState, state.settings.soundEnabled) {
        if (!state.settings.soundEnabled) return@LaunchedEffect
        val tone = when (state.machineState) {
            MachineState.READY -> ToneGenerator.TONE_PROP_BEEP
            MachineState.DONE -> ToneGenerator.TONE_PROP_ACK
            MachineState.STOPPED -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
            else -> null
        } ?: return@LaunchedEffect
        runCatching {
            val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            generator.startTone(tone, 180)
        }
    }

    fun haptic(heavy: Boolean = false) {
        if (!state.settings.vibrationEnabled) return
        view.performHapticFeedback(
            if (heavy) android.view.HapticFeedbackConstants.LONG_PRESS
            else android.view.HapticFeedbackConstants.KEYBOARD_TAP,
        )
    }

    ShineBotTheme(state.settings.theme) {
        Box(Modifier.fillMaxSize().background(ShineTheme.colors.background)) {
            when (state.route) {
                AppRoute.SPLASH -> SplashScreen(viewModel::onSplashFinished)
                AppRoute.ONBOARDING -> OnboardingScreen(
                    step = state.onboardingStep,
                    onNext = { haptic(); viewModel.onboardingNext() },
                    onSkip = { haptic(); viewModel.skipOnboarding() },
                )
                AppRoute.CONNECT -> ConnectScreen(
                    state = state,
                    onSelect = { haptic(); viewModel.selectDevice(it) },
                    onConnect = { haptic(); viewModel.connectSelected() },
                    onRetry = { haptic(); viewModel.retryConnect() },
                    onChooseAnother = viewModel::chooseAnotherDevice,
                    onOpenSettings = {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    onEnableBluetooth = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(AndroidBluetoothGateway.requiredPermissions())
                        } else {
                            enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        }
                    },
                    onHelp = viewModel::openOnboarding,
                    onToggleDemo = viewModel::setDemoMode,
                    onRequestPermissions = { permissionLauncher.launch(AndroidBluetoothGateway.requiredPermissions()) },
                )
                AppRoute.HOME -> HomeScreen(
                    state = state,
                    onMode = { haptic(); viewModel.selectMode(it) },
                    onCustom = { viewModel.setCustomSeconds(it) },
                    onStart = { haptic(); viewModel.startShining() },
                    onStop = { haptic(true); viewModel.emergencyStop() },
                    onHome = viewModel::goHome,
                    onHistory = viewModel::goHistory,
                    onSettings = viewModel::goSettings,
                    onDemoPlace = viewModel::demoPlaceShoe,
                    onDemoLift = viewModel::demoLiftShoe,
                )
                AppRoute.SHINING -> ShiningScreen(state) { haptic(true); viewModel.emergencyStop() }
                AppRoute.DONE -> DoneScreen(
                    state = state,
                    onRate = viewModel::rateLastSession,
                    onAgain = { haptic(); viewModel.shineAgain() },
                    onHome = viewModel::goHome,
                )
                AppRoute.HISTORY -> HistoryScreen(state, viewModel::goHome, viewModel::goHistory, viewModel::goSettings)
                AppRoute.SETTINGS -> SettingsScreen(
                    state = state,
                    onHome = viewModel::goHome,
                    onHistory = viewModel::goHistory,
                    onSettings = viewModel::goSettings,
                    onDefaultMode = {
                        val next = when (state.settings.defaultMode) {
                            com.shinebot.app.protocol.ShineMode.QUICK -> com.shinebot.app.protocol.ShineMode.NORMAL
                            com.shinebot.app.protocol.ShineMode.NORMAL -> com.shinebot.app.protocol.ShineMode.DEEP
                            else -> com.shinebot.app.protocol.ShineMode.QUICK
                        }
                        viewModel.setDefaultMode(next)
                    },
                    onSound = viewModel::setSound,
                    onVibration = viewModel::setVibration,
                    onTheme = viewModel::setTheme,
                    onDevice = viewModel::goConnect,
                    onHelp = viewModel::openOnboarding,
                    onAbout = viewModel::showAbout,
                    onDemo = viewModel::setDemoMode,
                    onToggleLog = viewModel::toggleSerialLog,
                    onDisconnect = viewModel::disconnect,
                    onDemoDrop = viewModel::demoDropLink,
                )
            }

            if (state.overlay != OverlayDialog.NONE) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(OverlayScrim),
                    contentAlignment = Alignment.Center,
                ) {
                    when (state.overlay) {
                        OverlayDialog.NO_SHOE -> OverlayCard(
                            title = "No shoe detected",
                            body = "Place your shoe on the stand. Start unlocks when the light turns gold.",
                            action = "Got it",
                            onAction = viewModel::dismissOverlay,
                        ) { ShoeIcon(com.shinebot.app.ui.theme.Gold, 32.dp, dashed = true) }
                        OverlayDialog.SHOE_REMOVED -> OverlayCard(
                            title = "Shoe removed — machine stopped",
                            body = "The brushes stopped for your safety. Put your shoe back and press Start to shine again.",
                            action = "OK",
                            onAction = viewModel::dismissOverlay,
                        ) { ShoeIcon(StopText, 32.dp) }
                        OverlayDialog.BLUETOOTH_LOST -> OverlayCard(
                            title = "Bluetooth disconnected",
                            body = "We lost the link to ${state.connectedName ?: state.settings.lastDeviceName ?: "HC-05"}. Check the machine is on and your phone is nearby.",
                            action = "Reconnect",
                            onAction = viewModel::reconnectFromOverlay,
                        ) { BluetoothIcon(StopText, 32.dp) }
                        OverlayDialog.ABOUT -> OverlayCard(
                            title = "ShineBot",
                            body = "Automatic shoe shine machine controller for Yisak Alemayehu’s HCI project at Unity University. Classic Bluetooth SPP, HC-05 / HC-06, PIN 1234 or 0000.",
                            action = "Close",
                            onAction = viewModel::dismissOverlay,
                        ) { AlertIcon(com.shinebot.app.ui.theme.Gold, 32.dp) }
                        OverlayDialog.NONE -> Unit
                    }
                }
            }
        }
    }
}
