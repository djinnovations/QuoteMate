package com.djphy.quotemate.core.document.template

import com.djphy.quotemate.core.domain.calc.amount
import com.djphy.quotemate.core.domain.calc.areaOf
import com.djphy.quotemate.core.domain.calc.billedQuantity
import com.djphy.quotemate.core.domain.calc.describeBoxes
import com.djphy.quotemate.core.domain.calc.quantityLabel
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.model.format

/** One column of the items table. [weight] shares out the page width. */
class TableColumn(
    val title: String,
    val weight: Float,
    val alignEnd: Boolean = false,
    val value: (LineItem) -> String,
)

/** Which measurements the items table shows. Picked from what is on the document. */
enum class TableLayout(val columns: List<TableColumn>) {
    /** Windows, doors, wardrobes: size and area side by side. */
    Sizes(
        listOf(
            TableColumn("Size (mm)", 1.5f) { line ->
                (line.measurement as? Measurement.Dimensions)?.let { "${it.widthMm} × ${it.heightMm}" }.orEmpty()
            },
            TableColumn("Nos", 0.6f, alignEnd = true) { line ->
                (line.measurement as? Measurement.Dimensions)?.count?.toString().orEmpty()
            },
            TableColumn("Sq.Ft", 1f, alignEnd = true) { it.billedQuantity.format() },
        ),
    ),

    /** Tiles and stone: boxes, pieces and coverage. */
    Boxes(
        listOf(
            TableColumn("Boxes", 1.4f, alignEnd = true) { line ->
                val rule = line.unitRule as? UnitRule.Boxed
                (line.measurement as? Measurement.Pieces)?.let { rule?.describeBoxes(it.pieces) }.orEmpty()
            },
            TableColumn("Pcs", 0.7f, alignEnd = true) { it.billedQuantity.format() },
            TableColumn("Sq.Ft", 1f, alignEnd = true) { line ->
                val rule = line.unitRule as? UnitRule.Boxed
                (line.measurement as? Measurement.Pieces)?.let { rule?.areaOf(it.pieces)?.format() }.orEmpty()
            },
        ),
    ),

    /** Points, hours, metres, and documents that mix trades. */
    Quantities(listOf(TableColumn("Quantity", 1.8f, alignEnd = true) { it.quantityLabel })),
    ;

    companion object {
        fun forLines(lines: List<LineItem>): TableLayout = when {
            lines.isEmpty() -> Quantities
            lines.all { it.unitRule is UnitRule.Area } -> Sizes
            lines.all { it.unitRule is UnitRule.Boxed } -> Boxes
            else -> Quantities
        }

        val RateAndAmount = listOf(
            TableColumn("Rate", 1.3f, alignEnd = true) {
                "${it.rate.format("")} / ${it.unitRule.billingUnit.singular}"
            },
            TableColumn("Amount", 1.4f, alignEnd = true) { it.amount.format("") },
        )
    }
}

enum class HeaderStyle { Band, Rule, Plain }

/** Look of a document, independent of [TableLayout], so every trade works with every style. */
enum class DocumentStyle(val label: String, val accent: Long, val tint: Long, val header: HeaderStyle) {
    Cobalt("Cobalt", accent = 0xFF0037B0, tint = 0xFFEEF2FF, header = HeaderStyle.Band),
    Brass("Brass", accent = 0xFF805600, tint = 0xFFFFF5E3, header = HeaderStyle.Rule),
    Forest("Forest", accent = 0xFF14532D, tint = 0xFFEFFAF2, header = HeaderStyle.Band),
    Minimal("Minimal", accent = 0xFF191C1E, tint = 0xFFF2F4F6, header = HeaderStyle.Plain),
    ;

    companion object {
        fun named(name: String): DocumentStyle = entries.find { it.name == name } ?: Cobalt
    }
}
