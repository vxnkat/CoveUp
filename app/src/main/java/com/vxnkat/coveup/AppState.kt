package com.vxnkat.coveup

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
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
import com.vxnkat.coveup.data.FilePrintAdapter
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
}

sealed interface MenuTarget {
    data class FolderMenu(val name: String) : MenuTarget
    data class FileMenu(val folder: String, val file: String) : MenuTarget
}

class Incoming(val uri: Uri, val name: String, val temp: File? = null)

enum class ImportStep { None, Folder, Format }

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

    val thumbs = object : LruCache<String, Bitmap>(80) {}

    init {
        refresh()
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
        launchCreateZip("$name.zip")
    }

    fun backupAll() {
        pendingZip = ""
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
        presetFolder = null
        onPicked(uris)
    }

    private fun beginImport(items: List<Incoming>, preset: String?) {
        if (items.isEmpty()) return
        incoming = items
        chosenFolder = preset
        advanceImport()
    }

    private fun advanceImport() {
        if (chosenFolder == null) {
            importStep = ImportStep.Folder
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
            else -> toast("Printing isn't available for this file type")
        }
    }

    private fun startPrint(file: File, name: String) {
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
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode
    } catch (e: Exception) {
        1L
    }

    fun openUrl(url: String) {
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
