package com.djphy.quotemate.core.domain.usecase

import com.djphy.quotemate.core.domain.calc.totals
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.sum
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class Dashboard(
    val today: LocalDate,
    val quotedAmount: Money,
    val quotesSent: Int,
    val convertedAmount: Money,
    /** Share of this month's sent quotations that became invoices; null before anything is sent. */
    val winRatePercent: Int?,
    val documents: List<SalesDocument>,
)

class ObserveDashboardUseCase(private val documents: DocumentRepository, private val clock: Clock) {
    operator fun invoke(): Flow<Dashboard> = documents.observeAll().map { all ->
        val today = clock.today()
        val sent = all.filter {
            it.type == DocumentType.Quotation && it.status != DocumentStatus.Draft && it.issuedOn.isSameMonth(today)
        }
        val won = sent.filter { it.status == DocumentStatus.Invoiced }
        Dashboard(
            today = today,
            quotedAmount = sent.map { it.totals.grandTotal }.sum(),
            quotesSent = sent.size,
            convertedAmount = won.map { it.totals.grandTotal }.sum(),
            winRatePercent = if (sent.isEmpty()) null else won.size * 100 / sent.size,
            // A converted quotation is represented by its invoice.
            documents = all.filterNot { it.status == DocumentStatus.Invoiced },
        )
    }
}

internal fun LocalDate.isSameMonth(other: LocalDate) = year == other.year && month == other.month
