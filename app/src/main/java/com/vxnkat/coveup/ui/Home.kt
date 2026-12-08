package com.vxnkat.coveup.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.FolderSimple
import com.adamglin.phosphoricons.regular.FolderSimplePlus
import com.adamglin.phosphoricons.regular.Files
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.MenuTarget

@Composable
fun HomeTab(s: AppState) {
    val favs = s.favouriteFiles()
    val folders = s.sortFolders(s.folders)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Cove Up", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Your private, offline vault",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { s.takePhoto(null) }) { Icon(PhosphorIcons.Regular.Camera, "Take photo") }
                IconButton(onClick = { s.askNewFolder() }) { Icon(PhosphorIcons.Regular.FolderSimplePlus, "New folder") }
            }
        }
        if (favs.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Favourites") }
            items(favs, span = { GridItemSpan(maxLineSpan) }) { f -> FileRow(s, f, true, favs) }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(10.dp))
                ListControls(s, "Folders (${folders.size})", showGrid = false)
            }
        }
        if (folders.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    PhosphorIcons.Regular.FolderSimple,
                    "No folders yet",
                    "Tap + to import files or take a photo.\nYou can also create your own folders, like albums.",
                )
            }
        } else {
            items(folders) { f ->
                FolderCard(
                    f,
                    Modifier,
                    onClick = { s.openFolder(f.name) },
                    onLong = { s.menu = MenuTarget.FolderMenu(f.name) },
                    locked = f.name in s.lockedFolders,
                )
            }
        }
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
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
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Search files and folders") },
                    leadingIcon = { Icon(PhosphorIcons.Regular.MagnifyingGlass, null) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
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
