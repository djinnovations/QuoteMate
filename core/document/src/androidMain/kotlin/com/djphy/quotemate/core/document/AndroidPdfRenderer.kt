package com.djphy.quotemate.core.document

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.djphy.quotemate.core.document.layout.DocumentPage
import com.djphy.quotemate.core.document.layout.DrawOp
import com.djphy.quotemate.core.document.layout.PAGE_HEIGHT
import com.djphy.quotemate.core.document.layout.PAGE_WIDTH
import com.djphy.quotemate.core.document.layout.PdfRenderer
import com.djphy.quotemate.core.document.layout.TextAlignment
import com.djphy.quotemate.core.document.layout.TextMeasure
import java.io.ByteArrayOutputStream

internal class AndroidPdfRenderer : PdfRenderer {
    override val textMeasure = TextMeasure { text, size, bold -> textPaint(size, bold).measureText(text) }

    override fun render(pages: List<DocumentPage>): ByteArray {
        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { index, page ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), index + 1).create()
                val target = pdf.startPage(info)
                page.ops.forEach { op ->
                    when (op) {
                        is DrawOp.Rect -> target.canvas.drawRect(
                            op.x, op.y, op.x + op.width, op.y + op.height,
                            Paint().apply { color = op.color.toInt() },
                        )
                        is DrawOp.Text -> target.canvas.drawText(
                            op.text, op.x, op.baseline,
                            textPaint(op.size, op.bold).apply {
                                color = op.color.toInt()
                                textAlign = if (op.alignment == TextAlignment.End) Paint.Align.RIGHT else Paint.Align.LEFT
                            },
                        )
                    }
                }
                pdf.finishPage(target)
            }
            return ByteArrayOutputStream().also(pdf::writeTo).toByteArray()
        } finally {
            pdf.close()
        }
    }

    private fun textPaint(size: Float, bold: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
}
