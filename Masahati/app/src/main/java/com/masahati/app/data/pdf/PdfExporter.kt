package com.masahati.app.data.pdf

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.ui.components.plainText
import java.io.OutputStream

/**
 * Exports notes to a real PDF file using Android's PdfDocument API
 * (no WebView, no print dialog needed). Long notes paginate automatically.
 */
object PdfExporter {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 48

    fun export(notes: List<NoteEntity>, out: OutputStream) {
        val doc = PdfDocument()
        val titlePaint = Paint().apply {
            textSize = 20f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true
        }
        val metaPaint = Paint().apply { textSize = 11f; color = 0xFF666666.toInt() }
        val bodyPaint = Paint().apply { textSize = 13f; isAntiAlias = true }

        var pageNum = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0f

        fun newPage() {
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page!!.canvas
            y = MARGIN.toFloat()
        }
        fun ensureSpace(h: Float) {
            if (y + h > PAGE_H - MARGIN) { page?.let { doc.finishPage(it) }; newPage() }
        }
        fun drawWrapped(text: String, paint: Paint) {
            val lineH = paint.textSize * 1.5f
            val maxWidth = (PAGE_W - MARGIN * 2).toFloat()
            text.split("\n").forEach { para ->
                var current = ""
                para.split(" ").forEach { word ->
                    val test = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(test) <= maxWidth) {
                        current = test
                    } else {
                        if (current.isNotEmpty()) {
                            ensureSpace(lineH)
                            canvas!!.drawText(current, MARGIN.toFloat(), y, paint)
                            y += lineH
                        }
                        current = word
                    }
                }
                if (current.isNotEmpty()) {
                    ensureSpace(lineH)
                    canvas!!.drawText(current, MARGIN.toFloat(), y, paint)
                    y += lineH
                }
            }
        }

        newPage()
        canvas!!.drawText("مساحتي — تصدير الملاحظات", MARGIN.toFloat(), y, titlePaint)
        y += 30f
        canvas!!.drawText("عدد الملاحظات: ${notes.size}", MARGIN.toFloat(), y, metaPaint)
        y += 36f

        notes.forEach { note ->
            ensureSpace(60f)
            titlePaint.textSize = 17f
            drawWrapped(note.title.ifBlank { "ملاحظة بدون عنوان" }, titlePaint)
            y += 6f
            metaPaint.textSize = 11f
            val meta = "الحالة: ${note.status}" + (if (note.category.isNotBlank()) " · التصنيف: ${note.category}" else "")
            ensureSpace(20f)
            canvas!!.drawText(meta, MARGIN.toFloat(), y, metaPaint)
            y += 20f
            bodyPaint.textSize = 13f
            drawWrapped(plainText(note.content).ifBlank { "(لا نص في هذه الملاحظة)" }, bodyPaint)
            y += 28f
        }

        page?.let { doc.finishPage(it) }
        doc.writeTo(out)
        doc.close()
    }
}
