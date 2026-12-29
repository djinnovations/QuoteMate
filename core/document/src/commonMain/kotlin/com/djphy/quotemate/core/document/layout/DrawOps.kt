package com.djphy.quotemate.core.document.layout

/** A4 in PDF points (1/72 inch). */
const val PAGE_WIDTH = 595f
const val PAGE_HEIGHT = 842f

enum class TextAlignment { Start, End }

/** Colours are ARGB. Text is positioned by its baseline; for [TextAlignment.End], [Text.x] is the right edge. */
sealed interface DrawOp {
    data class Text(
        val text: String,
        val x: Float,
        val baseline: Float,
        val size: Float,
        val bold: Boolean,
        val color: Long,
        val alignment: TextAlignment,
    ) : DrawOp

    data class Rect(val x: Float, val y: Float, val width: Float, val height: Float, val color: Long) : DrawOp
}

data class DocumentPage(val ops: List<DrawOp>)

/** Measures text with the same font the platform draws with. */
fun interface TextMeasure {
    fun width(text: String, size: Float, bold: Boolean): Float
}

/** Draws laid-out pages into a PDF file. The only part of document generation that is platform code. */
interface PdfRenderer {
    val textMeasure: TextMeasure
    fun render(pages: List<DocumentPage>): ByteArray
}
