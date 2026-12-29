package com.djphy.quotemate.core.document

import com.djphy.quotemate.core.document.layout.DocumentLayout
import com.djphy.quotemate.core.document.layout.DocumentPage
import com.djphy.quotemate.core.document.layout.DrawOp
import com.djphy.quotemate.core.document.layout.PAGE_HEIGHT
import com.djphy.quotemate.core.document.layout.PAGE_WIDTH
import com.djphy.quotemate.core.document.layout.TextAlignment
import com.djphy.quotemate.core.document.layout.TextMeasure
import com.djphy.quotemate.core.document.template.DocumentStyle
import com.djphy.quotemate.core.document.template.TableLayout
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Charge
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.MeasureUnit
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.QuickField
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.UnitRule
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

internal val sampleBusiness = BusinessProfile(
    name = "UMA Industries", address = "Peenya Industrial Area, Bengaluru", phone = "+91 98450 00000",
    gstin = "29AABCU9603R1ZM", bankName = "Kotak Mahindra Bank", accountNumber = "4412008912", ifsc = "KKBK0000421",
)

internal fun sampleLine(rule: UnitRule, measurement: Measurement, name: String = "TS-23 Sliding Window") = LineItem(
    id = "l", itemId = "i", tradeId = "windows", name = name, code = "UMA-TS23", description = "", rate = Money(123_350),
    costRate = null, hsnCode = "3925", gstBasisPoints = 1_800, unitRule = rule,
    fields = listOf(QuickField("Glass Type", listOf("Toughened"))), selections = mapOf("Glass Type" to "Toughened"),
    measurement = measurement,
)

internal val window = sampleLine(UnitRule.Area, Measurement.Dimensions(1846, 2110))
internal val tile = sampleLine(
    UnitRule.Boxed(2, Quantity(1_550)), Measurement.Pieces(24, MeasureUnit.Box), "600×1200mm Vitrified Tile",
)

internal fun sampleDocument(lines: List<LineItem>, type: DocumentType = DocumentType.Quotation) = SalesDocument(
    id = "d", type = type, number = "QT-000001", status = DocumentStatus.Draft,
    customer = Customer("c", "Mr. Darshan", "+91 98457 77822"), tradeIds = listOf("windows"), lines = lines,
    charges = listOf(Charge("Transport", Money.rupees(5_000)), Charge("Labour", Money.rupees(1), enabled = false)),
    gstEnabled = true, interState = false, issuedOn = LocalDate(2026, 12, 24), validDays = 15,
    updatedAt = Instant.fromEpochMilliseconds(0),
)

class DocumentLayoutTest {
    private val measure = TextMeasure { text, size, bold -> text.length * size * if (bold) 0.58f else 0.52f }
    private val layout = DocumentLayout(measure)

    private fun texts(pages: List<DocumentPage>) = pages.flatMap { it.ops }.filterIsInstance<DrawOp.Text>().map { it.text }

    @Test
    fun picksTheTableForTheMaterial() {
        assertEquals(TableLayout.Sizes, TableLayout.forLines(listOf(window)))
        assertEquals(TableLayout.Boxes, TableLayout.forLines(listOf(tile)))
        assertEquals(TableLayout.Quantities, TableLayout.forLines(listOf(window, tile)))
    }

    @Test
    fun showsMeasurementsTaxAndOnlyEnabledCharges() {
        val texts = texts(layout.layout(sampleDocument(listOf(window)), sampleBusiness, DocumentStyle.Cobalt))
        listOf("QUOTATION", "1846 × 2110", "41.93", "51,720.66", "Transport", "₹66,930.00").forEach {
            assertTrue(it in texts, "$it missing from $texts")
        }
        assertTrue(texts.any { it.startsWith("CGST 9%") })
        assertTrue("Labour" !in texts)
    }

    @Test
    fun mixedTradesStillShowSizes() {
        val texts = texts(layout.layout(sampleDocument(listOf(window, tile)), sampleBusiness, DocumentStyle.Cobalt))
        assertTrue(texts.joinToString(" ").contains("W 1846 × H 2110 mm"))
        assertTrue(texts.joinToString(" ").contains("12 Boxes • 24 Pcs (186 Sq.Ft)"))
    }

    @Test
    fun onlyRegisteredSellersIssueTaxInvoices() {
        val invoice = sampleDocument(listOf(window), DocumentType.Invoice)
        assertTrue("TAX INVOICE" in texts(layout.layout(invoice, sampleBusiness, DocumentStyle.Brass)))
        val unregistered = texts(layout.layout(invoice, sampleBusiness.copy(gstin = ""), DocumentStyle.Brass))
        assertTrue("INVOICE" in unregistered && "TAX INVOICE" !in unregistered)
    }

    @Test
    fun longDocumentsFlowOntoMorePagesAndStayInsideThem() {
        val longName = window.copy(name = "Extra long window description ".repeat(4) + "W".repeat(90))
        val pages = layout.layout(sampleDocument(List(40) { longName }), sampleBusiness, DocumentStyle.Forest)
        assertTrue(pages.size > 2)
        pages.forEach { page ->
            assertTrue(page.ops.filterIsInstance<DrawOp.Text>().any { it.text.contains("of ${pages.size}") })
            page.ops.forEach { op ->
                when (op) {
                    is DrawOp.Rect -> assertTrue(op.y >= 0 && op.y + op.height <= PAGE_HEIGHT)
                    is DrawOp.Text -> {
                        val width = measure.width(op.text, op.size, op.bold)
                        val start = if (op.alignment == TextAlignment.End) op.x - width else op.x
                        assertTrue(start >= 0 && start + width <= PAGE_WIDTH, "Overflows: $op")
                        assertTrue(op.baseline <= PAGE_HEIGHT)
                    }
                }
            }
        }
    }
}
