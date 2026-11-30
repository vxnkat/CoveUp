package com.vxnakt.coveup.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import com.vxnakt.coveup.AppState
import com.vxnakt.coveup.MenuTarget
import com.vxnakt.coveup.Route

@Composable
fun HomeTab(s: AppState) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
    ) {
        item {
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
        item { SectionLabel("Folders") }
        if (s.folders.isEmpty()) {
            item {
                EmptyState(
                    PhosphorIcons.Regular.FolderSimple,
                    "No folders yet",
                    "Tap + to import files or take a photo.\nYou can also create your own folders, like albums.",
                )
            }
        } else {
            items(s.folders.chunked(2)) { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { f ->
                        FolderCard(
                            f,
                            Modifier.weight(1f),
                            onClick = { s.push(Route.Folder(f.name)) },
                            onLong = { s.menu = MenuTarget.FolderMenu(f.name) },
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (s.allFiles.isNotEmpty()) {
            item { SectionLabel("Recent") }
            items(s.allFiles.take(8)) { f ->
                FileRow(
                    s, f, showFolder = true,
                    onClick = { s.open(f.folder, f.name) },
                    onLong = { s.menu = MenuTarget.FileMenu(f.folder, f.name) },
                )
            }
        }
    }
}

@Composable
fun FilesTab(s: AppState) {
    var query by rememberSaveable { mutableStateOf("") }
    val list = if (query.isBlank()) s.allFiles else s.allFiles.filter {
        it.name.contains(query, ignoreCase = true) || it.folder.contains(query, ignoreCase = true)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
    ) {
        item {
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
                Spacer(Modifier.height(18.dp))
            }
        }
        if (list.isEmpty()) {
            item {
                EmptyState(
                    PhosphorIcons.Regular.Files,
                    if (query.isBlank()) "Nothing saved yet" else "No matches",
                    if (query.isBlank()) "Files you add will show up here." else "Try a different name.",
                )
            }
        } else {
            items(list) { f ->
                FileRow(
                    s, f, showFolder = true,
                    onClick = { s.open(f.folder, f.name) },
                    onLong = { s.menu = MenuTarget.FileMenu(f.folder, f.name) },
                )
            }
        }
    }
}
