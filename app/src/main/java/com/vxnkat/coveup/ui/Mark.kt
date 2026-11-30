package com.vxnkat.coveup.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot

// The Cove Up mark: two outlined capsules forming a "V" (for Venkat / an arrow going Up).
// Coordinates live in the same 108 x 108 box as the launcher icon.
private val L0 = Offset(33f, 43f)
private val B0 = Offset(51f, 76f)
private val R0 = Offset(75f, 32f)

private fun DrawScope.drawMark(ink: Color, paper: Color, box: Float, alpha: Float = 1f) {
    val u = box / 108f
    fun p(o: Offset) = Offset(o.x * u, o.y * u)
    for (end in listOf(L0, R0)) {
        drawLine(ink, p(end), p(B0), strokeWidth = 16f * u, cap = StrokeCap.Round, alpha = alpha)
        drawLine(paper, p(end), p(B0), strokeWidth = 11.5f * u, cap = StrokeCap.Round, alpha = alpha)
    }
}

@Composable
fun CoveUpMark(modifier: Modifier = Modifier, ink: Color = MaterialTheme.colorScheme.onBackground, paper: Color = MaterialTheme.colorScheme.background) {
    Canvas(modifier) { drawMark(ink, paper, size.minDimension) }
}

/** The app icon as a rounded tile (used in Settings / About). */
@Composable
fun IconTile(size: Dp, modifier: Modifier = Modifier) {
    val tile = Color(0xFFF4F4F2)
    Box(
        modifier
            .size(size)
            .shadow(6.dp, RoundedCornerShape(size * 0.22f))
            .clip(RoundedCornerShape(size * 0.22f))
            .background(tile),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) { drawMark(Color(0xFF0D0D0D), tile, this.size.minDimension) }
    }
}

/**
 * Start-up animation: a trail of dots runs along the path of the icon, filling it in,
 * then the outlined icon appears, the name fades in and the whole thing fades out into the app.
 */
@Composable
fun Splash(onFinished: () -> Unit) {
    val run = remember { Animatable(0f) }      // dots running along the path
    val fill = remember { Animatable(0f) }     // outline appears, dots fade
    val label = remember { Animatable(0f) }
    val out = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        run.animateTo(1f, tween(1500, easing = LinearEasing))
        fill.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        label.animateTo(1f, tween(300))
        kotlinx.coroutines.delay(350)
        out.animateTo(0f, tween(300))
        onFinished()
    }

    val ink = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background
    val tileColor = MaterialTheme.colorScheme.surface

    Box(
        Modifier
            .fillMaxSize()
            .alpha(out.value)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .scale(0.92f + 0.08f * fill.value)
                    .size(176.dp)
                    .shadow(10.dp, RoundedCornerShape(44.dp))
                    .clip(RoundedCornerShape(44.dp))
                    .background(tileColor),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(176.dp)) {
                    val box = size.minDimension
                    val u = box / 108f
                    fun p(o: Offset) = Offset(o.x * u, o.y * u)
                    // outlined icon fades in at the end
                    if (fill.value > 0f) drawMark(ink, tileColor, box, fill.value)
                    // running dots along L0 -> B0 -> R0
                    val d1 = hypot(B0.x - L0.x, B0.y - L0.y)
                    val d2 = hypot(R0.x - B0.x, R0.y - B0.y)
                    val total = d1 + d2
                    val head = run.value * total
                    val gap = 5.5f
                    val n = (total / gap).toInt()
                    val dotAlpha = 1f - fill.value
                    for (i in 0..n) {
                        val d = i * gap
                        if (d > head) break
                        val pos = if (d <= d1) {
                            val t = d / d1
                            Offset(L0.x + (B0.x - L0.x) * t, L0.y + (B0.y - L0.y) * t)
                        } else {
                            val t = (d - d1) / d2
                            Offset(B0.x + (R0.x - B0.x) * t, B0.y + (R0.y - B0.y) * t)
                        }
                        val nearHead = (head - d) < 14f
                        val r = if (nearHead) 3.6f else 2.7f
                        drawCircle(ink, radius = r * u, center = p(pos), alpha = dotAlpha)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Cove Up",
                color = ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alpha(label.value),
            )
        }
    }
}
