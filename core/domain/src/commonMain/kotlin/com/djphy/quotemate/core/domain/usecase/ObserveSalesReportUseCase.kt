package com.djphy.quotemate.core.domain.usecase

import com.djphy.quotemate.core.domain.calc.amount
import com.djphy.quotemate.core.domain.calc.balanceDue
import com.djphy.quotemate.core.domain.calc.cost
import com.djphy.quotemate.core.domain.calc.totals
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.PaymentMethod
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.model.sum
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class TradeRevenue(val name: String, val revenue: Money, val percent: Int)

data class LedgerEntry(
    val documentId: String,
    val customerName: String,
    val number: String,
    val total: Money,
    val balance: Money,
    val lastPaymentMethod: PaymentMethod?,
) {
    val isSettled: Boolean get() = !balance.isPositive
}

data class SalesReport(
    /** First day of the month reported on. */
    val month: LocalDate,
    /** Invoiced amount before GST, which belongs to the government and is never income. */
    val revenue: Money,
    val cost: Money,
    val revenueByTrade: List<TradeRevenue>,
    /** Lines whose cost isn't known. While above zero, profit is overstated. */
    val linesWithoutCost: Int,
    /** Every unpaid invoice, plus this month's settled ones. */
    val ledger: List<LedgerEntry>,
) {
    val profit: Money get() = revenue - cost

    /** In basis points; null without revenue. */
    val margin: Int? get() = if (revenue.isPositive) (profit.paise * 10_000 / revenue.paise).toInt() else null
}

/** Charges such as transport and labour are treated as passed on at cost, so they add no profit. */
class ObserveSalesReportUseCase(
    private val documents: DocumentRepository,
    private val catalog: CatalogRepository,
    private val clock: Clock,
) {
    /** [monthsBack] is 0 for this month, 1 for last month, and so on. */
    operator fun invoke(monthsBack: Int): Flow<SalesReport> = combine(
        documents.observeAll(),
        documents.observePayments(),
        catalog.observeTrades(),
    ) { all, payments, trades ->
        val month = monthStart(clock.today(), monthsBack)
        val invoices = all.filter { it.type == DocumentType.Invoice }
        val inMonth = invoices.filter { it.issuedOn.isSameMonth(month) }
        val lines = inMonth.flatMap { it.lines }
        val charges = inMonth.flatMap { it.charges }.filter { it.enabled }.map { it.amount }.sum()
        val lastMethod = payments.sortedBy { it.receivedOn }.associate { it.documentId to it.method }

        SalesReport(
            month = month,
            revenue = inMonth.map { it.totals.subTotal }.sum(),
            cost = lines.mapNotNull { it.cost }.sum() + charges,
            revenueByTrade = revenueByTrade(inMonth, trades),
            linesWithoutCost = lines.count { it.costRate == null },
            ledger = invoices
                .filter { it.balanceDue.isPositive || it.issuedOn.isSameMonth(month) }
                .map {
                    LedgerEntry(
                        documentId = it.id,
                        customerName = it.customer.name,
                        number = it.number,
                        total = it.totals.grandTotal,
                        balance = it.balanceDue,
                        lastPaymentMethod = lastMethod[it.id],
                    )
                },
        )
    }

    private fun revenueByTrade(invoices: List<SalesDocument>, trades: List<Trade>): List<TradeRevenue> {
        val names = trades.associate { it.id to it.shortName }
        val byTrade = invoices.flatMap { it.lines }
            .groupBy { names[it.tradeId] ?: "Other" }
            .mapValues { (_, lines) -> lines.map { it.amount }.sum() }
        val charges = invoices.flatMap { it.charges }.filter { it.enabled }.map { it.amount }.sum()
        val all = (byTrade + if (charges.isPositive) mapOf("Transport & Labour" to charges) else emptyMap())
            .filterValues { it.isPositive }.entries.sortedByDescending { it.value }
        val percents = wholePercents(all.map { it.value.paise })
        return all.mapIndexed { index, (name, revenue) -> TradeRevenue(name, revenue, percents[index]) }
    }
}

internal fun monthStart(today: LocalDate, monthsBack: Int): LocalDate {
    val months = today.year * 12 + today.month.ordinal - monthsBack
    return LocalDate(year = months / 12, month = months % 12 + 1, day = 1)
}

/** Whole percentages that always add up to 100 (largest remainder method). */
internal fun wholePercents(values: List<Long>): List<Int> {
    val total = values.sum()
    if (total <= 0) return values.map { 0 }
    val floors = values.map { (it * 100 / total).toInt() }
    val bumped = values.indices.sortedByDescending { values[it] * 100 % total }.take(100 - floors.sum()).toSet()
    return floors.mapIndexed { index, floor -> if (index in bumped) floor + 1 else floor }
}
