package com.djphy.quotemate.core.data

import androidx.room.Room
import com.djphy.quotemate.core.data.db.QuoteMateDatabase
import com.djphy.quotemate.core.data.db.buildQuoteMate
import com.djphy.quotemate.core.data.repository.RoomCatalogRepository
import com.djphy.quotemate.core.data.repository.RoomCustomerRepository
import com.djphy.quotemate.core.data.repository.RoomDocumentRepository
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.PaymentMethod
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.usecase.ConvertToInvoiceUseCase
import com.djphy.quotemate.core.domain.usecase.CreateLineUseCase
import com.djphy.quotemate.core.domain.usecase.CreateQuotationUseCase
import com.djphy.quotemate.core.domain.usecase.IdGenerator
import com.djphy.quotemate.core.domain.usecase.RecordPaymentUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock

/** Runs against the real SQLite engine. Lives in iosTest because bundled SQLite can't load in Android host tests. */
class RoomRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder<QuoteMateDatabase>().buildQuoteMate()
    private val ids = IdGenerator.Random
    private val catalog = RoomCatalogRepository(database, Clock.System)
    private val documents = RoomDocumentRepository(database, ids)
    private val customers = RoomCustomerRepository(database)

    @AfterTest
    fun close() = database.close()

    private suspend fun savedQuotation(name: String = "Mr. Darshan") = catalog.observeItems().first().let { items ->
        val tile = items.first { it.code == "37492" }
        documents.saveQuotation(
            CreateQuotationUseCase(Clock.System, ids)(BusinessProfile(), "").copy(
                customer = Customer("temp", name, "98457"),
                lines = listOf(CreateLineUseCase(ids)(tile)),
            ),
        )
    }

    @Test
    fun startsWithTheCatalogueAndNeverRestoresDeletedItems() = runBlocking {
        assertEquals(9, catalog.observeTrades().first().size)
        val items = catalog.observeItems().first()
        assertEquals("TS-23 Sliding Window", items.first().name)
        catalog.deleteItem(items.first().id)
        assertEquals(items.size - 1, catalog.observeItems().first().size)
    }

    @Test
    fun documentsSurviveARoundTrip() = runBlocking {
        val saved = savedQuotation()
        assertEquals("QT-000001", saved.number)
        assertEquals(saved.lines, documents.get(saved.id)!!.lines)
        assertEquals("QT-000001", documents.saveQuotation(saved.copy(validDays = 30)).number)
        assertEquals("QT-000002", savedQuotation().number)
        assertEquals(1, customers.observeRecent().first().size)
    }

    @Test
    fun invoicingIsAtomicReducesStockOnceAndLocksTheQuotation() = runBlocking {
        val quotation = savedQuotation()
        val convert = ConvertToInvoiceUseCase(documents, Clock.System, ids)
        val invoice = convert(quotation.id)!!
        assertEquals("INV-000001", invoice.number)
        assertEquals(invoice.id, convert(quotation.id)!!.id)
        assertEquals(Quantity.of(238), catalog.observeItems().first().first { it.code == "37492" }.stock)
        assertEquals(DocumentStatus.Invoiced, documents.get(quotation.id)!!.status)
        assertFailsWith<IllegalStateException> { documents.saveQuotation(quotation) }
        Unit
    }

    @Test
    fun paymentsAddUpOnTheInvoice() = runBlocking {
        val invoice = ConvertToInvoiceUseCase(documents, Clock.System, ids)(savedQuotation().id)!!
        val pay = RecordPaymentUseCase(documents, Clock.System, ids)
        pay(invoice.id, Money.rupees(100), PaymentMethod.Upi)
        pay(invoice.id, Money.rupees(50), PaymentMethod.Cash)
        assertEquals(Money.rupees(150), documents.get(invoice.id)!!.amountPaid)
    }
}
