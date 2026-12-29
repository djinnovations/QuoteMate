package com.djphy.quotemate.core.domain

import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.MeasureUnit
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Payment
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.model.TradeIcon
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

internal object FixedClock : Clock {
    override fun now() = Instant.parse("2026-12-15T12:00:00Z")
}

internal fun line(
    rate: Money,
    rule: UnitRule = UnitRule.Area,
    measurement: Measurement = Measurement.Count(Quantity.One),
    costRate: Money? = null,
    tradeId: String = "windows",
): LineItem {
    val actualRule = if (measurement is Measurement.Count) {
        UnitRule.PerUnit(MeasureUnit.Point)
    } else {
        rule
    }
    return LineItem(
        id = "line", itemId = "item", tradeId = tradeId, name = "Item", code = "", description = "",
        rate = rate, costRate = costRate, hsnCode = "", gstBasisPoints = 1_800, unitRule = actualRule,
        fields = emptyList(), selections = emptyMap(), measurement = measurement,
    )
}

internal fun quotation(
    id: String,
    lines: List<LineItem>,
    status: DocumentStatus = DocumentStatus.Shared,
    issuedOn: LocalDate = LocalDate(2026, 12, 10),
) = SalesDocument(
    id = id, type = DocumentType.Quotation, number = "QT-$id", status = status,
    customer = Customer("c", "Mr. Darshan", "+91 98457 77822"), tradeIds = listOf("windows"), lines = lines,
    charges = emptyList(), gstEnabled = true, interState = false, issuedOn = issuedOn, validDays = 15,
    updatedAt = FixedClock.now(),
)

internal val registeredBusiness = BusinessProfile(name = "UMA Industries", gstin = "29AABCU9603R1ZM")

internal class FakeDocuments(vararg initial: SalesDocument) : DocumentRepository {
    val documents = MutableStateFlow(initial.toList())
    val payments = MutableStateFlow(emptyList<Payment>())

    private fun put(document: SalesDocument) = document.also {
        documents.value = documents.value.filterNot { old -> old.id == it.id } + it
    }

    override fun observeAll(): Flow<List<SalesDocument>> = documents
    override fun observe(id: String) = documents.map { all -> all.find { it.id == id } }
    override suspend fun get(id: String) = documents.value.find { it.id == id }
    override suspend fun peekNextNumber(type: DocumentType) = "NEXT"
    override suspend fun saveQuotation(quotation: SalesDocument) = put(quotation)
    override suspend fun convertToInvoice(quotationId: String, invoice: SalesDocument): SalesDocument {
        put(get(quotationId)!!.copy(status = DocumentStatus.Invoiced, linkedDocumentId = invoice.id))
        return put(invoice.copy(number = "INV-1"))
    }
    override suspend fun deleteDraft(id: String) = Unit
    override fun observePayments(): Flow<List<Payment>> = payments
    override suspend fun addPayment(payment: Payment) {
        payments.value += payment
        put(get(payment.documentId)!!.let { it.copy(amountPaid = it.amountPaid + payment.amount) })
    }
}

internal object FakeCatalog : CatalogRepository {
    override fun observeTrades(): Flow<List<Trade>> = flowOf(
        listOf(
            Trade(
                id = "windows", name = "uPVC Windows & Doors", shortName = "Windows & Doors", fieldsHint = "",
                icon = TradeIcon.Window, sortOrder = 0, unitRules = listOf(UnitRule.Area),
                defaultFields = emptyList(), defaultCharges = emptyList(),
            ),
        ),
    )
    override fun observeItems(): Flow<List<InventoryItem>> = flowOf(emptyList())
    override suspend fun getItem(id: String): InventoryItem? = null
    override suspend fun saveItem(item: InventoryItem) = Unit
    override suspend fun deleteItem(id: String) = Unit
}
