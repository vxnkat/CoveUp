package com.vxnkat.coveup.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.FileImage
import com.vxnkat.coveup.data.ImageFormat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Magnifier with a plus. */
@Composable
fun ZoomIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(24.dp)) {
        val u = this.size.minDimension / 24f
        val sw = 1.8f * u
        drawCircle(tint, radius = 6.5f * u, center = Offset(10.5f * u, 10.5f * u), style = Stroke(width = sw))
        drawLine(tint, Offset(15.4f * u, 15.4f * u), Offset(20.5f * u, 20.5f * u), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(10.5f * u, 7.8f * u), Offset(10.5f * u, 13.2f * u), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(7.8f * u, 10.5f * u), Offset(13.2f * u, 10.5f * u), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** Printer. */
@Composable
fun PrintIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(24.dp)) {
        val u = this.size.minDimension / 24f
        val st = Stroke(width = 1.8f * u)
        drawRoundRect(color = tint, topLeft = Offset(7f * u, 3f * u), size = Size(10f * u, 5f * u), cornerRadius = CornerRadius(1f * u), style = st)
        drawRoundRect(color = tint, topLeft = Offset(3f * u, 8f * u), size = Size(18f * u, 9f * u), cornerRadius = CornerRadius(2.5f * u), style = st)
        drawRoundRect(color = tint, topLeft = Offset(7f * u, 13f * u), size = Size(10f * u, 8f * u), cornerRadius = CornerRadius(1f * u), style = st)
    }
}

/** Little preview tile for each theme: 0 System, 1 Light, 2 Dark, 3 Crimson, 4 Nebula. */
@Composable
fun ThemeIcon(mode: Int, tileSize: Dp = 42.dp) {
    Canvas(Modifier.size(tileSize).clip(RoundedCornerShape(13.dp))) {
        val u = this.size.minDimension / 40f
        val c = Offset(20f * u, 20f * u)
        when (mode) {
            0 -> {
                drawRect(Color(0xFFF4F4F2), topLeft = Offset.Zero, size = Size(20f * u, 40f * u))
                drawRect(Color(0xFF121212), topLeft = Offset(20f * u, 0f), size = Size(20f * u, 40f * u))
                drawCircle(Color(0xFF8A8A85), radius = 7f * u, center = c)
            }
            1 -> {
                drawRect(Color(0xFFF4F4F2), topLeft = Offset.Zero, size = Size(40f * u, 40f * u))
                val sun = Color(0xFFF5A623)
                drawCircle(sun, radius = 6f * u, center = c)
                for (i in 0 until 8) {
                    val a = i * PI / 4.0
                    val dx = cos(a).toFloat()
                    val dy = sin(a).toFloat()
                    drawLine(
                        sun,
                        Offset(c.x + dx * 10f * u, c.y + dy * 10f * u),
                        Offset(c.x + dx * 14f * u, c.y + dy * 14f * u),
                        strokeWidth = 2.2f * u,
                        cap = StrokeCap.Round,
                    )
                }
            }
            2 -> {
                drawRect(Color(0xFF0D0D0D), topLeft = Offset.Zero, size = Size(40f * u, 40f * u))
                drawCircle(Color(0xFFF2F2F2), radius = 9f * u, center = c)
                drawCircle(Color(0xFF0D0D0D), radius = 8f * u, center = Offset(25f * u, 16f * u))
            }
            3 -> {
                drawRect(Color(0xFF1D0D10), topLeft = Offset.Zero, size = Size(40f * u, 40f * u))
                drawCircle(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFFF6B7A), Color(0xFFB3122A)),
                        center = Offset(17f * u, 16f * u),
                        radius = 16f * u,
                    ),
                    radius = 10f * u,
                    center = c,
                )
                drawCircle(Color.White.copy(alpha = 0.55f), radius = 2.2f * u, center = Offset(16f * u, 15f * u))
            }
            else -> {
                drawRect(Color(0xFF16132B), topLeft = Offset.Zero, size = Size(40f * u, 40f * u))
                drawCircle(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFB5A9FF), Color(0xFF4F46E5)),
                        start = Offset(10f * u, 10f * u),
                        end = Offset(30f * u, 30f * u),
                    ),
                    radius = 9f * u,
                    center = c,
                )
                drawCircle(Color.White, radius = 1.3f * u, center = Offset(8f * u, 9f * u))
                drawCircle(Color.White, radius = 1f * u, center = Offset(32f * u, 11f * u))
                drawCircle(Color.White, radius = 1.1f * u, center = Offset(31f * u, 32f * u))
                drawCircle(Color.White.copy(alpha = 0.7f), radius = 0.9f * u, center = Offset(9f * u, 30f * u))
            }
        }
    }
}

/** Coloured file-type badge for each save format. */
@Composable
fun FormatBadge(fmt: ImageFormat, tileSize: Dp = 42.dp) {
    val color = when (fmt) {
        ImageFormat.ASK -> Color(0xFF6B7280)
        ImageFormat.SAME -> Color(0xFF4B5563)
        ImageFormat.PDF -> Color(0xFFE5484D)
        ImageFormat.JPEG -> Color(0xFFF59E0B)
        ImageFormat.JPG -> Color(0xFFF97316)
        ImageFormat.PNG -> Color(0xFF2BA36B)
        ImageFormat.DOCX -> Color(0xFF2F6FEB)
    }
    Box(
        Modifier
            .size(tileSize)
            .clip(RoundedCornerShape(13.dp))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        when (fmt) {
            ImageFormat.ASK -> Text("?", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            ImageFormat.SAME -> Icon(PhosphorIcons.Regular.FileImage, null, Modifier.size(22.dp), tint = Color.White)
            else -> Text(fmt.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}
