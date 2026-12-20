package com.shinebot.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shinebot.app.bluetooth.ConnectionStatus
import com.shinebot.app.protocol.MachineState
import com.shinebot.app.ui.AppRoute
import com.shinebot.app.ui.theme.Charcoal
import com.shinebot.app.ui.theme.DisabledFill
import com.shinebot.app.ui.theme.DisabledText
import com.shinebot.app.ui.theme.Gold
import com.shinebot.app.ui.theme.InterFamily
import com.shinebot.app.ui.theme.PoppinsFamily
import com.shinebot.app.ui.theme.ShineTheme
import com.shinebot.app.ui.theme.StopRed
import com.shinebot.app.ui.theme.Success

@Composable
fun ConnectionChip(status: ConnectionStatus, demo: Boolean) {
    val colors = ShineTheme.colors
    val (label, fg, bg, border, dot) = when (status) {
        ConnectionStatus.CONNECTED -> ChipSpec(
            if (demo) "Demo" else "Connected",
            colors.successText,
            colors.connectedChipBg,
            colors.connectedChipBorder,
            Success,
        )
        ConnectionStatus.CONNECTING -> ChipSpec("Searching…", colors.goldText, Gold.copy(0.14f), Gold.copy(0.5f), Gold)
        ConnectionStatus.FAILED -> ChipSpec("Failed", colors.stopText, StopRed.copy(0.14f), StopRed.copy(0.6f), StopRed)
        ConnectionStatus.DISCONNECTED -> ChipSpec("Disconnected", colors.stopText, StopRed.copy(0.14f), StopRed.copy(0.6f), StopRed)
    }
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
    }
}

private data class ChipSpec(
    val label: String,
    val fg: Color,
    val bg: Color,
    val border: Color,
    val dot: Color,
)

@Composable
fun TopBar(
    title: String,
    showLogo: Boolean,
    connection: ConnectionStatus,
    demo: Boolean,
    trailingHelp: Boolean = false,
    onHelp: () -> Unit = {},
) {
    val colors = ShineTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showLogo) {
                ShineBotLogo(
                    size = 32.dp,
                    background = if (colors.isDark) Color(0xFF2A2A32) else Charcoal,
                )
            }
            Text(
                title,
                color = colors.text,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (showLogo) 20.sp else 22.sp,
            )
        }
        if (trailingHelp) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onHelp),
                contentAlignment = Alignment.Center,
            ) { HelpIcon(colors.textGrey) }
        } else {
            ConnectionChip(connection, demo)
        }
    }
}

@Composable
fun BottomNav(current: AppRoute, onHome: () -> Unit, onHistory: () -> Unit, onSettings: () -> Unit) {
    val colors = ShineTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(colors.nav)
            .border(width = 0.dp, color = Color.Transparent),
    ) {
        NavItem("Home", current == AppRoute.HOME || current == AppRoute.SHINING || current == AppRoute.DONE, onHome, Modifier.weight(1f)) {
            HomeIcon(it)
        }
        NavItem("History", current == AppRoute.HISTORY, onHistory, Modifier.weight(1f)) { HistoryIcon(it) }
        NavItem("Settings", current == AppRoute.SETTINGS, onSettings, Modifier.weight(1f)) { SettingsIcon(it) }
    }
}

@Composable
private fun NavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    icon: @Composable (Color) -> Unit,
) {
    val colors = ShineTheme.colors
    val tint = if (selected) colors.gold else colors.textGrey
    Column(
        modifier = modifier
            .height(80.dp)
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) Gold.copy(alpha = 0.22f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { icon(tint) }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = if (selected) colors.text else colors.textGrey,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontFamily = InterFamily,
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val bg = if (enabled) Gold else DisabledFill
    val fg = if (enabled) Charcoal else DisabledText
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        leading?.invoke()
        if (leading != null) Spacer(Modifier.width(10.dp))
        Text(text, color = fg, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) {
    val colors = ShineTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(1.5.dp, Color(0xFF55555F), RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        leading?.invoke()
        if (leading != null) Spacer(Modifier.width(10.dp))
        Text(text, color = colors.text, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable
fun StopButton(onClick: () -> Unit, tall: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (tall) 64.dp else 56.dp)
            .shadow(if (tall) 12.dp else 0.dp, RoundedCornerShape(16.dp), ambientColor = StopRed.copy(0.25f))
            .clip(RoundedCornerShape(16.dp))
            .background(StopRed)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StopSquareIcon(Color.White, if (tall) 22.dp else 20.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            "STOP",
            color = Color.White,
            fontFamily = PoppinsFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (tall) 22.sp else 20.sp,
            letterSpacing = 1.6.sp,
        )
    }
}

@Composable
fun StartFab(enabled: Boolean, onClick: () -> Unit) {
    val bg = if (enabled) Success else DisabledFill
    val fg = if (enabled) Charcoal else Color(0xFF6C6C76)
    val text = if (enabled) Charcoal else DisabledText
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .then(
                    if (enabled) Modifier.shadow(16.dp, CircleShape, ambientColor = Success.copy(0.16f))
                    else Modifier.border(2.dp, Color(0xFF55555F), CircleShape),
                )
                .clip(CircleShape)
                .background(bg)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PlayIcon(fg)
                Text(
                    "START",
                    color = text,
                    fontFamily = PoppinsFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.2.sp,
                )
            }
        }
    }
}

@Composable
fun MachineStatusCard(state: MachineState, connected: Boolean) {
    val colors = ShineTheme.colors
    val spec = statusSpec(state, connected, colors.goldText, colors.successText, colors.stopText, colors.text)
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "glow",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(spec.bg)
            .border(1.dp, spec.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(spec.iconBg)
                .then(
                    if (state == MachineState.READY) Modifier.border(6.dp, Gold.copy(glow), CircleShape)
                    else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                MachineState.SHINING -> SparkleIcon(Charcoal, 22.dp)
                MachineState.DONE -> CheckIcon(Charcoal, 22.dp)
                MachineState.STOPPED -> StopSquareIcon(Color.White, 18.dp)
                else -> ShoeIcon(
                    if (state == MachineState.READY) Charcoal else colors.text,
                    30.dp,
                    dashed = state != MachineState.READY,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "MACHINE STATUS",
                color = colors.textGrey,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp,
                fontFamily = InterFamily,
            )
            Text(spec.title, color = spec.titleColor, fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(spec.subtitle, color = colors.textGrey, fontSize = 13.sp, fontFamily = InterFamily)
        }
    }
}

private data class StatusSpec(
    val title: String,
    val subtitle: String,
    val titleColor: Color,
    val bg: Color,
    val border: Color,
    val iconBg: Color,
)

private fun statusSpec(
    state: MachineState,
    connected: Boolean,
    goldText: Color,
    successText: Color,
    stopText: Color,
    text: Color,
): StatusSpec {
    if (!connected) {
        return StatusSpec("Status unknown", "No link to the machine", text, Color(0xFF2A2A32), Color(0xFF44444F), Color(0xFF44444F))
    }
    return when (state) {
        MachineState.READY -> StatusSpec(
            "Shoe detected — ready",
            "Gold light · 1 short beep",
            goldText,
            Gold.copy(0.10f),
            Gold.copy(0.45f),
            Gold,
        )
        MachineState.SHINING -> StatusSpec(
            "Shining…",
            "Green light · steady hum",
            successText,
            Success.copy(0.10f),
            Success.copy(0.50f),
            Success,
        )
        MachineState.DONE -> StatusSpec(
            "Done!",
            "Green light · 2 short beeps",
            successText,
            Success.copy(0.10f),
            Success.copy(0.50f),
            Success,
        )
        MachineState.STOPPED -> StatusSpec(
            "Stopped",
            "Red light · 1 long beep",
            stopText,
            StopRed.copy(0.14f),
            StopRed.copy(0.60f),
            StopRed,
        )
        else -> StatusSpec(
            "Place your shoe",
            "Grey light · waiting for a shoe",
            text,
            Color(0xFF2A2A32),
            Color(0xFF44444F),
            Color(0xFF44444F),
        )
    }
}

@Composable
fun SlimStatusStrip(state: MachineState, onClick: () -> Unit) {
    val colors = ShineTheme.colors
    val (dot, title, light) = when (state) {
        MachineState.READY -> Triple(Gold, "Machine: Shoe detected — ready", "Gold light")
        MachineState.SHINING -> Triple(Success, "Machine: Shining…", "Green light")
        MachineState.DONE -> Triple(Success, "Machine: Done!", "Green light")
        MachineState.STOPPED -> Triple(StopRed, "Machine: Stopped", "Red light")
        else -> Triple(colors.textGrey, "Machine: Place your shoe", "Grey light")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
        Text(title, modifier = Modifier.weight(1f), color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)
        Text(light, color = colors.textGrey, fontSize = 12.sp, fontFamily = InterFamily)
        Text("›", color = colors.textGrey, fontSize = 18.sp)
    }
}

@Composable
fun OverlayCard(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val colors = ShineTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(if (colors.isDark) Color(0xFF2D2D36) else Color.White)
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(StopRed.copy(0.18f)),
                contentAlignment = Alignment.Center,
            ) { icon() }
            Spacer(Modifier.height(18.dp))
            Text(
                title,
                color = colors.text,
                fontFamily = PoppinsFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 30.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(body, color = colors.textGrey, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, fontFamily = InterFamily)
            Spacer(Modifier.height(24.dp))
            PrimaryButton(action, onAction)
        }
    }
}

@Composable
fun Spinner(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "angle",
    )
    androidx.compose.foundation.Canvas(modifier.size(24.dp).rotate(angle)) {
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(Color(0xFF44444F), style = stroke)
        drawArc(Gold, startAngle = -90f, sweepAngle = 90f, useCenter = false, style = stroke)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        color = ShineTheme.colors.textGrey,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        fontFamily = InterFamily,
    )
}
