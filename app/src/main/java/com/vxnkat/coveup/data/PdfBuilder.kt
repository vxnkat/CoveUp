package com.vxnkat.coveup.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import kotlin.math.max

/** Builds one PDF out of pictures, text and the pages of other PDFs. */
class PdfBuilder {
    private val doc = PdfDocument()
    var pageCount = 0
        private set

    /** One picture = one page (page width is A4, height follows the picture). */
    fun addBitmap(bmp: Bitmap) {
        val pw = 595
        val ph = max(1, (pw.toFloat() * bmp.height / bmp.width).toInt())
        pageCount++
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageCount).create())
        page.canvas.drawBitmap(bmp, null, Rect(0, 0, pw, ph), Paint(Paint.FILTER_BITMAP_FLAG))
        doc.finishPage(page)
    }

    /** Plain text on A4 pages. */
    fun addText(text: String) {
        val pageW = 595
        val pageH = 842
        val margin = 48
        val width = pageW - 2 * margin
        val usable = pageH - 2 * margin
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.BLACK
        paint.textSize = 11f
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setLineSpacing(2f, 1f)
            .build()
        var line = 0
        while (line < layout.lineCount) {
            val top = layout.getLineTop(line)
            var end = line
            while (end < layout.lineCount && layout.getLineBottom(end) - top <= usable) end++
            if (end == line) end = line + 1
            pageCount++
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageCount).create())
            val c = page.canvas
            c.save()
            c.translate(margin.toFloat(), (margin - top).toFloat())
            c.clipRect(0f, top.toFloat(), width.toFloat(), layout.getLineBottom(end - 1).toFloat())
            layout.draw(c)
            c.restore()
            doc.finishPage(page)
            line = end
        }
    }

    /** Every page of another PDF, saved as a picture. */
    fun addPdf(pfd: ParcelFileDescriptor) {
        val r = PdfRenderer(pfd)
        try {
            for (i in 0 until r.pageCount) {
                val p = r.openPage(i)
                try {
                    val w = 1240
                    val h = max(1, (w.toFloat() * p.height / p.width).toInt())
                    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    b.eraseColor(Color.WHITE)
                    p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    addBitmap(b)
                    b.recycle()
                } finally {
                    p.close()
                }
            }
        } finally {
            r.close()
        }
    }

    fun write(out: File) {
        try {
            out.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    fun close() {
        doc.close()
    }
}
