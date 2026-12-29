package com.djphy.quotemate.core.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Structured values that are only ever read whole (rules, fields, lines) are stored as JSON columns. */
@Entity(tableName = "trades")
data class TradeEntity(@PrimaryKey val id: String, val sortOrder: Int, val json: String)

@Entity(tableName = "items", indices = [Index("tradeId")])
data class ItemEntity(
    @PrimaryKey val id: String,
    val tradeId: String,
    val name: String,
    val code: String,
    val description: String,
    val ratePaise: Long,
    val costRatePaise: Long?,
    val hsnCode: String,
    val gstBasisPoints: Int,
    val unitRuleJson: String,
    val fieldsJson: String,
    val stockHundredths: Long?,
    val createdAt: Long,
)

@Entity(tableName = "customers", indices = [Index("name", "phone", unique = true)])
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val gstin: String,
    val lastUsedAt: Long,
)

/** Customer details are copied in, because a document must keep showing what it was issued with. */
@Entity(tableName = "documents", indices = [Index("type", "number", unique = true)])
data class DocumentEntity(
    @PrimaryKey val id: String,
    val type: String,
    val number: String,
    val status: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val customerGstin: String,
    val tradeIdsJson: String,
    val linesJson: String,
    val chargesJson: String,
    val gstEnabled: Boolean,
    val interState: Boolean,
    val issuedOn: String,
    val validDays: Int,
    val sharedVia: String?,
    val linkedDocumentId: String?,
    val updatedAt: Long,
)

data class DocumentWithPaid(@Embedded val document: DocumentEntity, val amountPaidPaise: Long)

@Entity(tableName = "payments", indices = [Index("documentId")])
data class PaymentEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val amountPaise: Long,
    val method: String,
    val receivedOn: String,
)

/** Last number used in each document series. Quotations and invoices count separately. */
@Entity(tableName = "counters")
data class CounterEntity(@PrimaryKey val series: String, val lastNumber: Long)

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val id: Int = SINGLE_ROW,
    val name: String,
    val address: String,
    val phone: String,
    val gstin: String,
    val bankName: String,
    val accountNumber: String,
    val ifsc: String,
    val terms: String,
    val advancePercent: Int,
    val quoteValidDays: Int,
    val documentStyle: String,
) {
    companion object {
        const val SINGLE_ROW = 1
    }
}
