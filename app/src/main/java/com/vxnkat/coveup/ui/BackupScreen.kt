package com.vxnkat.coveup.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.Trash
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.data.BackupInfo
import com.vxnkat.coveup.data.BackupStore
import com.vxnkat.coveup.data.fmtSize

@Composable
fun BackupScreen(s: AppState) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Backup Options", onBack = { s.pop() })
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
        ) {
            item {
                Panel {
                    SwitchRow(
                        icon = { Icon(PhosphorIcons.Regular.Archive, null, Modifier.size(22.dp)) },
                        title = "Automatic backup",
                        sub = if (s.autoBackupOn) {
                            if (s.lastAutoBackupAt > 0L) "Once a day · last: ${fmtDate(s.lastAutoBackupAt)}" else "Once a day · keeps the latest ${BackupStore.MAX_AUTO}"
                        } else {
                            "Off"
                        },
                        checked = s.autoBackupOn,
                        divider = false,
                        onChange = { s.chooseAutoBackup(it) },
                    )
                }
            }
            if (s.autoBackupOn && s.autoBackupPaused) {
                item {
                    Text(
                        "Automatic backup is paused because your files are over 1 GB. Make a manual backup instead.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp, top = 10.dp),
                    )
                }
            }
            item {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { s.askCreateBackup() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) { Text("Create backup now") }
            }

            item { SectionLabel("Manual backups (${s.manualBackups.size})") }
            if (s.manualBackups.isEmpty()) {
                item {
                    EmptyState(PhosphorIcons.Regular.Archive, "No manual backups yet", "Tap \"Create backup now\" to make one.")
                }
            } else {
                items(s.manualBackups) { b -> BackupRow(s, b) }
            }

            item { SectionLabel("Automatic backups (${s.autoBackups.size}/${BackupStore.MAX_AUTO})") }
            if (s.autoBackups.isEmpty()) {
                item {
                    EmptyState(PhosphorIcons.Regular.Archive, "No automatic backups yet", "The first one is made the next time you open the app.")
                }
            } else {
                items(s.autoBackups) { b -> BackupRow(s, b) }
            }

            item {
                SectionLabel("Restore")
                Panel {
                    SettingRow(PhosphorIcons.Regular.DownloadSimple, "Restore from a ZIP file", divider = false) { s.restorePick() }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Backups are kept inside Cove Up (hidden app storage). Tap the download button to save a copy anywhere on your phone. When the 5 automatic backups are full, the oldest is replaced.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/** Rounded box: icon on the left, name in the middle, download and delete on the right. */
@Composable
private fun BackupRow(s: AppState, b: BackupInfo) {
    val dark = isDarkBg()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { s.backupMenu = b }
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(folderTint(b.name, dark)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Icon(PhosphorIcons.Regular.Archive, null, Modifier.size(22.dp), tint = if (dark) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF0D0D0D))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(b.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${fmtDate(b.modified)} · ${fmtTime(b.modified)}\n${fmtSize(b.size)} · ${b.fileCount} file${if (b.fileCount == 1) "" else "s"}${if (b.encrypted) " · Password" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
        IconButton(onClick = { s.downloadBackup(b) }) { Icon(PhosphorIcons.Regular.DownloadSimple, "Download") }
        IconButton(onClick = { s.askDeleteBackup(b) }) {
            Icon(PhosphorIcons.Regular.Trash, "Delete", tint = MaterialTheme.colorScheme.error)
        }
    }
}
