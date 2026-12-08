package com.vxnkat.coveup.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.data.Scan
import com.vxnkat.coveup.data.ScanPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.min

/** Scan a paper document: drag four corners, pick a filter, add pages, save as PDF or pictures. */
@Composable
fun ScanScreen(s: AppState) {
    val pages = s.scanPages
    if (pages.isEmpty()) return
    val index = s.scanIndex.coerceIn(0, pages.size - 1)
    val page = pages[index]
    var preview by remember { mutableStateOf(false) }
    BackHandler(enabled = true) { s.askCancelScan() }

    Column(Modifier.fillMaxSize()) {
        TopBar("Scan document", onBack = { s.askCancelScan() }) {
            TextButton(onClick = { preview = !preview }) {
                Text(if (preview) "Edit corners" else "Preview", color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
            if (preview) PreviewPane(s, page) else CropPane(s, index, page)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val names = listOf("Original", "Brighten", "Document")
            for (i in names.indices) {
                Chip(names[i], page.filter == i) { s.setScanFilter(index, i) }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { s.rotateScan(index) }) { RotateIcon(Modifier.size(24.dp), MaterialTheme.colorScheme.onSurface) }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(pages) { i, p -> PageThumb(s, i, p, i == index) }
            item { AddTile("Camera") { s.startScan() } }
            item { AddTile("Gallery") { s.startScanPick() } }
        }
        Button(
            onClick = { s.askSaveScan() },
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) { Text("Save ${pages.size} page${if (pages.size == 1) "" else "s"}") }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (on) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PageThumb(s: AppState, i: Int, p: ScanPage, selected: Boolean) {
    val bmp by produceState<Bitmap?>(null, p.file) {
        value = withContext(Dispatchers.IO) { s.vault.decode(Uri.fromFile(p.file), 220) }
    }
    Box(
        Modifier
            .size(width = 64.dp, height = 84.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable { s.scanIndex = i },
    ) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xAA000000))
                .clickable { s.removeScanPage(i) },
            contentAlignment = Alignment.Center,
        ) { CloseIcon(Modifier.size(12.dp), Color.White) }
    }
}

@Composable
private fun AddTile(label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .size(width = 64.dp, height = 84.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ScanIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun PreviewPane(s: AppState, page: ScanPage) {
    val bmp by produceState<Bitmap?>(null, page.file, page.corners, page.filter, page.rot) {
        value = withContext(Dispatchers.IO) { Scan.render(s.vault, page, 1400) }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) {
            Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun CropPane(s: AppState, index: Int, page: ScanPage) {
    val bmp by produceState<Bitmap?>(null, page.file, page.rot) {
        value = withContext(Dispatchers.IO) { Scan.preview(s.vault, page, 1600) }
    }
    val current by rememberUpdatedState(page)
    var drag by remember { mutableIntStateOf(-1) }
    val array = Scan.matrixArray(page.filter)
    val filter = if (array != null) ColorFilter.colorMatrix(ColorMatrix(array)) else null
    val accent = MaterialTheme.colorScheme.primary
    val b = bmp

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (b != null) {
            val boxW = constraints.maxWidth.toFloat()
            val boxH = constraints.maxHeight.toFloat()
            val scale = min(boxW / b.width, boxH / b.height)
            val iw = b.width * scale
            val ih = b.height * scale
            val left = (boxW - iw) / 2f
            val top = (boxH - ih) / 2f
            Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, colorFilter = filter)
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(index, page.file, iw, ih) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                var best = -1
                                var bestD = 64.dp.toPx()
                                for (c in 0..3) {
                                    val cx = left + current.corners[c * 2] * iw
                                    val cy = top + current.corners[c * 2 + 1] * ih
                                    val d = hypot(pos.x - cx, pos.y - cy)
                                    if (d < bestD) {
                                        bestD = d
                                        best = c
                                    }
                                }
                                drag = best
                            },
                            onDrag = { change, delta ->
                                if (drag >= 0) {
                                    change.consume()
                                    val nx = current.corners[drag * 2] + delta.x / iw
                                    val ny = current.corners[drag * 2 + 1] + delta.y / ih
                                    s.setScanCorner(index, drag, nx, ny)
                                }
                            },
                            onDragEnd = { drag = -1 },
                            onDragCancel = { drag = -1 },
                        )
                    },
            ) {
                val pts = (0..3).map { c ->
                    Offset(left + current.corners[c * 2] * iw, top + current.corners[c * 2 + 1] * ih)
                }
                val path = Path()
                path.moveTo(pts[0].x, pts[0].y)
                path.lineTo(pts[1].x, pts[1].y)
                path.lineTo(pts[2].x, pts[2].y)
                path.lineTo(pts[3].x, pts[3].y)
                path.close()
                drawPath(path, accent.copy(alpha = 0.16f))
                drawPath(path, accent, style = Stroke(width = 2.dp.toPx()))
                for (pt in pts) {
                    drawCircle(Color.White, radius = 13.dp.toPx(), center = pt)
                    drawCircle(accent, radius = 13.dp.toPx(), center = pt, style = Stroke(width = 3.dp.toPx()))
                }
            }
        } else {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
