package com.djphy.quotemate.feature.quotebuilder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.djphy.quotemate.core.document.ShareDocumentUseCase
import com.djphy.quotemate.core.document.share.ShareResult
import com.djphy.quotemate.core.document.template.DocumentStyle
import com.djphy.quotemate.core.domain.model.Charge
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.ShareChannel
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.repository.CustomerRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import com.djphy.quotemate.core.domain.usecase.CreateLineUseCase
import com.djphy.quotemate.core.domain.usecase.CreateQuotationUseCase
import com.djphy.quotemate.core.domain.usecase.SaveQuotationUseCase
import com.djphy.quotemate.core.domain.usecase.chargesFor
import com.djphy.quotemate.core.domain.usecase.isInterState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuoteBuilderArgs(val documentId: String?, val tradeId: String?)

/** What the builder reads. Grouped so the ViewModel's constructor stays about behaviour. */
class QuoteBuilderSources(
    val documents: DocumentRepository,
    val catalog: CatalogRepository,
    val customers: CustomerRepository,
    val business: BusinessProfileRepository,
)

class QuoteBuilderViewModel(
    args: QuoteBuilderArgs,
    private val savedState: SavedStateHandle,
    private val sources: QuoteBuilderSources,
    private val createQuotation: CreateQuotationUseCase,
    private val createLine: CreateLineUseCase,
    private val saveQuotation: SaveQuotationUseCase,
    private val shareDocument: ShareDocumentUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(QuoteBuilderState())
    val state: StateFlow<QuoteBuilderState> = mutableState.asStateFlow()

    /** The version in the database, to know whether there is anything to save. */
    private var stored: SalesDocument? = null

    /** Lines of unticked items, so ticking an item again brings its sizes back. */
    private val removedLines = mutableMapOf<String, List<LineItem>>()

    init {
        viewModelScope.launch {
            load(args)
            combine(
                sources.catalog.observeTrades(),
                sources.catalog.observeItems(),
                sources.customers.observeRecent(),
                sources.business.observe(),
            ) { trades, items, customers, business ->
                mutableState.update {
                    it.copy(
                        trades = trades,
                        items = items,
                        recentCustomers = customers.take(MAX_RECENT_CUSTOMERS),
                        business = business,
                    )
                }
            }.collect {}
        }
    }

    private suspend fun load(args: QuoteBuilderArgs) {
        val business = sources.business.observe().first()
        // After Android restarts the process, carry on with the draft that was already saved.
        val id = savedState.get<String>(KEY_DOCUMENT) ?: args.documentId
        val existing = id?.let { sources.documents.get(it) }?.takeIf { it.isEditable }
        val quotation = existing ?: createQuotation(
            business,
            number = sources.documents.peekNextNumber(DocumentType.Quotation),
        ).copy(tradeIds = listOfNotNull(args.tradeId))
        stored = existing
        val step = savedState.get<String>(KEY_STEP)?.let(QuoteStep::valueOf)?.takeIf { existing != null }
            ?: existing?.let(::resumeStep)
            ?: QuoteStep.Customer
        mutableState.update { it.copy(quotation = quotation, business = business, step = step) }
    }

    private fun resumeStep(document: SalesDocument) = when {
        document.tradeIds.isEmpty() -> QuoteStep.Trade
        document.lines.isEmpty() -> QuoteStep.Items
        else -> QuoteStep.Sizes
    }

    // region Step 1: customer
    fun setCustomer(customer: Customer) = edit { copy(customer = customer) }
    // endregion

    // region Step 2: trade
    fun toggleTrade(trade: Trade) = edit {
        copy(tradeIds = if (trade.id in tradeIds) tradeIds - trade.id else tradeIds + trade.id)
    }
    // endregion

    // region Step 3: items
    fun toggleItem(item: InventoryItem) = edit {
        val (matching, others) = lines.partition { it.itemId == item.id }
        if (matching.isEmpty()) {
            copy(lines = lines + (removedLines.remove(item.id) ?: listOf(createLine(item))))
        } else {
            removedLines[item.id] = matching
            copy(lines = others)
        }
    }
    // endregion

    // region Step 4: sizes
    fun updateLine(line: LineItem) = edit { copy(lines = lines.map { if (it.id == line.id) line else it }) }

    fun duplicateLine(line: LineItem) = edit {
        val index = lines.indexOfFirst { it.id == line.id }
        copy(lines = lines.toMutableList().apply { add(index + 1, createLine.duplicate(line)) })
    }

    fun removeLine(line: LineItem) = edit { copy(lines = lines.filterNot { it.id == line.id }) }

    fun toggleCharge(charge: Charge) = updateCharge(charge.copy(enabled = !charge.enabled))

    fun setChargeAmount(charge: Charge, amount: Money) = updateCharge(charge.copy(amount = amount))

    private fun updateCharge(charge: Charge) = edit {
        copy(charges = charges.map { if (it.name == charge.name) charge else it })
    }

    fun toggleGst() {
        if (!state.value.business.isGstRegistered) {
            showMessage("Add your GSTIN in business details to charge GST")
        } else {
            edit { copy(gstEnabled = !gstEnabled) }
        }
    }
    // endregion

    fun next() {
        val current = state.value
        if (current.isBusy) return
        current.blocker?.let { return showMessage(it) }
        val next = current.step.next ?: return shareOnWhatsApp()
        if (current.step == QuoteStep.Trade) applyTrades()
        launchBusy {
            save()
            goTo(next)
        }
    }

    /** Returns false when already on the first step, so the screen can close. */
    fun back(): Boolean {
        val previous = state.value.step.previous ?: return false
        goTo(previous)
        return true
    }

    fun goTo(step: QuoteStep) {
        savedState[KEY_STEP] = step.name
        mutableState.update { it.copy(step = step) }
    }

    /** Saves the draft, then runs [then] with its id, or null if there was nothing worth keeping. */
    fun saveAndThen(then: (documentId: String?) -> Unit) {
        if (state.value.isBusy) return
        launchBusy {
            if (state.value.quotation?.customer?.name.isNullOrBlank()) {
                then(null)
            } else {
                then(save().id)
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    private fun shareOnWhatsApp() = launchBusy {
        val current = state.value
        val style = DocumentStyle.named(current.business.documentStyle)
        when (shareDocument(save(), current.business, style, ShareChannel.WhatsApp)) {
            ShareResult.Unavailable -> showMessage("No app on this device can share a PDF")
            ShareResult.Opened -> refresh()
            ShareResult.Cancelled -> Unit
        }
    }

    /** Drops items of trades that were unticked, and offers the charges of the ones that weren't. */
    private fun applyTrades() {
        val trades = state.value.selectedTrades
        edit { copy(lines = lines.filter { it.tradeId in tradeIds }, charges = chargesFor(trades, charges)) }
    }

    private suspend fun save(): SalesDocument {
        val quotation = checkNotNull(state.value.quotation)
        if (quotation == stored) return quotation
        return saveQuotation(quotation.copy(customer = quotation.customer.trimmed())).also(::onStored)
    }

    private suspend fun refresh() {
        state.value.quotation?.id?.let { sources.documents.get(it) }?.let(::onStored)
    }

    private fun onStored(document: SalesDocument) {
        stored = document
        savedState[KEY_DOCUMENT] = document.id
        mutableState.update { it.copy(quotation = document) }
    }

    private fun Customer.trimmed() = copy(name = name.trim(), phone = phone.trim())

    private fun edit(change: SalesDocument.() -> SalesDocument) = mutableState.update { current ->
        val changed = current.quotation?.change()
        current.copy(quotation = changed?.copy(interState = isInterState(current.business, changed.customer)))
    }

    private fun showMessage(text: String) = mutableState.update { it.copy(message = text) }

    private fun launchBusy(block: suspend () -> Unit) {
        mutableState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                mutableState.update { it.copy(isBusy = false) }
            }
        }
    }

    private companion object {
        const val KEY_DOCUMENT = "document"
        const val KEY_STEP = "step"
        const val MAX_RECENT_CUSTOMERS = 8
    }
}
