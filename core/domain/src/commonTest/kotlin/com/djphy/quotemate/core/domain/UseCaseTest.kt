package com.djphy.quotemate.core.domain

import com.djphy.quotemate.core.domain.calc.balanceDue
import com.djphy.quotemate.core.domain.model.Charge
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.PaymentMethod
import com.djphy.quotemate.core.domain.usecase.ConvertToInvoiceUseCase
import com.djphy.quotemate.core.domain.usecase.DuplicateDocumentUseCase
import com.djphy.quotemate.core.domain.usecase.IdGenerator
import com.djphy.quotemate.core.domain.usecase.ObserveDashboardUseCase
import com.djphy.quotemate.core.domain.usecase.ObserveSalesReportUseCase
import com.djphy.quotemate.core.domain.usecase.RecordPaymentUseCase
import com.djphy.quotemate.core.domain.usecase.SaveQuotationUseCase
import com.djphy.quotemate.core.domain.usecase.isInterState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCaseTest {
    private val ids = IdGenerator.Random
    private val thousand = line(rate = Money.rupees(1_000), costRate = Money.rupees(600))

    @Test
    fun invoicedQuotationCannotBeEdited() = runTest {
        val documents = FakeDocuments(quotation("1", listOf(thousand)))
        val invoice = ConvertToInvoiceUseCase(documents, FixedClock, ids)("1")!!
        assertEquals(DocumentType.Invoice, invoice.type)
        assertFailsWith<IllegalArgumentException> {
            SaveQuotationUseCase(documents, FixedClock)(documents.get("1")!!)
        }
        assertFailsWith<IllegalArgumentException> { SaveQuotationUseCase(documents, FixedClock)(invoice) }
    }

    @Test
    fun emptyQuotationCannotBeInvoiced() = runTest {
        val documents = FakeDocuments(quotation("1", emptyList()))
        assertFailsWith<IllegalArgumentException> { ConvertToInvoiceUseCase(documents, FixedClock, ids)("1") }
    }

    @Test
    fun paymentsReduceTheBalanceAndCannotExceedIt() = runTest {
        val documents = FakeDocuments(quotation("1", listOf(thousand)))
        val invoice = ConvertToInvoiceUseCase(documents, FixedClock, ids)("1")!!
        val pay = RecordPaymentUseCase(documents, FixedClock, ids)
        pay(invoice.id, Money.rupees(826), PaymentMethod.Upi)
        assertEquals(Money.rupees(354), documents.get(invoice.id)!!.balanceDue)
        assertFailsWith<IllegalArgumentException> { pay(invoice.id, Money.rupees(355), PaymentMethod.Cash) }
        assertFailsWith<IllegalArgumentException> { pay("1", Money.rupees(1), PaymentMethod.Cash) }
    }

    @Test
    fun duplicateIsAFreshDraft() = runTest {
        val documents = FakeDocuments(quotation("1", listOf(thousand)))
        val copy = DuplicateDocumentUseCase(documents, FixedClock, ids)("1")!!
        assertNotEquals("1", copy.id)
        assertEquals(DocumentStatus.Draft, copy.status)
        assertEquals("", copy.number)
        assertNotEquals("line", copy.lines.single().id)
    }

    @Test
    fun dashboardCountsOnlyThisMonthsSentQuotations() = runTest {
        val documents = FakeDocuments(
            quotation("1", listOf(thousand)),
            quotation("2", listOf(thousand)),
            quotation("draft", listOf(thousand), status = DocumentStatus.Draft),
            quotation("old", listOf(thousand), issuedOn = LocalDate(2026, 11, 30)),
        )
        ConvertToInvoiceUseCase(documents, FixedClock, ids)("1")
        val dashboard = ObserveDashboardUseCase(documents, FixedClock)().first()
        assertEquals(2, dashboard.quotesSent)
        assertEquals(Money.rupees(2_360), dashboard.quotedAmount)
        assertEquals(Money.rupees(1_180), dashboard.convertedAmount)
        assertEquals(50, dashboard.winRatePercent)
        assertFalse(dashboard.documents.any { it.id == "1" })
    }

    @Test
    fun reportExcludesGstAndFlagsUnknownCosts() = runTest {
        val source = quotation("1", listOf(thousand, thousand.copy(costRate = null)))
            .copy(charges = listOf(Charge("Labour", Money.rupees(500))))
        val documents = FakeDocuments(source)
        ConvertToInvoiceUseCase(documents, FixedClock, ids)("1")
        val report = ObserveSalesReportUseCase(documents, FakeCatalog, FixedClock)(0).first()
        assertEquals(Money.rupees(2_500), report.revenue)
        assertEquals(Money.rupees(1_100), report.cost)
        assertEquals(1, report.linesWithoutCost)
        assertEquals(listOf(80, 20), report.revenueByTrade.map { it.percent })
        assertEquals(Money.rupees(2_950), report.ledger.single().balance)

        val lastMonth = ObserveSalesReportUseCase(documents, FakeCatalog, FixedClock)(1).first()
        assertEquals(Money.Zero, lastMonth.revenue)
        assertNull(lastMonth.margin)
        assertEquals(1, lastMonth.ledger.size, "unpaid invoices stay in the ledger")
    }

    @Test
    fun interStateNeedsTwoDifferentStateCodes() {
        val local = Customer("c", "A", "")
        assertFalse(isInterState(registeredBusiness, local))
        assertFalse(isInterState(registeredBusiness, local.copy(gstin = "29AAACR5055K1Z5")))
        assertTrue(isInterState(registeredBusiness, local.copy(gstin = "27AAACR5055K1Z5")))
    }
}
