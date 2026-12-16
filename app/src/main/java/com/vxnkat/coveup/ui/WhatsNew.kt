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
    NewItem("The Premium look", "A new deep-navy design with a soft blue glow, rounded cards, blue accent chips and a floating pill bar at the bottom. It is the default Dark theme.", true),
    NewItem("A brighter Light theme", "The white theme got the same design: clean white cards on a soft blue-white background.", true),
    NewItem("A new Home", "A friendly greeting, a search bar, your favourites as blue cards, and your folders as wide cards with a menu button.", true),
    NewItem("Round + button", "Add files, a photo or a scan from the round blue button next to the bottom bar.", true),
    NewItem("Themes", "System, Light, Dark, Crimson and Nebula. The RGB and Gradient themes are gone.", true),
)

private val olderItems = listOf(
    NewItem("Folders with their own lock", "A PIN, pattern or password for each locked folder.", false),
    NewItem("GIFs and videos", "Add GIFs and MP4 videos as they are and play them inside the app.", false),
    NewItem("Lock single files", "Give a file its own password. It is really encrypted.", false),
    NewItem("Trash, favourites and storage", "Deleted files wait 30 days, pin favourites, and see what uses space.", false),
    NewItem("Select many, sort and grid", "Move, share or delete a batch, and sort by name, date or size.", false),
    NewItem("Scan and backups", "Scan paper documents, make password-protected backups, and get a daily automatic backup.", false),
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
