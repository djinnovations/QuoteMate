package com.djphy.quotemate.feature.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.djphy.quotemate.core.document.ShareDocumentUseCase
import com.djphy.quotemate.core.document.layout.DocumentLayout
import com.djphy.quotemate.core.document.layout.DocumentPage
import com.djphy.quotemate.core.document.share.ShareResult
import com.djphy.quotemate.core.document.template.DocumentStyle
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.PaymentMethod
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.ShareChannel
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import com.djphy.quotemate.core.domain.usecase.ConvertToInvoiceUseCase
import com.djphy.quotemate.core.domain.usecase.RecordPaymentUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PreviewUiState(
    /** What is on screen: the stored document, or a preview of the invoice it would become. */
    val document: SalesDocument? = null,
    val pages: List<DocumentPage> = emptyList(),
    val business: BusinessProfile = BusinessProfile(),
    val style: DocumentStyle = DocumentStyle.Cobalt,
    /** False while looking at an invoice that hasn't been issued yet. */
    val isIssued: Boolean = true,
    val hasQuotation: Boolean = false,
    val isBusy: Boolean = false,
    val message: String? = null,
)

private data class Extras(val type: DocumentType? = null, val isBusy: Boolean = false, val message: String? = null)

private data class LinkedDocuments(val quotation: SalesDocument?, val invoice: SalesDocument?, val opened: DocumentType)

class PreviewViewModel(
    documentId: String,
    documents: DocumentRepository,
    private val business: BusinessProfileRepository,
    private val layout: DocumentLayout,
    private val convertToInvoice: ConvertToInvoiceUseCase,
    private val recordPayment: RecordPaymentUseCase,
    private val shareDocument: ShareDocumentUseCase,
) : ViewModel() {
    private val extras = MutableStateFlow(Extras())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val linked: Flow<LinkedDocuments?> = documents.observe(documentId).flatMapLatest { opened ->
        if (opened == null) return@flatMapLatest flowOf(null)
        val other = opened.linkedDocumentId?.let(documents::observe) ?: flowOf(null)
        other.map {
            if (opened.type == DocumentType.Quotation) {
                LinkedDocuments(opened, it, opened.type)
            } else {
                LinkedDocuments(it, opened, opened.type)
            }
        }
    }

    val state: StateFlow<PreviewUiState> = combine(linked, business.observe(), extras) { linked, profile, extras ->
        val issued = when (extras.type ?: linked?.opened) {
            DocumentType.Quotation -> linked?.quotation
            else -> linked?.invoice
        }
        val shown = issued ?: linked?.quotation?.copy(type = DocumentType.Invoice, number = "Not issued yet")
        val style = DocumentStyle.named(profile.documentStyle)
        PreviewUiState(
            document = shown,
            pages = shown?.let { layout.layout(it, profile, style) }.orEmpty(),
            business = profile,
            style = style,
            isIssued = issued != null,
            hasQuotation = linked?.quotation != null,
            isBusy = extras.isBusy,
            message = extras.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PreviewUiState())

    fun show(type: DocumentType) = extras.update { it.copy(type = type) }

    fun setStyle(style: DocumentStyle) {
        viewModelScope.launch { business.save(state.value.business.copy(documentStyle = style.name)) }
    }

    fun share(channel: ShareChannel) = launchBusy {
        val current = state.value
        val document = current.document?.takeIf { current.isIssued } ?: return@launchBusy
        if (shareDocument(document, current.business, current.style, channel) == ShareResult.Unavailable) {
            showMessage("No app on this device can share a PDF")
        }
    }

    fun convert() = launchBusy {
        val id = state.value.document?.id ?: return@launchBusy
        convertToInvoice(id)?.let { invoice ->
            show(DocumentType.Invoice)
            showMessage("${invoice.number} is ready to share")
        }
    }

    fun pay(amount: Money, method: PaymentMethod) = launchBusy {
        val id = state.value.document?.id ?: return@launchBusy
        recordPayment(id, amount, method)
        showMessage("Payment recorded")
    }

    fun messageShown() = extras.update { it.copy(message = null) }

    private fun showMessage(text: String) = extras.update { it.copy(message = text) }

    private fun launchBusy(block: suspend () -> Unit) {
        if (extras.value.isBusy) return
        extras.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: IllegalArgumentException) {
                showMessage(error.message ?: "That didn't work")
            } finally {
                extras.update { it.copy(isBusy = false) }
            }
        }
    }
}
