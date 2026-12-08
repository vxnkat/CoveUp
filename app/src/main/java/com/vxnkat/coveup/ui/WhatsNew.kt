package com.vxnkat.coveup.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vxnkat.coveup.AppState

private class NewItem(val title: String, val body: String, val fresh: Boolean)

private val newItems = listOf(
    NewItem("Lock single files", "Give any file its own password. It is really encrypted, and it stays protected inside backups too.", true),
    NewItem("Lock folders", "Keep a folder behind your app PIN, pattern or fingerprint.", true),
    NewItem("Trash bin", "Deleted files wait 30 days and can be restored. Locked files ask for their password again.", true),
    NewItem("Select many files", "Long-press a file, then move, share or delete a whole batch.", true),
    NewItem("Sort and grid view", "Sort by name, date or size, and switch between a list and a grid.", true),
    NewItem("Favourites", "Star a file to pin it to the top of Home.", true),
    NewItem("Storage", "See how much space each folder, your backups and the trash use.", true),
    NewItem("Password-protected backups", "Protect a backup with a password. It is a standard AES-256 ZIP.", true),
    NewItem("Scan documents", "Crop a photo of a page flat, brighten it, and save one or many pages as a PDF.", true),
    NewItem("Choose the page order", "When you make several files into one, pick their order first.", true),
)

private val olderItems = listOf(
    NewItem("Make several files one file", "Combine pictures, PDFs, Word and text files into a single PDF.", false),
    NewItem("App lock", "PIN, pattern, fingerprint or face, separate from your phone's lock screen.", false),
    NewItem("Backup Options", "A daily automatic backup (latest 5) and unlimited manual backups.", false),
    NewItem("Zoom with your fingers", "Pinch a PDF or a picture to zoom exactly where you touch.", false),
    NewItem("Print and share", "Print images, PDFs, Word and text files from the viewer.", false),
    NewItem("Themes", "System, Light, Dark, Crimson, Nebula, Gradient and a slowly changing RGB theme.", false),
)

/** Pop-up with an X at the top right, a "What's new" banner, a scrollable list and a "Got it" button. */
@Composable
fun WhatsNewDialog(s: AppState) {
    Dialog(
        onDismissRequest = { s.dismissWhatsNew() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            Modifier
                .padding(horizontal = 20.dp, vertical = 36.dp)
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                Box(Modifier.fillMaxWidth().padding(start = 20.dp, top = 14.dp, end = 6.dp)) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                                ),
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text("WHAT'S NEW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                    }
                    IconButton(onClick = { s.dismissWhatsNew() }, modifier = Modifier.align(Alignment.CenterEnd)) {
                        CloseIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text(
                    "Cove Up v${s.versionName()}",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                ) {
                    for (item in newItems) NewRow(item)
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        "Also in Cove Up",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                    )
                    for (item in olderItems) NewRow(item)
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = { s.dismissWhatsNew() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) { Text("Got it") }
            }
        }
    }
}

@Composable
private fun NewRow(item: NewItem) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.Start) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (item.fresh) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                if (item.fresh) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "NEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
