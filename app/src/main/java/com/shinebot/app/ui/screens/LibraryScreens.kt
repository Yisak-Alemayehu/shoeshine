package com.shinebot.app.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shinebot.app.data.ShineSession
import com.shinebot.app.data.ThemePreference
import com.shinebot.app.protocol.ShineMode
import com.shinebot.app.ui.ShineUiState
import com.shinebot.app.ui.components.BottomNav
import com.shinebot.app.ui.components.DeepIcon
import com.shinebot.app.ui.components.HelpIcon
import com.shinebot.app.ui.components.QuickIcon
import com.shinebot.app.ui.components.SlimStatusStrip
import com.shinebot.app.ui.components.SparkleIcon
import com.shinebot.app.ui.components.StarIcon
import com.shinebot.app.ui.components.TimerIcon
import com.shinebot.app.ui.components.TopBar
import com.shinebot.app.ui.theme.Charcoal
import com.shinebot.app.ui.theme.EmptyBar
import com.shinebot.app.ui.theme.Gold
import com.shinebot.app.ui.theme.InterFamily
import com.shinebot.app.ui.theme.MutedBar
import com.shinebot.app.ui.theme.PoppinsFamily
import com.shinebot.app.ui.theme.ShineTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    state: ShineUiState,
    onHome: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = ShineTheme.colors
    val week = state.week
    Column(Modifier.fillMaxSize().background(colors.background)) {
        TopBar("History", false, state.connection, state.settings.demoMode)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SlimStatusStrip(state.machineState, onHome)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text("This week", color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
                        Text("${week?.total ?: 0} shines", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 26.sp)
                    }
                    Text(week?.rangeLabel ?: "", color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
                }
                val counts = week?.countsByDay ?: List(7) { 0 }
                val max = (counts.maxOrNull() ?: 1).coerceAtLeast(1)
                Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    counts.forEachIndexed { index, count ->
                        Column(Modifier.weight(1f).height(96.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            if (count > 0) {
                                Text("$count", color = if (index == week?.todayIndex) colors.text else colors.textGrey, fontSize = 11.sp, fontWeight = if (index == week?.todayIndex) FontWeight.SemiBold else FontWeight.Normal)
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(if (count == 0) 4.dp else (22 + (44 * count / max)).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            count == 0 -> EmptyBar
                                            index == week?.todayIndex -> Gold
                                            else -> MutedBar
                                        },
                                    ),
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, label ->
                        Text(
                            label,
                            modifier = Modifier.weight(1f),
                            color = if (index == week?.todayIndex) Gold else colors.textGrey,
                            fontWeight = if (index == week?.todayIndex) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            fontFamily = InterFamily,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
            Text("RECENT SESSIONS", color = colors.textGrey, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface)) {
                if (state.history.isEmpty()) {
                    Text("No shines yet. Finish a cycle to see it here.", color = colors.textGrey, modifier = Modifier.padding(16.dp), fontFamily = InterFamily)
                } else {
                    state.history.take(12).forEachIndexed { index, session ->
                        SessionRow(session)
                        if (index != state.history.take(12).lastIndex) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        BottomNav(state.route, onHome, onHistory, onSettings)
    }
}

@Composable
private fun SessionRow(session: ShineSession) {
    val colors = ShineTheme.colors
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Gold.copy(0.14f)), contentAlignment = Alignment.Center) {
            when (session.mode) {
                ShineMode.QUICK -> QuickIcon(Gold, 20.dp)
                ShineMode.DEEP -> DeepIcon(Gold, 20.dp)
                ShineMode.CUSTOM -> TimerIcon(Gold, 20.dp)
                else -> SparkleIcon(Gold, 20.dp)
            }
        }
        Column(Modifier.weight(1f)) {
            Text("${session.mode.label} · ${session.seconds} s", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
            Text(formatWhen(session.finishedAtEpochMs), color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
        if (session.rating != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StarIcon(Gold, true, 16.dp)
                Text("${session.rating}/5", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
            }
        } else {
            Text("Not rated", color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
    }
}

private fun formatWhen(epoch: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(epoch).atZone(zone)
    val today = LocalDate.now(zone)
    val time = DateTimeFormatter.ofPattern("HH:mm").format(dateTime)
    return if (dateTime.toLocalDate() == today) "Today, $time" else DateTimeFormatter.ofPattern("EEE d MMM, HH:mm").format(dateTime)
}

@Composable
fun SettingsScreen(
    state: ShineUiState,
    onHome: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onDefaultMode: () -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onTheme: (ThemePreference) -> Unit,
    onDevice: () -> Unit,
    onHelp: () -> Unit,
    onAbout: () -> Unit,
    onDemo: (Boolean) -> Unit,
    onToggleLog: () -> Unit,
    onDisconnect: () -> Unit,
    onDemoDrop: () -> Unit,
) {
    val colors = ShineTheme.colors
    Column(Modifier.fillMaxSize().background(colors.background)) {
        TopBar("Settings", false, state.connection, state.settings.demoMode)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SlimStatusStrip(state.machineState, onHome)
            GroupLabel("SHINING")
            SettingsGroup {
                SettingsRow("Default mode", "${state.settings.defaultMode.label} · ${state.settings.defaultMode.defaultSeconds ?: state.customSeconds} s", onDefaultMode) {
                    SparkleIcon(Gold, 22.dp)
                }
            }
            GroupLabel("FEEDBACK")
            SettingsGroup {
                ToggleRow("Sound", "Beep along with the machine", state.settings.soundEnabled, onSound)
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                ToggleRow("Vibration", "Haptic tick on every button", state.settings.vibrationEnabled, onVibration)
            }
            GroupLabel("APPEARANCE")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(16.dp)) {
                Text("Theme", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).border(1.dp, colors.outline, RoundedCornerShape(24.dp)),
                ) {
                    ThemeChoice("System", state.settings.theme == ThemePreference.SYSTEM, Modifier.weight(1f)) { onTheme(ThemePreference.SYSTEM) }
                    ThemeChoice("Light", state.settings.theme == ThemePreference.LIGHT, Modifier.weight(1f)) { onTheme(ThemePreference.LIGHT) }
                    ThemeChoice("Dark", state.settings.theme == ThemePreference.DARK, Modifier.weight(1f)) { onTheme(ThemePreference.DARK) }
                }
            }
            GroupLabel("DEVICE & ABOUT")
            SettingsGroup {
                SettingsRow("Device name", state.connectedName ?: state.settings.lastDeviceName ?: "HC-05", onDevice) {
                    com.shinebot.app.ui.components.BluetoothIcon(Gold, 22.dp)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                SettingsRow("Help & onboarding", null, onHelp) { HelpIcon(Gold, 22.dp) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                SettingsRow("About this project", "HCI course project · Unity University", onAbout) { HelpIcon(Gold, 22.dp) }
            }
            GroupLabel("DEMO & SERIAL")
            SettingsGroup {
                ToggleRow("Demo / Simulator", "Run the Arduino protocol without hardware", state.settings.demoMode, onDemo)
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                SettingsRow(if (state.serialLogExpanded) "Hide serial log" else "Show serial log", "${state.serialLog.size} lines", onToggleLog) {
                    TimerIcon(Gold, 22.dp)
                }
                if (state.connected) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                    SettingsRow("Disconnect", state.connectedName, onDisconnect) {
                        com.shinebot.app.ui.components.BluetoothIcon(Gold, 22.dp)
                    }
                }
                if (state.settings.demoMode && state.connected) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceHi))
                    SettingsRow("Simulate Bluetooth drop", "Shows the disconnect dialog", onDemoDrop) {
                        HelpIcon(Gold, 22.dp)
                    }
                }
            }
            if (state.serialLogExpanded) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .padding(12.dp),
                ) {
                    if (state.serialLog.isEmpty()) {
                        Text("No serial traffic yet.", color = colors.textGrey, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    } else {
                        state.serialLog.takeLast(20).forEach { entry ->
                            Text(
                                "${entry.direction}  ${entry.text}",
                                color = if (entry.direction == "TX") Gold else colors.text,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        BottomNav(state.route, onHome, onHistory, onSettings)
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(text, color = ShineTheme.colors.textGrey, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp), fontFamily = InterFamily)
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ShineTheme.colors.surface)) { content() }
}

@Composable
private fun SettingsRow(title: String, subtitle: String?, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val colors = ShineTheme.colors
    Row(
        Modifier.fillMaxWidth().height(56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        icon()
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)
            if (subtitle != null) Text(subtitle, color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
        }
        Text("›", color = colors.textGrey, fontSize = 20.sp)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val colors = ShineTheme.colors
    Row(
        Modifier.fillMaxWidth().height(56.dp).clickable { onChecked(!checked) }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)
            Text(subtitle, color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
        }
        Box(
            Modifier
                .width(52.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (checked) Gold else colors.surfaceHi)
                .border(2.dp, if (checked) Gold else colors.outline, RoundedCornerShape(16.dp)),
        ) {
            Box(
                Modifier
                    .padding(4.dp)
                    .offset(x = if (checked) 20.dp else 0.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) Charcoal else colors.textGrey),
            )
        }
    }
}

@Composable
private fun ThemeChoice(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(if (selected) Gold else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Charcoal else ShineTheme.colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
    }
}
