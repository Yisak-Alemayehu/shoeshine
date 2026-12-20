package com.shinebot.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shinebot.app.bluetooth.ConnectionStatus
import com.shinebot.app.ui.ShineUiState
import com.shinebot.app.ui.components.AlertIcon
import com.shinebot.app.ui.components.BluetoothIcon
import com.shinebot.app.ui.components.PrimaryButton
import com.shinebot.app.ui.components.ShineBotLogo
import com.shinebot.app.ui.components.SignalBars
import com.shinebot.app.ui.components.Spinner
import com.shinebot.app.ui.components.TopBar
import com.shinebot.app.ui.theme.Charcoal
import com.shinebot.app.ui.theme.DisabledFill
import com.shinebot.app.ui.theme.DisabledText
import com.shinebot.app.ui.theme.Gold
import com.shinebot.app.ui.theme.InterFamily
import com.shinebot.app.ui.theme.PoppinsFamily
import com.shinebot.app.ui.theme.ShineTheme
import com.shinebot.app.ui.theme.StopRed
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val colors = ShineTheme.colors
    val load = rememberInfiniteTransition(label = "load")
    val shift by load.animateFloat(
        0f,
        56f,
        infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "shift",
    )
    LaunchedEffect(Unit) {
        delay(1800)
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(onClick = onFinished),
    ) {
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(176.dp)
                    .border(1.dp, Gold.copy(0.18f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(136.dp)
                        .border(1.dp, Gold.copy(0.32f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    ShineBotLogo(size = 104.dp)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("ShineBot", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp)
            Text("Smart Shoe Shine", color = colors.textGrey, fontSize = 16.sp, fontFamily = InterFamily)
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .width(96.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF34343E)),
            ) {
                Box(
                    Modifier
                        .offset(x = shift.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Gold),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("HCI course project · Unity University", color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
        }
    }
}

@Composable
fun OnboardingScreen(step: Int, onNext: () -> Unit, onSkip: () -> Unit) {
    val colors = ShineTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("STEP ${step + 1} OF 3", color = colors.textGrey, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily)
            if (step < 2) {
                Text("Skip", color = colors.textGrey, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onSkip).padding(12.dp), fontFamily = InterFamily)
            } else {
                Spacer(Modifier.width(48.dp))
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (step) {
                0 -> OnboardingArtPair()
                1 -> OnboardingArtPlace()
                else -> OnboardingArtStart()
            }
        }
        val title = listOf("1. Pair Bluetooth", "2. Place your shoe", "3. Pick a mode and press Start")[step]
        val body = when (step) {
            0 -> buildAnnotatedString {
                append("Open your phone’s Bluetooth settings and pair ")
                withStyle(SpanStyle(color = colors.text, fontWeight = FontWeight.SemiBold)) { append("HC-05") }
                append(". When asked, the PIN is ")
                withStyle(SpanStyle(color = colors.text, fontWeight = FontWeight.SemiBold)) { append("1234") }
                append(".")
            }
            1 -> buildAnnotatedString {
                append("Set your shoe on the stand. When the sensor sees it, the machine light and the app both turn ")
                withStyle(SpanStyle(color = Gold, fontWeight = FontWeight.SemiBold)) { append("gold") }
                append(".")
            }
            else -> buildAnnotatedString {
                append("Quick, Normal or Deep — or set your own time. Tap the red ")
                withStyle(SpanStyle(color = colors.text, fontWeight = FontWeight.SemiBold)) { append("STOP") }
                append(" any time to halt the brushes.")
            }
        }
        Text(title, color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp)
        Spacer(Modifier.height(12.dp))
        Text(body, color = colors.textGrey, fontSize = 16.sp, lineHeight = 24.sp, fontFamily = InterFamily)
        Spacer(Modifier.height(40.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(if (index == step) 24.dp else 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (index == step) Gold else Color(0xFF44444F)),
                    )
                }
            }
            Box(
                Modifier
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Gold)
                    .clickable(onClick = onNext)
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (step == 2) "Get started" else "Next",
                    color = Charcoal,
                    fontFamily = PoppinsFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun OnboardingArtPair() {
    Box(
        Modifier
            .size(248.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(ShineTheme.colors.surface),
        contentAlignment = Alignment.Center,
    ) {
        BluetoothIcon(Gold, 88.dp)
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = (-28).dp)
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Gold)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("PIN 1234", color = Charcoal, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun OnboardingArtPlace() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(248.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(ShineTheme.colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            com.shinebot.app.ui.components.ShoeIcon(ShineTheme.colors.text, 96.dp)
        }
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Gold.copy(0.14f))
                .border(1.dp, Gold.copy(0.5f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Gold))
            Text("Shoe detected — ready", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
        }
    }
}

@Composable
private fun OnboardingArtStart() {
    Box(
        Modifier
            .size(248.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(ShineTheme.colors.surface),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModePill("15 s", false)
                ModePill("30 s", true)
                ModePill("45 s", false)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(Modifier.size(88.dp).clip(CircleShape).background(Color(0xFF2ECC71)), contentAlignment = Alignment.Center) {
                    com.shinebot.app.ui.components.PlayIcon(Charcoal, 36.dp)
                }
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(StopRed), contentAlignment = Alignment.Center) {
                    com.shinebot.app.ui.components.StopSquareIcon(Color.White, 22.dp)
                }
            }
        }
    }
}

@Composable
private fun ModePill(text: String, selected: Boolean) {
    Box(
        Modifier
            .width(60.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Gold.copy(0.14f) else Color.Transparent)
            .border(if (selected) 2.dp else 1.dp, if (selected) Gold else Color(0xFF44444F), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Gold else ShineTheme.colors.textGrey, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
    }
}

@Composable
fun ConnectScreen(
    state: ShineUiState,
    onSelect: (String) -> Unit,
    onConnect: () -> Unit,
    onRetry: () -> Unit,
    onChooseAnother: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onHelp: () -> Unit,
    onToggleDemo: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
) {
    val colors = ShineTheme.colors
    Column(Modifier.fillMaxSize().background(colors.background)) {
        TopBar("Connect", showLogo = true, connection = state.connection, demo = state.settings.demoMode, trailingHelp = true, onHelp = onHelp)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DemoToggle(state.settings.demoMode, onToggleDemo)
            when {
                state.connection == ConnectionStatus.FAILED -> FailedBanner(state.connectedName ?: selectedName(state))
                !state.bluetoothEnabled -> BluetoothOffBanner(onEnableBluetooth)
                state.connection == ConnectionStatus.CONNECTING || state.searching -> SearchingBanner()
                else -> SearchingBanner(idle = true)
            }

            if (!state.permissionsGranted && !state.settings.demoMode) {
                PrimaryButton("Allow Bluetooth access", onRequestPermissions)
            }

            if (state.connection == ConnectionStatus.FAILED) {
                Text("PAIRED DEVICES", color = colors.textGrey, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily)
                val failed = state.devices.firstOrNull { it.address == state.selectedAddress }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface)) {
                    DeviceRow(failed?.name ?: "HC-05", "ShineBot · no response", selected = false, failed = true, shine = true, onClick = {})
                }
                QuickChecks()
            } else if (!state.bluetoothEnabled || state.devices.isEmpty()) {
                EmptyDevices(onOpenSettings)
            } else {
                Text("PAIRED DEVICES", color = colors.textGrey, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface)) {
                    state.devices.forEachIndexed { index, device ->
                        DeviceRow(
                            name = device.name,
                            subtitle = device.signalHint,
                            selected = device.address == state.selectedAddress,
                            failed = false,
                            shine = device.isShineBotModule,
                            onClick = { onSelect(device.address) },
                        )
                        if (index != state.devices.lastIndex) {
                            Box(Modifier.padding(start = 70.dp).fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                        }
                    }
                }
                HintCard(onOpenSettings)
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                state.connection == ConnectionStatus.FAILED -> {
                    PrimaryButton("Retry", onRetry, leading = { Text("↻", color = Charcoal, fontSize = 18.sp) })
                    Text(
                        "Choose another device",
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onChooseAnother).padding(12.dp),
                        color = Gold,
                        textAlign = TextAlign.Center,
                        fontFamily = PoppinsFamily,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                state.devices.isEmpty() || !state.bluetoothEnabled -> {
                    Box(
                        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(DisabledFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Connect", color = DisabledText, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    }
                    Text("Connect unlocks once a paired device shows up.", color = colors.textGrey, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), fontFamily = InterFamily)
                }
                else -> {
                    val name = selectedName(state)
                    PrimaryButton(
                        if (state.connection == ConnectionStatus.CONNECTING) "Connecting…" else "Connect to $name",
                        onConnect,
                        enabled = state.connection != ConnectionStatus.CONNECTING && state.selectedAddress != null,
                        leading = { BluetoothIcon(Charcoal, 22.dp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoToggle(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val colors = ShineTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .clickable { onToggle(!enabled) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Demo / Simulator", color = colors.text, fontWeight = FontWeight.SemiBold, fontFamily = PoppinsFamily)
            Text("Present the full UI without the Arduino powered on.", color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
        Box(
            Modifier
                .width(52.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (enabled) Gold else colors.surfaceHi)
                .border(2.dp, if (enabled) Gold else colors.outline, RoundedCornerShape(16.dp)),
        ) {
            Box(
                Modifier
                    .padding(4.dp)
                    .offset(x = if (enabled) 20.dp else 0.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (enabled) Charcoal else colors.textGrey),
            )
        }
    }
}

@Composable
private fun SearchingBanner(idle: Boolean = false) {
    val colors = ShineTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Gold.copy(0.12f))
            .border(1.dp, Gold.copy(0.45f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Gold.copy(0.2f)), contentAlignment = Alignment.Center) {
            BluetoothIcon(Gold, 22.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(if (idle) "Ready to connect" else "Searching…", color = colors.goldText, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text("Bluetooth is on. Looking for your paired machine.", color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
        if (!idle) Spinner()
    }
}

@Composable
private fun BluetoothOffBanner(onEnable: () -> Unit) {
    val colors = ShineTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(colors.surfaceHi), contentAlignment = Alignment.Center) {
            BluetoothIcon(colors.textGrey, 22.dp)
        }
        Column(Modifier.weight(1f)) {
            Text("Bluetooth is off", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text("Turn it on to find ShineBot.", color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
        Box(
            Modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).background(Gold).clickable(onClick = onEnable).padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Turn on", color = Charcoal, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun FailedBanner(name: String) {
    val colors = ShineTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StopRed.copy(0.12f))
            .border(1.dp, StopRed.copy(0.55f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(StopRed.copy(0.2f)), contentAlignment = Alignment.Center) {
            AlertIcon(colors.stopText)
        }
        Column {
            Text("Connection failed", color = colors.stopText, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text("We couldn’t reach $name. Let’s try again.", color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
    }
}

@Composable
private fun DeviceRow(
    name: String,
    subtitle: String,
    selected: Boolean,
    failed: Boolean,
    shine: Boolean,
    onClick: () -> Unit,
) {
    val colors = ShineTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(if (selected) Gold.copy(0.10f) else Color.Transparent)
            .then(if (selected) Modifier.border(width = 0.dp, color = Color.Transparent) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceHi), contentAlignment = Alignment.Center) {
            BluetoothIcon(if (selected || shine) Gold else colors.textGrey, 20.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(name, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
            Text(subtitle, color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
        if (failed) {
            Box(Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(StopRed.copy(0.16f)).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                Text("Failed", color = colors.stopText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            SignalBars(if (selected) 4 else if (shine) 2 else 3, if (selected) Gold else colors.text, colors.outline)
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (selected) Gold else Color(0xFF6C6C76), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Box(Modifier.size(10.dp).clip(CircleShape).background(Gold))
            }
        }
    }
}

@Composable
private fun HintCard(onOpenSettings: () -> Unit) {
    val colors = ShineTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.nav)
            .border(1.dp, colors.surfaceHi, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text("Pair the HC-05 in phone Bluetooth settings first (PIN 1234).", color = colors.textGrey, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = InterFamily)
        Text("Open Bluetooth settings", color = Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onOpenSettings).padding(top = 4.dp), fontFamily = InterFamily)
    }
}

@Composable
private fun EmptyDevices(onOpenSettings: () -> Unit) {
    val colors = ShineTheme.colors
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(136.dp).clip(CircleShape).background(colors.surface), contentAlignment = Alignment.Center) {
            BluetoothIcon(colors.textGrey, 64.dp)
        }
        Spacer(Modifier.height(16.dp))
        Text("No paired devices yet", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Pair the HC-05 in phone Bluetooth settings first (PIN 1234), then come back here.",
            color = colors.textGrey,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            fontFamily = InterFamily,
        )
        Spacer(Modifier.height(12.dp))
        Text("Open Bluetooth settings", color = Gold, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onOpenSettings).padding(8.dp))
    }
}

@Composable
private fun QuickChecks() {
    val colors = ShineTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.nav)
            .border(1.dp, colors.surfaceHi, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Quick checks", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        listOf(
            "Is the machine switched on?",
            "Is your phone within a few metres?",
            "Paired in Bluetooth settings with PIN 1234?",
        ).forEachIndexed { index, text ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(colors.surfaceHi), contentAlignment = Alignment.Center) {
                    Text("${index + 1}", color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(text, color = colors.textGrey, fontSize = 14.sp, fontFamily = InterFamily)
            }
        }
    }
}

private fun selectedName(state: ShineUiState): String =
    state.devices.firstOrNull { it.address == state.selectedAddress }?.name ?: "HC-05"
