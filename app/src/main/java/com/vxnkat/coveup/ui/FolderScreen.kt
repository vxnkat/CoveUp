package com.vxnkat.coveup.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.DotsThree
import com.adamglin.phosphoricons.regular.FolderSimple
import com.adamglin.phosphoricons.regular.Plus
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.MenuTarget
import com.vxnkat.coveup.data.FileInfo

@Composable
fun FolderScreen(s: AppState, name: String) {
    val files = s.allFiles.filter { it.folder == name }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(name, onBack = { s.pop() }) {
                IconButton(onClick = { s.menu = MenuTarget.FolderMenu(name) }) {
                    Icon(PhosphorIcons.Regular.DotsThree, "Folder options")
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 110.dp),
            ) {
                if (files.isEmpty()) {
                    item {
                        EmptyState(
                            PhosphorIcons.Regular.FolderSimple,
                            "This folder is empty",
                            "Tap + to add images, PDFs or documents,\nor take a photo.",
                        )
                    }
                } else {
                    items(files) { f: FileInfo ->
                        FileRow(
                            s, f, showFolder = false,
                            onClick = { s.open(f.folder, f.name) },
                            onLong = { s.menu = MenuTarget.FileMenu(f.folder, f.name) },
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = {
                s.addSheetFolder = name
                s.addSheetOpen = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        ) { Icon(PhosphorIcons.Regular.Plus, "Add") }
    }
}
