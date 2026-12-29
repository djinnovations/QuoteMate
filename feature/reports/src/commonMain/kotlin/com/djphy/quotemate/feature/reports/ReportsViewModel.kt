package com.djphy.quotemate.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.djphy.quotemate.core.domain.usecase.ObserveSalesReportUseCase
import com.djphy.quotemate.core.domain.usecase.SalesReport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class ReportsUiState(val report: SalesReport? = null, val canGoForward: Boolean = false)

class ReportsViewModel(observeReport: ObserveSalesReportUseCase) : ViewModel() {
    private val monthsBack = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ReportsUiState> = monthsBack
        .flatMapLatest { back -> observeReport(back).map { ReportsUiState(it, canGoForward = back > 0) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun previousMonth() = monthsBack.update { it + 1 }

    fun nextMonth() = monthsBack.update { maxOf(0, it - 1) }
}
