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
import com.vxnkat.coveup.data.FilePrintAdapter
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
    data class Viewer(val folder: String, val file: String) : Route
    data object About : Route
    data object Coffee : Route
    data object Backups : Route
    data object SetupPin : Route
    data object SetupPattern : Route
}

sealed interface MenuTarget {
    data class FolderMenu(val name: String) : MenuTarget
    data class FileMenu(val folder: String, val file: String) : MenuTarget
}

class Incoming(val uri: Uri, val name: String, val temp: File? = null)

enum class ImportStep { None, Choice, Folder, Format, MergeConfirm, MergeFormat }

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

    private val ctx: Context = activity
    val vault = Vault(ctx)
    private val prefs = Prefs(ctx)
    val security = Security(ctx)
    val backupStore = BackupStore(ctx, vault)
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
    var backupMenu by mutableStateOf<BackupInfo?>(null)
    var showTour by mutableStateOf(false)
    var showWhatsNew by mutableStateOf(false)
    var autoLockDialog by mutableStateOf(false)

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

    val thumbs = object : LruCache<String, Bitmap>(80) {}

    // true when an older version of Cove Up was already used on this phone
    private val returningUser = prefs.hasAnyKey() || vault.folderDirs().isNotEmpty()

    init {
        refresh()
        refreshBackups()
        applySecure()
        val code = buildNumber().toInt()
        val seen = prefs.lastSeenVersion
        if (seen == 0 && !returningUser) {
            showTour = true          // brand-new install: show the tour
        } else if (seen < code) {
            showWhatsNew = true      // updated app: show what is new, top right
        }
    }

    fun finishTour() {
        showTour = false
        showWhatsNew = false
        prefs.lastSeenVersion = buildNumber().toInt()
    }

    fun dismissWhatsNew() {
        showWhatsNew = false
        prefs.lastSeenVersion = buildNumber().toInt()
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

    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }

    fun open(folder: String, file: String) = push(Route.Viewer(folder, file))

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

    fun askRenameFolder(old: String) {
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
                    for (i in stack.indices) {
                        val r = stack[i]
                        if (r is Route.Folder && r.name == old) stack[i] = Route.Folder(newName)
                        if (r is Route.Viewer && r.folder == old) stack[i] = Route.Viewer(newName, r.file)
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

    fun askDeleteFolder(name: String) {
        confirm = Confirm(
            title = "Delete folder",
            text = "Are you sure you want to delete this?\n\n$name and everything inside it will be removed from this phone.",
            okLabel = "Delete",
            danger = true,
        ) {
            vault.deleteFolder(name)
            stack.removeAll { (it is Route.Folder && it.name == name) || (it is Route.Viewer && it.folder == name) }
            refresh()
            toast("Deleted")
        }
    }

    fun askShareFolder(name: String) {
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
    fun backupFolder(name: String) {
        pendingZip = name
        externalLaunch = true
        launchCreateZip("$name.zip")
    }

    fun backupAll() {
        pendingZip = ""
        externalLaunch = true
        launchCreateZip("CoveUp-backup-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.zip")
    }

    fun onZipTarget(uri: Uri?) {
        val src = pendingZip
        pendingZip = null
        if (uri == null || src == null) return
        launchIO {
            withContext(Dispatchers.IO) {
                val out = ctx.contentResolver.openOutputStream(uri) ?: error("no stream")
                out.use { if (src.isEmpty()) vault.zipAll(it) else vault.zipFolder(src, it) }
            }
            toast("Backup saved")
        }
    }

    fun restore(uri: Uri?) {
        if (uri == null) return
        launchIO {
            val n = withContext(Dispatchers.IO) {
                val input = ctx.contentResolver.openInputStream(uri) ?: error("no stream")
                input.use { vault.restoreZip(it) }
            }
            refresh()
            toast("Restored $n file(s)")
        }
    }

    // ---------------- files ----------------

    fun askDeleteFile(f: FileInfo) {
        confirm = Confirm(
            title = "Delete file",
            text = "Are you sure you want to delete this?\n\n${f.name}",
            okLabel = "Delete",
            danger = true,
        ) {
            f.file.delete()
            stack.removeAll { it is Route.Viewer && it.folder == f.folder && it.file == f.name }
            refresh()
            toast("Deleted")
        }
    }

    fun askShareFile(f: FileInfo) {
        confirm = Confirm(
            title = "Share file",
            text = "Are you sure you want to share this file?\n\n${f.name}",
            okLabel = "Share",
            danger = false,
        ) { sendFile(f.file, mimeOf(f.name)) }
    }

    fun askRenameFile(f: FileInfo) {
        nameRequest = NameRequest(
            title = "Rename file",
            initial = f.file.nameWithoutExtension,
            okLabel = "Rename",
            validate = { n -> if (vault.sanitize(n).isEmpty()) "Enter a name" else null },
            onSave = { n ->
                if (vault.renameFile(f.file, n)) {
                    refresh()
                    stack.removeAll { it is Route.Viewer && it.folder == f.folder && it.file == f.name }
                } else toast("Couldn't rename")
            },
        )
    }

    fun moveFileTo(folder: String) {
        val f = movingFile ?: return
        movingFile = null
        if (vault.moveFile(f.file, folder)) {
            stack.removeAll { it is Route.Viewer && it.folder == f.folder && it.file == f.name }
            refresh()
            toast("Moved to $folder")
        } else toast("Couldn't move")
    }

    fun saveFileToDevice(f: FileInfo) {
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
        if (ok && f.exists() && f.length() > 0) {
            beginImport(listOf(Incoming(Uri.fromFile(f), f.name, f)), presetFolder)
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
            Kind.IMAGE, Kind.PDF, Kind.TEXT -> true
            Kind.DOC -> it.name.substringAfterLast('.', "").lowercase() == "docx"
            Kind.OTHER -> false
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
            startMergeFormat()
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
            unlock()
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
        themeDialog = false
        formatDialog = false
        autoLockDialog = false
        linkRequest = null
        movingFile = null
        if (importStep != ImportStep.None) cancelImport()
    }

    fun lockNow() {
        if (!security.enabled) return
        closeOverlays()
        locked = true
    }

    fun onBackground() {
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
            onSave = { n -> createBackup(n) },
        )
    }

    private fun createBackup(name: String) {
        if (vault.folderDirs().isEmpty()) {
            toast("Nothing to back up yet")
            return
        }
        launchIO {
            val f = withContext(Dispatchers.IO) { backupStore.createManual(name) }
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
            launchIO {
                val n = withContext(Dispatchers.IO) { b.file.inputStream().use { vault.restoreZip(it) } }
                refresh()
                toast("Restored $n file(s)")
            }
        }
    }

    fun restorePick() {
        externalLaunch = true
        launchRestore()
    }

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
