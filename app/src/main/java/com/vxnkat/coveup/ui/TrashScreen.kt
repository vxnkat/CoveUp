package com.vxnkat.coveup.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Trash
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.data.TrashItem
import com.vxnkat.coveup.data.TrashStore
import com.vxnkat.coveup.data.fmtSize

@Composable
fun TrashScreen(s: AppState) {
    val items = s.trashItems
    Column(Modifier.fillMaxSize()) {
        TopBar("Trash", onBack = { s.pop() }) {
            if (items.isNotEmpty()) {
                TextButton(onClick = { s.askEmptyTrash() }) { Text("Empty", color = MaterialTheme.colorScheme.error) }
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Deleted files stay here for ${TrashStore.KEEP_DAYS} days, then they are removed for good. A locked file asks for its password again when you restore it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
            if (items.isEmpty()) {
                item { EmptyState(PhosphorIcons.Regular.Trash, "The trash is empty", "Files you delete will wait here.") }
            } else {
                items(items) { item -> TrashRow(s, item) }
            }
        }
    }
}

@Composable
private fun TrashRow(s: AppState, item: TrashItem) {
    val dark = isDarkBg()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(folderTint(item.kind.name, dark)),
            contentAlignment = Alignment.Center,
        ) {
            val ink = if (dark) Color.White else Color(0xFF0D0D0D)
            if (item.locked) LockIcon(Modifier.size(22.dp), ink) else Icon(kindIcon(item.kind), null, Modifier.size(22.dp), tint = ink)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "From ${item.folder} · ${fmtSize(item.size)}\n${item.daysLeft()} days left" + (if (item.locked) " · Locked" else ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
        TextButton(onClick = { s.askRestoreTrash(item) }) { Text("Restore", color = MaterialTheme.colorScheme.onSurface) }
        IconButton(onClick = { s.askDeleteForever(item) }) {
            Icon(PhosphorIcons.Regular.Trash, "Delete forever", tint = MaterialTheme.colorScheme.error)
        }
    }
}
