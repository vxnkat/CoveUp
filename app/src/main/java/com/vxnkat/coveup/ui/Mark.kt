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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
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
 * Start-up: "Cove Up" is written by hand, stroke by stroke, with a little pen dot,
 * then the screen fades into the app.
 */
@Composable
fun Splash(onFinished: () -> Unit) {
    val write = remember { Animatable(0f) }
    val out = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(250)
        write.animateTo(1f, tween(2800, easing = LinearEasing))
        kotlinx.coroutines.delay(550)
        out.animateTo(0f, tween(320))
        onFinished()
    }

    val ink = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background

    // the pen path, measured once
    val paths = remember {
        Handwriting.strokes.map { arr ->
            val path = Path()
            path.moveTo(arr[0], arr[1])
            var i = 2
            while (i + 5 < arr.size) {
                path.cubicTo(arr[i], arr[i + 1], arr[i + 2], arr[i + 3], arr[i + 4], arr[i + 5])
                i += 6
            }
            path
        }
    }
    val measures = remember(paths) {
        paths.map { p ->
            val m = PathMeasure()
            m.setPath(p, false)
            m
        }
    }
    val lengths = remember(measures) { measures.map { it.length } }
    val total = remember(lengths) { lengths.sum() }
    val piece = remember { Path() }

    Box(
        Modifier
            .fillMaxSize()
            .alpha(out.value)
            .appBackground(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxWidth(0.84f)
                .aspectRatio(Handwriting.WIDTH / Handwriting.HEIGHT),
        ) {
            val sc = this.size.width / Handwriting.WIDTH
            val reach = write.value * total
            withTransform({ scale(sc, sc, Offset.Zero) }) {
                var start = 0f
                var penX = -1f
                var penY = -1f
                for (i in paths.indices) {
                    val len = lengths[i]
                    val used = (reach - start).coerceIn(0f, len)
                    if (used > 0f) {
                        piece.rewind()
                        measures[i].getSegment(0f, used, piece, true)
                        drawPath(piece, ink, style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        if (used < len) {
                            val pos = measures[i].getPosition(used)
                            penX = pos.x
                            penY = pos.y
                        }
                    }
                    start += len
                }
                if (penX >= 0f && write.value < 1f) {
                    drawCircle(ink.copy(alpha = 0.35f), radius = 13f, center = Offset(penX, penY))
                    drawCircle(ink, radius = 6f, center = Offset(penX, penY))
                }
            }
        }
    }
}
