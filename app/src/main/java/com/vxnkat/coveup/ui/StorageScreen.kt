package com.vxnkat.coveup.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.data.fmtSize

@Composable
fun StorageScreen(s: AppState) {
    val vaultBytes = s.usedBytes
    val backups = s.manualBackups + s.autoBackups
    val backupBytes = backups.sumOf { it.size }
    val trashBytes = s.trashItems.sumOf { it.size }
    val total = vaultBytes + backupBytes + trashBytes
    val folders = s.folders.sortedByDescending { it.bytes }
    val biggest = (folders.maxOfOrNull { it.bytes } ?: 1L).coerceAtLeast(1L)

    Column(Modifier.fillMaxSize()) {
        TopBar("Storage", onBack = { s.pop() })
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(18.dp),
                ) {
                    Text("Cove Up uses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmtSize(total), style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Your phone has ${fmtSize(s.freeBytes())} free",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { SectionLabel("Folders") }
            if (folders.isEmpty()) {
                item { Text("No folders yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(folders) { f ->
                    BarRow(
                        title = f.name,
                        detail = "${f.count} file${if (f.count == 1) "" else "s"} · ${fmtSize(f.bytes)}",
                        fraction = f.bytes.toFloat() / biggest.toFloat(),
                    )
                }
            }
            item { SectionLabel("Other") }
            item {
                Panel {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Backups", style = MaterialTheme.typography.bodyLarge)
                            Text("${backups.size} saved", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(fmtSize(backupBytes), style = MaterialTheme.typography.titleMedium)
                    }
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp, bottom = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Trash", style = MaterialTheme.typography.bodyLarge)
                            Text("${s.trashItems.size} file(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(fmtSize(trashBytes), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { s.askEmptyTrash() }) { Text("Empty", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarRow(title: String, detail: String, fraction: Float) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
