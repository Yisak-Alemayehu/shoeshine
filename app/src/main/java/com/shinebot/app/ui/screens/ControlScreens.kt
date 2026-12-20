package com.shinebot.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shinebot.app.protocol.MachineState
import com.shinebot.app.protocol.ShineMode
import com.shinebot.app.ui.ShineUiState
import com.shinebot.app.ui.components.BottomNav
import com.shinebot.app.ui.components.CheckIcon
import com.shinebot.app.ui.components.DeepIcon
import com.shinebot.app.ui.components.HomeIcon
import com.shinebot.app.ui.components.MachineStatusCard
import com.shinebot.app.ui.components.PrimaryButton
import com.shinebot.app.ui.components.QuickIcon
import com.shinebot.app.ui.components.SecondaryButton
import com.shinebot.app.ui.components.SparkleIcon
import com.shinebot.app.ui.components.StarIcon
import com.shinebot.app.ui.components.StartFab
import com.shinebot.app.ui.components.StopButton
import com.shinebot.app.ui.components.TopBar
import com.shinebot.app.ui.theme.Charcoal
import com.shinebot.app.ui.theme.Gold
import com.shinebot.app.ui.theme.InterFamily
import com.shinebot.app.ui.theme.PoppinsFamily
import com.shinebot.app.ui.theme.ShineTheme
import com.shinebot.app.ui.theme.Success
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    state: ShineUiState,
    onMode: (ShineMode) -> Unit,
    onCustom: (Int) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onHome: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onDemoPlace: () -> Unit,
    onDemoLift: () -> Unit,
) {
    val colors = ShineTheme.colors
    val ready = state.shoeReady || state.machineState == MachineState.READY
    Column(Modifier.fillMaxSize().background(colors.background)) {
        TopBar("ShineBot", true, state.connection, state.settings.demoMode)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MachineStatusCard(state.machineState, state.connected)
            SensorLine(state)
            if (state.settings.demoMode) {
                DemoShoeControls(state.demoShoePresent || ready, onDemoPlace, onDemoLift)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SHINE MODE", color = colors.textGrey, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily)
                Text("Default: ${state.settings.defaultMode.label}", color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeCard("Quick", "15 s", state.selectedMode == ShineMode.QUICK, Modifier.weight(1f), { onMode(ShineMode.QUICK) }) {
                    QuickIcon(it, 24.dp)
                }
                ModeCard("Normal", "30 s", state.selectedMode == ShineMode.NORMAL, Modifier.weight(1f), { onMode(ShineMode.NORMAL) }) {
                    SparkleIcon(it, 24.dp)
                }
                ModeCard("Deep", "45 s", state.selectedMode == ShineMode.DEEP, Modifier.weight(1f), { onMode(ShineMode.DEEP) }) {
                    DeepIcon(it, 24.dp)
                }
            }
            CustomTimeCard(
                selected = state.selectedMode == ShineMode.CUSTOM,
                seconds = state.customSeconds,
                onSelect = { onMode(ShineMode.CUSTOM) },
                onChange = onCustom,
            )
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                StartFab(enabled = ready, onClick = onStart)
                Spacer(Modifier.height(8.dp))
                if (ready) {
                    Text(
                        "${state.selectedMode.label} · ${state.selectedSeconds} s",
                        color = colors.textGrey,
                        fontSize = 13.sp,
                        fontFamily = InterFamily,
                    )
                } else {
                    Text("Place a shoe on the stand to enable Start", color = colors.text, fontSize = 13.sp, fontFamily = InterFamily)
                }
            }
            StopButton(onStop)
            Spacer(Modifier.height(8.dp))
        }
        BottomNav(state.route, onHome, onHistory, onSettings)
    }
}

@Composable
private fun SensorLine(state: ShineUiState) {
    val colors = ShineTheme.colors
    val switch = state.limitSwitch.name.lowercase().replaceFirstChar { it.titlecase() }
    val dist = state.distanceCm?.let { "$it cm" } ?: "—"
    Text(
        "Switch: $switch  ·  Distance: $dist",
        color = colors.textGrey,
        fontSize = 12.sp,
        fontFamily = InterFamily,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun DemoShoeControls(shoePresent: Boolean, onPlace: () -> Unit, onLift: () -> Unit) {
    val colors = ShineTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Gold.copy(0.10f))
            .border(1.dp, Gold.copy(0.35f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Demo", color = colors.goldText, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), fontFamily = InterFamily)
        MiniAction(if (shoePresent) "Lift shoe" else "Place shoe", if (shoePresent) onLift else onPlace)
    }
}

@Composable
private fun MiniAction(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Gold)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Charcoal, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, fontFamily = PoppinsFamily)
    }
}

@Composable
private fun ModeCard(
    name: String,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val colors = ShineTheme.colors
    Box(
        modifier
            .height(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Gold.copy(0.14f) else colors.surface)
            .border(2.dp, if (selected) Gold else colors.surfaceHi, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            icon(if (selected) Gold else colors.text)
            Column {
                Text(name, color = if (selected) colors.goldText else colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(label, color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
            }
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Gold),
                contentAlignment = Alignment.Center,
            ) { CheckIcon(Charcoal, 12.dp) }
        }
    }
}

@Composable
private fun CustomTimeCard(selected: Boolean, seconds: Int, onSelect: () -> Unit, onChange: (Int) -> Unit) {
    val colors = ShineTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Gold.copy(0.14f) else colors.surface)
            .border(2.dp, if (selected) Gold else colors.surfaceHi, RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Custom time", color = if (selected) colors.goldText else colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("5 – 90 seconds", color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton("−") { onChange((seconds - 5).coerceAtLeast(5)) }
                Text("$seconds s", modifier = Modifier.width(52.dp), textAlign = TextAlign.Center, color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                RoundIconButton("+") { onChange((seconds + 5).coerceAtMost(90)) }
            }
        }
        Slider(
            value = seconds.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(5, 90)) },
            valueRange = 5f..90f,
            colors = SliderDefaults.colors(
                thumbColor = if (selected) Gold else colors.textGrey,
                activeTrackColor = if (selected) Gold else Color(0xFF6C6C76),
                inactiveTrackColor = colors.outline,
            ),
        )
    }
}

@Composable
private fun RoundIconButton(label: String, onClick: () -> Unit) {
    val colors = ShineTheme.colors
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.background)
            .border(1.dp, colors.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = colors.text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ShiningScreen(state: ShineUiState, onStop: () -> Unit) {
    val colors = ShineTheme.colors
    val total = state.modeSeconds.coerceAtLeast(1)
    val left = state.remainingSeconds.coerceAtLeast(0)
    val progress = 1f - (left.toFloat() / total.toFloat())
    val brush = rememberInfiniteTransition(label = "brush")
    val brushX by brush.animateFloat(-18f, 18f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bx")
    Column(Modifier.fillMaxSize().background(colors.background)) {
        TopBar("ShineBot", true, state.connection, state.settings.demoMode)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Success.copy(0.12f))
                    .border(1.dp, Success.copy(0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Success))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Shining…", color = colors.successText, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("Green light · steady hum", color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
                }
                Box(Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(colors.surface).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                    Text("${state.activeMode.label} · ${state.modeSeconds} s", color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("${state.activeMode.label.uppercase()} MODE", color = colors.textGrey, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp, fontFamily = InterFamily)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.size(248.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(248.dp)) {
                        val stroke = 16.dp.toPx()
                        val diameter = size.minDimension - stroke
                        val topLeft = Offset(stroke / 2, stroke / 2)
                        drawArc(colors.surface, -90f, 360f, false, topLeft, Size(diameter, diameter), style = Stroke(stroke, cap = StrokeCap.Round))
                        drawArc(Gold, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, Size(diameter, diameter), style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$left", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 72.sp, lineHeight = 80.sp)
                        Text("seconds left", color = colors.textGrey, fontSize = 15.sp, fontFamily = InterFamily)
                    }
                }
                Text("Keep your shoe on the stand.", color = colors.textGrey, fontSize = 14.sp, fontFamily = InterFamily)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.offset(x = brushX.dp)) {
                    com.shinebot.app.ui.components.ShoeIcon(colors.text, 72.dp)
                }
            }
            StopButton(onStop, tall = true)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun DoneScreen(
    state: ShineUiState,
    onRate: (Int) -> Unit,
    onAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val colors = ShineTheme.colors
    val session = state.lastSession
    val finished = session?.finishedAtEpochMs?.let {
        DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))
    } ?: "--:--"
    Column(Modifier.fillMaxSize().background(colors.background).padding(bottom = 24.dp)) {
        TopBar("ShineBot", true, state.connection, state.settings.demoMode)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Success.copy(0.12f))
                    .border(1.dp, Success.copy(0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckIcon(Success, 20.dp)
                Spacer(Modifier.width(12.dp))
                Text("Done!", color = colors.successText, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text("Green light · 2 short beeps", color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
            }
            Column(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(112.dp).clip(CircleShape).background(Success),
                    contentAlignment = Alignment.Center,
                ) { CheckIcon(Charcoal, 56.dp) }
                Spacer(Modifier.height(24.dp))
                Text("Your shoe is shining!", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 26.sp)
                Text("Remove your shoe.", color = colors.textGrey, fontSize = 16.sp, fontFamily = InterFamily)
            }
            Spacer(Modifier.height(24.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(vertical = 14.dp),
            ) {
                StatCell("Mode", session?.mode?.label ?: state.activeMode.label, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(40.dp).background(colors.surfaceHi))
                StatCell("Time", "${session?.seconds ?: state.modeSeconds} s", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(40.dp).background(colors.surfaceHi))
                StatCell("Finished", finished, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("How was it?", color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Optional", color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (1..5).forEach { star ->
                        Box(Modifier.size(52.dp).clickable { onRate(star) }, contentAlignment = Alignment.Center) {
                            StarIcon(Gold, filled = (session?.rating ?: 0) >= star)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            PrimaryButton("Shine again", onAgain)
            Spacer(Modifier.height(10.dp))
            SecondaryButton("Home", onHome, leading = { HomeIcon(colors.text, 20.dp) })
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = ShineTheme.colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
        Text(value, color = ShineTheme.colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}
