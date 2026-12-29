package com.djphy.quotemate.core.data.db

import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Payment
import com.djphy.quotemate.core.domain.model.PaymentMethod
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.ShareChannel
import com.djphy.quotemate.core.domain.model.Trade
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.time.Instant

internal val DataJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal fun Trade.toEntity() = TradeEntity(id, sortOrder, DataJson.encodeToString(this))
internal fun TradeEntity.toDomain(): Trade = DataJson.decodeFromString(json)

internal fun InventoryItem.toEntity(createdAt: Long) = ItemEntity(
    id = id,
    tradeId = tradeId,
    name = name,
    code = code,
    description = description,
    ratePaise = rate.paise,
    costRatePaise = costRate?.paise,
    hsnCode = hsnCode,
    gstBasisPoints = gstBasisPoints,
    unitRuleJson = DataJson.encodeToString(unitRule),
    fieldsJson = DataJson.encodeToString(fields),
    stockHundredths = stock?.hundredths,
    createdAt = createdAt,
)

internal fun ItemEntity.toDomain() = InventoryItem(
    id = id,
    tradeId = tradeId,
    name = name,
    code = code,
    description = description,
    rate = Money(ratePaise),
    costRate = costRatePaise?.let(::Money),
    hsnCode = hsnCode,
    gstBasisPoints = gstBasisPoints,
    unitRule = DataJson.decodeFromString(unitRuleJson),
    fields = DataJson.decodeFromString(fieldsJson),
    stock = stockHundredths?.let(::Quantity),
)

internal fun CustomerEntity.toDomain() = Customer(id, name, phone, gstin)

internal fun SalesDocument.toEntity() = DocumentEntity(
    id = id,
    type = type.name,
    number = number,
    status = status.name,
    customerId = customer.id,
    customerName = customer.name,
    customerPhone = customer.phone,
    customerGstin = customer.gstin,
    tradeIdsJson = DataJson.encodeToString(tradeIds),
    linesJson = DataJson.encodeToString(lines),
    chargesJson = DataJson.encodeToString(charges),
    gstEnabled = gstEnabled,
    interState = interState,
    issuedOn = issuedOn.toString(),
    validDays = validDays,
    sharedVia = sharedVia?.name,
    linkedDocumentId = linkedDocumentId,
    updatedAt = updatedAt.toEpochMilliseconds(),
)

internal fun DocumentWithPaid.toDomain() = with(document) {
    SalesDocument(
        id = id,
        type = DocumentType.valueOf(type),
        number = number,
        status = DocumentStatus.valueOf(status),
        customer = Customer(customerId, customerName, customerPhone, customerGstin),
        tradeIds = DataJson.decodeFromString(tradeIdsJson),
        lines = DataJson.decodeFromString(linesJson),
        charges = DataJson.decodeFromString(chargesJson),
        gstEnabled = gstEnabled,
        interState = interState,
        issuedOn = LocalDate.parse(issuedOn),
        validDays = validDays,
        sharedVia = sharedVia?.let(ShareChannel::valueOf),
        linkedDocumentId = linkedDocumentId,
        amountPaid = Money(amountPaidPaise),
        updatedAt = Instant.fromEpochMilliseconds(updatedAt),
    )
}

internal fun Payment.toEntity() = PaymentEntity(id, documentId, amount.paise, method.name, receivedOn.toString())

internal fun PaymentEntity.toDomain() =
    Payment(id, documentId, Money(amountPaise), PaymentMethod.valueOf(method), LocalDate.parse(receivedOn))

internal fun BusinessProfile.toEntity() = BusinessProfileEntity(
    name = name,
    address = address,
    phone = phone,
    gstin = gstin,
    bankName = bankName,
    accountNumber = accountNumber,
    ifsc = ifsc,
    terms = terms,
    advancePercent = advancePercent,
    quoteValidDays = quoteValidDays,
    documentStyle = documentStyle,
)

internal fun BusinessProfileEntity.toDomain() = BusinessProfile(
    name = name,
    address = address,
    phone = phone,
    gstin = gstin,
    bankName = bankName,
    accountNumber = accountNumber,
    ifsc = ifsc,
    terms = terms,
    advancePercent = advancePercent,
    quoteValidDays = quoteValidDays,
    documentStyle = documentStyle,
)
