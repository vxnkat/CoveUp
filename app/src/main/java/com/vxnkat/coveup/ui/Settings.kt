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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.Coffee
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.FileImage
import com.adamglin.phosphoricons.regular.GithubLogo
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.Info
import com.adamglin.phosphoricons.regular.Files
import com.adamglin.phosphoricons.regular.ShieldCheck
import com.adamglin.phosphoricons.regular.CircleHalf
import com.vxnkat.coveup.AppState
import com.vxnkat.coveup.Route
import com.vxnkat.coveup.data.fmtSize

const val GITHUB_URL = "https://github.com/vxnkat"
const val RELEASES_URL = "https://github.com/vxnkat/CoverUp/releases"
const val UPI_ID = "venkatraj.param@okhdfcbank"

@Composable
fun SettingsTab(s: AppState) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp),
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = 14.dp)) {
                Text("Settings", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(18.dp))
                // profile-style card, like the reference screen
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(60.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Cove Up", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${s.allFiles.size} files · ${fmtSize(s.usedBytes)} · offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { SectionLabel("Preferences") }
        item {
            Panel {
                SettingRow(PhosphorIcons.Regular.CircleHalf, "Theme", themeName(s.themeMode)) { s.themeDialog = true }
                SettingRow(
                    PhosphorIcons.Regular.FileImage, "Saving images",
                    s.imageFormat.label, divider = false,
                ) { s.formatDialog = true }
            }
        }

        item { SectionLabel("Library") }
        item {
            Panel {
                SettingRow(PhosphorIcons.Regular.Trash, "Trash", "${s.trashItems.size} file${if (s.trashItems.size == 1) "" else "s"}") { s.push(Route.Trash) }
                SettingRow(PhosphorIcons.Regular.Files, "Storage", fmtSize(s.usedBytes), divider = false) { s.push(Route.Storage) }
            }
        }

        item { SectionLabel("Security") }
        item {
            Panel {
                SettingRowC({ PinIcon() }, "PIN lock", if (s.pinOn) "On" else "Off") {
                    if (s.pinOn) s.securityMenu = "pin" else s.push(Route.SetupPin)
                }
                SettingRowC({ PatternIcon() }, "Pattern lock", if (s.patternOn) "On" else "Off") {
                    if (s.patternOn) s.securityMenu = "pattern" else s.push(Route.SetupPattern)
                }
                SwitchRow(
                    icon = { FingerprintIcon() },
                    title = "Fingerprint / face unlock",
                    sub = when {
                        !s.pinOn && !s.patternOn -> "Set a PIN or pattern first"
                        !s.biometricAvailable() -> "Not set up on this phone"
                        else -> "Unlock with your fingerprint or face"
                    },
                    checked = s.bioOn,
                    onChange = { s.toggleBiometric(it) },
                )
                SettingRowC({ ClockIcon() }, "Auto-lock", autoLockLabel(s.autoLockSec)) { s.autoLockDialog = true }
                SwitchRow(
                    icon = { Icon(PhosphorIcons.Regular.ShieldCheck, null, Modifier.size(22.dp)) },
                    title = "Hide in recent apps",
                    sub = "Also blocks screenshots",
                    checked = s.secureOn,
                    divider = false,
                    onChange = { s.chooseSecureScreen(it) },
                )
            }
        }

        item { SectionLabel("Backup Options") }
        item {
            Panel {
                SettingRow(
                    PhosphorIcons.Regular.Archive, "Backup Options",
                    "${s.manualBackups.size + s.autoBackups.size} saved", divider = false,
                ) { s.push(Route.Backups) }
            }
        }

        item { SectionLabel("Support") }
        item {
            Panel {
                SettingRow(PhosphorIcons.Regular.Info, "About this app", "v${s.versionName()}") { s.push(Route.About) }
                SettingRow(PhosphorIcons.Regular.GithubLogo, "Source code", "vxnkat") { s.askOpenUrl("GitHub", GITHUB_URL) }
                SettingRow(PhosphorIcons.Regular.DownloadSimple, "Check for updates", "Releases") {
                    s.askOpenUrl("the releases page", RELEASES_URL)
                }
                SettingRow(PhosphorIcons.Regular.Info, "App tour") { s.showTour = true }
                SettingRow(PhosphorIcons.Regular.Coffee, "Buy me a coffee", divider = false) { s.push(Route.Coffee) }
            }
        }
        item {
            Spacer(Modifier.height(26.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Everything stays on this phone. No internet permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
