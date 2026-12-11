package com.vxnkat.coveup.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Files
import com.adamglin.phosphoricons.regular.Gear
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.Plus
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.Route

@Composable
fun CoveUpApp(s: AppState) {
    val systemDark = isSystemInDarkTheme()
    val dark = isDarkMode(s.themeMode, systemDark)
    val act = LocalContext.current as ComponentActivity
    SideEffect {
        act.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.argb(0xe6, 0xff, 0xff, 0xff),
                android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b),
            ) { dark },
        )
    }

    CoveUpTheme(s.themeMode, systemDark) {
        var splashDone by remember { mutableStateOf(false) }

        BackHandler(enabled = s.stack.isNotEmpty()) { s.pop() }

        val brush = LocalBackdrop.current
        Box(
            Modifier
                .fillMaxSize()
                .then(if (brush != null) Modifier.background(brush) else Modifier.background(MaterialTheme.colorScheme.background)),
        ) {
            val top = s.stack.lastOrNull()
            Crossfade(targetState = top, label = "route") { r ->
                when (r) {
                    null -> MainShell(s)
                    is Route.Folder -> FolderScreen(s, r.name)
                    is Route.Viewer -> ViewerScreen(s, r.folder, r.file, r.temp)
                    Route.About -> AboutScreen(s)
                    Route.Coffee -> CoffeeScreen(s)
                    Route.Backups -> BackupScreen(s)
                    Route.SetupPin -> SetupPinScreen(s)
                    Route.SetupPattern -> SetupPatternScreen(s)
                    is Route.SetupFolderPin -> SetupPinScreen(
                        s, "Folder PIN", "Folder locked",
                        onSave = { pin -> s.saveFolderLock(r.folder, "pin", pin) },
                    )
                    is Route.SetupFolderPattern -> SetupPatternScreen(
                        s, "Folder pattern", "Folder locked",
                        onSave = { dots -> s.saveFolderLock(r.folder, "pattern", dots.joinToString("-")) },
                    )
                    Route.Trash -> TrashScreen(s)
                    Route.Storage -> StorageScreen(s)
                    Route.Scan -> ScanScreen(s)
                }
            }
            if (s.selecting && !s.locked) SelectionOverlay(s)
            Overlays(s)
            if (splashDone && !s.locked && !s.showTour && s.gate == null && s.showWhatsNew) WhatsNewDialog(s)
            if (s.showTour && !s.locked) TourScreen(s)
            if (s.gate != null && !s.locked) GateScreen(s)
            if (s.locked) LockScreen(s)
            if (!splashDone) Splash { splashDone = true }
        }
    }
}

@Composable
private fun MainShell(s: AppState) {
    Scaffold(
        containerColor = if (LocalBackdrop.current != null) Color.Transparent else MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val items = listOf(
                    Triple("Home", PhosphorIcons.Regular.House, 0),
                    Triple("Files", PhosphorIcons.Regular.Files, 1),
                    Triple("Settings", PhosphorIcons.Regular.Gear, 2),
                )
                items.forEach { (label, icon, idx) ->
                    NavigationBarItem(
                        selected = s.tab == idx,
                        onClick = { s.tab = idx },
                        icon = { Icon(icon, label) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSurface,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                            unselectedIconColor = MaterialTheme.colorScheme.outline,
                            unselectedTextColor = MaterialTheme.colorScheme.outline,
                        ),
                    )
                }
            }
        },
        floatingActionButton = {
            if (s.tab != 2 && !s.selecting) {
                FloatingActionButton(
                    onClick = {
                        s.addSheetFolder = null
                        s.addSheetOpen = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                ) { Icon(PhosphorIcons.Regular.Plus, "Add") }
            }
        },
    ) { pad: PaddingValues ->
        Box(Modifier.padding(pad)) {
            when (s.tab) {
                0 -> HomeTab(s)
                1 -> FilesTab(s)
                else -> SettingsTab(s)
            }
        }
    }
}
