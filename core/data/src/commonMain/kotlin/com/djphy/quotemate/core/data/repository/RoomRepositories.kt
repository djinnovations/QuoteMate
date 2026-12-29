package com.djphy.quotemate.core.data.repository

import com.djphy.quotemate.core.data.db.CounterEntity
import com.djphy.quotemate.core.data.db.CustomerEntity
import com.djphy.quotemate.core.data.db.QuoteMateDatabase
import com.djphy.quotemate.core.data.db.toDomain
import com.djphy.quotemate.core.data.db.toEntity
import com.djphy.quotemate.core.data.db.transaction
import com.djphy.quotemate.core.data.seed.StarterCatalog
import com.djphy.quotemate.core.domain.calc.billedQuantity
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Payment
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.repository.CustomerRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import com.djphy.quotemate.core.domain.usecase.IdGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlin.time.Clock

internal class RoomCatalogRepository(
    private val database: QuoteMateDatabase,
    private val clock: Clock,
) : CatalogRepository {
    private val dao = database.catalogDao()

    override fun observeTrades(): Flow<List<Trade>> =
        dao.observeTrades().onStart { seedIfEmpty() }.map { trades -> trades.map { it.toDomain() } }

    override fun observeItems(): Flow<List<InventoryItem>> =
        dao.observeItems().onStart { seedIfEmpty() }.map { items -> items.map { it.toDomain() } }

    override suspend fun getItem(id: String) = dao.getItem(id)?.toDomain()

    override suspend fun saveItem(item: InventoryItem) = database.transaction {
        val createdAt = dao.getItem(item.id)?.createdAt ?: clock.now().toEpochMilliseconds()
        dao.upsertItem(item.toEntity(createdAt))
    }

    override suspend fun deleteItem(id: String) = dao.deleteItem(id)

    /** Runs once: starter items a user deletes must stay deleted. */
    private suspend fun seedIfEmpty() = database.transaction {
        if (dao.tradeCount() == 0) {
            dao.upsertTrades(StarterCatalog.trades.map { it.toEntity() })
            // Descending timestamps keep the starter items in their listed order.
            dao.insertItems(StarterCatalog.items.mapIndexed { index, item -> item.toEntity(createdAt = -index.toLong()) })
        }
    }
}

internal class RoomCustomerRepository(database: QuoteMateDatabase) : CustomerRepository {
    private val dao = database.customerDao()
    override fun observeRecent(): Flow<List<Customer>> =
        dao.observeRecent().map { customers -> customers.map { it.toDomain() } }
}

internal class RoomBusinessProfileRepository(database: QuoteMateDatabase) : BusinessProfileRepository {
    private val dao = database.businessProfileDao()
    override fun observe(): Flow<BusinessProfile> = dao.observe().map { it?.toDomain() ?: BusinessProfile() }
    override suspend fun save(profile: BusinessProfile) = dao.upsert(profile.toEntity())
}

internal class RoomDocumentRepository(
    private val database: QuoteMateDatabase,
    private val ids: IdGenerator,
) : DocumentRepository {
    private val dao = database.documentDao()
    private val customers = database.customerDao()
    private val catalog = database.catalogDao()

    override fun observeAll(): Flow<List<SalesDocument>> = dao.observeAll().map { all -> all.map { it.toDomain() } }

    override fun observe(id: String): Flow<SalesDocument?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun get(id: String) = dao.get(id)?.toDomain()

    override suspend fun peekNextNumber(type: DocumentType) =
        formatNumber(type, (dao.lastNumber(type.name) ?: 0) + 1)

    override suspend fun saveQuotation(quotation: SalesDocument): SalesDocument = database.transaction {
        val stored = dao.get(quotation.id)?.toDomain()
        check(stored == null || stored.isEditable) { "This quotation has already been invoiced" }
        val saved = quotation.copy(
            number = stored?.number ?: takeNextNumber(DocumentType.Quotation),
            customer = rememberCustomer(quotation),
        )
        dao.upsert(saved.toEntity())
        saved
    }

    override suspend fun convertToInvoice(quotationId: String, invoice: SalesDocument): SalesDocument =
        database.transaction {
            val quotation = checkNotNull(dao.get(quotationId)?.toDomain()) { "Quotation not found" }
            quotation.linkedDocumentId?.let { existing -> dao.get(existing)?.toDomain() }?.let { return@transaction it }

            val issued = invoice.copy(number = takeNextNumber(DocumentType.Invoice))
            dao.upsert(issued.toEntity())
            dao.upsert(quotation.copy(status = DocumentStatus.Invoiced, linkedDocumentId = issued.id).toEntity())
            issued.lines.forEach { catalog.reduceStock(it.itemId, it.billedQuantity.hundredths) }
            issued
        }

    override suspend fun deleteDraft(id: String) = dao.deleteDraft(id)

    override fun observePayments(): Flow<List<Payment>> =
        dao.observePayments().map { payments -> payments.map { it.toDomain() } }

    override suspend fun addPayment(payment: Payment) = dao.insertPayment(payment.toEntity())

    /** Must run inside a transaction, so two documents can never share a number. */
    private suspend fun takeNextNumber(type: DocumentType): String {
        val next = (dao.lastNumber(type.name) ?: 0) + 1
        dao.upsertCounter(CounterEntity(type.name, next))
        return formatNumber(type, next)
    }

    private suspend fun rememberCustomer(document: SalesDocument): Customer {
        val customer = document.customer
        val known = customers.find(customer.name, customer.phone)
        val result = customer.copy(id = known?.id ?: ids.newId())
        val now = document.updatedAt.toEpochMilliseconds()
        customers.upsert(CustomerEntity(result.id, result.name, result.phone, result.gstin, now))
        return result
    }
}

/** At most 16 characters and never reused, as GST rules require of invoice numbers. */
internal fun formatNumber(type: DocumentType, number: Long): String {
    val prefix = if (type == DocumentType.Invoice) "INV" else "QT"
    return "$prefix-${number.toString().padStart(6, '0')}"
}
