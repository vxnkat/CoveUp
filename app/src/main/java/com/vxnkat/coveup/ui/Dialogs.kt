package com.vxnkat.coveup.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.FileImage
import com.adamglin.phosphoricons.regular.FilePdf
import com.adamglin.phosphoricons.regular.FolderSimple
import com.adamglin.phosphoricons.regular.FolderSimplePlus
import com.adamglin.phosphoricons.regular.PencilSimple
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.ShareFat
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.Files
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.data.fmtSize
import com.vxnkat.coveup.ImportStep
import com.vxnkat.coveup.MenuTarget

class SheetAction(
    val icon: ImageVector?,
    val label: String,
    val sub: String? = null,
    val danger: Boolean = false,
    val custom: (@Composable (androidx.compose.ui.graphics.Color) -> Unit)? = null,
    val run: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSheet(title: String, subtitle: String?, actions: List<SheetAction>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            actions.forEach { a ->
                val tint = if (a.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            a.run()
                        }
                        .padding(horizontal = 4.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val custom = a.custom
                    val vector = a.icon
                    if (custom != null) {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { custom(tint) }
                    } else if (vector != null) {
                        Icon(vector, null, Modifier.size(24.dp), tint = tint)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(a.label, style = MaterialTheme.typography.bodyLarge, color = tint)
                        if (a.sub != null) {
                            Text(a.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** Everything that pops up over the screens: menus, confirmations, name boxes, import steps. */
@Composable
fun Overlays(s: AppState) {
    // ---- long-press menus ----
    when (val m = s.menu) {
        is MenuTarget.FolderMenu -> {
            val name = m.name
            val isLocked = name in s.lockedFolders
            val actions = buildList {
                add(SheetAction(PhosphorIcons.Regular.FolderSimple, "Open") { s.openFolder(name) })
                add(SheetAction(PhosphorIcons.Regular.PencilSimple, "Rename") { s.askRenameFolder(name) })
                if (isLocked) {
                    add(SheetAction(null, "Change lock", "A new PIN, pattern or password for this folder", custom = { LockIcon(Modifier.size(24.dp), it) }) { s.askChangeFolderLock(name) })
                    add(SheetAction(null, "Remove lock", "Asks for this folder's lock first", custom = { LockIcon(Modifier.size(24.dp), it) }) { s.askRemoveFolderLock(name) })
                } else {
                    add(SheetAction(null, "Lock folder", "Its own PIN, pattern or password", custom = { LockIcon(Modifier.size(24.dp), it) }) { s.lockFolder(name) })
                }
                add(SheetAction(PhosphorIcons.Regular.ShareFat, "Share", "Send the folder as a ZIP") { s.askShareFolder(name) })
                add(SheetAction(PhosphorIcons.Regular.Archive, "Backup as ZIP", "Choose where to save it") { s.backupFolder(name) })
                add(SheetAction(PhosphorIcons.Regular.Trash, "Delete", "Goes to the trash for 30 days", danger = true) { s.askDeleteFolder(name) })
            }
            ActionSheet(
                title = name,
                subtitle = if (isLocked) "Folder · locked" else "Folder",
                actions = actions,
                onDismiss = { s.menu = null },
            )
        }
        is MenuTarget.FileMenu -> {
            val info = s.infoOf(m.folder, m.file)
            if (info != null) {
                val fav = s.isFavourite(info)
                val actions = buildList {
                    add(SheetAction(PhosphorIcons.Regular.Files, "Open") { s.open(info.folder, info.name) })
                    add(
                        SheetAction(null, "Select", "Pick several files", custom = { CheckCircleIcon(Modifier.size(24.dp), it) }) {
                            s.startSelect(info, s.allFiles.filter { it.folder == info.folder })
                        },
                    )
                    add(
                        SheetAction(null, if (fav) "Remove from favourites" else "Add to favourites", custom = { StarIcon(Modifier.size(24.dp), fav, it) }) {
                            s.toggleFavourite(info)
                        },
                    )
                    add(SheetAction(PhosphorIcons.Regular.PencilSimple, "Rename") { s.askRenameFile(info) })
                    add(SheetAction(PhosphorIcons.Regular.FolderSimplePlus, "Move to folder") { s.movingFile = info })
                    if (info.locked) {
                        add(SheetAction(null, "Change password", custom = { LockIcon(Modifier.size(24.dp), it) }) { s.askChangeFilePassword(info) })
                        add(SheetAction(null, "Remove lock", "Back to a normal file", custom = { LockIcon(Modifier.size(24.dp), it) }) { s.askRemoveFileLock(info) })
                    } else {
                        add(SheetAction(null, "Lock with a password", "Encrypts this file", custom = { LockIcon(Modifier.size(24.dp), it) }) { s.askLockFile(info) })
                    }
                    add(SheetAction(PhosphorIcons.Regular.ShareFat, "Share") { s.askShareFile(info) })
                    add(SheetAction(PhosphorIcons.Regular.DownloadSimple, "Save to device", "Choose where to save a copy") { s.saveFileToDevice(info) })
                    add(SheetAction(PhosphorIcons.Regular.Trash, "Delete", "Goes to the trash for 30 days", danger = true) { s.askDeleteFile(info) })
                }
                ActionSheet(
                    title = info.title,
                    subtitle = if (info.locked) info.folder + " · locked" else info.folder,
                    actions = actions,
                    onDismiss = { s.menu = null },
                )
            }
        }
        null -> {}
    }

    // ---- add sheet ----
    if (s.addSheetOpen) {
        val folder = s.addSheetFolder
        val actions = buildList {
            add(SheetAction(PhosphorIcons.Regular.Files, "Import files", "Images, GIFs, videos, PDF, Word and more") { s.pickFiles(folder) })
            add(SheetAction(PhosphorIcons.Regular.Camera, "Take a photo", "Save straight into Cove Up") { s.takePhoto(folder) })
            add(
                SheetAction(null, "Scan a document", "Crop, brighten, save as PDF", custom = { ScanIcon(Modifier.size(24.dp), it) }) {
                    s.startScan()
                },
            )
            if (folder == null) add(SheetAction(PhosphorIcons.Regular.FolderSimplePlus, "New folder") { s.askNewFolder() })
        }
        ActionSheet(
            title = "Add to Cove Up",
            subtitle = if (folder != null) "Into \"$folder\"" else null,
            actions = actions,
            onDismiss = { s.addSheetOpen = false },
        )
    }

    // ---- confirm ----
    s.confirm?.let { c ->
        AlertDialog(
            onDismissRequest = { s.confirm = null },
            title = { Text(c.title) },
            text = { Text(c.text) },
            confirmButton = {
                TextButton(onClick = {
                    s.confirm = null
                    c.action()
                }) {
                    Text(c.okLabel, color = if (c.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                }
            },
            dismissButton = { TextButton(onClick = { s.confirm = null }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurface) } },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    // ---- name box ----
    s.nameRequest?.let { r ->
        var text by remember(r) { mutableStateOf(r.initial) }
        val error = if (text.isEmpty()) null else r.validate(text)
        AlertDialog(
            onDismissRequest = { s.nameRequest = null },
            title = { Text(r.title) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = error != null,
                    supportingText = { if (error != null) Text(error) },
                    placeholder = { Text("Name") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank() && r.validate(text) == null,
                    onClick = {
                        s.nameRequest = null
                        r.onSave(text)
                    },
                ) { Text(r.okLabel) }
            },
            dismissButton = { TextButton(onClick = { s.nameRequest = null }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurface) } },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    // ---- import: which folder? ----
    if (s.importStep == ImportStep.Folder) {
        FolderPicker(
            s = s,
            title = "Save to which folder?",
            onPick = { s.chooseImportFolder(it) },
            onNew = { s.askNewFolder { name -> s.chooseImportFolder(name) } },
            onDismiss = { s.cancelImport() },
        )
    }

    // ---- move a file ----
    s.movingFile?.let { f ->
        FolderPicker(
            s = s,
            title = "Move to which folder?",
            exclude = f.folder,
            onPick = { s.moveFileTo(it) },
            onNew = { s.askNewFolder { name -> s.moveFileTo(name) } },
            onDismiss = { s.movingFile = null },
        )
    }

    // ---- move many files ----
    s.movingBulk?.let { list ->
        FolderPicker(
            s = s,
            title = "Move ${list.size} files to?",
            onPick = { s.moveFileTo(it) },
            onNew = { s.askNewFolder { name -> s.moveFileTo(name) } },
            onDismiss = { s.movingBulk = null },
        )
    }

    // ---- scan: where to save it, and as what ----
    if (s.scanSaveStep == 1) {
        FolderPicker(
            s = s,
            title = "Save the scan in?",
            onPick = { s.chooseScanFolder(it) },
            onNew = { s.askNewFolder { name -> s.chooseScanFolder(name) } },
            onDismiss = { s.scanSaveStep = 0 },
        )
    }
    if (s.scanSaveStep == 2) ScanFormatDialog(s)

    // ---- sorting ----
    if (s.sortDialog) SortDialog(s)

    // ---- lock a folder: choose the type ----
    s.folderLockChoice?.let { f -> FolderLockTypeDialog(s, f) }

    // ---- password questions ----
    PasswordDialog(s)

    // ---- import: upload separately or make one file? ----
    if (s.importStep == ImportStep.Choice) ImportChoiceDialog(s)
    if (s.importStep == ImportStep.MergeConfirm) MergeConfirmDialog(s)
    if (s.importStep == ImportStep.MergeOrder) MergeOrderDialog(s)
    if (s.importStep == ImportStep.MergeFormat) MergeFormatDialog(s)

    // ---- import: which format? ----
    if (s.importStep == ImportStep.Format) ImportFormatDialog(s)

    // ---- a backup: restore / rename / download / delete ----
    s.backupMenu?.let { b ->
        ActionSheet(
            title = b.name,
            subtitle = "${fmtDate(b.modified)} · ${fmtTime(b.modified)} · ${fmtSize(b.size)} · ${b.fileCount} file${if (b.fileCount == 1) "" else "s"}",
            actions = listOf(
                SheetAction(PhosphorIcons.Regular.Archive, "Restore this backup", "Adds the files back, nothing is overwritten") { s.askRestoreBackup(b) },
                SheetAction(PhosphorIcons.Regular.PencilSimple, "Rename") { s.askRenameBackup(b) },
                SheetAction(PhosphorIcons.Regular.DownloadSimple, "Download", "Save a copy anywhere on your phone") { s.downloadBackup(b) },
                SheetAction(PhosphorIcons.Regular.Trash, "Delete", danger = true) { s.askDeleteBackup(b) },
            ),
            onDismiss = { s.backupMenu = null },
        )
    }

    // ---- PIN / pattern: change or remove ----
    when (s.securityMenu) {
        "pin" -> ActionSheet(
            title = "PIN lock",
            subtitle = "On",
            actions = listOf(
                SheetAction(PhosphorIcons.Regular.PencilSimple, "Change PIN") { s.push(com.vxnkat.coveup.Route.SetupPin) },
                SheetAction(PhosphorIcons.Regular.Trash, "Remove PIN", danger = true) { s.askRemovePin() },
            ),
            onDismiss = { s.securityMenu = null },
        )
        "pattern" -> ActionSheet(
            title = "Pattern lock",
            subtitle = "On",
            actions = listOf(
                SheetAction(PhosphorIcons.Regular.PencilSimple, "Change pattern") { s.push(com.vxnkat.coveup.Route.SetupPattern) },
                SheetAction(PhosphorIcons.Regular.Trash, "Remove pattern", danger = true) { s.askRemovePattern() },
            ),
            onDismiss = { s.securityMenu = null },
        )
        else -> {}
    }

    // ---- settings pop-ups ----
    if (s.autoLockDialog) AutoLockDialog(s)
    if (s.themeDialog) ThemePickerDialog(s)
    if (s.formatDialog) FormatPickerDialog(s)
    LinkConfirmDialog(s)

    // ---- working... ----
    if (s.busy) {
        Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Box(Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun ChoiceCard(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.background)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FolderPicker(
    s: AppState,
    title: String,
    exclude: String? = null,
    onPick: (String) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val list = s.folders.filter { it.name != exclude }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(22.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                ChoiceCard(PhosphorIcons.Regular.Plus, "New folder", "Create one now", onNew)
                if (list.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(Modifier.height((list.size.coerceAtMost(4) * 70).dp)) {
                        items(list) { f ->
                            Box(Modifier.padding(bottom = 10.dp)) {
                                ChoiceCard(PhosphorIcons.Regular.FolderSimple, f.name, "${f.count} item${if (f.count == 1) "" else "s"}") { onPick(f.name) }
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
