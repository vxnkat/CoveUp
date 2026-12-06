package com.vxnkat.coveup.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.zip.ZipFile

class DocxData(val text: String, val images: List<Bitmap>)

/** A .docx is a zip: text lives in word/document.xml, pictures in word/media/. */
fun readDocx(file: File): DocxData {
    return try {
        ZipFile(file).use { z ->
            val sb = StringBuilder()
            val entry = z.getEntry("word/document.xml")
            if (entry != null) {
                val xml = z.getInputStream(entry).bufferedReader().use { it.readText() }
                val para = Regex("<w:p[ >].*?</w:p>", RegexOption.DOT_MATCHES_ALL)
                val token = Regex("<w:t(?:\\s[^>]*)?>(.*?)</w:t>|<w:tab/>|<w:br/>", RegexOption.DOT_MATCHES_ALL)
                for (p in para.findAll(xml)) {
                    for (m in token.findAll(p.value)) {
                        when {
                            m.value.startsWith("<w:tab") -> sb.append('\t')
                            m.value.startsWith("<w:br") -> sb.append('\n')
                            else -> sb.append(unescapeXml(m.groupValues[1]))
                        }
                    }
                    sb.append("\n\n")
                }
            }
            val images = ArrayList<Bitmap>()
            val names = z.entries().toList()
                .map { it.name }
                .filter { it.startsWith("word/media/") && kindOf(it) == Kind.IMAGE }
                .sorted()
            for (n in names.take(12)) {
                val bytes = z.getInputStream(z.getEntry(n)).use { it.readBytes() }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.let { images.add(it) }
            }
            DocxData(sb.toString().trim(), images)
        }
    } catch (e: Exception) {
        DocxData("", emptyList())
    }
}

private fun unescapeXml(s: String): String =
    s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")
