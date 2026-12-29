package com.djphy.quotemate.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.Badge
import com.djphy.quotemate.core.designsystem.component.BadgeTone
import com.djphy.quotemate.core.designsystem.component.NoticeCard
import com.djphy.quotemate.core.designsystem.component.ProgressBar
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.QmIconButton
import com.djphy.quotemate.core.designsystem.component.ScreenHeading
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.core.domain.model.shortMonth
import com.djphy.quotemate.core.domain.usecase.LedgerEntry
import com.djphy.quotemate.core.domain.usecase.SalesReport
import com.djphy.quotemate.core.domain.usecase.TradeRevenue
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ReportsScreen(onOpenDocument: (id: String) -> Unit, viewModel: ReportsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val report = state.report ?: return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        ScreenHeading("Sales & Profit", "From your invoices, before GST.")
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QmIconButton(QmIcon.Back, "Previous month", viewModel::previousMonth)
            Text("${report.month.shortMonth} ${report.month.year}", style = MaterialTheme.typography.titleMedium)
            if (state.canGoForward) {
                QmIconButton(QmIcon.Forward, "Next month", viewModel::nextMonth)
            } else {
                Badge("This month", BadgeTone.Neutral)
            }
        }
        ProfitCard(report)
        if (report.linesWithoutCost > 0) {
            val lines = if (report.linesWithoutCost == 1) "1 invoiced item has" else
                "${report.linesWithoutCost} invoiced items have"
            NoticeCard("$lines no cost rate, so real profit is lower. Add costs in Inventory to track new invoices fully.")
        }
        RevenueByTrade(report.revenueByTrade)
        Ledger(report.ledger, onOpenDocument)
    }
}

@Composable
private fun ProfitCard(report: SalesReport) {
    val scheme = MaterialTheme.colorScheme
    val margin = report.margin
    Column(
        Modifier.fillMaxWidth().background(scheme.primary, MaterialTheme.shapes.large).padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Net Profit (After Material & Labour)",
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onPrimary,
            )
            if (margin != null) Badge("${margin / 100}% Margin", if (margin >= 0) BadgeTone.Success else BadgeTone.Accent)
        }
        Text(
            report.profit.formatRounded(),
            style = QuoteMateTheme.mono.large.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize),
            color = scheme.onPrimary,
        )
        HorizontalDivider(color = scheme.onPrimary.copy(alpha = 0.25f))
        Row {
            ProfitPart("Billed Revenue", report.revenue, Modifier.weight(1f))
            ProfitPart("Material + Labour", report.cost, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfitPart(label: String, amount: Money, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onPrimary
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = color)
        Text(amount.formatRounded(), style = QuoteMateTheme.mono.medium, color = color)
    }
}

@Composable
private fun RevenueByTrade(trades: List<TradeRevenue>) {
    val scheme = MaterialTheme.colorScheme
    val colors = listOf(scheme.primary, scheme.secondary, QuoteMateTheme.status.success, scheme.tertiaryContainer, scheme.outline)
    QmCard(spacing = Spacing.md) {
        Text("Revenue by Trade", style = MaterialTheme.typography.titleMedium)
        if (trades.isEmpty()) SupportingText("Convert a quote to an invoice and it shows up here.")
        trades.forEachIndexed { index, trade ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Row {
                    Text(trade.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("${trade.revenue.formatRounded()} (${trade.percent}%)", style = QuoteMateTheme.mono.small)
                }
                ProgressBar(trade.percent / 100f, colors[index.coerceAtMost(colors.lastIndex)])
            }
        }
    }
}

@Composable
private fun Ledger(entries: List<LedgerEntry>, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Customer Ledger", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            SupportingText("Pending vs Paid")
        }
        QmCard(spacing = Spacing.sm) {
            if (entries.isEmpty()) SupportingText("Unpaid and settled invoices are listed here.")
            entries.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(entry.documentId) }.padding(vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.customerName, style = MaterialTheme.typography.titleMedium)
                        SupportingText("${entry.number} • ${entry.status()}")
                    }
                    Text(
                        (if (entry.isSettled) entry.total else entry.balance).formatRounded(),
                        style = QuoteMateTheme.mono.medium,
                        color = QuoteMateTheme.status.run { if (entry.isSettled) success else warning },
                    )
                }
            }
        }
    }
}

private fun LedgerEntry.status(): String = when {
    isSettled -> "Settled" + lastPaymentMethod?.let { " via ${it.label}" }.orEmpty()
    balance < total -> "Balance due"
    else -> "Unpaid"
}
