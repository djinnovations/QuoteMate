package com.djphy.quotemate.core.domain.calc

import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.MeasureUnit
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.model.divideHalfUp
import com.djphy.quotemate.core.domain.model.format

/** 1 Sq.Ft = 92,903.04 mm². Kept as an integer ratio to avoid floating point. */
private const val SQ_MM_PER_SQ_FT_X100 = 9_290_304L

/** Area of a [widthMm] × [heightMm] opening in Sq.Ft, rounded half-up to two decimals. */
fun areaSqFt(widthMm: Int, heightMm: Int): Quantity =
    Quantity(divideHalfUp(widthMm.toLong() * heightMm * 100 * 100, SQ_MM_PER_SQ_FT_X100))

/** Quantity in the rule's billing unit. */
fun UnitRule.billedQuantity(measurement: Measurement): Quantity = when (this) {
    UnitRule.Area -> (measurement as? Measurement.Dimensions)
        ?.let { areaSqFt(it.widthMm, it.heightMm) * it.count }
    is UnitRule.Boxed -> (measurement as? Measurement.Pieces)?.let { Quantity.of(it.pieces) }
    is UnitRule.PerUnit -> (measurement as? Measurement.Count)?.quantity
} ?: Quantity.Zero

val LineItem.billedQuantity: Quantity get() = unitRule.billedQuantity(measurement)
val LineItem.amount: Money get() = rate * billedQuantity
val LineItem.cost: Money? get() = costRate?.times(billedQuantity)

fun UnitRule.Boxed.areaOf(pieces: Int): Quantity =
    Quantity(divideHalfUp(areaPerBox.hundredths * pieces, piecesPerBox.toLong()))

/** Whole boxes needed to cover [area]; part boxes aren't sold. */
fun UnitRule.Boxed.boxesToCover(area: Quantity): Int =
    ((area.hundredths + areaPerBox.hundredths - 1) / areaPerBox.hundredths).toInt()

/** `12 Boxes`, or `12 Boxes + 1 Pc` when pieces don't fill a box. */
fun UnitRule.Boxed.describeBoxes(pieces: Int): String {
    val boxes = Quantity.of(pieces / piecesPerBox)
    val loose = Quantity.of(pieces % piecesPerBox)
    val parts = buildList {
        if (boxes > Quantity.Zero || loose == Quantity.Zero) add("${boxes.format()} ${MeasureUnit.Box.label(boxes)}")
        if (loose > Quantity.Zero) add("${loose.format()} ${MeasureUnit.Piece.label(loose)}")
    }
    return parts.joinToString(" + ")
}

/** Short quantity for lists: `41.93 Sq.Ft`, `12 Boxes`, `42 Points`. */
val LineItem.quantityLabel: String
    get() {
        val rule = unitRule
        val entered = measurement
        return if (rule is UnitRule.Boxed && entered is Measurement.Pieces) {
            rule.describeBoxes(entered.pieces)
        } else {
            "${billedQuantity.format()} ${rule.billingUnit.label(billedQuantity)}"
        }
    }

/** Full measurement for documents: `W 1846 × H 2110 mm × 2 Nos • 83.86 Sq.Ft`. */
val LineItem.measurementDetail: String
    get() {
        val rule = unitRule
        return when (val entered = measurement) {
            is Measurement.Dimensions -> {
                val nos = if (entered.count > 1) " × ${entered.count} Nos" else ""
                "W ${entered.widthMm} × H ${entered.heightMm} mm$nos • $quantityLabel"
            }
            is Measurement.Pieces -> {
                val area = (rule as? UnitRule.Boxed)?.areaOf(entered.pieces)?.format().orEmpty()
                "$quantityLabel • ${entered.pieces} Pcs ($area Sq.Ft)"
            }
            is Measurement.Count -> quantityLabel
        }
    }

/** `Black RAL 9005 • Toughened • 8 mm` */
val LineItem.specification: String
    get() = fields.mapNotNull { selections[it.name] }.filter { it.isNotBlank() }.joinToString(" • ")
