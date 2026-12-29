package com.djphy.quotemate.core.domain.calc

import com.djphy.quotemate.core.domain.model.Charge
import com.djphy.quotemate.core.domain.model.GstRates
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.divideHalfUp
import com.djphy.quotemate.core.domain.model.sum

/** GST at one rate. Either [igst] is set, or [cgst] and [sgst] are. */
data class TaxLine(
    val basisPoints: Int,
    val taxable: Money,
    val cgst: Money,
    val sgst: Money,
    val igst: Money,
) {
    val total: Money get() = cgst + sgst + igst
}

data class DocumentTotals(
    val subTotal: Money,
    val taxLines: List<TaxLine>,
    /** Difference that brings the total to a whole rupee; can be negative. */
    val roundOff: Money,
) {
    val tax: Money get() = taxLines.map { it.total }.sum()
    val grandTotal: Money get() = subTotal + tax + roundOff
}

fun calculateTotals(
    lines: List<LineItem>,
    charges: List<Charge>,
    gstEnabled: Boolean,
    interState: Boolean,
): DocumentTotals {
    val taxable = lines.map { it.gstBasisPoints to it.amount } +
        charges.filter { it.enabled }.map { GstRates.STANDARD to it.amount }
    val subTotal = taxable.map { it.second }.sum()
    val taxLines = if (!gstEnabled) {
        emptyList()
    } else {
        taxable.groupBy({ it.first }, { it.second })
            .filterKeys { it > 0 }
            .map { (rate, amounts) -> taxLine(rate, amounts.sum(), interState) }
            .sortedBy { it.basisPoints }
    }
    val exact = subTotal + taxLines.map { it.total }.sum()
    return DocumentTotals(subTotal, taxLines, roundOff = exact.roundedToRupee() - exact)
}

private fun taxLine(rate: Int, taxable: Money, interState: Boolean): TaxLine {
    if (interState) return TaxLine(rate, taxable, Money.Zero, Money.Zero, taxable.percent(rate))
    // CGST and SGST are equal by law, so each half is rounded on its own.
    val half = Money(divideHalfUp(taxable.paise * rate, 20_000))
    return TaxLine(rate, taxable, half, half, Money.Zero)
}

val SalesDocument.totals: DocumentTotals
    get() = calculateTotals(lines, charges, gstEnabled, interState)

val SalesDocument.balanceDue: Money get() = totals.grandTotal - amountPaid
