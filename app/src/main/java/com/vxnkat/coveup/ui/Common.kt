package com.vxnkat.coveup.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.DotsThree
import com.adamglin.phosphoricons.regular.FileDoc
import com.adamglin.phosphoricons.regular.FileImage
import com.adamglin.phosphoricons.regular.FilePdf
import com.adamglin.phosphoricons.regular.FileText
import com.adamglin.phosphoricons.regular.Files
import com.adamglin.phosphoricons.regular.FolderSimple
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.MenuTarget
import com.vxnkat.coveup.data.FileInfo
import com.vxnkat.coveup.data.FolderInfo
import com.vxnkat.coveup.data.Kind
import com.vxnkat.coveup.data.fmtSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val tints = listOf(
    Color(0xFFE6EEFB), Color(0xFFFBE9E7), Color(0xFFE5F3EA), Color(0xFFFFF1D6), Color(0xFFEFE6FB),
)

fun folderTint(name: String, dark: Boolean): Color {
    val c = tints[(name.hashCode() and 0x7fffffff) % tints.size]
    return if (dark) c.copy(alpha = 0.16f) else c
}

fun fmtDate(ms: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))

fun fmtTime(ms: Long): String = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(Date(ms))

@Composable
fun isDarkBg(): Boolean = MaterialTheme.colorScheme.background.red < 0.5f

fun kindIcon(k: Kind): ImageVector = when (k) {
    Kind.IMAGE, Kind.GIF -> PhosphorIcons.Regular.FileImage
    Kind.VIDEO -> PhosphorIcons.Regular.Files
    Kind.PDF -> PhosphorIcons.Regular.FilePdf
    Kind.DOC -> PhosphorIcons.Regular.FileDoc
    Kind.TEXT -> PhosphorIcons.Regular.FileText
    Kind.OTHER -> PhosphorIcons.Regular.Files
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(60.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Spacer(Modifier.width(8.dp))
            CircleButton(onClick = onBack) { Icon(PhosphorIcons.Regular.ArrowLeft, "Back", Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 10.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderCard(f: FolderInfo, modifier: Modifier, onClick: () -> Unit, onLong: () -> Unit, locked: Boolean = false) {
    val haptic = LocalHapticFeedback.current
    val dark = isDarkBg()
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLong()
                },
            )
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(folderTint(f.name, dark)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(PhosphorIcons.Regular.FolderSimple, null, Modifier.size(24.dp), tint = if (dark) Color.White else Color(0xFF0D0D0D))
            }
            Spacer(Modifier.weight(1f))
            if (locked) LockIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(14.dp))
        Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            if (locked) "Locked" else "${f.count} item${if (f.count == 1) "" else "s"} · ${fmtSize(f.bytes)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** A folder as a wide card: icon, name, chips with the number of items and the size, and a menu button. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(f: FolderInfo, locked: Boolean, onClick: () -> Unit, onLong: () -> Unit, onMenu: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .fillMaxWidth()
            .card(20.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLong()
                },
            )
            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) { Icon(PhosphorIcons.Regular.FolderSimple, null, Modifier.size(24.dp), tint = accent) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (locked) "Locked folder" else "Folder",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onMenu) {
                Icon(PhosphorIcons.Regular.DotsThree, "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (locked) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) { LockIcon(Modifier.size(14.dp), MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                InfoChip("${f.count} item${if (f.count == 1) "" else "s"}")
                InfoChip(fmtSize(f.bytes))
            }
        }
    }
}

/** A round tick box used while selecting files. */
@Composable
fun SelectMark(on: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (on) accent else Color.Transparent)
            .border(2.dp, if (on) accent else MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (on) Icon(PhosphorIcons.Regular.Check, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onPrimary)
    }
}

private val starColor = Color(0xFFF5B301)

/** One file as a row. Tap opens, long-press starts selecting, the dots open the menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRow(s: AppState, f: FileInfo, showFolder: Boolean, pool: List<FileInfo>) {
    val haptic = LocalHapticFeedback.current
    val dark = isDarkBg()
    val picked = s.selecting && s.keyOf(f) in s.selectedKeys
    Row(
        Modifier
            .fillMaxWidth()
            .card(18.dp)
            .then(if (picked) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)) else Modifier)
            .combinedClickable(
                onClick = { if (s.selecting) s.toggleSelect(f) else s.open(f.folder, f.name) },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (s.selecting) s.toggleSelect(f) else s.startSelect(f, pool)
                },
            )
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumb(s, f, dark, Modifier.size(52.dp), 26.dp, 200)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    f.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (s.isFavourite(f)) {
                    Spacer(Modifier.width(6.dp))
                    StarIcon(Modifier.size(14.dp), true, starColor)
                }
            }
            val sub = buildString {
                if (showFolder) append(f.folder).append(" · ")
                append(f.title.substringAfterLast('.', "").uppercase().ifEmpty { "FILE" })
                if (f.locked) append(" · Locked")
                append(" · ").append(fmtSize(f.size))
                append(" · ").append(fmtDate(f.modified))
            }
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (s.selecting) {
            SelectMark(picked)
            Spacer(Modifier.width(12.dp))
        } else {
            IconButton(onClick = { s.menu = MenuTarget.FileMenu(f.folder, f.name) }) {
                Icon(PhosphorIcons.Regular.DotsThree, "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One file as a card with a big picture (grid view). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileCard(s: AppState, f: FileInfo, pool: List<FileInfo>, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val dark = isDarkBg()
    val picked = s.selecting && s.keyOf(f) in s.selectedKeys
    Column(
        modifier
            .card(18.dp)
            .then(if (picked) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)) else Modifier)
            .combinedClickable(
                onClick = { if (s.selecting) s.toggleSelect(f) else s.open(f.folder, f.name) },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (s.selecting) s.toggleSelect(f) else s.startSelect(f, pool)
                },
            ),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.1f)) {
            Thumb(s, f, dark, Modifier.fillMaxSize().padding(8.dp), 40.dp, 400)
            Box(Modifier.align(Alignment.TopEnd).padding(14.dp)) {
                if (s.selecting) SelectMark(picked) else if (s.isFavourite(f)) StarIcon(Modifier.size(18.dp), true, starColor)
            }
        }
        Row(Modifier.padding(start = 12.dp, end = 2.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(f.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    (if (f.locked) "Locked · " else "") + fmtSize(f.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (!s.selecting) {
                IconButton(onClick = { s.menu = MenuTarget.FileMenu(f.folder, f.name) }) {
                    Icon(PhosphorIcons.Regular.DotsThree, "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Thumb(s: AppState, f: FileInfo, dark: Boolean, modifier: Modifier, iconSize: Dp, px: Int) {
    val shape = RoundedCornerShape(14.dp)
    val ink = if (dark) Color.White else Color(0xFF0D0D0D)
    if (f.locked) {
        Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            LockIcon(Modifier.size(iconSize), ink)
        }
    } else if (f.kind == Kind.IMAGE || f.kind == Kind.GIF || f.kind == Kind.VIDEO) {
        val key = f.file.absolutePath + f.modified + px
        val bmp by produceState<android.graphics.Bitmap?>(s.thumbs.get(key), key) {
            if (value == null) {
                val b = withContext(Dispatchers.IO) {
                    if (f.kind == Kind.VIDEO) s.vault.videoFrame(f.file, px) else s.vault.decode(android.net.Uri.fromFile(f.file), px)
                }
                if (b != null) s.thumbs.put(key, b)
                value = b
            }
        }
        Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            val b = bmp
            if (b != null) {
                Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Icon(kindIcon(f.kind), null, Modifier.size(iconSize))
            }
            if (f.kind == Kind.VIDEO) {
                Box(
                    Modifier.size(iconSize).clip(CircleShape).background(Color(0x88000000)),
                    contentAlignment = Alignment.Center,
                ) { PlayIcon(Modifier.size(iconSize * 0.6f), Color.White) }
            }
        }
    } else {
        Box(modifier.clip(shape).background(folderTint(f.kind.name, dark)), contentAlignment = Alignment.Center) {
            Icon(kindIcon(f.kind), null, Modifier.size(iconSize), tint = ink)
        }
    }
}

fun sortLabel(key: Int, desc: Boolean): String = when (key) {
    0 -> if (desc) "Name Z-A" else "Name A-Z"
    2 -> if (desc) "Size, largest" else "Size, smallest"
    else -> if (desc) "Date, newest" else "Date, oldest"
}

/** A small row above a list: how many, the sort button and the list / grid switch. */
@Composable
fun ListControls(s: AppState, label: String, showGrid: Boolean = true) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        Row(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable { s.sortDialog = true }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SortIcon(Modifier.size(18.dp), MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(6.dp))
            Text(sortLabel(s.sortKey, s.sortDesc), style = MaterialTheme.typography.labelMedium)
        }
        if (showGrid) {
            IconButton(onClick = { s.toggleGrid() }) {
                if (s.gridView) ListIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface) else GridIcon(Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/** A white rounded card that holds [SettingRow]s, like the profile screen in the mock-up. */
@Composable
fun Panel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .card(22.dp),
    ) { content() }
}

@Composable
fun SettingRow(icon: ImageVector, title: String, value: String? = null, divider: Boolean = true, onClick: () -> Unit) {
    SettingRowC({ Icon(icon, null, Modifier.size(22.dp)) }, title, value, divider, onClick)
}

@Composable
fun SettingRowC(icon: @Composable () -> Unit, title: String, value: String? = null, divider: Boolean = true, onClick: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Spacer(Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            if (value != null) {
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
            }
            Icon(PhosphorIcons.Regular.CaretRight, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 52.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun SwitchRow(
    icon: @Composable () -> Unit,
    title: String,
    sub: String?,
    checked: Boolean,
    enabled: Boolean = true,
    divider: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { onChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (sub != null) {
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 52.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, sub: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.outline)
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
