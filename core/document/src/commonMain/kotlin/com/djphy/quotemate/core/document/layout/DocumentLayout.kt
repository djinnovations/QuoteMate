package com.djphy.quotemate.core.document.layout

import com.djphy.quotemate.core.document.template.DocumentStyle
import com.djphy.quotemate.core.document.template.HeaderStyle
import com.djphy.quotemate.core.document.template.TableColumn
import com.djphy.quotemate.core.document.template.TableLayout
import com.djphy.quotemate.core.domain.calc.balanceDue
import com.djphy.quotemate.core.domain.calc.measurementDetail
import com.djphy.quotemate.core.domain.calc.specification
import com.djphy.quotemate.core.domain.calc.totals
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.format
import com.djphy.quotemate.core.domain.model.formatLong
import com.djphy.quotemate.core.domain.model.formatPercent

/** "Tax invoice" is a legal term, so an unregistered seller's bill is headed "Invoice". */
fun documentTitle(document: SalesDocument, business: BusinessProfile): String = when {
    document.type == DocumentType.Quotation -> "QUOTATION"
    business.isGstRegistered -> "TAX INVOICE"
    else -> "INVOICE"
}

/** Turns a document into pages of drawing commands. Pure, so it can be tested and previewed without a PDF engine. */
class DocumentLayout(private val measure: TextMeasure) {
    fun layout(document: SalesDocument, business: BusinessProfile, style: DocumentStyle): List<DocumentPage> =
        LayoutPass(measure, document, business, style).run()
}

private const val MARGIN = 40f
private const val BOTTOM = PAGE_HEIGHT - 56f
private const val INK = 0xFF191C1E
private const val MUTED = 0xFF5B5E6B
private const val HAIRLINE = 0xFFD5D7E0
private const val WHITE = 0xFFFFFFFF
private const val CELL_GAP = 6f

private class LayoutPass(
    private val measure: TextMeasure,
    private val document: SalesDocument,
    private val business: BusinessProfile,
    private val style: DocumentStyle,
) {
    private val pages = mutableListOf(mutableListOf<DrawOp>())
    private val right = PAGE_WIDTH - MARGIN
    private val contentWidth = right - MARGIN
    private val tableLayout = TableLayout.forLines(document.lines)
    private var y = MARGIN

    fun run(): List<DocumentPage> {
        header()
        parties()
        table()
        totals()
        footer()
        return pages.mapIndexed { index, ops ->
            DocumentPage(ops + pageNumber(index + 1, pages.size))
        }
    }

    private fun header() {
        val title = documentTitle(document, business)
        val band = style.header == HeaderStyle.Band
        val nameColor = if (band) WHITE else style.accent
        val subColor = if (band) WHITE else MUTED
        val nameWidth = contentWidth - 170f
        val name = wrap(business.name.ifBlank { "Your business" }, 20f, true, nameWidth)
        val details = listOf(
            business.address,
            business.phone.let { if (it.isBlank()) "" else "Phone: $it" },
            business.gstin.let { if (it.isBlank()) "" else "GSTIN: $it" },
        ).filter { it.isNotBlank() }.flatMap { wrap(it, 9f, false, nameWidth) }
        val leftHeight = name.size * 24f + details.size * 13f
        val height = maxOf(leftHeight, 62f)

        if (band) rect(0f, 0f, PAGE_WIDTH, MARGIN + height + 14f, style.accent)
        var left = y + 18f
        name.forEach { text(it, MARGIN, left, 20f, true, nameColor); left += 24f }
        left -= 6f
        details.forEach { text(it, MARGIN, left, 9f, false, subColor); left += 13f }

        text(title, right, y + 16f, 14f, true, nameColor, TextAlignment.End)
        text(document.number, right, y + 34f, 11f, true, subColor, TextAlignment.End)
        text(document.issuedOn.formatLong(), right, y + 48f, 9f, false, subColor, TextAlignment.End)
        if (document.type == DocumentType.Quotation) {
            text("Valid for ${document.validDays} days", right, y + 61f, 9f, false, subColor, TextAlignment.End)
        }
        y += height + 14f
        if (style.header == HeaderStyle.Rule) rect(MARGIN, y - 4f, contentWidth, 2f, style.accent)
        y += 18f
    }

    private fun parties() {
        val label = if (document.type == DocumentType.Quotation) "PREPARED FOR" else "BILL TO"
        val customer = document.customer
        val details = listOf(
            customer.phone,
            customer.gstin.let { if (it.isBlank()) "" else "GSTIN: $it" },
        ).filter { it.isNotBlank() }
        val name = wrap(customer.name, 13f, true, contentWidth - 24f)
        val height = 24f + name.size * 17f + details.size * 13f + 6f
        rect(MARGIN, y, contentWidth, height, style.tint)
        var line = y + 17f
        text(label, MARGIN + 12f, line, 8f, true, style.accent)
        line += 17f
        name.forEach { text(it, MARGIN + 12f, line, 13f, true, INK); line += 17f }
        line -= 3f
        details.forEach { text(it, MARGIN + 12f, line, 9f, false, MUTED); line += 13f }
        y += height + 18f
    }

    private class Cell(val column: TableColumn, val x: Float, val width: Float)

    private fun table() {
        val itemColumn = TableColumn("Item & specification", 4f) { it.name }
        val columns = listOf(itemColumn) + tableLayout.columns + TableLayout.RateAndAmount
        val totalWeight = columns.map { it.weight }.sum()
        var x = MARGIN
        val cells = columns.map { column ->
            val width = contentWidth * column.weight / totalWeight
            Cell(column, x, width).also { x += width }
        }
        tableHeader(cells)
        document.lines.forEachIndexed { index, line -> row(index + 1, line, cells) }
        document.charges.filter { it.enabled }.forEach { charge ->
            ensureSpace(24f, cells)
            text(charge.name, MARGIN + CELL_GAP, y + 15f, 10f, true, INK)
            text(charge.amount.format(""), right - CELL_GAP, y + 15f, 9.5f, false, INK, TextAlignment.End)
            y += 24f
            rect(MARGIN, y, contentWidth, 0.6f, HAIRLINE)
        }
        y += 12f
    }

    private fun tableHeader(cells: List<Cell>) {
        rect(MARGIN, y, contentWidth, 22f, style.accent)
        cells.forEach { cell -> cellText(cell, cell.column.title, y + 14.5f, 8.5f, true, WHITE) }
        y += 22f
    }

    private fun row(number: Int, line: LineItem, cells: List<Cell>) {
        val item = cells.first()
        val width = item.width - 2 * CELL_GAP
        val name = wrap("$number. ${line.name}", 10f, true, width)
        val code = listOf(
            line.code.let { if (it.isBlank()) "" else "Code $it" },
            line.hsnCode.let { if (it.isBlank()) "" else "HSN/SAC $it" },
        ).filter { it.isNotBlank() }.joinToString(" • ")
        // The quantity table has no size columns, so sizes and coverage go under the item name.
        val size = if (tableLayout == TableLayout.Quantities && line.measurement !is Measurement.Count) {
            line.measurementDetail
        } else {
            ""
        }
        val details = listOf(size, line.specification.ifBlank { line.description }, code)
            .filter { it.isNotBlank() }
            .flatMap { wrap(it, 8f, false, width) }
        val values = cells.drop(1).map { it to wrap(it.column.value(line), 9.5f, false, it.width - 2 * CELL_GAP) }
        val height = maxOf(
            name.size * 13f + details.size * 11f,
            values.maxOf { it.second.size } * 12f,
        ) + 12f

        ensureSpace(height, cells)
        var baseline = y + 15f
        name.forEach { text(it, item.x + CELL_GAP, baseline, 10f, true, INK); baseline += 13f }
        baseline -= 1f
        details.forEach { text(it, item.x + CELL_GAP, baseline, 8f, false, MUTED); baseline += 11f }
        values.forEach { (cell, lines) ->
            lines.forEachIndexed { index, value -> cellText(cell, value, y + 15f + index * 12f, 9.5f, false, INK) }
        }
        y += height
        rect(MARGIN, y, contentWidth, 0.6f, HAIRLINE)
    }

    private fun cellText(cell: Cell, value: String, baseline: Float, size: Float, bold: Boolean, color: Long) {
        if (cell.column.alignEnd) {
            text(value, cell.x + cell.width - CELL_GAP, baseline, size, bold, color, TextAlignment.End)
        } else {
            text(value, cell.x + CELL_GAP, baseline, size, bold, color)
        }
    }

    private fun totals() {
        val totals = document.totals
        val rows = buildList {
            add("Sub total" to totals.subTotal)
            totals.taxLines.forEach { tax ->
                val on = "on ${tax.taxable.format()}"
                if (document.interState) {
                    add("IGST ${formatPercent(tax.basisPoints)} $on" to tax.igst)
                } else {
                    add("CGST ${formatPercent(tax.basisPoints / 2)} $on" to tax.cgst)
                    add("SGST ${formatPercent(tax.basisPoints / 2)} $on" to tax.sgst)
                }
            }
            if (!totals.roundOff.isZero) add("Round off" to totals.roundOff)
        }
        ensureSpace(rows.size * 16f + 40f)
        rows.forEach { (label, amount) -> totalRow(label, amount) }
        y += 4f
        rect(PAGE_WIDTH / 2, y, right - PAGE_WIDTH / 2, 28f, style.accent)
        text("Grand total", PAGE_WIDTH / 2 + CELL_GAP, y + 18.5f, 11f, true, WHITE)
        text(totals.grandTotal.format(), right - CELL_GAP, y + 18.5f, 13f, true, WHITE, TextAlignment.End)
        y += 36f
        if (document.type == DocumentType.Invoice && document.amountPaid.isPositive) {
            ensureSpace(40f)
            totalRow("Received", document.amountPaid)
            totalRow("Balance due", document.balanceDue, bold = true)
        }
        y += 14f
    }

    private fun totalRow(label: String, amount: Money, bold: Boolean = false) {
        text(label, PAGE_WIDTH / 2 + CELL_GAP, y + 11f, 9f, bold, if (bold) INK else MUTED)
        text(amount.format(), right - CELL_GAP, y + 11f, 9.5f, bold, INK, TextAlignment.End)
        y += 16f
    }

    private fun footer() {
        val bank = listOf(
            business.bankName,
            business.accountNumber.let { if (it.isBlank()) "" else "A/C $it" },
            business.ifsc.let { if (it.isBlank()) "" else "IFSC $it" },
        ).filter { it.isNotBlank() }.joinToString(" • ")
        section("Bank details", bank)
        section("Terms", business.terms)
        ensureSpace(60f)
        y += 34f
        text("For ${business.name.ifBlank { "your business" }}", right, y, 9f, true, INK, TextAlignment.End)
        text("Authorised signatory", right, y + 13f, 8f, false, MUTED, TextAlignment.End)
        y += 13f
    }

    private fun section(title: String, body: String) {
        if (body.isBlank()) return
        val lines = body.lines().flatMap { wrap(it, 9f, false, contentWidth) }
        ensureSpace(16f + 13f)
        text(title, MARGIN, y + 10f, 9f, true, style.accent)
        y += 14f
        lines.forEach {
            ensureSpace(13f)
            text(it, MARGIN, y + 10f, 9f, false, MUTED)
            y += 13f
        }
        y += 8f
    }

    /** Starts a new page when [height] doesn't fit, repeating the table header inside the table. */
    private fun ensureSpace(height: Float, tableCells: List<Cell>? = null) {
        if (y + height <= BOTTOM) return
        pages += mutableListOf<DrawOp>()
        y = MARGIN
        if (tableCells != null) tableHeader(tableCells)
    }

    private fun pageNumber(page: Int, count: Int) = DrawOp.Text(
        "${document.number} • Page $page of $count", right, PAGE_HEIGHT - 28f, 8f, false, MUTED, TextAlignment.End,
    )

    private fun text(
        value: String,
        x: Float,
        baseline: Float,
        size: Float,
        bold: Boolean,
        color: Long,
        alignment: TextAlignment = TextAlignment.Start,
    ) {
        if (value.isNotEmpty()) pages.last() += DrawOp.Text(value, x, baseline, size, bold, color, alignment)
    }

    private fun rect(x: Float, y: Float, width: Float, height: Float, color: Long) {
        pages.last() += DrawOp.Rect(x, y, width, height, color)
    }

    /** Breaks on spaces, and inside a word only when the word alone is too wide. */
    private fun wrap(value: String, size: Float, bold: Boolean, width: Float): List<String> {
        fun fits(candidate: String) = measure.width(candidate, size, bold) <= width
        val lines = mutableListOf<String>()
        var current = ""
        value.split(' ').filter { it.isNotEmpty() }.forEach { word ->
            val joined = if (current.isEmpty()) word else "$current $word"
            if (fits(joined)) {
                current = joined
                return@forEach
            }
            if (current.isNotEmpty()) lines += current
            current = word
            while (current.length > 1 && !fits(current)) {
                var end = current.length - 1
                while (end > 1 && !fits(current.take(end))) end--
                lines += current.take(end)
                current = current.drop(end)
            }
        }
        if (current.isNotEmpty() || lines.isEmpty()) lines += current
        return lines
    }
}
