package com.vxnkat.coveup.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Check
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.data.ImageFormat

@Composable
private fun PickerShell(title: String, subtitle: String?, closeLabel: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) { content() }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(closeLabel, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun OptionRow(selected: Boolean, title: String, sub: String?, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (sub != null) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (selected) {
            Icon(PhosphorIcons.Regular.Check, "Selected", Modifier.size(22.dp))
        }
    }
}

private val themeNames = listOf("System", "Light", "Dark", "Crimson", "Nebula", "Gradient", "RGB")
private val themeSubs = listOf(
    "Follows your phone",
    "Bright and clean",
    "Easy on the eyes",
    "Deep dark with a red glow",
    "Midnight purple",
    "Blue, purple and pink blend",
    "Colours drift slowly, all the time",
)

fun themeName(mode: Int): String = themeNames[mode.coerceIn(0, 6)]

private fun formatSub(f: ImageFormat): String = when (f) {
    ImageFormat.ASK -> "Choose every time you add an image"
    ImageFormat.SAME -> "Keep it exactly as it is"
    ImageFormat.PDF -> "Convert it to a PDF document"
    ImageFormat.JPEG -> "Convert it to a .jpeg picture"
    ImageFormat.JPG -> "Convert it to a .jpg picture"
    ImageFormat.PNG -> "Convert it to a lossless .png"
    ImageFormat.DOCX -> "Put the picture inside a Word file"
}

@Composable
fun ThemePickerDialog(s: AppState) {
    PickerShell("Theme", "Pick how Cove Up looks", "Close", { s.themeDialog = false }) {
        for (i in 0 until 7) {
            OptionRow(
                selected = s.themeMode == i,
                title = themeNames[i],
                sub = themeSubs[i],
                onClick = {
                    s.setTheme(i)
                    s.themeDialog = false
                },
            ) { ThemeIcon(i) }
        }
    }
}

@Composable
fun FormatPickerDialog(s: AppState) {
    PickerShell("Saving images", "What should happen when you add an image?", "Close", { s.formatDialog = false }) {
        for (f in ImageFormat.entries) {
            OptionRow(
                selected = s.imageFormat == f,
                title = f.label,
                sub = formatSub(f),
                onClick = {
                    s.chooseDefaultFormat(f)
                    s.formatDialog = false
                },
            ) { FormatBadge(f) }
        }
    }
}

/** Shown when you add an image and "Saving images" is set to "Ask me". */
@Composable
fun ImportFormatDialog(s: AppState) {
    PickerShell("Save image as", "Choose a format for this image", "Cancel", { s.cancelImport() }) {
        for (f in ImageFormat.entries) {
            if (f == ImageFormat.ASK) continue
            OptionRow(
                selected = false,
                title = f.label,
                sub = formatSub(f),
                onClick = { s.chooseFormat(f) },
            ) { FormatBadge(f) }
        }
    }
}

/** "Do you want to open it?"  Yes (filled) / Cancel (outlined). */
@Composable
fun LinkConfirmDialog(s: AppState) {
    val r = s.linkRequest ?: return
    Dialog(onDismissRequest = { s.linkRequest = null }) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(24.dp)) {
                Text(r.title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(r.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { s.linkRequest = null },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            s.linkRequest = null
                            s.openUrl(r.url)
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) { Text("Yes") }
                }
            }
        }
    }
}


private val autoLockOptions = listOf(
    0 to "Immediately",
    30 to "After 30 seconds",
    60 to "After 1 minute",
    300 to "After 5 minutes",
)

fun autoLockLabel(sec: Int): String = autoLockOptions.firstOrNull { it.first == sec }?.second ?: "After $sec s"

@Composable
fun AutoLockDialog(s: AppState) {
    PickerShell("Auto-lock", "How long Cove Up can stay in the background before it locks", "Close", { s.autoLockDialog = false }) {
        for ((sec, label) in autoLockOptions) {
            OptionRow(
                selected = s.autoLockSec == sec,
                title = label,
                sub = null,
                onClick = {
                    s.chooseAutoLock(sec)
                    s.autoLockDialog = false
                },
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) { ClockIcon() }
            }
        }
    }
}


/** More than one file picked: upload them one by one, or make a single file? */
@Composable
fun ImportChoiceDialog(s: AppState) {
    val total = s.incomingCount()
    val canMerge = s.mergeableCount() >= 2
    Dialog(onDismissRequest = { s.cancelImport() }) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(22.dp)) {
                Text("Add $total files", style = MaterialTheme.typography.titleLarge)
                Text(
                    "How do you want to save them?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (s.allIncomingImages()) {
                        "Tip: photos of one document work best as a single multi-page PDF."
                    } else {
                        "Tip: pictures, PDFs, Word and text files can all be combined into one PDF."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { s.importSeparately() },
                    modifier = Modifier.fillMaxWidth().height(62.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Upload to folder")
                        Text("Keep them as separate files", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { s.askMergeConfirm() },
                    enabled = canMerge,
                    modifier = Modifier.fillMaxWidth().height(62.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, if (canMerge) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Make in one file")
                        Text(
                            if (canMerge) "Combine them into a single file" else "Needs 2 or more pictures, PDFs, Word or text files",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { s.cancelImport() }, modifier = Modifier.align(Alignment.End)) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun MergeConfirmDialog(s: AppState) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { s.backToChoice() },
        title = { Text("Make one file") },
        text = { Text("Are you sure you want to upload the files as a single file?") },
        confirmButton = {
            TextButton(onClick = { s.confirmMerge() }) { Text("Yes", color = MaterialTheme.colorScheme.onSurface) }
        },
        dismissButton = {
            TextButton(onClick = { s.backToChoice() }) { Text("No", color = MaterialTheme.colorScheme.onSurface) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

/** Only shown when every picked file is a picture. */
@Composable
fun MergeFormatDialog(s: AppState) {
    PickerShell("Combine as", "Pick the format for the single file", "Cancel", { s.cancelImport() }) {
        OptionRow(
            selected = false,
            title = "PDF",
            sub = "Suggested: one multi-page PDF",
            onClick = { s.chooseMergeFormat(ImageFormat.PDF) },
        ) { FormatBadge(ImageFormat.PDF) }
        OptionRow(
            selected = false,
            title = "DOCX",
            sub = "One Word file, a picture on every page",
            onClick = { s.chooseMergeFormat(ImageFormat.DOCX) },
        ) { FormatBadge(ImageFormat.DOCX) }
    }
}

@Composable
fun SortDialog(s: AppState) {
    PickerShell("Sort by", "Tap the same choice again to flip the order", "Close", { s.sortDialog = false }) {
        val names = listOf("Name", "Date", "Size")
        for (k in 0..2) {
            OptionRow(
                selected = s.sortKey == k,
                title = names[k],
                sub = if (s.sortKey == k) sortLabel(k, s.sortDesc) else null,
                onClick = { s.chooseSort(k) },
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) { SortIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface) }
            }
        }
    }
}

@Composable
fun ScanFormatDialog(s: AppState) {
    PickerShell("Save scan as", "How should the pages be kept?", "Cancel", { s.scanSaveStep = 0 }) {
        OptionRow(
            selected = false,
            title = "PDF",
            sub = "Suggested: one PDF with all pages",
            onClick = { s.chooseScanFormat(true) },
        ) { FormatBadge(ImageFormat.PDF) }
        OptionRow(
            selected = false,
            title = "Pictures",
            sub = "One JPG for every page",
            onClick = { s.chooseScanFormat(false) },
        ) { FormatBadge(ImageFormat.JPG) }
    }
}

/** Put the files in the order the pages should have. */
@Composable
fun MergeOrderDialog(s: AppState) {
    val version = s.incomingVersion
    val names = remember(version) { s.incomingNames() }
    Dialog(onDismissRequest = { s.cancelImport() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Order of the pages", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Use the arrows. The first file becomes the first page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    names.forEachIndexed { i, n ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(26.dp))
                            Text(n, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(enabled = i > 0, onClick = { s.moveIncoming(i, -1) }) {
                                Icon(PhosphorIcons.Regular.CaretRight, "Move up", Modifier.size(20.dp).rotate(-90f))
                            }
                            IconButton(enabled = i < names.lastIndex, onClick = { s.moveIncoming(i, 1) }) {
                                Icon(PhosphorIcons.Regular.CaretRight, "Move down", Modifier.size(20.dp).rotate(90f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { s.cancelImport() }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurface) }
                    Button(
                        onClick = { s.mergeOrderDone() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) { Text("Next") }
                }
            }
        }
    }
}

/** "Lock folder": every folder gets its own PIN, pattern or password. */
@Composable
fun FolderLockTypeDialog(s: AppState, folder: String) {
    PickerShell("Lock \"$folder\" with", "This lock belongs to this folder only. It is not your app lock.", "Cancel", { s.folderLockChoice = null }) {
        OptionRow(selected = false, title = "PIN", sub = "4 to 10 digits", onClick = { s.startFolderLock(folder, "pin") }) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) { PinIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface) }
        }
        OptionRow(selected = false, title = "Pattern", sub = "Connect at least 4 dots", onClick = { s.startFolderLock(folder, "pattern") }) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) { PatternIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface) }
        }
        OptionRow(selected = false, title = "Password", sub = "Letters and numbers, at least 4", onClick = { s.startFolderLock(folder, "password") }) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) { Text("Aa", style = MaterialTheme.typography.titleMedium) }
        }
    }
}
