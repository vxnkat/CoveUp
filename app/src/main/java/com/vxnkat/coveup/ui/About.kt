package com.vxnkat.coveup.ui

import android.graphics.Bitmap
import android.graphics.Color as AColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.Coffee
import com.adamglin.phosphoricons.regular.CopySimple
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.FilePdf
import com.adamglin.phosphoricons.regular.FolderSimple
import com.adamglin.phosphoricons.regular.GithubLogo
import com.adamglin.phosphoricons.regular.ShieldCheck
import com.adamglin.phosphoricons.regular.WifiSlash
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.Route
import kotlinx.coroutines.delay

/** Fades and slides its content in, one after another (index 0, 1, 2 ...). */
@Composable
fun Reveal(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 80L)
        p.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = p.value
                translationY = (1f - p.value) * 40.dp.toPx()
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun AboutScreen(s: AppState) {
    Column(Modifier.fillMaxSize()) {
        TopBar("About this app", onBack = { s.pop() })
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            Reveal(0) { IconTile(96.dp) }
            Spacer(Modifier.height(16.dp))
            Reveal(1) { Text("Cove Up", style = MaterialTheme.typography.headlineMedium) }
            Reveal(2) {
                Text(
                    "Version ${s.versionName()}  ·  Build ${s.buildNumber()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Reveal(3) {
                Text(
                    "A private place on your phone for your important images, PDFs and documents.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Reveal(4) {
                Column(Modifier.fillMaxWidth()) { SectionLabel("What's in this build") }
            }
            Panel {
                Reveal(5) { Feature(PhosphorIcons.Regular.WifiSlash, "100% offline", "No internet permission. Nothing is ever uploaded.") }
                Reveal(6) { Feature(PhosphorIcons.Regular.FolderSimple, "Your own folders", "Create folders like albums and keep every file in order.") }
                Reveal(7) { Feature(PhosphorIcons.Regular.FilePdf, "Images to PDF, JPG, PNG or DOCX", "Choose the format whenever you save an image.") }
                Reveal(8) { Feature(PhosphorIcons.Regular.Camera, "Built-in camera", "Take a photo and save it straight into a folder.") }
                Reveal(9) { Feature(PhosphorIcons.Regular.ShieldCheck, "Opens inside the app", "View, zoom, print, save and share without leaving Cove Up.") }
                Reveal(10) { Feature(PhosphorIcons.Regular.Archive, "Backup & share", "Long-press a folder to share, back up as ZIP or delete.") }
                Reveal(11) { Feature(PhosphorIcons.Regular.ShieldCheck, "App lock", "PIN, pattern, fingerprint or face - separate from your phone's lock screen.") }
                Reveal(12) { Feature(PhosphorIcons.Regular.Archive, "Automatic backups", "A daily backup kept inside the app (latest 5), plus unlimited manual ones.") }
            }

            Reveal(13) {
                Column(Modifier.fillMaxWidth()) { SectionLabel("Open source") }
            }
            Reveal(14) {
                Panel {
                    SettingRow(PhosphorIcons.Regular.GithubLogo, "Source on GitHub", "vxnkat") { s.askOpenUrl("GitHub", GITHUB_URL) }
                    SettingRow(PhosphorIcons.Regular.DownloadSimple, "Check for updates", "Releases") {
                        s.askOpenUrl("the releases page", RELEASES_URL)
                    }
                    SettingRow(PhosphorIcons.Regular.Coffee, "Buy me a coffee", divider = false) { s.push(Route.Coffee) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Reveal(15) {
                Text(
                    "Designed and developed by Venkatraj. Licensed under GPL-3.0.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, sub: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CoffeeScreen(s: AppState) {
    val upiLink = "upi://pay?pa=$UPI_ID&pn=Venkatraj&cu=INR&tn=Cove%20Up"
    val qr = remember { makeQr(upiLink, 720) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Buy me a coffee", onBack = { s.pop() })
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(PhosphorIcons.Regular.Coffee, null, Modifier.size(40.dp))
            Spacer(Modifier.height(10.dp))
            Text("Enjoying Cove Up?", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "It's free and open source. If it helps you, scan this QR with any UPI app to buy me a coffee.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))
            // QR code with the app logo in the middle
            Box(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .padding(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(qr.asImageBitmap(), "UPI QR code", Modifier.size(250.dp), contentScale = ContentScale.Fit)
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(3.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFFF4F4F2)),
                    ) {
                        CoveUpMark(Modifier.fillMaxSize(), ink = Color(0xFF0D0D0D), paper = Color(0xFFF4F4F2))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(UPI_ID, style = MaterialTheme.typography.titleMedium)
            Text("UPI ID", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { s.copyText("UPI ID", UPI_ID) }) {
                    Icon(PhosphorIcons.Regular.CopySimple, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy ID", color = MaterialTheme.colorScheme.onSurface)
                }
                Button(
                    onClick = { s.openUrl(upiLink) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                ) { Text("Open UPI app") }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Payments happen in your own UPI app. Cove Up itself never goes online.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(30.dp))
        }
    }
}

private fun makeQr(text: String, size: Int): Bitmap {
    // High error correction so the logo in the middle never stops the QR from scanning.
    val hints = mapOf<EncodeHintType, Any>(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
    )
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val px = IntArray(size * size)
    for (y in 0 until size) for (x in 0 until size) px[y * size + x] = if (m.get(x, y)) AColor.BLACK else AColor.WHITE
    return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
}
