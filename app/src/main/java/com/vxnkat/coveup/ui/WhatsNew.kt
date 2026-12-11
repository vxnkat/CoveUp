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
    NewItem("Folder locks with their own PIN, pattern or password", "Every locked folder now has its own lock, separate from your app lock. Choose a PIN, a pattern or a password for each one.", true),
    NewItem("GIFs and videos", "Add GIFs and MP4 videos exactly as they are. They play right inside the app, and can be locked, shared, favourited and backed up like any file.", true),
    NewItem("Hand-written start-up", "\"Cove Up\" is now written by hand when the app opens.", true),
    NewItem("Centred lock screens", "The PIN and pattern screens sit in the middle of the screen.", true),
    NewItem("Locked folders stay hidden", "Files of a locked folder no longer show in the Files tab, search or favourites.", true),
)

private val olderItems = listOf(
    NewItem("Lock single files", "Give a file its own password. It is really encrypted, also inside backups.", false),
    NewItem("Trash bin", "Deleted files wait 30 days and can be restored.", false),
    NewItem("Select many, sort and grid", "Move, share or delete a batch, sort by name, date or size, and switch to a grid.", false),
    NewItem("Favourites and Storage", "Pin files to the top of Home, and see how much space everything uses.", false),
    NewItem("Password-protected backups", "Protect a backup with a password (standard AES-256 ZIP).", false),
    NewItem("Scan documents", "Straighten, brighten and save pages as a PDF.", false),
    NewItem("App lock, backups and themes", "PIN, pattern or fingerprint, daily automatic backups, and six themes.", false),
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
