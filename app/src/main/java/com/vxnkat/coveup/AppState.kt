package com.vxnkat.coveup

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.WindowManager
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import android.print.PrintManager
import android.util.LruCache
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.vxnkat.coveup.data.FileInfo
import com.vxnkat.coveup.data.BackupInfo
import com.vxnkat.coveup.data.BackupStore
import com.vxnkat.coveup.data.FileLock
import com.vxnkat.coveup.data.FilePrintAdapter
import com.vxnkat.coveup.data.LockResult
import com.vxnkat.coveup.data.PdfBuilder
import com.vxnkat.coveup.data.Scan
import com.vxnkat.coveup.data.ScanPage
import com.vxnkat.coveup.data.TrashItem
import com.vxnkat.coveup.data.TrashStore
import com.vxnkat.coveup.data.Security
import com.vxnkat.coveup.data.FolderInfo
import com.vxnkat.coveup.data.ImageFormat
import com.vxnkat.coveup.data.Kind
import com.vxnkat.coveup.data.Prefs
import com.vxnkat.coveup.data.Vault
import com.vxnkat.coveup.data.kindOf
import com.vxnkat.coveup.data.mimeOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface Route {
    data class Folder(val name: String) : Route
    data class Viewer(val folder: String, val file: String, val temp: String? = null) : Route
    data object About : Route
    data object Coffee : Route
    data object Backups : Route
    data object SetupPin : Route
    data object SetupPattern : Route
    data object Trash : Route
    data object Storage : Route
    data object Scan : Route
    data class SetupFolderPin(val folder: String) : Route
    data class SetupFolderPattern(val folder: String) : Route
}

sealed interface MenuTarget {
    data class FolderMenu(val name: String) : MenuTarget
    data class FileMenu(val folder: String, val file: String) : MenuTarget
}

class Incoming(val uri: Uri, val name: String, val temp: File? = null)

enum class ImportStep { None, Choice, Folder, Format, MergeConfirm, MergeOrder, MergeFormat }

/** Asks for a password. [onSubmit] gets the typed text and a callback: call it with null when done, or with an error text. */
class PasswordRequest(
    val title: String,
    val message: String,
    val okLabel: String,
    val confirm: Boolean = false,
    val optional: Boolean = false,
    val minLength: Int = 1,
    val onSubmit: (String, (String?) -> Unit) -> Unit,
)

/** Asks for the app PIN / pattern / fingerprint before something private opens. */
class Gate(val title: String, val onSuccess: () -> Unit, val folder: String? = null)

class LinkRequest(val title: String, val text: String, val url: String)

class Confirm(
    val title: String,
    val text: String,
    val okLabel: String,
    val danger: Boolean,
    val action: () -> Unit,
)

class NameRequest(
    val title: String,
    val initial: String,
    val okLabel: String,
    val validate: (String) -> String?,
    val onSave: (String) -> Unit,
)

/** Single place that holds what the screens show and what the buttons do. */
class AppState(val activity: Activity) {

    private companion object {
        /** The build whose "What's new" pop-up people have already seen. A hotfix keeps this number. */
        const val WHATS_NEW_CODE = 7
        /** Above this many bytes the daily automatic backup pauses (videos can be huge). */
        const val AUTO_BACKUP_LIMIT = 1_000_000_000L
    }

    private val ctx: Context = activity
    val vault = Vault(ctx)
    private val prefs = Prefs(ctx)
    val security = Security(ctx)
    val backupStore = BackupStore(ctx, vault)
    val trashStore = TrashStore(ctx, vault)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val authority = "${ctx.packageName}.files"

    // ---- what the screens read ----
    var folders by mutableStateOf<List<FolderInfo>>(emptyList())
    var allFiles by mutableStateOf<List<FileInfo>>(emptyList())
    var usedBytes by mutableStateOf(0L)
    var tab by mutableIntStateOf(0)
    val stack = mutableStateListOf<Route>()
    var themeMode by mutableIntStateOf(prefs.theme)
    var imageFormat by mutableStateOf(prefs.imageFormat)
    var busy by mutableStateOf(false)

    // ---- dialogs / sheets ----
    var menu by mutableStateOf<MenuTarget?>(null)
    var confirm by mutableStateOf<Confirm?>(null)
    var nameRequest by mutableStateOf<NameRequest?>(null)
    var addSheetFolder by mutableStateOf<String?>(null)
    var addSheetOpen by mutableStateOf(false)
    var importStep by mutableStateOf(ImportStep.None)
    var movingFile by mutableStateOf<FileInfo?>(null)
    var themeDialog by mutableStateOf(false)
    var formatDialog by mutableStateOf(false)
    var linkRequest by mutableStateOf<LinkRequest?>(null)

    // ---- security ----
    var locked by mutableStateOf(security.enabled)
    var pinOn by mutableStateOf(security.hasPin)
    var patternOn by mutableStateOf(security.hasPattern)
    var bioOn by mutableStateOf(security.biometric)
    var autoLockSec by mutableIntStateOf(security.autoLockSec)
    var secureOn by mutableStateOf(security.secureScreen)
    var securityMenu by mutableStateOf<String?>(null)
    var folderLockChoice by mutableStateOf<String?>(null)
    var stopHook: (() -> Unit)? = null
    var backupMenu by mutableStateOf<BackupInfo?>(null)
    var showTour by mutableStateOf(false)
    var showWhatsNew by mutableStateOf(false)
    var autoLockDialog by mutableStateOf(false)

    // ---- library: favourites, sorting, trash, locks, selecting, scanning ----
    var trashItems by mutableStateOf<List<TrashItem>>(emptyList())
    var favourites by mutableStateOf(prefs.favourites)
    var sortKey by mutableIntStateOf(prefs.sortKey)
    var sortDesc by mutableStateOf(prefs.sortDesc)
    var gridView by mutableStateOf(prefs.gridView)
    var sortDialog by mutableStateOf(false)
    var lockedFolders by mutableStateOf(security.lockedFolders)
    var unlockedFolders by mutableStateOf<Set<String>>(emptySet())
    var gate by mutableStateOf<Gate?>(null)
    var passwordRequest by mutableStateOf<PasswordRequest?>(null)
    var selecting by mutableStateOf(false)
    var selectedKeys by mutableStateOf<Set<String>>(emptySet())
    var movingBulk by mutableStateOf<List<FileInfo>?>(null)
    var scanPages by mutableStateOf<List<ScanPage>>(emptyList())
    var scanIndex by mutableIntStateOf(0)
    var scanSaveStep by mutableIntStateOf(0)
    var incomingVersion by mutableIntStateOf(0)

    // ---- backups ----
    var manualBackups by mutableStateOf<List<BackupInfo>>(emptyList())
    var autoBackups by mutableStateOf<List<BackupInfo>>(emptyList())
    var autoBackupOn by mutableStateOf(prefs.autoBackup)
    var lastAutoBackupAt by mutableStateOf(prefs.lastAutoBackup)

    // ---- hooks set by MainActivity (they launch system pickers) ----
    var launchPick: () -> Unit = {}
    var launchCamera: (Uri) -> Unit = {}
    var launchCreateZip: (String) -> Unit = {}
    var launchCreateFile: (String) -> Unit = {}
    var launchRestore: () -> Unit = {}

    private var incoming: List<Incoming> = emptyList()
    private var chosenFolder: String? = null
    private var presetFolder: String? = null
    private var cameraFile: File? = null
    private var pendingZip: String? = null      // folder name, or "" for everything
    private var pendingSave: File? = null
    private var pendingShared: List<Uri>? = null
    private var externalLaunch = false
    private var leftAt = 0L
    private var failCount = 0
    private var lockoutUntil = 0L
    private var autoRunning = false
    private var mergeMode = false
    private var selectionPool: List<FileInfo> = emptyList()
    private var scanCapture = false
    private var scanPick = false
    private var pendingZipPassword: CharArray? = null
    private var scanFolder: String? = null
    private var scanAsPdf = true

    val thumbs = object : LruCache<String, Bitmap>(80) {}

    // true when an older version of Cove Up was already used on this phone
    private val returningUser = prefs.hasAnyKey() || vault.folderDirs().isNotEmpty()

    init {
        refresh()
        refreshBackups()
        applySecure()
        cleanTemp()
        refreshTrash()
        scope.launch {
            withContext(Dispatchers.IO) { trashStore.purgeOld() }
            refreshTrash()
        }
        val code = WHATS_NEW_CODE
        val seen = prefs.lastSeenVersion
        if (seen == 0 && !returningUser) {
            showTour = true          // brand-new install: show the tour
        } else if (seen < code) {
            showWhatsNew = true      // updated app: show what is new, top right
        }
    }

    fun finishTour() {
        showTour = false
        // after the tour, show what is new in this version (once)
        showWhatsNew = prefs.lastSeenVersion < WHATS_NEW_CODE
    }

    private fun cleanTemp() {
        try {
            File(ctx.cacheDir, "share").deleteRecursively()
            File(ctx.cacheDir, "scan").deleteRecursively()
        } catch (_: Exception) {
        }
    }

    fun dismissWhatsNew() {
        showWhatsNew = false
        prefs.lastSeenVersion = WHATS_NEW_CODE
    }

    fun refresh() {
        folders = vault.folderInfos()
        allFiles = vault.allFiles()
        usedBytes = allFiles.sumOf { it.size }
    }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    private fun launchIO(block: suspend () -> Unit) {
        scope.launch {
            busy = true
            try {
                block()
            } catch (e: Exception) {
                toast("Something went wrong")
            } finally {
                busy = false
            }
        }
    }

    // ---------------- navigation ----------------

    fun push(r: Route) {
        endSelect()
        stack.add(r)
    }

    fun pop() {
        endSelect()
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    fun open(folder: String, file: String) {
        if (FileLock.isLocked(file)) {
            val info = infoOf(folder, file) ?: return
            askDecrypt(info, "Unlock file", "Enter the password for \"${info.title}\".") { temp ->
                push(Route.Viewer(folder, file, temp.absolutePath))
            }
        } else {
            push(Route.Viewer(folder, file))
        }
    }

    fun fileOf(folder: String, name: String) = File(File(vault.root, folder), name)

    fun infoOf(folder: String, name: String): FileInfo? {
        val f = fileOf(folder, name)
        return if (f.exists()) FileInfo(folder, f) else null
    }

    // ---------------- settings ----------------

    fun setTheme(mode: Int) {
        themeMode = mode
        prefs.theme = mode
    }

    fun chooseDefaultFormat(f: ImageFormat) {
        imageFormat = f
        prefs.imageFormat = f
    }

    // ---------------- folders ----------------

    fun askNewFolder(after: ((String) -> Unit)? = null) {
        nameRequest = NameRequest(
            title = "New folder",
            initial = "",
            okLabel = "Create",
            validate = { n -> validateFolderName(n, null) },
            onSave = { n ->
                val f = vault.createFolder(n)
                refresh()
                if (f != null) after?.invoke(f.name)
            },
        )
    }

    fun askRenameFolder(old: String) = guardFolder(old) { askRenameFolderNow(old) }

    private fun askRenameFolderNow(old: String) {
        nameRequest = NameRequest(
            title = "Rename folder",
            initial = old,
            okLabel = "Rename",
            validate = { n -> validateFolderName(n, old) },
            onSave = { n ->
                if (vault.renameFolder(old, n)) {
                    refresh()
                    // keep any open screen pointing at the right folder
                    val newName = vault.sanitize(n)
                    renameFolderState(old, newName)
                    for (i in stack.indices) {
                        val r = stack[i]
                        if (r is Route.Folder && r.name == old) stack[i] = Route.Folder(newName)
                        if (r is Route.Viewer && r.folder == old) stack[i] = Route.Viewer(newName, r.file, r.temp)
                    }
                } else toast("Couldn't rename")
            },
        )
    }

    private fun validateFolderName(n: String, old: String?): String? {
        val s = vault.sanitize(n)
        if (s.isEmpty()) return "Enter a name"
        if (s != old && vault.exists(s)) return "A folder with this name already exists"
        return null
    }

    fun askDeleteFolder(name: String) = guardFolder(name) { askDeleteFolderNow(name) }

    private fun askDeleteFolderNow(name: String) {
        confirm = Confirm(
            title = "Delete folder",
            text = "Are you sure you want to delete this?\n\n$name and its files go to the trash for ${TrashStore.KEEP_DAYS} days.",
            okLabel = "Delete",
            danger = true,
        ) {
            launchIO {
                withContext(Dispatchers.IO) {
                    vault.filesIn(vault.folder(name)).forEach { trashStore.add(it, name) }
                    vault.deleteFolder(name)
                }
                security.clearFolderLock(name)
                lockedFolders = lockedFolders - name
                security.lockedFolders = lockedFolders
                unlockedFolders = unlockedFolders - name
                favourites = favourites.filterNot { it.startsWith("$name/") }.toSet()
                prefs.favourites = favourites
                stack.removeAll { (it is Route.Folder && it.name == name) || (it is Route.Viewer && it.folder == name) }
                refresh()
                refreshTrash()
                toast("Moved to the trash")
            }
        }
    }

    fun askShareFolder(name: String) = guardFolder(name) { askShareFolderNow(name) }

    private fun askShareFolderNow(name: String) {
        confirm = Confirm(
            title = "Share folder",
            text = "Are you sure you want to share this folder?\n\n$name will be zipped and sent to the app you choose.",
            okLabel = "Share",
            danger = false,
        ) { shareFolder(name) }
    }

    private fun shareFolder(name: String) {
        launchIO {
            val zip = withContext(Dispatchers.IO) {
                val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
                val f = File(dir, "$name.zip")
                f.outputStream().use { vault.zipFolder(name, it) }
                f
            }
            sendFile(zip, "application/zip")
        }
    }

    // backup: user picks where to save the .zip
    fun backupFolder(name: String) = guardFolder(name) {
        askBackupPassword { pw ->
            pendingZipPassword = pw
            pendingZip = name
            externalLaunch = true
            launchCreateZip("$name.zip")
        }
    }

    fun backupAll() {
        pendingZipPassword = null
        pendingZip = ""
        externalLaunch = true
        launchCreateZip("CoveUp-backup-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.zip")
    }

    fun onZipTarget(uri: Uri?) {
        val src = pendingZip
        pendingZip = null
        if (uri == null || src == null) {
            pendingZipPassword = null
            return
        }
        launchIO {
            withContext(Dispatchers.IO) {
                val out = ctx.contentResolver.openOutputStream(uri) ?: error("no stream")
                val pw = pendingZipPassword
                out.use {
                    if (pw != null && pw.isNotEmpty()) {
                        if (src.isEmpty()) vault.zipAllEncrypted(it, pw) else vault.zipFolderEncrypted(src, it, pw)
                    } else {
                        if (src.isEmpty()) vault.zipAll(it) else vault.zipFolder(src, it)
                    }
                }
            }
            toast("Backup saved")
        }
    }

    fun restore(uri: Uri?) {
        if (uri == null) return
        launchIO {
            val tmp = withContext(Dispatchers.IO) {
                val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
                val f = File(dir, "restore_${System.nanoTime()}.zip")
                val input = ctx.contentResolver.openInputStream(uri) ?: error("no stream")
                input.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                f
            }
            val encrypted = withContext(Dispatchers.IO) { vault.isEncryptedZip(tmp) }
            if (encrypted) {
                askZipPassword(tmp, deleteAfter = true)
            } else {
                val n = withContext(Dispatchers.IO) { tmp.inputStream().use { vault.restoreZip(it) } }
                tmp.delete()
                refresh()
                toast("Restored $n file(s)")
            }
        }
    }

    private fun askZipPassword(file: File, deleteAfter: Boolean) {
        passwordRequest = PasswordRequest("Password needed", "This backup is protected. Enter its password.", "Restore") { pw, done ->
            scope.launch {
                val n = withContext(Dispatchers.IO) { vault.restoreEncryptedZip(file, pw.toCharArray()) }
                if (n < 0) {
                    done("Wrong password")
                } else {
                    if (deleteAfter) file.delete()
                    refresh()
                    done(null)
                    toast("Restored $n file(s)")
                }
            }
        }
    }

    /** Optional password for a new backup. Skipping gives null. */
    private fun askBackupPassword(onChoose: (CharArray?) -> Unit) {
        passwordRequest = PasswordRequest(
            title = "Protect with a password?",
            message = "Optional. You will need this password to restore the backup. If you forget it, the backup cannot be opened.",
            okLabel = "Protect",
            confirm = true,
            optional = true,
            minLength = 4,
        ) { pw, done ->
            done(null)
            onChoose(if (pw.isEmpty()) null else pw.toCharArray())
        }
    }

    // ---------------- files ----------------

    fun askDeleteFile(f: FileInfo) {
        confirm = Confirm(
            title = "Delete file",
            text = "Are you sure you want to delete this?\n\n${f.title}\n\nIt stays in the trash for ${TrashStore.KEEP_DAYS} days.",
            okLabel = "Delete",
            danger = true,
        ) {
            if (f.locked) {
                askVerifyFile(f.file, "Delete locked file", "Enter the password to move \"${f.title}\" to the trash.", "Delete") { trashFile(f) }
            } else {
                trashFile(f)
            }
        }
    }

    /** Delete from the viewer of an unlocked file: the password was just typed, so no second question. */
    fun askDeleteViewedLocked(folder: String, lockedName: String) {
        val f = infoOf(folder, lockedName) ?: return
        confirm = Confirm(
            title = "Delete file",
            text = "Are you sure you want to delete this?\n\n${f.title}\n\nIt stays in the trash for ${TrashStore.KEEP_DAYS} days.",
            okLabel = "Delete",
            danger = true,
        ) { trashFile(f) }
    }

    /** Moves a file to the trash (it is kept for 30 days). */
    fun trashFile(f: FileInfo, quiet: Boolean = false): Boolean {
        val ok = trashStore.add(f.file, f.folder)
        if (ok) {
            fixFavourite(keyOf(f), null)
            stack.removeAll { it is Route.Viewer && it.folder == f.folder && it.file == f.name }
        }
        refresh()
        refreshTrash()
        if (!quiet) toast(if (ok) "Moved to the trash" else "Couldn't delete this")
        return ok
    }

    fun askShareFile(f: FileInfo) {
        confirm = Confirm(
            title = "Share file",
            text = "Are you sure you want to share this file?\n\n${f.title}",
            okLabel = "Share",
            danger = false,
        ) {
            if (f.locked) {
                askDecrypt(f, "Unlock to share", "Enter the password for \"${f.title}\". The unlocked copy is what gets shared.") { temp ->
                    sendFile(temp, mimeOf(temp.name))
                }
            } else {
                sendFile(f.file, mimeOf(f.name))
            }
        }
    }

    fun askRenameFile(f: FileInfo) {
        nameRequest = NameRequest(
            title = "Rename file",
            initial = File(f.title).nameWithoutExtension,
            okLabel = "Rename",
            validate = { n -> if (vault.sanitize(n).isEmpty()) "Enter a name" else null },
            onSave = { n ->
                val oldKey = keyOf(f)
                val newFile: File? = if (f.locked) {
                    val ext = f.title.substringAfterLast('.', "")
                    var plain = vault.sanitize(n)
                    if (plain.isNotEmpty() && !plain.contains('.') && ext.isNotEmpty()) plain += ".$ext"
                    val target = File(f.file.parentFile, plain + "." + FileLock.EXT)
                    if (plain.isNotEmpty() && !target.exists() && f.file.renameTo(target)) target else null
                } else {
                    if (vault.renameFile(f.file, n)) {
                        var name = vault.sanitize(n)
                        if (!name.contains('.') && f.file.extension.isNotEmpty()) name += "." + f.file.extension
                        File(f.file.parentFile, name)
                    } else null
                }
                if (newFile != null) {
                    fixFavourite(oldKey, "${f.folder}/${newFile.name}")
                    refresh()
                    stack.removeAll { it is Route.Viewer && it.folder == f.folder && it.file == f.name }
                } else {
                    toast("Couldn't rename")
                }
            },
        )
    }

    fun moveFileTo(folder: String) {
        val bulk = movingBulk
        if (bulk != null) {
            movingBulk = null
            var ok = 0
            for (f in bulk) {
                val moved = vault.moveFile(f.file, folder)
                if (moved != null) {
                    ok++
                    fixFavourite(keyOf(f), "$folder/${moved.name}")
                }
            }
            stack.removeAll { it is Route.Viewer && bulk.any { b -> b.folder == it.folder && b.name == it.file } }
            endSelect()
            refresh()
            toast(if (ok == bulk.size) "Moved to $folder" else "Moved $ok of ${bulk.size}")
            return
        }
        val f = movingFile ?: return
        movingFile = null
        val moved = vault.moveFile(f.file, folder)
        if (moved != null) {
            fixFavourite(keyOf(f), "$folder/${moved.name}")
            stack.removeAll { it is Route.Viewer && it.folder == f.folder && it.file == f.name }
            refresh()
            toast("Moved to $folder")
        } else {
            toast("Couldn't move")
        }
    }

    fun saveFileToDevice(f: FileInfo) {
        if (f.locked) {
            askDecrypt(f, "Unlock to save", "Enter the password for \"${f.title}\". A normal, unlocked copy is saved.") { temp ->
                pendingSave = temp
                externalLaunch = true
                launchCreateFile(temp.name)
            }
            return
        }
        pendingSave = f.file
        externalLaunch = true
        launchCreateFile(f.name)
    }

    fun onFileTarget(uri: Uri?) {
        val src = pendingSave
        pendingSave = null
        if (uri == null || src == null) return
        launchIO {
            withContext(Dispatchers.IO) {
                val out = ctx.contentResolver.openOutputStream(uri) ?: error("no stream")
                out.use { o -> src.inputStream().use { it.copyTo(o) } }
            }
            toast("Saved")
        }
    }

    fun sendFile(file: File, mime: String) {
        externalLaunch = true
        try {
            val uri = FileProvider.getUriForFile(ctx, authority, file)
            val i = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(i, "Share"))
        } catch (e: Exception) {
            toast("Couldn't share this")
        }
    }

    fun openWithOtherApp(file: File) {
        externalLaunch = true
        try {
            val uri = FileProvider.getUriForFile(ctx, authority, file)
            val i = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeOf(file.name))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(i)
        } catch (e: ActivityNotFoundException) {
            toast("No app can open this file")
        } catch (e: Exception) {
            toast("Couldn't open this file")
        }
    }

    // ---------------- importing ----------------

    fun pickFiles(inFolder: String?) {
        presetFolder = inFolder
        externalLaunch = true
        launchPick()
    }

    fun onPicked(uris: List<Uri>) {
        if (scanPick) {
            scanPick = false
            addScanPictures(uris)
            return
        }
        val items = uris.map { u -> Incoming(u, vault.nameWithExt(u, vault.displayName(u))) }
        beginImport(items, presetFolder)
    }

    fun takePhoto(inFolder: String?) {
        presetFolder = inFolder
        val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
        val f = File(dir, "IMG_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg")
        cameraFile = f
        externalLaunch = true
        launchCamera(FileProvider.getUriForFile(ctx, authority, f))
    }

    fun onPhotoResult(ok: Boolean) {
        val f = cameraFile
        cameraFile = null
        if (f == null) return
        val forScan = scanCapture
        scanCapture = false
        if (ok && f.exists() && f.length() > 0) {
            if (forScan) addScanPage(f) else beginImport(listOf(Incoming(Uri.fromFile(f), f.name, f)), presetFolder)
        } else {
            f.delete()
        }
    }

    fun onSharedIn(uris: List<Uri>) {
        if (locked) {
            pendingShared = uris // handled right after the app is unlocked
            return
        }
        presetFolder = null
        onPicked(uris)
    }

    private fun beginImport(items: List<Incoming>, preset: String?) {
        if (items.isEmpty()) return
        incoming = items
        chosenFolder = preset
        mergeMode = false
        if (items.size > 1) {
            importStep = ImportStep.Choice   // upload separately, or make one file?
        } else {
            advanceImport()
        }
    }

    fun incomingCount(): Int = incoming.size

    fun allIncomingImages(): Boolean = incoming.isNotEmpty() && incoming.all { kindOf(it.name) == Kind.IMAGE }

    /** How many of the picked files can go into a single combined file. */
    fun mergeableCount(): Int = incoming.count {
        when (kindOf(it.name)) {
            Kind.IMAGE, Kind.GIF, Kind.PDF, Kind.TEXT -> true
            Kind.DOC -> it.name.substringAfterLast('.', "").lowercase() == "docx"
            Kind.VIDEO, Kind.OTHER -> false
        }
    }

    fun importSeparately() = advanceImport()

    fun askMergeConfirm() {
        importStep = ImportStep.MergeConfirm
    }

    fun backToChoice() {
        importStep = ImportStep.Choice
    }

    fun confirmMerge() {
        mergeMode = true
        advanceImport()
    }

    fun chooseMergeFormat(fmt: ImageFormat) = askMergeName(fmt)

    fun incomingNames(): List<String> = incoming.map { it.name }

    fun moveIncoming(index: Int, delta: Int) {
        val to = index + delta
        if (index !in incoming.indices || to !in incoming.indices) return
        val list = incoming.toMutableList()
        val item = list.removeAt(index)
        list.add(to, item)
        incoming = list
        incomingVersion++
    }

    fun mergeOrderDone() = startMergeFormat()

    private fun startMergeFormat() {
        if (allIncomingImages()) {
            importStep = ImportStep.MergeFormat   // pictures only: PDF (suggested) or Word
        } else {
            askMergeName(ImageFormat.PDF)
        }
    }

    private fun askMergeName(fmt: ImageFormat) {
        importStep = ImportStep.None
        nameRequest = NameRequest(
            title = "Name the single file",
            initial = "Combined ${stamp()}",
            okLabel = "Combine",
            validate = { n -> if (vault.sanitize(n).isEmpty()) "Enter a name" else null },
            onSave = { n -> finishMerge(n, fmt) },
        )
    }

    private fun finishMerge(name: String, fmt: ImageFormat) {
        val items = incoming
        val folderName = chosenFolder ?: return
        launchIO {
            val res = withContext(Dispatchers.IO) {
                val dir = vault.folder(folderName)
                val list = items.map { it.uri to it.name }
                if (fmt == ImageFormat.DOCX) vault.mergeToDocx(list, dir, name) else vault.mergeToPdf(list, dir, name)
            }
            items.forEach { it.temp?.delete() }
            incoming = emptyList()
            chosenFolder = null
            mergeMode = false
            refresh()
            val f = res.file
            if (f != null) {
                toast(if (res.skipped > 0) "Saved ${f.name} (${res.skipped} skipped)" else "Saved ${f.name}")
            } else {
                toast("Couldn't combine these files")
            }
        }
    }

    private fun advanceImport() {
        if (chosenFolder == null) {
            importStep = ImportStep.Folder
            return
        }
        if (mergeMode) {
            importStep = ImportStep.MergeOrder
            return
        }
        val hasImage = incoming.any { kindOf(it.name) == Kind.IMAGE }
        if (hasImage && imageFormat == ImageFormat.ASK) {
            importStep = ImportStep.Format
            return
        }
        finishImport(if (imageFormat == ImageFormat.ASK) ImageFormat.SAME else imageFormat)
    }

    fun chooseImportFolder(name: String) {
        chosenFolder = name
        advanceImport()
    }

    fun chooseFormat(fmt: ImageFormat) = finishImport(fmt)

    fun cancelImport() {
        incoming.forEach { it.temp?.delete() }
        incoming = emptyList()
        chosenFolder = null
        mergeMode = false
        importStep = ImportStep.None
    }

    private fun finishImport(fmt: ImageFormat) {
        val items = incoming
        val folderName = chosenFolder ?: return
        importStep = ImportStep.None
        launchIO {
            val saved = withContext(Dispatchers.IO) {
                val dir = vault.folder(folderName)
                var ok = 0
                items.forEach {
                    if (vault.importFile(it.uri, it.name, dir, fmt) != null) ok++
                    it.temp?.delete()
                }
                ok
            }
            incoming = emptyList()
            chosenFolder = null
            refresh()
            toast(if (saved == items.size) "Saved to $folderName" else "Saved $saved of ${items.size}")
        }
    }

    // ---------------- security ----------------

    fun refreshSecurity() {
        pinOn = security.hasPin
        patternOn = security.hasPattern
        bioOn = security.biometric
        autoLockSec = security.autoLockSec
        secureOn = security.secureScreen
    }

    fun savePin(pin: String) {
        security.setPin(pin)
        refreshSecurity()
    }

    fun savePattern(dots: List<Int>) {
        security.setPattern(dots)
        refreshSecurity()
    }

    private fun afterLockRemoved() {
        if (!security.enabled) security.biometric = false
        refreshSecurity()
    }

    fun askRemovePin() {
        confirm = Confirm(
            title = "Remove PIN lock",
            text = "Are you sure you want to remove the PIN?",
            okLabel = "Remove",
            danger = true,
        ) {
            security.clearPin()
            afterLockRemoved()
            toast("PIN removed")
        }
    }

    fun askRemovePattern() {
        confirm = Confirm(
            title = "Remove pattern lock",
            text = "Are you sure you want to remove the pattern?",
            okLabel = "Remove",
            danger = true,
        ) {
            security.clearPattern()
            afterLockRemoved()
            toast("Pattern removed")
        }
    }

    fun biometricAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < 28) return false
        return try {
            if (Build.VERSION.SDK_INT >= 30) {
                val bm = ctx.getSystemService(BiometricManager::class.java)
                bm != null && bm.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.BIOMETRIC_STRONG,
                ) == BiometricManager.BIOMETRIC_SUCCESS
            } else if (Build.VERSION.SDK_INT == 29) {
                val bm = ctx.getSystemService(BiometricManager::class.java)
                bm != null && bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
            } else {
                ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
            }
        } catch (e: Exception) {
            false
        }
    }

    /** Fingerprint / face prompt from the phone. Calls [onResult] with true only when it succeeds. */
    fun promptBiometric(title: String, onResult: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < 28) {
            onResult(false)
            return
        }
        try {
            val executor = ContextCompat.getMainExecutor(ctx)
            val builder = BiometricPrompt.Builder(ctx)
                .setTitle(title)
                .setSubtitle("Cove Up")
                .setNegativeButton("Use PIN or pattern", executor) { _, _ -> onResult(false) }
            if (Build.VERSION.SDK_INT >= 30) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.BIOMETRIC_STRONG,
                )
            }
            builder.build().authenticate(
                CancellationSignal(),
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onResult(true)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onResult(false)
                    }
                },
            )
        } catch (e: Exception) {
            onResult(false)
        }
    }

    fun toggleBiometric(on: Boolean) {
        if (!on) {
            security.biometric = false
            refreshSecurity()
            return
        }
        if (!security.enabled) {
            toast("Set a PIN or pattern first")
            return
        }
        if (!biometricAvailable()) {
            toast("No fingerprint or face is set up on this phone")
            return
        }
        promptBiometric("Turn on fingerprint / face unlock") { ok ->
            if (ok) {
                security.biometric = true
                refreshSecurity()
            }
        }
    }

    fun chooseAutoLock(sec: Int) {
        security.autoLockSec = sec
        refreshSecurity()
    }

    fun chooseSecureScreen(on: Boolean) {
        security.secureScreen = on
        refreshSecurity()
        applySecure()
    }

    private fun applySecure() {
        if (security.secureScreen) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun lockoutSeconds(): Int {
        val left = lockoutUntil - SystemClock.elapsedRealtime()
        return if (left > 0) ((left + 999) / 1000).toInt() else 0
    }

    fun tryPin(pin: String): Boolean {
        if (lockoutSeconds() > 0) return false
        return afterAttempt(security.checkPin(pin))
    }

    fun tryPattern(dots: List<Int>): Boolean {
        if (lockoutSeconds() > 0) return false
        return afterAttempt(security.checkPattern(dots))
    }

    private fun afterAttempt(ok: Boolean): Boolean {
        if (ok) {
            failCount = 0
        } else {
            failCount++
            if (failCount >= 5) {
                failCount = 0
                lockoutUntil = SystemClock.elapsedRealtime() + 15_000L
            }
        }
        return ok
    }

    fun unlock() {
        locked = false
        val shared = pendingShared
        pendingShared = null
        if (shared != null) onSharedIn(shared)
    }

    private fun closeOverlays() {
        menu = null
        confirm = null
        nameRequest = null
        addSheetOpen = false
        securityMenu = null
        backupMenu = null
        folderLockChoice = null
        themeDialog = false
        formatDialog = false
        autoLockDialog = false
        linkRequest = null
        movingFile = null
        movingBulk = null
        passwordRequest = null
        sortDialog = false
        scanSaveStep = 0
        if (importStep != ImportStep.None) cancelImport()
    }

    fun lockNow() {
        if (!security.enabled) return
        closeOverlays()
        gate = null
        unlockedFolders = emptySet()
        stack.removeAll {
            (it is Route.Viewer && (it.temp != null || it.folder in lockedFolders)) ||
                (it is Route.Folder && it.name in lockedFolders)
        }
        endSelect()
        locked = true
    }

    fun onBackground() {
        stopHook?.invoke()
        leftAt = SystemClock.elapsedRealtime()
    }

    fun onForeground() {
        if (security.enabled && !locked && !externalLaunch) {
            val awaySec = (SystemClock.elapsedRealtime() - leftAt) / 1000L
            if (awaySec >= security.autoLockSec) lockNow()
        }
        externalLaunch = false
        maybeAutoBackup()
    }

    // ---------------- backups ----------------

    fun refreshBackups() {
        manualBackups = backupStore.list(backupStore.manualDir).map { BackupInfo(it, false) }
        autoBackups = backupStore.list(backupStore.autoDir).map { BackupInfo(it, true) }
    }

    private fun stamp(): String = SimpleDateFormat("yyyy-MM-dd HH-mm", Locale.US).format(Date())

    fun askCreateBackup() {
        nameRequest = NameRequest(
            title = "Backup name",
            initial = "Backup ${stamp()}",
            okLabel = "Create",
            validate = { n -> if (vault.sanitize(n).isEmpty()) "Enter a name" else null },
            onSave = { n ->
                if (vault.folderDirs().isEmpty()) toast("Nothing to back up yet") else askBackupPassword { pw -> createBackup(n, pw) }
            },
        )
    }

    private fun createBackup(name: String, password: CharArray?) {
        launchIO {
            val f = withContext(Dispatchers.IO) { backupStore.createManual(name, password) }
            refreshBackups()
            toast(if (f != null) "Backup created" else "Couldn't create the backup")
        }
    }

    fun askRenameBackup(b: BackupInfo) {
        nameRequest = NameRequest(
            title = "Rename backup",
            initial = b.name,
            okLabel = "Rename",
            validate = { n ->
                val clean = vault.sanitize(n)
                if (clean.isEmpty()) {
                    "Enter a name"
                } else if (clean != b.name && File(b.file.parentFile, "$clean.zip").exists()) {
                    "A backup with this name already exists"
                } else {
                    null
                }
            },
            onSave = { n ->
                if (backupStore.rename(b.file, n)) refreshBackups() else toast("Couldn't rename")
            },
        )
    }

    fun downloadBackup(b: BackupInfo) {
        pendingSave = b.file
        externalLaunch = true
        launchCreateFile(b.file.name)
    }

    fun askDeleteBackup(b: BackupInfo) {
        confirm = Confirm(
            title = "Delete backup",
            text = "Are you sure you want to delete this?\n\n${b.name}",
            okLabel = "Delete",
            danger = true,
        ) {
            b.file.delete()
            refreshBackups()
            toast("Deleted")
        }
    }

    fun askRestoreBackup(b: BackupInfo) {
        confirm = Confirm(
            title = "Restore backup",
            text = "Restore \"${b.name}\"?\n\nFiles are put back into their folders. Nothing that is already in Cove Up is overwritten.",
            okLabel = "Restore",
            danger = false,
        ) {
            if (b.encrypted) {
                askZipPassword(b.file, deleteAfter = false)
            } else {
                launchIO {
                    val n = withContext(Dispatchers.IO) { b.file.inputStream().use { vault.restoreZip(it) } }
                    refresh()
                    toast("Restored $n file(s)")
                }
            }
        }
    }

    fun restorePick() {
        externalLaunch = true
        launchRestore()
    }

    val autoBackupPaused: Boolean get() = usedBytes > AUTO_BACKUP_LIMIT

    fun chooseAutoBackup(on: Boolean) {
        autoBackupOn = on
        prefs.autoBackup = on
        if (on) maybeAutoBackup()
    }

    /** Once a day, when the app is opened: make an automatic backup (the oldest of 5 is replaced). */
    private fun maybeAutoBackup() {
        if (!autoBackupOn || autoRunning) return
        val now = System.currentTimeMillis()
        if (now - prefs.lastAutoBackup < 24L * 60L * 60L * 1000L) return
        if (vault.allFiles().isEmpty()) return
        if (autoBackupPaused) return
        autoRunning = true
        scope.launch {
            try {
                val f = withContext(Dispatchers.IO) { backupStore.createAuto() }
                if (f != null) {
                    prefs.lastAutoBackup = System.currentTimeMillis()
                    lastAutoBackupAt = prefs.lastAutoBackup
                }
                refreshBackups()
            } finally {
                autoRunning = false
            }
        }
    }

    // ---------------- passwords for single files ----------------

    /** Asks for the file's password and hands over an unlocked temporary copy. */
    fun askDecrypt(f: FileInfo, title: String, message: String, onReady: (File) -> Unit) {
        passwordRequest = PasswordRequest(title, message, "Unlock") { pw, done ->
            scope.launch {
                val dir = File(ctx.cacheDir, "share/u_${System.nanoTime()}").apply { mkdirs() }
                val out = File(dir, f.title)
                val r = withContext(Dispatchers.IO) { FileLock.decrypt(f.file, out, pw.toCharArray()) }
                when (r) {
                    LockResult.OK -> {
                        done(null)
                        onReady(out)
                    }
                    LockResult.WRONG_PASSWORD -> {
                        dir.deleteRecursively()
                        done("Wrong password")
                    }
                    LockResult.BROKEN -> {
                        dir.deleteRecursively()
                        done("This file is damaged")
                    }
                }
            }
        }
    }

    /** Only checks the password (nothing is unlocked). */
    private fun askVerifyFile(file: File, title: String, message: String, okLabel: String, onOk: () -> Unit) {
        passwordRequest = PasswordRequest(title, message, okLabel) { pw, done ->
            scope.launch {
                val ok = withContext(Dispatchers.IO) { FileLock.verify(file, pw.toCharArray()) }
                if (ok) {
                    done(null)
                    onOk()
                } else {
                    done("Wrong password")
                }
            }
        }
    }

    fun askLockFile(f: FileInfo) {
        if (f.locked) return
        passwordRequest = PasswordRequest(
            title = "Lock file",
            message = "Choose a password for \"${f.title}\". If you forget it, the file can never be opened again.",
            okLabel = "Lock",
            confirm = true,
            minLength = 4,
        ) { pw, done ->
            scope.launch {
                val parent = f.file.parentFile
                if (parent == null) {
                    done("Couldn't lock this file")
                    return@launch
                }
                val dest = vault.unique(parent, f.file.name + "." + FileLock.EXT)
                val ok = withContext(Dispatchers.IO) {
                    try {
                        FileLock.encrypt(f.file, dest, pw.toCharArray())
                        f.file.delete()
                        true
                    } catch (e: Exception) {
                        dest.delete()
                        false
                    }
                }
                if (ok) {
                    fixFavourite(keyOf(f), "${f.folder}/${dest.name}")
                    stack.removeAll { it is Route.Viewer && it.folder == f.folder && it.file == f.name }
                    done(null)
                    refresh()
                    toast("File locked")
                } else {
                    done("Couldn't lock this file")
                }
            }
        }
    }

    fun askRemoveFileLock(f: FileInfo) {
        if (!f.locked) return
        passwordRequest = PasswordRequest("Remove lock", "Enter the password to unlock \"${f.title}\" for good.", "Remove lock") { pw, done ->
            scope.launch {
                val parent = f.file.parentFile
                if (parent == null) {
                    done("Couldn't unlock this file")
                    return@launch
                }
                val dest = vault.unique(parent, f.title)
                val r = withContext(Dispatchers.IO) { FileLock.decrypt(f.file, dest, pw.toCharArray()) }
                when (r) {
                    LockResult.OK -> {
                        f.file.delete()
                        fixFavourite(keyOf(f), "${f.folder}/${dest.name}")
                        done(null)
                        refresh()
                        toast("Lock removed")
                    }
                    LockResult.WRONG_PASSWORD -> done("Wrong password")
                    LockResult.BROKEN -> done("This file is damaged")
                }
            }
        }
    }

    fun askChangeFilePassword(f: FileInfo) {
        if (!f.locked) return
        askDecrypt(f, "Change password", "Enter the current password for \"${f.title}\".") { temp ->
            passwordRequest = PasswordRequest(
                title = "New password",
                message = "Choose a new password. If you forget it, the file can never be opened again.",
                okLabel = "Change",
                confirm = true,
                minLength = 4,
            ) { pw, done ->
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        try {
                            val tmpOut = File(f.file.parentFile, f.file.name + ".tmp")
                            FileLock.encrypt(temp, tmpOut, pw.toCharArray())
                            f.file.delete()
                            tmpOut.renameTo(f.file)
                        } catch (e: Exception) {
                            false
                        }
                    }
                    temp.parentFile?.deleteRecursively()
                    if (ok) {
                        done(null)
                        refresh()
                        toast("Password changed")
                    } else {
                        done("Couldn't change the password")
                    }
                }
            }
        }
    }

    // ---------------- folder locks (app PIN / pattern / fingerprint) ----------------

    fun folderHidden(name: String): Boolean = name in lockedFolders && name !in unlockedFolders

    /** The app's own PIN / pattern check (also used by a folder locked in v1.0.4). */
    fun askGate(title: String, onSuccess: () -> Unit) {
        if (!security.enabled) {
            onSuccess()
            return
        }
        gate = Gate(title, onSuccess)
    }

    /** Asks for the folder's OWN PIN, pattern or password. */
    fun askFolderGate(name: String, title: String, onSuccess: () -> Unit) {
        when (security.folderLockType(name)) {
            "pin", "pattern" -> gate = Gate(title, onSuccess, folder = name)
            "password" -> {
                passwordRequest = PasswordRequest(title, "Enter the password for \"$name\".", "Unlock") { pw, done ->
                    scope.launch {
                        val wait = lockoutSeconds()
                        if (wait > 0) {
                            done("Too many tries. Try again in $wait s")
                            return@launch
                        }
                        val ok = withContext(Dispatchers.IO) { security.checkFolderLock(name, pw) }
                        if (afterAttempt(ok)) {
                            done(null)
                            onSuccess()
                        } else {
                            done("Wrong password")
                        }
                    }
                }
            }
            else -> askGate(title, onSuccess)
        }
    }

    fun tryFolderLock(folder: String, secret: String): Boolean {
        if (lockoutSeconds() > 0) return false
        return afterAttempt(security.checkFolderLock(folder, secret))
    }

    /** Runs [block] right away, or after the folder's own lock check when the folder is locked. */
    fun guardFolder(name: String, block: () -> Unit) {
        if (folderHidden(name)) {
            askFolderGate(name, "Unlock \"$name\"") {
                unlockedFolders = unlockedFolders + name
                block()
            }
        } else {
            block()
        }
    }

    fun openFolder(name: String) = guardFolder(name) { push(Route.Folder(name)) }

    /** "Lock folder": first choose PIN, pattern or password. */
    fun lockFolder(name: String) {
        folderLockChoice = name
    }

    fun askChangeFolderLock(name: String) {
        askFolderGate(name, "Change the lock of \"$name\"") { folderLockChoice = name }
    }

    fun startFolderLock(name: String, type: String) {
        folderLockChoice = null
        when (type) {
            "pin" -> push(Route.SetupFolderPin(name))
            "pattern" -> push(Route.SetupFolderPattern(name))
            else -> passwordRequest = PasswordRequest(
                title = "Folder password",
                message = "Choose a password for \"$name\". If you forget it, you can't open the folder.",
                okLabel = "Lock",
                confirm = true,
                minLength = 4,
            ) { pw, done ->
                saveFolderLock(name, "password", pw)
                done(null)
            }
        }
    }

    fun saveFolderLock(name: String, type: String, secret: String) {
        security.setFolderLock(name, type, secret)
        lockedFolders = lockedFolders + name
        security.lockedFolders = lockedFolders
        unlockedFolders = unlockedFolders - name
        stack.removeAll { (it is Route.Folder && it.name == name) || (it is Route.Viewer && it.folder == name) }
        toast("Folder locked")
    }

    fun askRemoveFolderLock(name: String) {
        askFolderGate(name, "Remove lock from \"$name\"") {
            security.clearFolderLock(name)
            lockedFolders = lockedFolders - name
            security.lockedFolders = lockedFolders
            unlockedFolders = unlockedFolders - name
            toast("Lock removed")
        }
    }

    private fun renameFolderState(old: String, newName: String) {
        favourites = favourites.map { if (it.startsWith("$old/")) "$newName/" + it.removePrefix("$old/") else it }.toSet()
        prefs.favourites = favourites
        if (old in lockedFolders) {
            security.renameFolderLock(old, newName)
            lockedFolders = lockedFolders - old + newName
            security.lockedFolders = lockedFolders
        }
        if (old in unlockedFolders) unlockedFolders = unlockedFolders - old + newName
    }

    /** Files for the Files tab: a locked folder never shows up here (only inside the folder itself). */
    fun visibleFiles(): List<FileInfo> = allFiles.filter { it.folder !in lockedFolders }

    // ---------------- favourites, sorting ----------------

    fun keyOf(f: FileInfo): String = "${f.folder}/${f.name}"

    fun isFavourite(f: FileInfo): Boolean = keyOf(f) in favourites

    fun toggleFavourite(f: FileInfo) {
        val k = keyOf(f)
        favourites = if (k in favourites) favourites - k else favourites + k
        prefs.favourites = favourites
        toast(if (k in favourites) "Added to favourites" else "Removed from favourites")
    }

    private fun fixFavourite(oldKey: String, newKey: String?) {
        if (oldKey !in favourites) return
        favourites = if (newKey == null) favourites - oldKey else favourites - oldKey + newKey
        prefs.favourites = favourites
    }

    fun favouriteFiles(): List<FileInfo> =
        sortFiles(allFiles.filter { keyOf(it) in favourites && it.folder !in lockedFolders })

    fun sortFiles(list: List<FileInfo>): List<FileInfo> {
        val cmp: Comparator<FileInfo> = when (sortKey) {
            0 -> Comparator { a, b -> a.title.compareTo(b.title, ignoreCase = true) }
            2 -> Comparator { a, b -> a.size.compareTo(b.size) }
            else -> Comparator { a, b -> a.modified.compareTo(b.modified) }
        }
        val sorted = list.sortedWith(cmp)
        return if (sortDesc) sorted.reversed() else sorted
    }

    fun sortFolders(list: List<FolderInfo>): List<FolderInfo> {
        val cmp: Comparator<FolderInfo> = when (sortKey) {
            0 -> Comparator { a, b -> a.name.compareTo(b.name, ignoreCase = true) }
            2 -> Comparator { a, b -> a.bytes.compareTo(b.bytes) }
            else -> Comparator { a, b -> a.modified.compareTo(b.modified) }
        }
        val sorted = list.sortedWith(cmp)
        return if (sortDesc) sorted.reversed() else sorted
    }

    fun chooseSort(key: Int) {
        if (key == sortKey) {
            sortDesc = !sortDesc
        } else {
            sortKey = key
            sortDesc = key != 0
        }
        prefs.sortKey = sortKey
        prefs.sortDesc = sortDesc
    }

    fun toggleGrid() {
        gridView = !gridView
        prefs.gridView = gridView
    }

    // ---------------- selecting many files ----------------

    fun startSelect(f: FileInfo, pool: List<FileInfo>) {
        selectionPool = pool
        selecting = true
        selectedKeys = setOf(keyOf(f))
    }

    fun toggleSelect(f: FileInfo) {
        val k = keyOf(f)
        selectedKeys = if (k in selectedKeys) selectedKeys - k else selectedKeys + k
        if (selectedKeys.isEmpty()) selecting = false
    }

    fun selectAll() {
        selectedKeys = selectionPool.map { keyOf(it) }.toSet()
    }

    fun endSelect() {
        if (selecting || selectedKeys.isNotEmpty()) {
            selecting = false
            selectedKeys = emptySet()
        }
    }

    fun selectedFiles(): List<FileInfo> = allFiles.filter { keyOf(it) in selectedKeys }

    fun bulkMove() {
        val list = selectedFiles()
        if (list.isNotEmpty()) movingBulk = list
    }

    fun bulkShare() {
        val all = selectedFiles()
        val ok = all.filter { !it.locked }
        if (ok.isEmpty()) {
            toast(if (all.isEmpty()) "Nothing selected" else "Locked files can't be shared in bulk")
            return
        }
        val skipped = all.size - ok.size
        confirm = Confirm(
            title = "Share files",
            text = "Are you sure you want to share these ${ok.size} files?" +
                (if (skipped > 0) "\n\n$skipped locked file(s) are left out." else ""),
            okLabel = "Share",
            danger = false,
        ) {
            sendFiles(ok.map { it.file })
            endSelect()
        }
    }

    fun bulkDelete() {
        val all = selectedFiles()
        val ok = all.filter { !it.locked }
        if (ok.isEmpty()) {
            toast(if (all.isEmpty()) "Nothing selected" else "Locked files must be deleted one by one")
            return
        }
        val skipped = all.size - ok.size
        confirm = Confirm(
            title = "Delete files",
            text = "Are you sure you want to delete this?\n\n${ok.size} files go to the trash for ${TrashStore.KEEP_DAYS} days." +
                (if (skipped > 0) "\n\n$skipped locked file(s) are left out. Delete them one by one." else ""),
            okLabel = "Delete",
            danger = true,
        ) {
            ok.forEach { trashFile(it, quiet = true) }
            endSelect()
            toast("Moved ${ok.size} to the trash")
        }
    }

    fun sendFiles(files: List<File>) {
        externalLaunch = true
        try {
            val uris = ArrayList<Uri>(files.map { FileProvider.getUriForFile(ctx, authority, it) })
            val i = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(i, "Share"))
        } catch (e: Exception) {
            toast("Couldn't share these")
        }
    }

    // ---------------- trash ----------------

    fun refreshTrash() {
        trashItems = trashStore.list()
    }

    fun askRestoreTrash(item: TrashItem) {
        if (item.locked) {
            askVerifyFile(item.file, "Restore locked file", "Enter the password to restore \"${item.title}\".", "Restore") { restoreTrash(item) }
        } else {
            restoreTrash(item)
        }
    }

    private fun restoreTrash(item: TrashItem) {
        val f = trashStore.restore(item)
        refresh()
        refreshTrash()
        toast(if (f != null) "Restored to ${item.folder}" else "Couldn't restore")
    }

    fun askDeleteForever(item: TrashItem) {
        confirm = Confirm(
            title = "Delete forever",
            text = "Are you sure you want to delete this?\n\n${item.title} can't be brought back.",
            okLabel = "Delete forever",
            danger = true,
        ) {
            trashStore.delete(item)
            refreshTrash()
            toast("Deleted")
        }
    }

    fun askEmptyTrash() {
        if (trashItems.isEmpty()) {
            toast("The trash is empty")
            return
        }
        confirm = Confirm(
            title = "Empty trash",
            text = "Are you sure you want to delete this?\n\nEverything in the trash (${trashItems.size} files) is removed for good.",
            okLabel = "Empty trash",
            danger = true,
        ) {
            trashStore.empty()
            refreshTrash()
            toast("Trash emptied")
        }
    }

    fun freeBytes(): Long = try {
        ctx.filesDir.usableSpace
    } catch (e: Exception) {
        0L
    }

    // ---------------- scan documents ----------------

    fun startScan() {
        scanCapture = true
        takePhoto(null)
    }

    fun startScanPick() {
        scanPick = true
        pickFiles(null)
    }

    private fun addScanPage(file: File) {
        val dir = File(ctx.cacheDir, "scan").apply { mkdirs() }
        val keep = File(dir, "p_${System.nanoTime()}.jpg")
        if (!file.renameTo(keep)) {
            file.copyTo(keep, overwrite = true)
            file.delete()
        }
        scanPages = scanPages + ScanPage(keep)
        scanIndex = scanPages.lastIndex
        if (stack.lastOrNull() !is Route.Scan) push(Route.Scan)
    }

    private fun addScanPictures(uris: List<Uri>) {
        launchIO {
            val added = withContext(Dispatchers.IO) {
                val dir = File(ctx.cacheDir, "scan").apply { mkdirs() }
                val list = ArrayList<File>()
                for (u in uris) {
                    val name = vault.nameWithExt(u, vault.displayName(u))
                    if (kindOf(name) != Kind.IMAGE) continue
                    val f = File(dir, "p_${System.nanoTime()}.jpg")
                    try {
                        val input = ctx.contentResolver.openInputStream(u) ?: continue
                        input.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                        list.add(f)
                    } catch (e: Exception) {
                        f.delete()
                    }
                }
                list
            }
            if (added.isEmpty()) {
                toast("Pick pictures to scan")
                return@launchIO
            }
            scanPages = scanPages + added.map { ScanPage(it) }
            scanIndex = scanPages.size - added.size
            if (stack.lastOrNull() !is Route.Scan) push(Route.Scan)
        }
    }

    private fun updateScan(index: Int, change: (ScanPage) -> ScanPage) {
        val p = scanPages.getOrNull(index) ?: return
        val list = scanPages.toMutableList()
        list[index] = change(p)
        scanPages = list
    }

    fun setScanCorner(index: Int, corner: Int, x: Float, y: Float) = updateScan(index) { p ->
        val c = p.corners.toMutableList()
        c[corner * 2] = x.coerceIn(0f, 1f)
        c[corner * 2 + 1] = y.coerceIn(0f, 1f)
        p.copy(corners = c)
    }

    fun setScanFilter(index: Int, filter: Int) = updateScan(index) { it.copy(filter = filter) }

    fun rotateScan(index: Int) = updateScan(index) { it.copy(corners = ScanPage.DEFAULT_CORNERS, rot = (it.rot + 1) % 4) }

    fun removeScanPage(index: Int) {
        val p = scanPages.getOrNull(index) ?: return
        p.file.delete()
        scanPages = scanPages.filterIndexed { i, _ -> i != index }
        scanIndex = scanIndex.coerceAtMost((scanPages.size - 1).coerceAtLeast(0))
        if (scanPages.isEmpty()) stack.removeAll { it is Route.Scan }
    }

    fun askCancelScan() {
        if (scanPages.isEmpty()) {
            cancelScan()
        } else {
            confirm = Confirm(
                title = "Discard scan",
                text = "Are you sure you want to discard these ${scanPages.size} page(s)?",
                okLabel = "Discard",
                danger = true,
            ) { cancelScan() }
        }
    }

    private fun cancelScan() {
        scanPages.forEach { it.file.delete() }
        scanPages = emptyList()
        scanIndex = 0
        scanSaveStep = 0
        stack.removeAll { it is Route.Scan }
    }

    fun askSaveScan() {
        if (scanPages.isNotEmpty()) scanSaveStep = 1
    }

    fun chooseScanFolder(name: String) {
        scanFolder = name
        scanSaveStep = 2
    }

    fun chooseScanFormat(pdf: Boolean) {
        scanAsPdf = pdf
        scanSaveStep = 0
        nameRequest = NameRequest(
            title = "Name the scan",
            initial = "Scan ${stamp()}",
            okLabel = "Save",
            validate = { n -> if (vault.sanitize(n).isEmpty()) "Enter a name" else null },
            onSave = { n -> finishScan(n) },
        )
    }

    private fun finishScan(name: String) {
        val folderName = scanFolder ?: return
        val pages = scanPages
        val asPdf = scanAsPdf
        launchIO {
            val result = withContext(Dispatchers.IO) {
                val dir = vault.folder(folderName)
                val base = vault.sanitize(name).ifEmpty { "Scan" }
                if (asPdf) {
                    val b = PdfBuilder()
                    for (p in pages) {
                        val bmp = Scan.render(vault, p, 2400)
                        if (bmp != null) {
                            b.addBitmap(bmp)
                            bmp.recycle()
                        }
                    }
                    if (b.pageCount == 0) {
                        b.close()
                        null
                    } else {
                        val out = vault.unique(dir, "$base.pdf")
                        b.write(out)
                        out.name
                    }
                } else {
                    var n = 0
                    for ((i, p) in pages.withIndex()) {
                        val bmp = Scan.render(vault, p, 3000)
                        if (bmp != null) {
                            val out = vault.unique(dir, if (pages.size == 1) "$base.jpg" else "$base ${i + 1}.jpg")
                            out.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                            bmp.recycle()
                            n++
                        }
                    }
                    if (n > 0) "$n picture(s)" else null
                }
            }
            pages.forEach { it.file.delete() }
            scanPages = emptyList()
            scanIndex = 0
            stack.removeAll { it is Route.Scan }
            refresh()
            toast(if (result != null) "Saved $result" else "Couldn't save the scan")
        }
    }

    // ---------------- misc ----------------

    fun copyText(label: String, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        toast("Copied")
    }

    fun printFile(f: FileInfo) {
        when (f.kind) {
            Kind.PDF -> startPrint(f.file, f.name)
            Kind.IMAGE -> launchIO {
                val pdf = withContext(Dispatchers.IO) {
                    vault.imageToPdfFile(f.file, File(ctx.cacheDir, "share"))
                }
                if (pdf != null) startPrint(pdf, f.name) else toast("Couldn't prepare this for printing")
            }
            Kind.DOC, Kind.TEXT -> {
                if (f.kind == Kind.DOC && f.file.extension.lowercase() != "docx") {
                    toast("Printing isn't available for this file type")
                } else {
                    launchIO {
                        val pdf = withContext(Dispatchers.IO) {
                            vault.printablePdf(f.file, File(ctx.cacheDir, "share"))
                        }
                        if (pdf != null) startPrint(pdf, f.name) else toast("Couldn't prepare this for printing")
                    }
                }
            }
            else -> toast("Printing isn't available for this file type")
        }
    }

    private fun startPrint(file: File, name: String) {
        externalLaunch = true
        try {
            val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
            pm.print(name, FilePrintAdapter(file, name), null)
        } catch (e: Exception) {
            toast("Printing isn't available")
        }
    }

    fun askOpenUrl(what: String, url: String) {
        linkRequest = LinkRequest(
            title = "Open $what?",
            text = "Do you want to open it?\n\n$url",
            url = url,
        )
    }

    fun buildNumber(): Long = try {
        PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))
    } catch (e: Exception) {
        1L
    }

    fun openUrl(url: String) {
        externalLaunch = true
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            toast("No app found to open this link")
        }
    }

    fun versionName(): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0.0"
    } catch (e: Exception) {
        "1.0.0"
    }
}
