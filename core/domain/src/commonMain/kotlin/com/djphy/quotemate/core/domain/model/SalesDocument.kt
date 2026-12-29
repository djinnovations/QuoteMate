package com.djphy.quotemate.core.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlin.time.Instant

enum class DocumentType { Quotation, Invoice }

enum class DocumentStatus { Draft, Shared, Invoiced, Issued }

enum class ShareChannel(val label: String) { WhatsApp("WhatsApp"), Email("Email"), Other("PDF") }

/** A copy of the item as it was when quoted, so later rate changes never alter an old document. */
@Serializable
data class LineItem(
    val id: String,
    val itemId: String,
    val tradeId: String,
    val name: String,
    val code: String,
    val description: String,
    val rate: Money,
    val costRate: Money?,
    val hsnCode: String,
    val gstBasisPoints: Int,
    val unitRule: UnitRule,
    val fields: List<QuickField>,
    val selections: Map<String, String>,
    val measurement: Measurement,
)

@Serializable
data class Charge(val name: String, val amount: Money, val enabled: Boolean = true)

data class SalesDocument(
    val id: String,
    val type: DocumentType,
    val number: String,
    val status: DocumentStatus,
    val customer: Customer,
    val tradeIds: List<String>,
    val lines: List<LineItem>,
    val charges: List<Charge>,
    val gstEnabled: Boolean,
    /** True when seller and buyer are in different states: IGST replaces CGST + SGST. */
    val interState: Boolean,
    val issuedOn: LocalDate,
    val validDays: Int,
    val sharedVia: ShareChannel? = null,
    /** On an invoice, the quotation it came from. On a quotation, the invoice it became. */
    val linkedDocumentId: String? = null,
    val amountPaid: Money = Money.Zero,
    val updatedAt: Instant,
) {
    val isEditable: Boolean get() = type == DocumentType.Quotation && status != DocumentStatus.Invoiced
}

enum class PaymentMethod(val label: String) { Upi("UPI"), Cash("Cash"), BankTransfer("NEFT"), Cheque("Cheque") }

data class Payment(
    val id: String,
    val documentId: String,
    val amount: Money,
    val method: PaymentMethod,
    val receivedOn: LocalDate,
)
