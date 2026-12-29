package com.djphy.quotemate.feature.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.Badge
import com.djphy.quotemate.core.designsystem.component.BadgeTone
import com.djphy.quotemate.core.designsystem.component.ButtonKind
import com.djphy.quotemate.core.designsystem.component.ChoiceChip
import com.djphy.quotemate.core.designsystem.component.ConfirmDialog
import com.djphy.quotemate.core.designsystem.component.EmptyState
import com.djphy.quotemate.core.designsystem.component.NoticeCard
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.QmIconButton
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.component.icon
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.calc.balanceDue
import com.djphy.quotemate.core.domain.calc.totals
import com.djphy.quotemate.core.domain.model.DocumentStatus
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.core.domain.model.formatShort
import com.djphy.quotemate.core.domain.model.shortMonth
import com.djphy.quotemate.core.domain.usecase.Dashboard
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardScreen(
    onNewQuote: (tradeId: String) -> Unit,
    onEditQuote: (id: String) -> Unit,
    onOpenDocument: (id: String) -> Unit,
    onAddBusiness: () -> Unit,
    viewModel: DashboardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var draftToDelete by remember { mutableStateOf<SalesDocument?>(null) }
    val dashboard = state.dashboard ?: return

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (state.needsBusinessDetails) {
            item {
                NoticeCard(
                    "Add your business name once and it goes on every PDF.",
                    Modifier.padding(horizontal = Spacing.lg),
                    action = "Add",
                    onAction = onAddBusiness,
                )
            }
        }
        item { Metrics(dashboard, Modifier.padding(horizontal = Spacing.lg)) }
        item { TradeTemplates(state, onNewQuote) }
        item {
            Column(
                Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text("Recent Quotes", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    DocumentFilter.entries.forEach {
                        ChoiceChip(it.label, it == state.filter, { viewModel.setFilter(it) }, compact = true)
                    }
                }
            }
        }
        if (state.documents.isEmpty()) {
            item {
                EmptyState(
                    QmIcon.Quote,
                    if (dashboard.documents.isEmpty()) "Your first quote is a minute away" else "Nothing here yet",
                    if (dashboard.documents.isEmpty()) "Tap a trade template above to start with units filled in."
                    else "Quotes will show up here as you send and invoice them.",
                )
            }
        }
        items(state.documents, key = { it.id }) { document ->
            DocumentCard(
                document = document,
                onOpen = { onOpenDocument(document.id) },
                onEdit = { onEditQuote(document.id) },
                onDuplicate = { viewModel.duplicate(document.id, onEditQuote) },
                onDelete = { draftToDelete = document },
                modifier = Modifier.padding(horizontal = Spacing.lg),
            )
        }
    }

    draftToDelete?.let { draft ->
        ConfirmDialog(
            title = "Delete this draft?",
            message = "${draft.number} for ${draft.customer.name} will be removed. This can't be undone.",
            confirm = "Delete",
            onConfirm = {
                viewModel.deleteDraft(draft)
                draftToDelete = null
            },
            onDismiss = { draftToDelete = null },
        )
    }
}

@Composable
private fun Metrics(dashboard: Dashboard, modifier: Modifier) {
    val success = QuoteMateTheme.status.success
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        MetricCard(
            "Quoted (${dashboard.today.shortMonth})",
            dashboard.quotedAmount.formatRounded(),
            if (dashboard.quotesSent == 1) "1 quote sent" else "${dashboard.quotesSent} quotes sent",
            QmIcon.TrendingUp, MaterialTheme.colorScheme.primary, success, Modifier.weight(1f),
        )
        MetricCard(
            "Converted",
            dashboard.convertedAmount.formatRounded(),
            dashboard.winRatePercent?.let { "$it% win rate" } ?: "No quotes sent yet",
            QmIcon.CheckCircle, success, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    note: String,
    icon: QmIcon,
    iconTint: Color,
    noteColor: Color,
    modifier: Modifier,
) {
    QmCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            QmIcon(icon, tint = iconTint)
        }
        Text(value, style = QuoteMateTheme.mono.large, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(note, style = MaterialTheme.typography.bodySmall, color = noteColor)
    }
}

@Composable
private fun TradeTemplates(state: DashboardUiState, onNewQuote: (String) -> Unit) {
    Column(Modifier.padding(top = Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Row(Modifier.padding(horizontal = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Text("1-Tap Trade Templates", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            SupportingText("Pre-filled units")
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            state.trades.forEach { trade ->
                ChoiceChip(trade.shortName, selected = false, { onNewQuote(trade.id) }, icon = trade.icon.icon)
            }
        }
    }
}

@Composable
private fun DocumentCard(
    document: SalesDocument,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier,
) {
    val isDraft = document.status == DocumentStatus.Draft
    QmCard(modifier, onClick = if (isDraft) onEdit else onOpen) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(document.number, style = QuoteMateTheme.mono.small, color = MaterialTheme.colorScheme.primary)
            val (label, tone) = document.statusBadge()
            Row(Modifier.weight(1f)) { Badge(label, tone) }
            Text(document.totals.grandTotal.formatRounded(), style = QuoteMateTheme.mono.medium)
        }
        Text(
            document.customer.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        SupportingText("${document.summary()} • ${document.issuedOn.formatShort()}")
        HorizontalDivider(Modifier.padding(vertical = Spacing.sm), color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                isDraft -> {
                    QmButton("Resume Quote", onEdit, Modifier.weight(1f), ButtonKind.Secondary, QmIcon.Edit)
                    QmIconButton(QmIcon.Delete, "Delete draft", onDelete)
                }
                document.type == DocumentType.Quotation -> {
                    QmButton("View & Share PDF", onOpen, Modifier.weight(1f), icon = QmIcon.Pdf)
                    QmButton("Edit", onEdit, kind = ButtonKind.Secondary, icon = QmIcon.Edit)
                }
                else -> {
                    QmButton("Open Invoice", onOpen, Modifier.weight(1f), ButtonKind.Secondary, QmIcon.Receipt)
                    QmButton("Duplicate", onDuplicate, kind = ButtonKind.Secondary, icon = QmIcon.Copy)
                }
            }
        }
    }
}

private fun SalesDocument.statusBadge(): Pair<String, BadgeTone> = when {
    status == DocumentStatus.Draft -> "Draft" to BadgeTone.Neutral
    type == DocumentType.Quotation -> "Shared • ${sharedVia?.label ?: "PDF"}" to BadgeTone.Accent
    !balanceDue.isPositive -> "Invoice • Paid" to BadgeTone.Success
    amountPaid.isPositive -> "Invoice • Part paid" to BadgeTone.Accent
    else -> "Invoice • Unpaid" to BadgeTone.Accent
}

private fun SalesDocument.summary(): String {
    val names = lines.map { it.name }.distinct()
    return when {
        names.isEmpty() -> "No items yet"
        names.size <= 2 -> names.joinToString(" + ")
        else -> "${names.take(2).joinToString(" + ")} + ${names.size - 2} more"
    }
}
