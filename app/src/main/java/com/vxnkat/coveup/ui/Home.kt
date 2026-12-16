package com.vxnkat.coveup.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.DotsThree
import com.adamglin.phosphoricons.regular.FolderSimple
import com.adamglin.phosphoricons.regular.Files
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.MenuTarget
import com.vxnkat.coveup.data.FileInfo
import com.vxnkat.coveup.data.fmtSize
import java.util.Calendar

private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 5 -> "Good night"
        h < 12 -> "Good morning"
        h < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
fun HomeTab(s: AppState) {
    val favs = s.favouriteFiles()
    val folders = s.sortFolders(s.folders)
    val accent = MaterialTheme.colorScheme.primary
    val dark = isDarkBg()
    val tagEnd = if (dark) lerp(accent, Color.White, 0.45f) else lerp(accent, Color(0xFF0A1022), 0.35f)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(46.dp)
                Spacer(Modifier.weight(1f))
                val pill = RoundedCornerShape(26.dp)
                Row(
                    Modifier
                        .clip(pill)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, pill)
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { s.takePhoto(null) }) { Icon(PhosphorIcons.Regular.Camera, "Take photo") }
                    IconButton(onClick = { s.startScan() }) { ScanIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
        item {
            Column(Modifier.padding(top = 10.dp)) {
                Text("${greeting()},", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Your private vault.",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        brush = Brush.horizontalGradient(listOf(accent, tagEnd)),
                    ),
                )
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .card(18.dp)
                    .clickable { s.tab = 1 }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(PhosphorIcons.Regular.MagnifyingGlass, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text("Search your files and folders", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (favs.isNotEmpty()) {
            item { SectionHeader("Favourites") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(favs) { f -> FavouriteCard(s, f, favs) }
                }
            }
        }
        item { SectionHeader("Folders", "+ New") { s.askNewFolder() } }
        item { ListControls(s, "${folders.size} folder${if (folders.size == 1) "" else "s"}", showGrid = false) }
        if (folders.isEmpty()) {
            item {
                EmptyState(
                    PhosphorIcons.Regular.FolderSimple,
                    "No folders yet",
                    "Tap + to import files or take a photo.\nYou can also create your own folders, like albums.",
                )
            }
        } else {
            items(folders) { f ->
                FolderTile(
                    f,
                    locked = f.name in s.lockedFolders,
                    onClick = { s.openFolder(f.name) },
                    onLong = { s.menu = MenuTarget.FolderMenu(f.name) },
                    onMenu = { s.menu = MenuTarget.FolderMenu(f.name) },
                )
            }
        }
    }
}

/** A favourite file as a blue gradient card (like the "Today Task" cards). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouriteCard(s: AppState, f: FileInfo, pool: List<FileInfo>) {
    val accent = MaterialTheme.colorScheme.primary
    val dark = isDarkBg()
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .width(250.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(accent.copy(alpha = if (dark) 0.55f else 0.28f), MaterialTheme.colorScheme.surface)),
                shape,
            )
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .combinedClickable(
                onClick = { s.open(f.folder, f.name) },
                onLongClick = { s.startSelect(f, pool) },
            )
            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(f.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(f.folder, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            IconButton(onClick = { s.menu = MenuTarget.FileMenu(f.folder, f.name) }) {
                Icon(PhosphorIcons.Regular.DotsThree, "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoChip(f.title.substringAfterLast('.', "").uppercase().ifEmpty { "FILE" })
            InfoChip(fmtSize(f.size))
        }
        Spacer(Modifier.height(10.dp))
        Text(fmtDate(f.modified), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FilesTab(s: AppState) {
    var query by rememberSaveable { mutableStateOf("") }
    val all = s.visibleFiles()
    val filtered = if (query.isBlank()) all else all.filter {
        it.title.contains(query, ignoreCase = true) || it.folder.contains(query, ignoreCase = true)
    }
    val list = s.sortFiles(filtered)
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (s.gridView) 2 else 1),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(if (s.gridView) 12.dp else 10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.statusBarsPadding().padding(top = 14.dp)) {
                Text("All files", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    placeholder = { Text("Search files and folders") },
                    leadingIcon = { Icon(PhosphorIcons.Regular.MagnifyingGlass, null) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                ListControls(s, "${list.size} file${if (list.size == 1) "" else "s"}")
            }
        }
        if (list.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    PhosphorIcons.Regular.Files,
                    if (query.isBlank()) "Nothing saved yet" else "No matches",
                    if (query.isBlank()) "Files you add will show up here." else "Try a different name.",
                )
            }
        } else if (s.gridView) {
            items(list) { f -> FileCard(s, f, list) }
        } else {
            items(list, span = { GridItemSpan(maxLineSpan) }) { f -> FileRow(s, f, true, list) }
        }
    }
}
