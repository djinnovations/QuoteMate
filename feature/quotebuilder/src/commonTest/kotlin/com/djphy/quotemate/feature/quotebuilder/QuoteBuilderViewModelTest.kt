package com.djphy.quotemate.feature.quotebuilder

import androidx.lifecycle.SavedStateHandle
import com.djphy.quotemate.core.document.ShareDocumentUseCase
import com.djphy.quotemate.core.document.layout.DocumentLayout
import com.djphy.quotemate.core.document.layout.DocumentPage
import com.djphy.quotemate.core.document.layout.PdfRenderer
import com.djphy.quotemate.core.document.layout.TextMeasure
import com.djphy.quotemate.core.document.share.DocumentSharer
import com.djphy.quotemate.core.document.share.ShareRequest
import com.djphy.quotemate.core.document.share.ShareResult
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.ChargePreset
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Payment
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.ShareChannel
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.model.TradeIcon
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.repository.CustomerRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import com.djphy.quotemate.core.domain.usecase.CreateLineUseCase
import com.djphy.quotemate.core.domain.usecase.CreateQuotationUseCase
import com.djphy.quotemate.core.domain.usecase.IdGenerator
import com.djphy.quotemate.core.domain.usecase.MarkSharedUseCase
import com.djphy.quotemate.core.domain.usecase.SaveQuotationUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class QuoteBuilderViewModelTest {
    private val documents = FakeDocuments()
    private val sharer = FakeSharer()
    private val savedState = SavedStateHandle()
    private val darshan = Customer("", "Mr. Darshan", "98457")

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun builder(
        args: QuoteBuilderArgs = QuoteBuilderArgs(null, null),
        business: BusinessProfile = BusinessProfile(name = "UMA", gstin = "29AABCU9603R1ZM"),
    ): QuoteBuilderViewModel {
        val renderer = object : PdfRenderer {
            override val textMeasure = TextMeasure { text, size, _ -> text.length * size / 2 }
            override fun render(pages: List<DocumentPage>) = ByteArray(1)
        }
        val share = ShareDocumentUseCase(
            DocumentLayout(renderer.textMeasure), renderer, sharer, MarkSharedUseCase(documents, Clock.System),
        )
        return QuoteBuilderViewModel(
            args, savedState, QuoteBuilderSources(documents, FakeCatalog, NoCustomers, FixedBusiness(business)),
            CreateQuotationUseCase(Clock.System, IdGenerator.Random), CreateLineUseCase(IdGenerator.Random),
            SaveQuotationUseCase(documents, Clock.System), share,
        )
    }

    private val QuoteBuilderViewModel.quote get() = assertNotNull(state.value.quotation)

    private fun QuoteBuilderViewModel.goToSizes() {
        setCustomer(darshan)
        next()
        toggleTrade(windows)
        next()
        toggleItem(window)
        next()
        assertEquals(QuoteStep.Sizes, state.value.step)
    }

    @Test
    fun stepsAreBlockedUntilAnswered() = runTest {
        val builder = builder()
        QuoteStep.entries.take(3).forEach { step ->
            builder.next()
            assertEquals(step, builder.state.value.step)
            assertNotNull(builder.state.value.message)
            builder.messageShown()
            when (step) {
                QuoteStep.Customer -> builder.setCustomer(darshan)
                QuoteStep.Trade -> builder.toggleTrade(windows)
                else -> builder.toggleItem(window)
            }
            builder.next()
        }
        assertEquals(QuoteStep.Sizes, builder.state.value.step)
        assertNull(builder.state.value.message)
    }

    @Test
    fun startingFromATemplatePicksTheTrade() = runTest {
        assertEquals(listOf("windows"), builder(QuoteBuilderArgs(null, "windows")).quote.tradeIds)
    }

    @Test
    fun draftIsSavedAsTheUserGoesAndPickedUpAfterProcessDeath() = runTest {
        val first = builder()
        assertTrue(documents.stored.value.isEmpty())
        first.goToSizes()
        assertEquals(1, documents.stored.value.size)

        val restored = builder()
        assertEquals(first.quote.id, restored.quote.id)
        assertEquals(QuoteStep.Sizes, restored.state.value.step)
    }

    @Test
    fun leavingWithoutACustomerKeepsNothing() = runTest {
        var closedWith: String? = "unset"
        builder().saveAndThen { closedWith = it }
        assertNull(closedWith)
        assertTrue(documents.stored.value.isEmpty())
    }

    @Test
    fun untickingAndRetickingAnItemKeepsItsSizes() = runTest {
        val builder = builder().apply { goToSizes() }
        val size = Measurement.Dimensions(1846, 2110)
        builder.updateLine(builder.quote.lines.single().copy(measurement = size))
        builder.duplicateLine(builder.quote.lines.single())
        builder.toggleItem(window)
        assertTrue(builder.quote.lines.isEmpty())
        builder.toggleItem(window)
        assertEquals(listOf(size, size), builder.quote.lines.map { it.measurement })
        assertEquals(2, builder.quote.lines.map { it.id }.distinct().size)
    }

    @Test
    fun untickedTradeLosesItsItemsAndChargesStartOff() = runTest {
        val builder = builder().apply { goToSizes() }
        assertEquals(listOf("Transport"), builder.quote.charges.map { it.name })
        assertFalse(builder.quote.charges.single().enabled)
        builder.back()
        builder.back()
        builder.toggleTrade(windows)
        builder.toggleTrade(electrical)
        builder.next()
        assertTrue(builder.quote.lines.isEmpty())
        assertTrue(builder.quote.charges.isEmpty())
    }

    @Test
    fun missingSizeBlocksSharing() = runTest {
        val builder = builder().apply { goToSizes() }
        builder.updateLine(builder.quote.lines.single().copy(measurement = Measurement.Dimensions(0, 2110)))
        builder.next()
        assertEquals(QuoteStep.Sizes, builder.state.value.step)
    }

    @Test
    fun gstNeedsAGstinAndFollowsTheCustomersState() = runTest {
        val unregistered = builder(business = BusinessProfile(name = "UMA"))
        assertFalse(unregistered.quote.gstEnabled)
        unregistered.toggleGst()
        assertFalse(unregistered.quote.gstEnabled)
        assertNotNull(unregistered.state.value.message)

        val registered = builder()
        assertTrue(registered.quote.gstEnabled)
        registered.setCustomer(darshan.copy(gstin = "27AAACR5055K1Z5"))
        assertTrue(registered.quote.interState)
    }

    @Test
    fun sharingMarksTheQuoteUnlessCancelled() = runTest {
        val builder = builder().apply { goToSizes() }
        builder.next()
        sharer.result = ShareResult.Cancelled
        builder.next()
        builder.state.first { !it.isBusy }
        assertEquals(DocumentStatus.Draft, builder.quote.status)
        sharer.result = ShareResult.Opened
        builder.next()
        builder.state.first { !it.isBusy }
        assertEquals(DocumentStatus.Shared, builder.quote.status)
        assertEquals(ShareChannel.WhatsApp, builder.quote.sharedVia)
        assertEquals("QT-1.pdf", sharer.last?.fileName)
    }
}

private fun trade(id: String, charges: List<ChargePreset>) = Trade(
    id = id, name = id, shortName = id, fieldsHint = "", icon = TradeIcon.Window, sortOrder = 0,
    unitRules = listOf(UnitRule.Area), defaultFields = emptyList(), defaultCharges = charges,
)

private val windows = trade("windows", listOf(ChargePreset("Transport", Money.rupees(5_000))))
private val electrical = trade("electrical", emptyList())
private val window = InventoryItem(
    id = "w", tradeId = "windows", name = "Window", code = "", description = "", rate = Money.rupees(100),
    costRate = null, hsnCode = "", gstBasisPoints = 1_800, unitRule = UnitRule.Area, fields = emptyList(), stock = null,
)

private class FakeSharer : DocumentSharer {
    var result = ShareResult.Opened
    var last: ShareRequest? = null
    override suspend fun share(request: ShareRequest) = result.also { last = request }
}

private class FixedBusiness(private val profile: BusinessProfile) : BusinessProfileRepository {
    override fun observe() = flowOf(profile)
    override suspend fun save(profile: BusinessProfile) = Unit
}

private object NoCustomers : CustomerRepository {
    override fun observeRecent() = flowOf(emptyList<Customer>())
}

private object FakeCatalog : CatalogRepository {
    override fun observeTrades() = flowOf(listOf(windows, electrical))
    override fun observeItems() = flowOf(listOf(window))
    override suspend fun getItem(id: String) = window
    override suspend fun saveItem(item: InventoryItem) = Unit
    override suspend fun deleteItem(id: String) = Unit
}

private class FakeDocuments : DocumentRepository {
    val stored = MutableStateFlow(emptyMap<String, SalesDocument>())
    override fun observeAll() = stored.map { it.values.toList() }
    override fun observe(id: String) = stored.map { it[id] }
    override suspend fun get(id: String) = stored.value[id]
    override suspend fun peekNextNumber(type: DocumentType) = "QT-1"
    override suspend fun saveQuotation(quotation: SalesDocument) =
        quotation.also { stored.value += it.id to it }
    override suspend fun convertToInvoice(quotationId: String, invoice: SalesDocument) = error("Not used")
    override suspend fun deleteDraft(id: String) = Unit
    override fun observePayments() = flowOf(emptyList<Payment>())
    override suspend fun addPayment(payment: Payment) = Unit
}
