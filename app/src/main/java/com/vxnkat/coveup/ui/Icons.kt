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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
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
            5 -> {
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1A2A6C), Color(0xFF5B2C91), Color(0xFFB21F5B)),
                        start = Offset.Zero,
                        end = Offset(40f * u, 40f * u),
                    ),
                    topLeft = Offset.Zero,
                    size = Size(40f * u, 40f * u),
                )
                drawCircle(Color.White.copy(alpha = 0.92f), radius = 8f * u, center = c, style = Stroke(width = 2.2f * u))
            }
            6 -> {
                drawRect(Color(0xFF0D0D14), topLeft = Offset.Zero, size = Size(40f * u, 40f * u))
                drawCircle(
                    Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFF4D4D), Color(0xFFFFD84D), Color(0xFF4DFF88),
                            Color(0xFF4DD2FF), Color(0xFF6B5BFF), Color(0xFFFF4DD2), Color(0xFFFF4D4D),
                        ),
                        center = c,
                    ),
                    radius = 10f * u,
                    center = c,
                )
                drawCircle(Color(0xFF0D0D14), radius = 4.5f * u, center = c)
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

/** Four dots over a line: PIN. */
@Composable
fun PinIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(24.dp)) {
        val u = this.size.minDimension / 24f
        for (i in 0..3) {
            drawCircle(tint, radius = 1.9f * u, center = Offset((3.9f + i * 5.4f) * u, 10f * u))
        }
        drawLine(tint, Offset(3f * u, 17f * u), Offset(21f * u, 17f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
    }
}

/** 3 x 3 dots joined by a line: pattern. */
@Composable
fun PatternIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(24.dp)) {
        val u = this.size.minDimension / 24f
        fun d(i: Int) = Offset((5f + 7f * (i % 3)) * u, (5f + 7f * (i / 3)) * u)
        val way = listOf(0, 3, 4, 8)
        for (k in 0 until way.size - 1) {
            drawLine(tint, d(way[k]), d(way[k + 1]), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
        }
        for (i in 0..8) drawCircle(tint, radius = 1.7f * u, center = d(i))
    }
}

/** Curved ridges: fingerprint. */
@Composable
fun FingerprintIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(24.dp)) {
        val u = this.size.minDimension / 24f
        for (r in listOf(3f, 6f, 9f)) {
            drawArc(
                color = tint,
                startAngle = 195f,
                sweepAngle = 230f,
                useCenter = false,
                topLeft = Offset((12f - r) * u, (13f - r) * u),
                size = Size(2f * r * u, 2f * r * u),
                style = Stroke(width = 1.7f * u, cap = StrokeCap.Round),
            )
        }
        drawLine(tint, Offset(12f * u, 13f * u), Offset(12f * u, 19f * u), strokeWidth = 1.7f * u, cap = StrokeCap.Round)
    }
}

/** Clock. */
@Composable
fun ClockIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Canvas(modifier.size(24.dp)) {
        val u = this.size.minDimension / 24f
        drawCircle(tint, radius = 8.5f * u, center = Offset(12f * u, 12f * u), style = Stroke(width = 1.8f * u))
        drawLine(tint, Offset(12f * u, 7f * u), Offset(12f * u, 12f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(12f * u, 12f * u), Offset(15.5f * u, 14f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
    }
}

/** Padlock. Give it any size with Modifier.size(...). */
@Composable
fun LockIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val st = Stroke(width = 1.9f * u, cap = StrokeCap.Round)
        drawArc(
            color = tint, startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(7.5f * u, 4f * u), size = Size(9f * u, 9f * u), style = st,
        )
        drawLine(tint, Offset(7.5f * u, 8.5f * u), Offset(7.5f * u, 11f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(16.5f * u, 8.5f * u), Offset(16.5f * u, 11f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawRoundRect(color = tint, topLeft = Offset(5f * u, 11f * u), size = Size(14f * u, 9.5f * u), cornerRadius = CornerRadius(2.5f * u), style = st)
        drawCircle(tint, radius = 1.3f * u, center = Offset(12f * u, 15.5f * u))
    }
}

/** Star: outline or filled (favourites). */
@Composable
fun StarIcon(modifier: Modifier = Modifier.size(24.dp), filled: Boolean = false, tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) 10f else 4.4f
            val a = -PI / 2.0 + i * PI / 5.0
            val x = (12f + r * cos(a).toFloat()) * u
            val y = (12.8f + r * sin(a).toFloat()) * u
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        if (filled) {
            drawPath(path, tint, style = Fill)
        } else {
            drawPath(path, tint, style = Stroke(width = 1.8f * u, join = StrokeJoin.Round))
        }
    }
}

/** Three lines getting shorter: sort. */
@Composable
fun SortIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val w = 1.9f * u
        drawLine(tint, Offset(4f * u, 6.5f * u), Offset(20f * u, 6.5f * u), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(4f * u, 12f * u), Offset(14f * u, 12f * u), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(4f * u, 17.5f * u), Offset(9f * u, 17.5f * u), strokeWidth = w, cap = StrokeCap.Round)
    }
}

/** Four squares: grid view. */
@Composable
fun GridIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val st = Stroke(width = 1.8f * u)
        for (r in 0..1) for (c in 0..1) {
            drawRoundRect(
                color = tint, topLeft = Offset((4f + c * 9f) * u, (4f + r * 9f) * u),
                size = Size(7f * u, 7f * u), cornerRadius = CornerRadius(1.6f * u), style = st,
            )
        }
    }
}

/** Lines with dots: list view. */
@Composable
fun ListIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val w = 1.9f * u
        for (i in 0..2) {
            val y = (6.5f + i * 5.5f) * u
            drawCircle(tint, radius = 1.3f * u, center = Offset(5f * u, y))
            drawLine(tint, Offset(9f * u, y), Offset(20f * u, y), strokeWidth = w, cap = StrokeCap.Round)
        }
    }
}

/** Corner brackets: scan a document. */
@Composable
fun ScanIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val w = 1.9f * u
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            drawLine(tint, Offset(x * u, y * u), Offset((x + dx) * u, y * u), strokeWidth = w, cap = StrokeCap.Round)
            drawLine(tint, Offset(x * u, y * u), Offset(x * u, (y + dy) * u), strokeWidth = w, cap = StrokeCap.Round)
        }
        corner(4f, 4f, 5f, 5f)
        corner(20f, 4f, -5f, 5f)
        corner(4f, 20f, 5f, -5f)
        corner(20f, 20f, -5f, -5f)
        drawLine(tint, Offset(7f * u, 12f * u), Offset(17f * u, 12f * u), strokeWidth = w, cap = StrokeCap.Round)
    }
}

/** Cross: close. */
@Composable
fun CloseIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val w = 2f * u
        drawLine(tint, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), strokeWidth = w, cap = StrokeCap.Round)
    }
}

/** Rotate arrow (scan). */
@Composable
fun RotateIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val w = 1.9f * u
        drawArc(
            color = tint, startAngle = -60f, sweepAngle = 290f, useCenter = false,
            topLeft = Offset(5f * u, 5f * u), size = Size(14f * u, 14f * u), style = Stroke(width = w, cap = StrokeCap.Round),
        )
        drawLine(tint, Offset(15.5f * u, 3.5f * u), Offset(16.5f * u, 7.2f * u), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(16.5f * u, 7.2f * u), Offset(12.8f * u, 8f * u), strokeWidth = w, cap = StrokeCap.Round)
    }
}

/** Circle with a tick: select. */
@Composable
fun CheckCircleIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val w = 1.9f * u
        drawCircle(tint, radius = 9f * u, center = Offset(12f * u, 12f * u), style = Stroke(width = w))
        drawLine(tint, Offset(8f * u, 12.5f * u), Offset(11f * u, 15.5f * u), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, Offset(11f * u, 15.5f * u), Offset(16.5f * u, 9f * u), strokeWidth = w, cap = StrokeCap.Round)
    }
}

/** Filled triangle: play. */
@Composable
fun PlayIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        val path = Path()
        path.moveTo(8f * u, 5f * u)
        path.lineTo(19f * u, 12f * u)
        path.lineTo(8f * u, 19f * u)
        path.close()
        drawPath(path, tint, style = Fill)
    }
}

/** Two bars: pause. */
@Composable
fun PauseIcon(modifier: Modifier = Modifier.size(24.dp), tint: Color = LocalContentColor.current) {
    Canvas(modifier) {
        val u = this.size.minDimension / 24f
        drawRoundRect(color = tint, topLeft = Offset(6f * u, 5f * u), size = Size(4.2f * u, 14f * u), cornerRadius = CornerRadius(1.2f * u))
        drawRoundRect(color = tint, topLeft = Offset(13.8f * u, 5f * u), size = Size(4.2f * u, 14f * u), cornerRadius = CornerRadius(1.2f * u))
    }
}
