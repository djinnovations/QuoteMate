package com.djphy.quotemate.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import com.djphy.quotemate.core.domain.usecase.Dashboard
import com.djphy.quotemate.core.domain.usecase.DuplicateDocumentUseCase
import com.djphy.quotemate.core.domain.usecase.ObserveDashboardUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DocumentFilter(val label: String) {
    All("All"),
    Pending("Pending"),
    Invoiced("Invoiced"),
    ;

    fun matches(document: SalesDocument) = when (this) {
        All -> true
        Pending -> document.type == DocumentType.Quotation
        Invoiced -> document.type == DocumentType.Invoice
    }
}

data class DashboardUiState(
    val dashboard: Dashboard? = null,
    val trades: List<Trade> = emptyList(),
    val filter: DocumentFilter = DocumentFilter.All,
    val needsBusinessDetails: Boolean = false,
) {
    val documents: List<SalesDocument> get() = dashboard?.documents.orEmpty().filter(filter::matches)
}

class DashboardViewModel(
    observeDashboard: ObserveDashboardUseCase,
    catalog: CatalogRepository,
    business: BusinessProfileRepository,
    private val duplicateDocument: DuplicateDocumentUseCase,
    private val documents: DocumentRepository,
) : ViewModel() {
    private val filter = MutableStateFlow(DocumentFilter.All)

    val state: StateFlow<DashboardUiState> = combine(
        observeDashboard(),
        catalog.observeTrades(),
        business.observe(),
        filter,
    ) { dashboard, trades, profile, filter ->
        DashboardUiState(dashboard, trades, filter, needsBusinessDetails = !profile.isComplete)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun setFilter(value: DocumentFilter) {
        filter.value = value
    }

    fun duplicate(id: String, onCreated: (String) -> Unit) {
        viewModelScope.launch { duplicateDocument(id)?.let { onCreated(it.id) } }
    }

    fun deleteDraft(document: SalesDocument) {
        if (document.status == DocumentStatus.Draft) viewModelScope.launch { documents.deleteDraft(document.id) }
    }
}
