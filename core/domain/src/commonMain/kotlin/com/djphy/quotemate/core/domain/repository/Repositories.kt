package com.djphy.quotemate.core.domain.repository

import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Payment
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.Trade
import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
    fun observeTrades(): Flow<List<Trade>>
    fun observeItems(): Flow<List<InventoryItem>>
    suspend fun getItem(id: String): InventoryItem?
    suspend fun saveItem(item: InventoryItem)
    suspend fun deleteItem(id: String)
}

interface CustomerRepository {
    /** Most recently quoted first. */
    fun observeRecent(): Flow<List<Customer>>
}

interface BusinessProfileRepository {
    fun observe(): Flow<BusinessProfile>
    suspend fun save(profile: BusinessProfile)
}

interface DocumentRepository {
    /** Newest first. */
    fun observeAll(): Flow<List<SalesDocument>>
    fun observe(id: String): Flow<SalesDocument?>
    suspend fun get(id: String): SalesDocument?

    /** The number the next document will most likely get. For display only. */
    suspend fun peekNextNumber(type: DocumentType): String

    /** Saves a quotation and its customer. Assigns a number on first save. Returns the stored version. */
    suspend fun saveQuotation(quotation: SalesDocument): SalesDocument

    /**
     * Stores [invoice] with the next invoice number, links it to its quotation and takes the items
     * out of stock, all in one transaction. Returns the existing invoice if there already is one.
     */
    suspend fun convertToInvoice(quotationId: String, invoice: SalesDocument): SalesDocument

    suspend fun deleteDraft(id: String)

    fun observePayments(): Flow<List<Payment>>
    suspend fun addPayment(payment: Payment)
}
