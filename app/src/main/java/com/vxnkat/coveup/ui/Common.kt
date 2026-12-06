package com.vxnkat.coveup.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.FileDoc
import com.adamglin.phosphoricons.regular.FileImage
import com.adamglin.phosphoricons.regular.FilePdf
import com.adamglin.phosphoricons.regular.FileText
import com.adamglin.phosphoricons.regular.Files
import com.adamglin.phosphoricons.regular.FolderSimple
import com.vxnkat.coveup.AppState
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
    Kind.IMAGE -> PhosphorIcons.Regular.FileImage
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
            IconButton(onClick = onBack) { Icon(PhosphorIcons.Regular.ArrowLeft, "Back") }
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
fun FolderCard(f: FolderInfo, modifier: Modifier, onClick: () -> Unit, onLong: () -> Unit) {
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
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(folderTint(f.name, dark)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(PhosphorIcons.Regular.FolderSimple, null, Modifier.size(24.dp), tint = if (dark) Color.White else Color(0xFF0D0D0D))
        }
        Spacer(Modifier.height(14.dp))
        Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${f.count} item${if (f.count == 1) "" else "s"} · ${fmtSize(f.bytes)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRow(s: AppState, f: FileInfo, showFolder: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val dark = isDarkBg()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLong()
                },
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumb(s, f, dark)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = buildString {
                if (showFolder) append(f.folder).append(" · ")
                append(f.file.extension.uppercase().ifEmpty { "FILE" })
                append(" · ").append(fmtSize(f.size))
                append(" · ").append(fmtDate(f.modified))
            }
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(PhosphorIcons.Regular.CaretRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun Thumb(s: AppState, f: FileInfo, dark: Boolean) {
    val shape = RoundedCornerShape(14.dp)
    if (f.kind == Kind.IMAGE) {
        val key = f.file.absolutePath + f.modified
        val bmp by produceState<android.graphics.Bitmap?>(s.thumbs.get(key), key) {
            if (value == null) {
                val b = withContext(Dispatchers.IO) { s.vault.decode(android.net.Uri.fromFile(f.file), 200) }
                if (b != null) s.thumbs.put(key, b)
                value = b
            }
        }
        Box(Modifier.size(52.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            val b = bmp
            if (b != null) {
                Image(b.asImageBitmap(), null, Modifier.size(52.dp), contentScale = ContentScale.Crop)
            } else {
                Icon(kindIcon(f.kind), null, Modifier.size(24.dp))
            }
        }
    } else {
        Box(Modifier.size(52.dp).clip(shape).background(folderTint(f.kind.name, dark)), contentAlignment = Alignment.Center) {
            Icon(kindIcon(f.kind), null, Modifier.size(26.dp), tint = if (dark) Color.White else Color(0xFF0D0D0D))
        }
    }
}

/** A white rounded card that holds [SettingRow]s, like the profile screen in the mock-up. */
@Composable
fun Panel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface),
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
