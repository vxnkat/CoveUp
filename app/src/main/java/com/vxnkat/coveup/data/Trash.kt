package com.vxnkat.coveup.data

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties

class TrashItem(val dir: File, val file: File, val folder: String, val name: String, val deletedAt: Long) {
    val locked: Boolean get() = FileLock.isLocked(name)
    val title: String get() = FileLock.plainName(name)
    val kind: Kind get() = kindOf(title)
    val size: Long get() = file.length()
    /** Days that are left before the file is removed for good. */
    fun daysLeft(): Int {
        val left = TrashStore.KEEP_DAYS - ((System.currentTimeMillis() - deletedAt) / DAY).toInt()
        return left.coerceAtLeast(0)
    }

    companion object {
        private const val DAY = 24L * 60L * 60L * 1000L
    }
}

/** Deleted files wait here for 30 days. app > data > files > trash > <id> > file + meta. */
class TrashStore(ctx: Context, private val vault: Vault) {
    val root: File = File(ctx.filesDir, "trash").apply { mkdirs() }
    private var counter = 0

    fun add(file: File, folder: String): Boolean {
        return try {
            val dir = File(root, "${System.currentTimeMillis()}-${counter++}")
            dir.mkdirs()
            val target = File(dir, file.name)
            if (!file.renameTo(target)) {
                file.inputStream().use { i -> target.outputStream().use { o -> i.copyTo(o) } }
                file.delete()
            }
            val p = Properties()
            p.setProperty("folder", folder)
            p.setProperty("name", file.name)
            p.setProperty("deletedAt", System.currentTimeMillis().toString())
            FileOutputStream(File(dir, "meta.properties")).use { p.store(it, null) }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun list(): List<TrashItem> {
        val dirs = root.listFiles { f -> f.isDirectory } ?: return emptyList()
        val out = ArrayList<TrashItem>()
        for (d in dirs) {
            try {
                val p = Properties()
                FileInputStream(File(d, "meta.properties")).use { p.load(it) }
                val name = p.getProperty("name") ?: continue
                val f = File(d, name)
                if (!f.exists()) continue
                out.add(
                    TrashItem(
                        d, f,
                        p.getProperty("folder") ?: "Restored",
                        name,
                        p.getProperty("deletedAt")?.toLongOrNull() ?: d.lastModified(),
                    ),
                )
            } catch (e: Exception) {
                // damaged entry: ignore
            }
        }
        return out.sortedByDescending { it.deletedAt }
    }

    fun restore(item: TrashItem): File? {
        return try {
            val dest = vault.unique(vault.folder(item.folder), item.name)
            if (!item.file.renameTo(dest)) {
                item.file.inputStream().use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
            }
            item.dir.deleteRecursively()
            dest
        } catch (e: Exception) {
            null
        }
    }

    fun delete(item: TrashItem) {
        item.dir.deleteRecursively()
    }

    fun empty() {
        root.listFiles()?.forEach { it.deleteRecursively() }
    }

    fun purgeOld(): Int {
        var n = 0
        val limit = System.currentTimeMillis() - KEEP_DAYS * 24L * 60L * 60L * 1000L
        for (item in list()) {
            if (item.deletedAt < limit) {
                item.dir.deleteRecursively()
                n++
            }
        }
        return n
    }

    fun totalBytes(): Long = list().sumOf { it.size }

    companion object {
        const val KEEP_DAYS = 30
    }
}
