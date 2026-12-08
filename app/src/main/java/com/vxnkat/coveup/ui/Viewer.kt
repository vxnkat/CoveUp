package com.vxnkat.coveup.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.DotsThree
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.ShareFat
import com.adamglin.phosphoricons.regular.Trash
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.MenuTarget
import com.vxnkat.coveup.data.DocxData
import com.vxnkat.coveup.data.FileInfo
import com.vxnkat.coveup.data.Kind
import com.vxnkat.coveup.data.readDocx
import com.vxnkat.coveup.data.kindOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

@Composable
fun ViewerScreen(s: AppState, folder: String, fileName: String, temp: String? = null) {
    // A locked file is shown from an unlocked temporary copy; it is wiped when you leave.
    val info = if (temp != null) {
        val tf = File(temp)
        if (tf.exists()) FileInfo(folder, tf) else null
    } else {
        s.infoOf(folder, fileName)
    }
    DisposableEffect(temp) {
        onDispose {
            if (temp != null) {
                try {
                    File(temp).parentFile?.deleteRecursively()
                } catch (_: Exception) {
                }
            }
        }
    }
    LaunchedEffect(info == null) { if (info == null) s.pop() }
    if (info == null) return
    val file = info.file

    val zoom = remember(file.absolutePath) { mutableFloatStateOf(1f) }
    val chrome = remember { mutableStateOf(true) }
    val zoomable = info.kind == Kind.IMAGE || info.kind == Kind.PDF
    val ext = file.extension.lowercase()
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp
    val bottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 100.dp

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // the file itself fills the whole screen
        when {
            info.kind == Kind.IMAGE -> ImageViewer(s, file, zoom, chrome)
            info.kind == Kind.PDF -> PdfViewer(file, zoom, chrome, topPad, bottomPad)
            info.kind == Kind.DOC && ext == "docx" -> DocxViewer(file, chrome, topPad, bottomPad)
            info.kind == Kind.TEXT -> TextViewer(file, chrome, topPad, bottomPad)
            else -> Unsupported(s, file)
        }

        // top bar
        AnimatedVisibility(
            visible = chrome.value,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
        ) {
            Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))) {
                TopBar(info.title, onBack = { s.pop() })
            }
        }

        // zoom level pill
        if (zoom.floatValue > 1.01f) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 100.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(String.format("%.1fx", zoom.floatValue), style = MaterialTheme.typography.labelMedium)
            }
        }

        // bottom action bar
        AnimatedVisibility(
            visible = chrome.value,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.97f))
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                ) {
                    if (zoomable) {
                        BarItem("Zoom", onClick = {
                            val z = zoom.floatValue
                            zoom.floatValue = if (z < 1.5f) 2f else if (z < 2.5f) 3f else 1f
                        }) { ZoomIcon(tint = it) }
                    }
                    BarItem("Print", onClick = { s.printFile(info) }) { PrintIcon(tint = it) }
                    BarItem("Save", onClick = { s.saveFileToDevice(info) }) {
                        Icon(PhosphorIcons.Regular.DownloadSimple, null, tint = it)
                    }
                    BarItem("Share", onClick = { s.askShareFile(info) }) {
                        Icon(PhosphorIcons.Regular.ShareFat, null, tint = it)
                    }
                    BarItem("Delete", danger = true, onClick = { if (temp != null) s.askDeleteViewedLocked(folder, fileName) else s.askDeleteFile(info) }) {
                        Icon(PhosphorIcons.Regular.Trash, null, tint = it)
                    }
                    BarItem("Options", onClick = { s.menu = MenuTarget.FileMenu(folder, fileName) }) {
                        Icon(PhosphorIcons.Regular.DotsThree, null, tint = it)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.BarItem(label: String, danger: Boolean = false, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { icon(tint) }
        Spacer(Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 10.sp, maxLines = 1, softWrap = false)
    }
}

// ------------------------------------------------------------------ images

@Composable
private fun ImageViewer(s: AppState, file: File, zoom: MutableFloatState, chrome: MutableState<Boolean>) {
    val bmp by produceState<Bitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { s.vault.decode(Uri.fromFile(file), 2600) }
    }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(zoom.floatValue) { if (zoom.floatValue <= 1f) offset = Offset.Zero }

    // Changes the zoom so the point under [focus] stays under the finger.
    fun zoomAround(focus: Offset, newScale: Float, pan: Offset) {
        val old = zoom.floatValue
        val sc = newScale.coerceIn(1f, 6f)
        if (sc <= 1f) {
            zoom.floatValue = 1f
            offset = Offset.Zero
            return
        }
        val c = focus - Offset(box.width / 2f, box.height / 2f)
        val r = sc / old
        val o = c - (c - offset) * r + pan
        val mx = box.width * (sc - 1f) / 2f
        val my = box.height * (sc - 1f) / 2f
        zoom.floatValue = sc
        offset = Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { box = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { chrome.value = !chrome.value },
                    onDoubleTap = { pos ->
                        zoomAround(pos, if (zoom.floatValue > 1.05f) 1f else 2.5f, Offset.Zero)
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, z, _ ->
                    zoomAround(centroid, zoom.floatValue * z, pan)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        if (b != null) {
            Image(
                b.asImageBitmap(), null,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoom.floatValue,
                        scaleY = zoom.floatValue,
                        translationX = offset.x,
                        translationY = offset.y,
                    ),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

// ------------------------------------------------------------------ PDF

private class Focal {
    var x = -1f
    var y = -1f
    var pinching = false
}

@Composable
private fun PdfViewer(file: File, zoom: MutableFloatState, chrome: MutableState<Boolean>, topPad: Dp, bottomPad: Dp) {
    val renderer = remember(file) {
        try {
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
        } catch (e: Exception) {
            null
        }
    }
    DisposableEffect(renderer) {
        onDispose {
            try {
                renderer?.close()
            } catch (_: Exception) {
            }
        }
    }
    if (renderer == null) {
        Message("Couldn't open this PDF")
        return
    }

    val screenW = LocalConfiguration.current.screenWidthDp
    val density = LocalDensity.current.density
    val renderPx = minOf((screenW * density * 2.5f).toInt(), 2000)
    val hs = rememberScrollState()
    val listState = rememberLazyListState()
    val focal = remember { Focal() }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var prev by remember { mutableFloatStateOf(1f) }

    // After the pages have changed size, scroll so the spot under the fingers stays there.
    LaunchedEffect(zoom.floatValue) {
        val sc = zoom.floatValue
        if (prev != sc) {
            androidx.compose.runtime.withFrameNanos { }
            val ratio = sc / prev
            prev = sc
            val fx = if (focal.x < 0f) viewport.width / 2f else focal.x
            val fy = if (focal.y < 0f) viewport.height / 2f else focal.y
            if (!focal.pinching) {
                focal.x = -1f
                focal.y = -1f
            }
            if (sc <= 1f) {
                hs.scrollTo(0)
            } else {
                hs.scrollTo(((hs.value + fx) * ratio - fx).toInt().coerceAtLeast(0))
            }
            listState.scrollBy((listState.firstVisibleItemScrollOffset + fy) * (ratio - 1f))
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { viewport = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { chrome.value = !chrome.value },
                    onDoubleTap = { pos ->
                        focal.x = pos.x
                        focal.y = pos.y
                        zoom.floatValue = if (zoom.floatValue > 1.05f) 1f else 2.5f
                    },
                )
            }
            .pointerInput(Unit) {
                // two-finger pinch zoom around the fingers; one finger is left alone so the pages can scroll
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var ev: PointerEvent
                    do {
                        ev = awaitPointerEvent(PointerEventPass.Initial)
                        if (ev.changes.size >= 2) {
                            val z = ev.calculateZoom()
                            val c = ev.calculateCentroid(useCurrent = true)
                            if (z != 1f) {
                                focal.pinching = true
                                if (c != Offset.Unspecified) {
                                    focal.x = c.x
                                    focal.y = c.y
                                }
                                zoom.floatValue = (zoom.floatValue * z).coerceIn(1f, 5f)
                            }
                            ev.changes.forEach { it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                    focal.pinching = false
                }
            }
            .horizontalScroll(hs),
    ) {
        LazyColumn(
            Modifier
                .width((screenW * zoom.floatValue).dp)
                .fillMaxHeight(),
            state = listState,
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = topPad, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(renderer.pageCount) { index ->
                val bmp by produceState<Bitmap?>(null, index, renderPx) {
                    value = withContext(Dispatchers.Default) { renderPage(renderer, index, renderPx) }
                }
                val b = bmp
                if (b != null) {
                    Image(
                        b.asImageBitmap(), null,
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White),
                        contentScale = ContentScale.FillWidth,
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.707f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surface),
                    )
                }
            }
        }
    }
}

private fun renderPage(r: PdfRenderer, index: Int, width: Int): Bitmap? {
    return try {
        synchronized(r) {
            val page = r.openPage(index)
            try {
                val h = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                val b = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
                b.eraseColor(android.graphics.Color.WHITE)
                page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                b
            } finally {
                page.close()
            }
        }
    } catch (e: Exception) {
        null
    }
}

// ------------------------------------------------------------------ Word / text

@Composable
private fun DocxViewer(file: File, chrome: MutableState<Boolean>, topPad: Dp, bottomPad: Dp) {
    val data by produceState<DocxData?>(null, file) {
        value = withContext(Dispatchers.IO) { readDocx(file) }
    }
    val d = data
    if (d == null) {
        Message("Loading…")
    } else if (d.text.isBlank() && d.images.isEmpty()) {
        Message("This document has nothing to show.")
    } else {
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { chrome.value = !chrome.value }) }) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = topPad, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (img in d.images) {
                    Image(
                        img.asImageBitmap(), null,
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.FillWidth,
                    )
                }
                if (d.text.isNotBlank()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(18.dp),
                    ) { Text(d.text, style = MaterialTheme.typography.bodyLarge) }
                }
            }
        }
    }
}

@Composable
private fun TextViewer(file: File, chrome: MutableState<Boolean>, topPad: Dp, bottomPad: Dp) {
    val text by produceState<String?>(null, file) {
        value = withContext(Dispatchers.IO) {
            try {
                file.bufferedReader().use { r ->
                    val buf = CharArray(300_000)
                    val n = r.read(buf)
                    if (n > 0) String(buf, 0, n) else ""
                }
            } catch (e: Exception) {
                ""
            }
        }
    }
    val t = text
    if (t == null) {
        Message("Loading…")
    } else {
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { chrome.value = !chrome.value }) }) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = topPad, bottom = bottomPad),
            ) {
                Text(t, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Unsupported(s: AppState, file: File) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(kindIcon(kindOf(file.name)), null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(14.dp))
        Text("Preview isn't available for this file type.", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            "It is still safely stored in Cove Up. You can open it with another app.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { s.openWithOtherApp(file) },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
        ) { Text("Open with another app") }
    }
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
