package com.djphy.quotemate.feature.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class InventoryUiState(
    val isLoading: Boolean = true,
    val items: List<InventoryItem> = emptyList(),
    /** Only trades that have items, so no filter leads to an empty list. */
    val trades: List<Trade> = emptyList(),
    val selectedTradeId: String? = null,
) {
    val visibleItems: List<InventoryItem>
        get() = if (selectedTradeId == null) items else items.filter { it.tradeId == selectedTradeId }
}

class InventoryViewModel(catalog: CatalogRepository) : ViewModel() {
    private val selectedTrade = MutableStateFlow<String?>(null)

    val state: StateFlow<InventoryUiState> = combine(
        catalog.observeItems(),
        catalog.observeTrades(),
        selectedTrade,
    ) { items, trades, selected ->
        val used = trades.filter { trade -> items.any { it.tradeId == trade.id } }
        InventoryUiState(
            isLoading = false,
            items = items,
            trades = used,
            selectedTradeId = selected?.takeIf { id -> used.any { it.id == id } },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InventoryUiState())

    fun selectTrade(id: String?) {
        selectedTrade.value = id
    }
}
