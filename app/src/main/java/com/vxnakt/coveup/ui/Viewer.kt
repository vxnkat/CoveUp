package com.vxnakt.coveup.ui

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.DotsThree
import com.vxnakt.coveup.AppState
import com.vxnakt.coveup.MenuTarget
import com.vxnakt.coveup.data.Kind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

@Composable
fun ViewerScreen(s: AppState, folder: String, fileName: String) {
    val info = s.infoOf(folder, fileName)
    LaunchedEffect(info == null) { if (info == null) s.pop() }
    if (info == null) return
    val file = info.file

    Column(Modifier.fillMaxSize()) {
        TopBar(fileName, onBack = { s.pop() }) {
            IconButton(onClick = { s.menu = MenuTarget.FileMenu(folder, fileName) }) {
                Icon(PhosphorIcons.Regular.DotsThree, "Options")
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val ext = file.extension.lowercase()
            when {
                info.kind == Kind.IMAGE -> ImageViewer(s, file)
                info.kind == Kind.PDF -> PdfViewer(file)
                info.kind == Kind.DOC && ext == "docx" -> DocxViewer(file)
                info.kind == Kind.TEXT -> TextViewer(file)
                else -> Unsupported(s, file)
            }
        }
    }
}

@Composable
private fun ImageViewer(s: AppState, file: File) {
    val bmp by produceState<Bitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { s.vault.decode(Uri.fromFile(file), 2600) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 6f)
                    offset = if (scale <= 1f) Offset.Zero else offset + pan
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
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun PdfViewer(file: File) {
    val renderer = remember(file) {
        try {
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
        } catch (e: Exception) {
            null
        }
    }
    DisposableEffect(renderer) {
        onDispose { try { renderer?.close() } catch (_: Exception) {} }
    }
    if (renderer == null) {
        Message("Couldn't open this PDF")
        return
    }
    val widthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }.toInt().coerceAtMost(1400)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(renderer.pageCount) { index ->
            val bmp by produceState<Bitmap?>(null, index) {
                value = withContext(Dispatchers.Default) { renderPage(renderer, index, widthPx) }
            }
            val b = bmp
            if (b != null) {
                Image(
                    b.asImageBitmap(), null,
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White),
                    contentScale = ContentScale.FillWidth,
                )
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.707f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface),
                )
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

@Composable
private fun DocxViewer(file: File) {
    val text by produceState<String?>(null, file) {
        value = withContext(Dispatchers.IO) { readDocx(file) }
    }
    val t = text
    if (t == null) {
        Message("Loading…")
    } else if (t.isBlank()) {
        Message("This document has no readable text.")
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(18.dp),
            ) {
                Text(t, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Pulls the plain text out of a .docx (it is a zip with word/document.xml). */
private fun readDocx(file: File): String {
    return try {
        ZipFile(file).use { z ->
            val entry = z.getEntry("word/document.xml") ?: return ""
            val xml = z.getInputStream(entry).bufferedReader().use { it.readText() }
            val sb = StringBuilder()
            val para = Regex("<w:p[ >].*?</w:p>", RegexOption.DOT_MATCHES_ALL)
            val token = Regex("<w:t(?:\\s[^>]*)?>(.*?)</w:t>|<w:tab/>|<w:br/>", RegexOption.DOT_MATCHES_ALL)
            for (p in para.findAll(xml)) {
                for (m in token.findAll(p.value)) {
                    when {
                        m.value.startsWith("<w:tab") -> sb.append('\t')
                        m.value.startsWith("<w:br") -> sb.append('\n')
                        else -> sb.append(unescape(m.groupValues[1]))
                    }
                }
                sb.append("\n\n")
            }
            sb.toString().trim()
        }
    } catch (e: Exception) {
        ""
    }
}

private fun unescape(s: String): String =
    s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")

@Composable
private fun TextViewer(file: File) {
    val text by produceState<String?>(null, file) {
        value = withContext(Dispatchers.IO) {
            try { file.bufferedReader().use { r -> val buf = CharArray(300_000); val n = r.read(buf); if (n > 0) String(buf, 0, n) else "" } } catch (e: Exception) { "" }
        }
    }
    val t = text
    if (t == null) {
        Message("Loading…")
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text(t, style = MaterialTheme.typography.bodyMedium)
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
        Icon(kindIcon(com.vxnakt.coveup.data.kindOf(file.name)), null, Modifier.height(48.dp), tint = MaterialTheme.colorScheme.outline)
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
