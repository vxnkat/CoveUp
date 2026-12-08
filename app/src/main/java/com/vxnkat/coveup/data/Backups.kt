package com.vxnkat.coveup.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipFile

class BackupInfo(val file: File, val auto: Boolean) {
    val name: String get() = file.name.removeSuffix(".zip")
    val size: Long get() = file.length()
    val modified: Long get() = file.lastModified()
    val fileCount: Int = countFiles(file)
    val encrypted: Boolean = isEncrypted(file)
}

private fun isEncrypted(f: File): Boolean = try {
    net.lingala.zip4j.ZipFile(f).isEncrypted
} catch (e: Exception) {
    false
}

private fun countFiles(f: File): Int = try {
    ZipFile(f).use { z -> z.entries().asSequence().count { !it.isDirectory } }
} catch (e: Exception) {
    0
}

/**
 * Backups live in the app's hidden private storage (app > data > files > backups),
 * separate from the vault itself, so a backup never ends up inside another backup.
 */
class BackupStore(ctx: Context, private val vault: Vault) {
    private val base = File(ctx.filesDir, "backups")
    val manualDir = File(base, "manual").apply { mkdirs() }
    val autoDir = File(base, "auto").apply { mkdirs() }

    fun list(dir: File): List<File> =
        (dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") } ?: emptyArray())
            .sortedByDescending { it.lastModified() }

    fun createManual(rawName: String, password: CharArray? = null): File? {
        val name = vault.sanitize(rawName).ifEmpty { "Backup" }
        return writeZip(vault.unique(manualDir, "$name.zip"), password)
    }

    /** Keeps at most [MAX_AUTO] automatic backups: the oldest one is replaced by the new one. */
    fun createAuto(): File? {
        val oldestFirst = list(autoDir).sortedBy { it.lastModified() }
        var count = oldestFirst.size
        for (f in oldestFirst) {
            if (count < MAX_AUTO) break
            f.delete()
            count--
        }
        val stamp = SimpleDateFormat("yyyy-MM-dd HH-mm", Locale.US).format(Date())
        return writeZip(vault.unique(autoDir, "Auto backup $stamp.zip"))
    }

    fun rename(file: File, rawName: String): Boolean {
        val n = vault.sanitize(rawName)
        if (n.isEmpty()) return false
        val target = File(file.parentFile, "$n.zip")
        if (target.exists()) return target.absolutePath == file.absolutePath
        return file.renameTo(target)
    }

    private fun writeZip(target: File, password: CharArray? = null): File? {
        return try {
            val tmp = File(target.parentFile, target.name + ".tmp")
            tmp.outputStream().use {
                if (password != null && password.isNotEmpty()) vault.zipAllEncrypted(it, password) else vault.zipAll(it)
            }
            if (tmp.renameTo(target)) target else {
                tmp.delete()
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        const val MAX_AUTO = 5
    }
}
