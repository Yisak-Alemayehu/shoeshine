package com.shinebot.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ShineBotLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    background: Color = Color(0xFF2A2A32),
    shoe: Color = Color(0xFFD4A017),
    sparkle: Color = Color(0xFFD4A017),
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 48f
        drawRoundRect(background, cornerRadius = CornerRadius(12f * s, 12f * s))
        val stroke = Stroke(width = 2.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shoePath = Path().apply {
            moveTo(7f * s, 33f * s)
            cubicTo(7f * s, 28f * s, 10f * s, 24f * s, 15f * s, 24f * s)
            lineTo(20f * s, 24f * s)
            cubicTo(24f * s, 24f * s, 26f * s, 27.5f * s, 30.5f * s, 28.5f * s)
            lineTo(37.5f * s, 29.7f * s)
            cubicTo(40.5f * s, 30.3f * s, 42f * s, 32f * s, 42f * s, 34.5f * s)
            lineTo(42f * s, 36f * s)
            lineTo(7f * s, 36f * s)
            close()
        }
        drawPath(shoePath, shoe, style = stroke)
        drawLine(shoe, Offset(7f * s, 36f * s), Offset(42f * s, 36f * s), strokeWidth = 2.5f * s, cap = StrokeCap.Round)
        val star = Path().apply {
            moveTo(36f * s, 6f * s)
            lineTo(37.6f * s, 11.4f * s)
            lineTo(43f * s, 13f * s)
            lineTo(37.6f * s, 14.6f * s)
            lineTo(36f * s, 20f * s)
            lineTo(34.4f * s, 14.6f * s)
            lineTo(29f * s, 13f * s)
            lineTo(34.4f * s, 11.4f * s)
            close()
        }
        drawPath(star, sparkle)
    }
}

@Composable
fun LineIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    color: Color,
    stroke: Float = 1.8f,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(scale: Float, stroke: Stroke) -> Unit,
) {
    Canvas(modifier.size(size)) {
        val scale = this.size.minDimension / 24f
        draw(scale, Stroke(width = stroke * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun BluetoothIcon(color: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    LineIcon(modifier, size, color) { s, stroke ->
        val p = Path().apply {
            moveTo(7f * s, 7f * s)
            lineTo(17f * s, 17f * s)
            lineTo(12f * s, 22f * s)
            lineTo(12f * s, 2f * s)
            lineTo(17f * s, 7f * s)
            lineTo(7f * s, 17f * s)
        }
        drawPath(p, color, style = stroke)
    }
}

@Composable
fun ShoeIcon(color: Color, size: Dp = 24.dp, dashed: Boolean = false, modifier: Modifier = Modifier) {
    LineIcon(modifier, size, color, stroke = 1.9f) { s, stroke ->
        val path = Path().apply {
            moveTo(3f * s, 16.5f * s)
            cubicTo(3f * s, 13.9f * s, 4.6f * s, 12f * s, 7f * s, 12f * s)
            lineTo(9.5f * s, 12f * s)
            cubicTo(11.5f * s, 12f * s, 12.5f * s, 13.8f * s, 14.8f * s, 14.3f * s)
            lineTo(18.5f * s, 14.9f * s)
            cubicTo(20f * s, 15.2f * s, 21f * s, 16.1f * s, 21f * s, 17.3f * s)
            lineTo(21f * s, 18f * s)
            lineTo(3f * s, 18f * s)
            close()
        }
        val used = if (dashed) {
            Stroke(
                width = stroke.width,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3f * s, 2.5f * s)),
            )
        } else stroke
        drawPath(path, color, style = used)
        drawLine(color, Offset(3f * s, 18f * s), Offset(21f * s, 18f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

@Composable
fun SparkleIcon(color: Color, size: Dp = 24.dp) {
    LineIcon(size = size, color = color) { s, stroke ->
        val p = Path().apply {
            moveTo(12f * s, 3f * s)
            lineTo(14f * s, 9f * s)
            lineTo(20f * s, 11f * s)
            lineTo(14f * s, 13f * s)
            lineTo(12f * s, 19f * s)
            lineTo(10f * s, 13f * s)
            lineTo(4f * s, 11f * s)
            lineTo(10f * s, 9f * s)
            close()
        }
        drawPath(p, color, style = stroke)
    }
}

@Composable
fun QuickIcon(color: Color, size: Dp = 24.dp) {
    LineIcon(size = size, color = color) { s, stroke ->
        val p = Path().apply {
            moveTo(13f * s, 3f * s)
            lineTo(5f * s, 14f * s)
            lineTo(11f * s, 14f * s)
            lineTo(10f * s, 21f * s)
            lineTo(18f * s, 10f * s)
            lineTo(12f * s, 10f * s)
            close()
        }
        drawPath(p, color, style = stroke)
    }
}

@Composable
fun DeepIcon(color: Color, size: Dp = 24.dp) {
    LineIcon(size = size, color = color) { s, stroke ->
        val p = Path().apply {
            moveTo(12f * s, 3f * s)
            lineTo(21f * s, 8f * s)
            lineTo(12f * s, 13f * s)
            lineTo(3f * s, 8f * s)
            close()
            moveTo(3f * s, 13f * s)
            lineTo(12f * s, 18f * s)
            lineTo(21f * s, 13f * s)
        }
        drawPath(p, color, style = stroke)
    }
}

@Composable
fun HomeIcon(color: Color, size: Dp = 22.dp) {
    LineIcon(size = size, color = color, stroke = 1.9f) { s, stroke ->
        val p = Path().apply {
            moveTo(3f * s, 11f * s)
            lineTo(12f * s, 4f * s)
            lineTo(21f * s, 11f * s)
            lineTo(21f * s, 20f * s)
            lineTo(15f * s, 20f * s)
            lineTo(15f * s, 14f * s)
            lineTo(9f * s, 14f * s)
            lineTo(9f * s, 20f * s)
            lineTo(4f * s, 20f * s)
            close()
        }
        drawPath(p, color, style = stroke)
    }
}

@Composable
fun HistoryIcon(color: Color, size: Dp = 22.dp) {
    LineIcon(size = size, color = color, stroke = 1.9f) { s, stroke ->
        drawCircle(color, radius = 9f * s, center = Offset(12f * s, 12f * s), style = stroke)
        drawLine(color, Offset(12f * s, 7f * s), Offset(12f * s, 12f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(12f * s, 12f * s), Offset(15f * s, 14f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

@Composable
fun SettingsIcon(color: Color, size: Dp = 22.dp) {
    LineIcon(size = size, color = color, stroke = 1.9f) { s, stroke ->
        drawLine(color, Offset(4f * s, 7f * s), Offset(13f * s, 7f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(17f * s, 7f * s), Offset(20f * s, 7f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(4f * s, 17f * s), Offset(7f * s, 17f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(11f * s, 17f * s), Offset(20f * s, 17f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawCircle(color, radius = 2f * s, center = Offset(15f * s, 7f * s), style = stroke)
        drawCircle(color, radius = 2f * s, center = Offset(9f * s, 17f * s), style = stroke)
    }
}

@Composable
fun PlayIcon(color: Color, size: Dp = 34.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(8f * s, 5f * s)
            lineTo(8f * s, 19f * s)
            lineTo(19f * s, 12f * s)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
fun StopSquareIcon(color: Color, size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawRoundRect(
            color,
            topLeft = Offset(5f * s, 5f * s),
            size = Size(14f * s, 14f * s),
            cornerRadius = CornerRadius(2f * s, 2f * s),
        )
    }
}

@Composable
fun CheckIcon(color: Color, size: Dp = 16.dp) {
    LineIcon(size = size, color = color, stroke = 3.2f) { s, stroke ->
        val p = Path().apply {
            moveTo(5f * s, 12f * s)
            lineTo(10f * s, 17f * s)
            lineTo(19f * s, 7f * s)
        }
        drawPath(p, color, style = stroke)
    }
}

@Composable
fun StarIcon(color: Color, filled: Boolean, size: Dp = 34.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(12f * s, 3f * s)
            lineTo(14.7f * s, 8.6f * s)
            lineTo(20.8f * s, 9.5f * s)
            lineTo(16.4f * s, 13.8f * s)
            lineTo(17.4f * s, 19.9f * s)
            lineTo(12f * s, 17f * s)
            lineTo(6.6f * s, 19.9f * s)
            lineTo(7.6f * s, 13.8f * s)
            lineTo(3.2f * s, 9.5f * s)
            lineTo(9.3f * s, 8.6f * s)
            close()
        }
        if (filled) drawPath(p, color) else drawPath(p, color, style = Stroke(width = 1.6f * s, join = StrokeJoin.Round))
    }
}

@Composable
fun HelpIcon(color: Color, size: Dp = 24.dp) {
    LineIcon(size = size, color = color) { s, stroke ->
        drawCircle(color, radius = 9f * s, center = Offset(12f * s, 12f * s), style = stroke)
        drawLine(color, Offset(12f * s, 11f * s), Offset(12f * s, 17f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawCircle(color, radius = 0.6f * s, center = Offset(12f * s, 7.5f * s))
    }
}

@Composable
fun AlertIcon(color: Color, size: Dp = 22.dp) {
    LineIcon(size = size, color = color) { s, stroke ->
        val p = Path().apply {
            moveTo(12f * s, 3f * s)
            lineTo(22f * s, 21f * s)
            lineTo(2f * s, 21f * s)
            close()
        }
        drawPath(p, color, style = stroke)
        drawLine(color, Offset(12f * s, 10f * s), Offset(12f * s, 14f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawCircle(color, radius = 0.6f * s, center = Offset(12f * s, 17.5f * s))
    }
}

@Composable
fun TimerIcon(color: Color, size: Dp = 20.dp) {
    LineIcon(size = size, color = color) { s, stroke ->
        drawCircle(color, radius = 8f * s, center = Offset(12f * s, 13f * s), style = stroke)
        drawLine(color, Offset(12f * s, 9f * s), Offset(12f * s, 13f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(12f * s, 13f * s), Offset(14.5f * s, 14.5f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(9f * s, 2f * s), Offset(15f * s, 2f * s), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

@Composable
fun SignalBars(level: Int, active: Color, inactive: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.minDimension / 24f
        val heights = listOf(5f, 9f, 13f, 17f)
        heights.forEachIndexed { index, h ->
            val color = if (index < level) active else inactive
            drawRoundRect(
                color,
                topLeft = Offset((3 + index * 5) * s, (20 - h) * s),
                size = Size(3f * s, h * s),
                cornerRadius = CornerRadius(1f * s, 1f * s),
            )
        }
    }
}
