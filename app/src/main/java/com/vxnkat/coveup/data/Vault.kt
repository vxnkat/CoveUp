package com.vxnkat.coveup.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.exifinterface.media.ExifInterface
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.max

enum class Kind { IMAGE, GIF, VIDEO, PDF, DOC, TEXT, OTHER }

/** How an imported image is stored. ASK = show the "Save image as" box every time. */
enum class ImageFormat(val key: String, val label: String, val ext: String?) {
    ASK("ask", "Ask me", null),
    SAME("same", "Same format", null),
    PDF("pdf", "PDF", "pdf"),
    JPEG("jpeg", "JPEG", "jpeg"),
    JPG("jpg", "JPG", "jpg"),
    PNG("png", "PNG", "png"),
    DOCX("docx", "DOCX", "docx");

    companion object {
        fun fromKey(k: String?): ImageFormat = entries.firstOrNull { it.key == k } ?: ASK
    }
}

fun kindOf(name: String): Kind = when (name.substringAfterLast('.', "").lowercase()) {
    "png", "jpg", "jpeg", "webp", "bmp", "heic", "heif" -> Kind.IMAGE
    "gif" -> Kind.GIF
    "mp4", "m4v", "mov", "3gp", "webm", "mkv" -> Kind.VIDEO
    "pdf" -> Kind.PDF
    "docx", "doc", "odt" -> Kind.DOC
    "txt", "md", "csv", "json", "xml", "log" -> Kind.TEXT
    else -> Kind.OTHER
}

fun mimeOf(name: String): String {
    val ext = name.substringAfterLast('.', "").lowercase()
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
}

fun fmtSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}

class FolderInfo(val name: String, val count: Int, val bytes: Long, val modified: Long = 0L)

class FileInfo(val folder: String, val file: File) {
    /** Name on disk. A locked file ends with ".cvl". */
    val name: String get() = file.name
    val locked: Boolean get() = FileLock.isLocked(file.name)
    /** The name people see (without the ".cvl" of a locked file). */
    val title: String get() = FileLock.plainName(file.name)
    val kind: Kind get() = kindOf(title)
    val size: Long get() = file.length()
    val modified: Long get() = file.lastModified()
}

/**
 * Everything lives in the app-private folder  app > data > files > vault > <folder name> > <file>.
 * Nothing leaves the phone unless the user shares / backs up on purpose.
 */
class Vault(private val ctx: Context) {

    val root: File = File(ctx.filesDir, "vault").apply { mkdirs() }

    fun folder(name: String): File = File(root, name).apply { mkdirs() }

    fun folderDirs(): List<File> =
        (root.listFiles { f -> f.isDirectory } ?: emptyArray()).sortedBy { it.name.lowercase() }

    fun filesIn(dir: File): List<File> =
        (dir.listFiles { f -> f.isFile } ?: emptyArray()).sortedByDescending { it.lastModified() }

    fun folderInfos(): List<FolderInfo> = folderDirs().map { d ->
        val fs = filesIn(d)
        FolderInfo(d.name, fs.size, fs.sumOf { it.length() }, d.lastModified())
    }

    fun allFiles(): List<FileInfo> =
        folderDirs().flatMap { d -> filesIn(d).map { FileInfo(d.name, it) } }
            .sortedByDescending { it.modified }

    fun totalBytes(): Long = allFiles().sumOf { it.size }

    fun sanitize(raw: String): String =
        raw.trim().replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_").trim('.', ' ').take(60)

    fun exists(name: String): Boolean = File(root, sanitize(name)).exists()

    fun createFolder(raw: String): File? {
        val n = sanitize(raw)
        if (n.isEmpty()) return null
        val f = File(root, n)
        if (f.exists()) return null
        return if (f.mkdirs()) f else null
    }

    fun renameFolder(old: String, raw: String): Boolean {
        val n = sanitize(raw)
        if (n.isEmpty()) return false
        val target = File(root, n)
        if (target.exists()) return false
        return File(root, old).renameTo(target)
    }

    fun deleteFolder(name: String): Boolean = File(root, name).deleteRecursively()

    fun renameFile(file: File, raw: String): Boolean {
        var n = sanitize(raw)
        if (n.isEmpty()) return false
        if (!n.contains('.') && file.extension.isNotEmpty()) n += "." + file.extension
        val target = File(file.parentFile, n)
        if (target.exists()) return false
        return file.renameTo(target)
    }

    /** Moves a file to another folder. Returns the new file, or null if it failed. */
    fun moveFile(file: File, toFolder: String): File? {
        val dir = folder(toFolder)
        if (dir.absolutePath == file.parentFile?.absolutePath) return file
        val target = unique(dir, file.name)
        return if (file.renameTo(target)) target else null
    }

    fun unique(dir: File, name: String): File {
        var f = File(dir, name)
        if (!f.exists()) return f
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var i = 1
        while (f.exists()) {
            f = File(dir, if (ext.isEmpty()) "$base ($i)" else "$base ($i).$ext")
            i++
        }
        return f
    }

    fun displayName(uri: Uri): String {
        if (uri.scheme == "file") return File(uri.path ?: "file").name
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (i >= 0) {
                        val n = c.getString(i)
                        if (!n.isNullOrBlank()) return n
                    }
                }
            }
        } catch (_: Exception) {
        }
        return "file_${System.currentTimeMillis()}"
    }

    /** Adds a missing extension using the MIME type (some pickers give names without one). */
    fun nameWithExt(uri: Uri, name: String): String {
        if (name.contains('.')) return name
        val mime = try { ctx.contentResolver.getType(uri) } catch (_: Exception) { null }
        val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        return if (ext != null) "$name.$ext" else name
    }

    /** Copies one picked file into [dir]; images are converted first if [fmt] asks for it. */
    fun importFile(uri: Uri, name: String, dir: File, fmt: ImageFormat): File? {
        try {
            dir.mkdirs()
            if (kindOf(name) == Kind.IMAGE) {
                val base = sanitize(name.substringBeforeLast('.')).ifEmpty { "image" }
                when (fmt) {
                    ImageFormat.PDF -> {
                        val bmp = decode(uri, 2000) ?: return null
                        val out = unique(dir, "$base.pdf")
                        bitmapToPdf(bmp, out)
                        bmp.recycle()
                        return out
                    }
                    ImageFormat.JPEG, ImageFormat.JPG -> {
                        val bmp = decode(uri, 3600) ?: return null
                        val out = unique(dir, "$base.${fmt.ext}")
                        val flat = flatten(bmp)
                        out.outputStream().use { flat.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                        bmp.recycle()
                        return out
                    }
                    ImageFormat.PNG -> {
                        val bmp = decode(uri, 3600) ?: return null
                        val out = unique(dir, "$base.png")
                        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        bmp.recycle()
                        return out
                    }
                    ImageFormat.DOCX -> {
                        val bmp = decode(uri, 2400) ?: return null
                        val out = unique(dir, "$base.docx")
                        bitmapToDocx(bmp, out)
                        bmp.recycle()
                        return out
                    }
                    else -> {}
                }
            }
            val out = unique(dir, sanitize(name).ifEmpty { "file" })
            val input = ctx.contentResolver.openInputStream(uri) ?: return null
            input.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
            return out
        } catch (_: Exception) {
            return null
        }
    }

    /** Makes a temporary PDF of an image (used for printing). */
    fun imageToPdfFile(src: File, dir: File): File? {
        return try {
            dir.mkdirs()
            val bmp = decode(Uri.fromFile(src), 2000) ?: return null
            val out = File(dir, "print_${System.currentTimeMillis()}.pdf")
            bitmapToPdf(bmp, out)
            bmp.recycle()
            out
        } catch (_: Exception) {
            null
        }
    }

    /** JPEG has no transparency, so put the picture on white first. */
    private fun flatten(bmp: Bitmap): Bitmap {
        if (!bmp.hasAlpha()) return bmp
        val b = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.WHITE)
        c.drawBitmap(bmp, 0f, 0f, null)
        return b
    }

    // ---------- one file out of many ----------

    class MergeResult(val file: File?, val used: Int, val skipped: Int)

    private fun readTextUri(uri: Uri): String? {
        val input = ctx.contentResolver.openInputStream(uri) ?: return null
        return input.bufferedReader().use { r ->
            val buf = CharArray(300_000)
            val n = r.read(buf)
            if (n > 0) String(buf, 0, n) else ""
        }
    }

    private fun copyToCache(uri: Uri, ext: String): File? {
        val input = ctx.contentResolver.openInputStream(uri) ?: return null
        val tmp = File(ctx.cacheDir, "merge_${System.nanoTime()}$ext")
        input.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
        return tmp
    }

    /** Pictures, PDFs, Word and text files become pages of ONE pdf. */
    fun mergeToPdf(items: List<Pair<Uri, String>>, dir: File, rawName: String): MergeResult {
        val b = PdfBuilder()
        var used = 0
        var skipped = 0
        for ((uri, name) in items) {
            var ok = false
            try {
                when (kindOf(name)) {
                    Kind.IMAGE, Kind.GIF -> {
                        val bmp = decode(uri, 2000)
                        if (bmp != null) {
                            b.addBitmap(bmp)
                            bmp.recycle()
                            ok = true
                        }
                    }
                    Kind.PDF -> {
                        val pfd = ctx.contentResolver.openFileDescriptor(uri, "r")
                        if (pfd != null) {
                            pfd.use { b.addPdf(it) }
                            ok = true
                        }
                    }
                    Kind.DOC -> {
                        if (name.substringAfterLast('.', "").lowercase() == "docx") {
                            val tmp = copyToCache(uri, ".docx")
                            if (tmp != null) {
                                val d = readDocx(tmp)
                                tmp.delete()
                                for (img in d.images) {
                                    b.addBitmap(img)
                                    img.recycle()
                                }
                                if (d.text.isNotBlank()) b.addText(d.text)
                                ok = d.text.isNotBlank() || d.images.isNotEmpty()
                            }
                        }
                    }
                    Kind.TEXT -> {
                        val t = readTextUri(uri)
                        if (!t.isNullOrBlank()) {
                            b.addText(t)
                            ok = true
                        }
                    }
                    Kind.VIDEO, Kind.OTHER -> {}
                }
            } catch (_: Exception) {
                ok = false
            }
            if (ok) used++ else skipped++
        }
        if (b.pageCount == 0) {
            b.close()
            return MergeResult(null, used, skipped)
        }
        dir.mkdirs()
        val base = sanitize(rawName).ifEmpty { "Combined" }
        val out = unique(dir, "$base.pdf")
        return try {
            b.write(out)
            MergeResult(out, used, skipped)
        } catch (_: Exception) {
            MergeResult(null, used, skipped)
        }
    }

    /** Only for pictures: one Word file with a picture on every page. */
    fun mergeToDocx(items: List<Pair<Uri, String>>, dir: File, rawName: String): MergeResult {
        val imgs = ArrayList<DocxImage>()
        var skipped = 0
        for ((uri, name) in items) {
            if (kindOf(name) != Kind.IMAGE) {
                skipped++
                continue
            }
            val bmp = decode(uri, 2400)
            if (bmp == null) {
                skipped++
                continue
            }
            imgs.add(docxImage(bmp))
            bmp.recycle()
        }
        if (imgs.isEmpty()) return MergeResult(null, 0, skipped)
        dir.mkdirs()
        val base = sanitize(rawName).ifEmpty { "Combined" }
        val out = unique(dir, "$base.docx")
        return try {
            writeDocx(imgs, out)
            MergeResult(out, imgs.size, skipped)
        } catch (_: Exception) {
            MergeResult(null, imgs.size, skipped)
        }
    }

    /** A temporary PDF of a Word or text file, so it can be printed. */
    fun printablePdf(src: File, dir: File): File? {
        return try {
            dir.mkdirs()
            val b = PdfBuilder()
            when (kindOf(src.name)) {
                Kind.DOC -> {
                    val d = readDocx(src)
                    for (img in d.images) {
                        b.addBitmap(img)
                        img.recycle()
                    }
                    if (d.text.isNotBlank()) b.addText(d.text)
                }
                Kind.TEXT -> {
                    val t = src.bufferedReader().use { r ->
                        val buf = CharArray(300_000)
                        val n = r.read(buf)
                        if (n > 0) String(buf, 0, n) else ""
                    }
                    if (t.isNotBlank()) b.addText(t)
                }
                else -> {}
            }
            if (b.pageCount == 0) {
                b.close()
                return null
            }
            val out = File(dir, "print_${System.currentTimeMillis()}.pdf")
            b.write(out)
            out
        } catch (_: Exception) {
            null
        }
    }

    private fun bitmapToDocx(bmp: Bitmap, out: File) {
        writeDocx(listOf(docxImage(bmp)), out)
    }

    private class DocxImage(val jpeg: ByteArray, val cx: Long, val cy: Long)

    private fun docxImage(bmp: Bitmap): DocxImage {
        val jpg = ByteArrayOutputStream()
        flatten(bmp).compress(Bitmap.CompressFormat.JPEG, 90, jpg)
        var w = 5486400L // 6 inches in EMU
        var h = w * bmp.height / bmp.width
        val maxH = 7772400L // 8.5 inches
        if (h > maxH) {
            h = maxH
            w = h * bmp.width / bmp.height
        }
        return DocxImage(jpg.toByteArray(), w, h)
    }

    private fun writeDocx(images: List<DocxImage>, out: File) {
        val xmlHead = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
        val relNs = "http://schemas.openxmlformats.org/package/2006/relationships"
        val types = xmlHead +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Default Extension=\"jpg\" ContentType=\"image/jpeg\"/>" +
            "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" +
            "</Types>"
        val rels = xmlHead +
            "<Relationships xmlns=\"$relNs\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>" +
            "</Relationships>"
        val docRels = StringBuilder(xmlHead)
        docRels.append("<Relationships xmlns=\"$relNs\">")
        val body = StringBuilder()
        for ((i, img) in images.withIndex()) {
            val n = i + 1
            docRels.append("<Relationship Id=\"rId$n\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/image$n.jpg\"/>")
            body.append("<w:p>")
            if (i > 0) body.append("<w:pPr><w:pageBreakBefore/></w:pPr>")
            body.append("<w:r><w:drawing>")
            body.append("<wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\">")
            body.append("<wp:extent cx=\"${img.cx}\" cy=\"${img.cy}\"/>")
            body.append("<wp:docPr id=\"$n\" name=\"Picture $n\"/>")
            body.append("<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
            body.append("<pic:pic><pic:nvPicPr><pic:cNvPr id=\"$n\" name=\"image$n.jpg\"/><pic:cNvPicPr/></pic:nvPicPr>")
            body.append("<pic:blipFill><a:blip r:embed=\"rId$n\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>")
            body.append("<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"${img.cx}\" cy=\"${img.cy}\"/></a:xfrm>")
            body.append("<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>")
            body.append("</a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>")
        }
        docRels.append("</Relationships>")
        val doc = xmlHead +
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" " +
            "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" " +
            "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" " +
            "xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<w:body>" + body.toString() +
            "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/>" +
            "<w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1134\" w:header=\"708\" w:footer=\"708\" w:gutter=\"0\"/>" +
            "</w:sectPr></w:body></w:document>"
        ZipOutputStream(BufferedOutputStream(out.outputStream())).use { z ->
            fun put(name: String, bytes: ByteArray) {
                z.putNextEntry(ZipEntry(name))
                z.write(bytes)
                z.closeEntry()
            }
            put("[Content_Types].xml", types.toByteArray())
            put("_rels/.rels", rels.toByteArray())
            put("word/document.xml", doc.toByteArray())
            put("word/_rels/document.xml.rels", docRels.toString().toByteArray())
            for ((i, img) in images.withIndex()) put("word/media/image${i + 1}.jpg", img.jpeg)
        }
    }

    /** A picture from the start of a video (for thumbnails). */
    fun videoFrame(file: File, maxDim: Int): Bitmap? {
        return try {
            val r = android.media.MediaMetadataRetriever()
            try {
                r.setDataSource(file.absolutePath)
                val frame = r.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return null
                val big = max(frame.width, frame.height)
                if (big <= maxDim) {
                    frame
                } else {
                    val k = maxDim.toFloat() / big
                    Bitmap.createScaledBitmap(frame, (frame.width * k).toInt().coerceAtLeast(1), (frame.height * k).toInt().coerceAtLeast(1), true)
                }
            } finally {
                r.release()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decode(uri: Uri, maxDim: Int): Bitmap? {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            val orientation = try {
                ctx.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            val m = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
                else -> return bmp
            }
            val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            if (rotated != bmp) bmp.recycle()
            return rotated
        } catch (_: Exception) {
            return null
        }
    }

    private fun bitmapToPdf(bmp: Bitmap, out: File) {
        val pw = 595
        val ph = max(1, (pw.toFloat() * bmp.height / bmp.width).toInt())
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, 1).create())
            page.canvas.drawBitmap(bmp, null, Rect(0, 0, pw, ph), Paint(Paint.FILTER_BITMAP_FLAG))
            doc.finishPage(page)
            out.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    // ---------- backup / restore ----------

    fun zipFolder(name: String, out: OutputStream) {
        ZipOutputStream(BufferedOutputStream(out)).use { z -> addDir(z, File(root, name), name) }
    }

    fun zipAll(out: OutputStream) {
        ZipOutputStream(BufferedOutputStream(out)).use { z ->
            folderDirs().forEach { addDir(z, it, it.name) }
        }
    }

    private fun addDir(z: ZipOutputStream, dir: File, prefix: String) {
        val fs = dir.listFiles { f -> f.isFile }
        if (fs.isNullOrEmpty()) {
            z.putNextEntry(ZipEntry("$prefix/"))
            z.closeEntry()
            return
        }
        for (f in fs) {
            z.putNextEntry(ZipEntry("$prefix/${f.name}"))
            f.inputStream().use { it.copyTo(z) }
            z.closeEntry()
        }
    }

    // ---------- password-protected ZIPs (standard AES-256 zip, opens in 7-Zip too) ----------

    private fun addDirEncrypted(z: net.lingala.zip4j.io.outputstream.ZipOutputStream, dir: File, prefix: String) {
        val fs = dir.listFiles { f -> f.isFile } ?: return
        for (f in fs) {
            val p = net.lingala.zip4j.model.ZipParameters()
            p.compressionMethod = net.lingala.zip4j.model.enums.CompressionMethod.DEFLATE
            p.isEncryptFiles = true
            p.encryptionMethod = net.lingala.zip4j.model.enums.EncryptionMethod.AES
            p.aesKeyStrength = net.lingala.zip4j.model.enums.AesKeyStrength.KEY_STRENGTH_256
            p.fileNameInZip = "$prefix/${f.name}"
            z.putNextEntry(p)
            f.inputStream().use { it.copyTo(z) }
            z.closeEntry()
        }
    }

    fun zipAllEncrypted(out: OutputStream, password: CharArray) {
        net.lingala.zip4j.io.outputstream.ZipOutputStream(out, password).use { z ->
            folderDirs().forEach { addDirEncrypted(z, it, it.name) }
        }
    }

    fun zipFolderEncrypted(name: String, out: OutputStream, password: CharArray) {
        net.lingala.zip4j.io.outputstream.ZipOutputStream(out, password).use { z ->
            addDirEncrypted(z, File(root, name), name)
        }
    }

    fun isEncryptedZip(file: File): Boolean = try {
        net.lingala.zip4j.ZipFile(file).isEncrypted
    } catch (e: Exception) {
        false
    }

    /** Returns the number of restored files, or -1 when the password is wrong. */
    fun restoreEncryptedZip(file: File, password: CharArray): Int {
        var count = 0
        try {
            file.inputStream().use { fin ->
                net.lingala.zip4j.io.inputstream.ZipInputStream(fin, password).use { zin ->
                    var h = zin.nextEntry
                    while (h != null) {
                        val parts = h.fileName.split('/').filter { it.isNotBlank() }
                        if (!h.isDirectory && parts.isNotEmpty()) {
                            val folderName = if (parts.size > 1) sanitize(parts.first()).ifEmpty { "Restored" } else "Restored"
                            val fileName = sanitize(parts.last()).ifEmpty { "file" }
                            val out = unique(folder(folderName), fileName)
                            out.outputStream().use { zin.copyTo(it) }
                            count++
                        }
                        h = zin.nextEntry
                    }
                }
            }
        } catch (e: net.lingala.zip4j.exception.ZipException) {
            return if (count == 0) -1 else count
        }
        return count
    }

    /** Restores a Cove Up backup (or any zip of folders). Returns number of files restored. */
    fun restoreZip(input: java.io.InputStream): Int {
        var count = 0
        ZipInputStream(input).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                val parts = e.name.split('/').filter { it.isNotBlank() }
                if (e.isDirectory) {
                    if (parts.isNotEmpty()) folder(sanitize(parts.first()).ifEmpty { "Restored" })
                } else if (parts.isNotEmpty()) {
                    val folderName = if (parts.size > 1) sanitize(parts.first()).ifEmpty { "Restored" } else "Restored"
                    val fileName = sanitize(parts.last()).ifEmpty { "file" }
                    val out = unique(folder(folderName), fileName)
                    out.outputStream().use { zin.copyTo(it) }
                    count++
                }
                zin.closeEntry()
                e = zin.nextEntry
            }
        }
        return count
    }
}
