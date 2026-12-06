package com.vxnkat.coveup.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.FilePdf
import com.adamglin.phosphoricons.regular.FolderSimple
import com.adamglin.phosphoricons.regular.ShieldCheck
import com.vxnkat.coveup.AppState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class TourPage(val icon: @Composable () -> Unit, val title: String, val body: String)

/** First-time guide. Swipe through, or skip. */
@Composable
fun TourScreen(s: AppState) {
    val brush = LocalBackdrop.current
    val ink = MaterialTheme.colorScheme.onSurface
    val pages = remember {
        listOf(
            TourPage({ IconTile(96.dp) }, "Welcome to Cove Up", "A private place on your phone for your important images, PDFs and documents. It works fully offline: nothing is ever uploaded."),
            TourPage({ Icon(PhosphorIcons.Regular.FolderSimple, null, Modifier.size(56.dp), tint = ink) }, "Folders, like albums", "Tap + to create folders and keep every file in order. Long-press a folder or a file for more: rename, move, share, back up or delete."),
            TourPage({ Icon(PhosphorIcons.Regular.Camera, null, Modifier.size(56.dp), tint = ink) }, "Add anything", "Import files or take a photo. Save images as PDF, JPG, PNG or DOCX. Picked several files? Upload them one by one, or make them one single file."),
            TourPage({ Icon(PhosphorIcons.Regular.FilePdf, null, Modifier.size(56.dp), tint = ink) }, "Open it right here", "Images, PDFs, Word and text files open inside the app. Pinch to zoom, then print, save, share or delete from the bar at the bottom."),
            TourPage({ Icon(PhosphorIcons.Regular.ShieldCheck, null, Modifier.size(56.dp), tint = ink) }, "Keep it safe", "Lock the app with a PIN, pattern, fingerprint or face in Settings > Security. Backups run daily, and you can also make your own in Backup Options."),
        )
    }
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    BackHandler(enabled = true) { s.finishTour() }

    Box(
        Modifier
            .fillMaxSize()
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(MaterialTheme.colorScheme.background))
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { s.finishTour() }) { Text("Skip", color = MaterialTheme.colorScheme.onBackground) }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                val page = pages[index]
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .size(132.dp)
                            .clip(RoundedCornerShape(36.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) { page.icon() }
                    Spacer(Modifier.height(30.dp))
                    Text(page.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        page.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in pages.indices) {
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (i == pager.currentPage) 22.dp else 8.dp, 8.dp)
                            .clip(CircleShape)
                            .background(if (i == pager.currentPage) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant),
                    )
                }
            }
            val last = pager.currentPage == pages.size - 1
            Button(
                onClick = {
                    if (last) {
                        s.finishTour()
                    } else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp)
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) { Text(if (last) "Get started" else "Next") }
        }
    }
}

private val whatsNew = listOf(
    "Pinch-zoom PDFs around your fingers",
    "Several files? Make them one PDF",
    "Rename backups, with time and file count",
    "Print Word and text files",
    "Check for updates in Settings",
)

/** Small card at the top right that tells people who updated what is new. */
@Composable
fun WhatsNewPopup(s: AppState) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(500)
        visible = true
    }
    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 8.dp, end = 12.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically { -it }) {
            Column(
                Modifier
                    .width(290.dp)
                    .shadow(14.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(PhosphorIcons.Regular.Archive, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(10.dp))
                    Text("New in v${s.versionName()}", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                for (line in whatsNew) {
                    Text(
                        "•  $line",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        s.dismissWhatsNew()
                        s.showTour = true
                    }) { Text("Take the tour", color = MaterialTheme.colorScheme.onSurface) }
                    TextButton(onClick = { s.dismissWhatsNew() }) { Text("Got it", color = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
    }
}
