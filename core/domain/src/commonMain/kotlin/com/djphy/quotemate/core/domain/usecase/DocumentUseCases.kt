package com.djphy.quotemate.core.domain.usecase

import com.djphy.quotemate.core.domain.calc.balanceDue
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Charge
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.Gstin
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Payment
import com.djphy.quotemate.core.domain.model.PaymentMethod
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.ShareChannel
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

fun interface IdGenerator {
    fun newId(): String

    companion object {
        @OptIn(ExperimentalUuidApi::class)
        val Random = IdGenerator { Uuid.random().toString() }
    }
}

internal fun Clock.today(): LocalDate = todayIn(TimeZone.currentSystemDefault())

/** Seller and buyer are in different states, going by their GSTINs. A buyer without one is treated as local. */
fun isInterState(business: BusinessProfile, customer: Customer): Boolean {
    val seller = Gstin.stateCode(business.gstin) ?: return false
    val buyer = Gstin.stateCode(customer.gstin) ?: return false
    return seller != buyer
}

/** Starts a quotation with everything the chosen business defaults can fill in. */
class CreateQuotationUseCase(private val clock: Clock, private val ids: IdGenerator) {
    operator fun invoke(business: BusinessProfile, number: String) = SalesDocument(
        id = ids.newId(),
        type = DocumentType.Quotation,
        number = number,
        status = DocumentStatus.Draft,
        customer = Customer(id = ids.newId(), name = "", phone = ""),
        tradeIds = emptyList(),
        lines = emptyList(),
        charges = emptyList(),
        gstEnabled = business.isGstRegistered,
        interState = false,
        issuedOn = clock.today(),
        validDays = business.quoteValidDays,
        updatedAt = clock.now(),
    )
}

/** Turns an inventory item into a line with default size and the first option of every field picked. */
class CreateLineUseCase(private val ids: IdGenerator) {
    operator fun invoke(item: InventoryItem) = LineItem(
        id = ids.newId(),
        itemId = item.id,
        tradeId = item.tradeId,
        name = item.name,
        code = item.code,
        description = item.description,
        rate = item.rate,
        costRate = item.costRate,
        hsnCode = item.hsnCode,
        gstBasisPoints = item.gstBasisPoints,
        unitRule = item.unitRule,
        fields = item.fields,
        selections = item.fields.mapNotNull { field -> field.options.firstOrNull()?.let { field.name to it } }.toMap(),
        measurement = item.unitRule.defaultMeasurement,
    )

    fun duplicate(line: LineItem) = line.copy(id = ids.newId())
}

/** Charges offered for the chosen trades. Amounts the user already changed are kept. */
fun chargesFor(trades: List<Trade>, current: List<Charge>): List<Charge> {
    val existing = current.associateBy { it.name }
    val offered = trades.flatMap { it.defaultCharges }.distinctBy { it.name }
    val kept = current.filter { charge -> charge.enabled && offered.none { it.name == charge.name } }
    return offered.map { existing[it.name] ?: Charge(it.name, it.amount, enabled = false) } + kept
}

class SaveQuotationUseCase(private val documents: DocumentRepository, private val clock: Clock) {
    suspend operator fun invoke(quotation: SalesDocument): SalesDocument {
        require(quotation.isEditable) { "Invoiced documents can't be changed" }
        return documents.saveQuotation(quotation.copy(updatedAt = clock.now()))
    }
}

class MarkSharedUseCase(private val documents: DocumentRepository, private val clock: Clock) {
    suspend operator fun invoke(id: String, channel: ShareChannel) {
        val document = documents.get(id) ?: return
        if (!document.isEditable) return
        documents.saveQuotation(
            document.copy(status = DocumentStatus.Shared, sharedVia = channel, updatedAt = clock.now()),
        )
    }
}

class DuplicateDocumentUseCase(
    private val documents: DocumentRepository,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    /** Copies any document into a fresh draft quotation. */
    suspend operator fun invoke(id: String): SalesDocument? {
        val source = documents.get(id) ?: return null
        return documents.saveQuotation(
            source.copy(
                id = ids.newId(),
                type = DocumentType.Quotation,
                number = "",
                status = DocumentStatus.Draft,
                lines = source.lines.map { it.copy(id = ids.newId()) },
                issuedOn = clock.today(),
                sharedVia = null,
                linkedDocumentId = null,
                amountPaid = Money.Zero,
                updatedAt = clock.now(),
            ),
        )
    }
}

class ConvertToInvoiceUseCase(
    private val documents: DocumentRepository,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    /** Safe to call twice: a quotation only ever becomes one invoice. */
    suspend operator fun invoke(quotationId: String): SalesDocument? {
        val quotation = documents.get(quotationId) ?: return null
        if (quotation.type == DocumentType.Invoice) return quotation
        require(quotation.lines.isNotEmpty()) { "Add at least one item before invoicing" }
        return documents.convertToInvoice(
            quotationId = quotationId,
            invoice = quotation.copy(
                id = ids.newId(),
                type = DocumentType.Invoice,
                number = "",
                status = DocumentStatus.Issued,
                issuedOn = clock.today(),
                linkedDocumentId = quotationId,
                updatedAt = clock.now(),
            ),
        )
    }
}

class RecordPaymentUseCase(
    private val documents: DocumentRepository,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(documentId: String, amount: Money, method: PaymentMethod) {
        val document = requireNotNull(documents.get(documentId)) { "Invoice not found" }
        require(document.type == DocumentType.Invoice) { "Payments are recorded against invoices" }
        require(amount.isPositive && amount <= document.balanceDue) { "Enter an amount up to the balance due" }
        documents.addPayment(Payment(ids.newId(), documentId, amount, method, clock.today()))
    }
}
