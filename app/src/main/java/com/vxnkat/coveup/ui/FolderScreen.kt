package com.vxnkat.coveup.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.DotsThree
import com.adamglin.phosphoricons.regular.FolderSimple
import com.adamglin.phosphoricons.regular.Plus
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.MenuTarget

@Composable
fun FolderScreen(s: AppState, name: String) {
    val files = s.sortFiles(s.allFiles.filter { it.folder == name })
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(name, onBack = { s.pop() }) {
                if (name in s.lockedFolders) {
                    LockIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { s.menu = MenuTarget.FolderMenu(name) }) {
                    Icon(PhosphorIcons.Regular.DotsThree, "Folder options")
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (s.gridView) 2 else 1),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(if (s.gridView) 12.dp else 10.dp),
            ) {
                if (files.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ListControls(s, "${files.size} file${if (files.size == 1) "" else "s"}")
                    }
                }
                if (files.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            PhosphorIcons.Regular.FolderSimple,
                            "This folder is empty",
                            "Tap + to add images, PDFs or documents,\nor take a photo.",
                        )
                    }
                } else if (s.gridView) {
                    items(files) { f -> FileCard(s, f, files) }
                } else {
                    items(files, span = { GridItemSpan(maxLineSpan) }) { f -> FileRow(s, f, false, files) }
                }
            }
        }
        if (!s.selecting) {
            FloatingActionButton(
                onClick = {
                    s.addSheetFolder = name
                    s.addSheetOpen = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = androidx.compose.foundation.shape.CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(20.dp),
            ) { Icon(PhosphorIcons.Regular.Plus, "Add") }
        }
    }
}
