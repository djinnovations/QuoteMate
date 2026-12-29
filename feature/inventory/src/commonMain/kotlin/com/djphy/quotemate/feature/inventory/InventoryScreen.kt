package com.djphy.quotemate.feature.inventory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.Badge
import com.djphy.quotemate.core.designsystem.component.ButtonKind
import com.djphy.quotemate.core.designsystem.component.ChoiceChip
import com.djphy.quotemate.core.designsystem.component.EmptyState
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.ScreenHeading
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.component.badgeLabel
import com.djphy.quotemate.core.designsystem.component.badgeTone
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.calc.describeBoxes
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.model.format
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun InventoryScreen(
    onAddItem: (tradeId: String?) -> Unit,
    onEditItem: (id: String) -> Unit,
    viewModel: InventoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.isLoading) return

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item {
            Row(
                Modifier.padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScreenHeading("Material Inventory", "Pre-save rates & smart unit rules.", Modifier.weight(1f))
                QmButton(
                    "Add Item", { onAddItem(state.selectedTradeId) }, kind = ButtonKind.Accent, icon = QmIcon.AddBox,
                )
            }
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                ChoiceChip("All (${state.items.size})", state.selectedTradeId == null, { viewModel.selectTrade(null) })
                state.trades.forEach { trade ->
                    ChoiceChip(trade.shortName, trade.id == state.selectedTradeId, { viewModel.selectTrade(trade.id) })
                }
            }
        }
        if (state.items.isEmpty()) {
            item {
                EmptyState(
                    QmIcon.Inventory, "No materials saved",
                    "Add what you sell once, then tap it into any quote.",
                )
            }
        }
        items(state.visibleItems, key = { it.id }) { item ->
            ItemCard(item, { onEditItem(item.id) }, Modifier.padding(horizontal = Spacing.lg))
        }
    }
}

@Composable
private fun ItemCard(item: InventoryItem, onClick: () -> Unit, modifier: Modifier) {
    QmCard(modifier, onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Badge(item.unitRule.badgeLabel, item.unitRule.badgeTone)
                    Text(
                        item.code,
                        style = QuoteMateTheme.mono.small,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                SupportingText(item.details())
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(item.rate.format(), style = QuoteMateTheme.mono.medium)
                SupportingText("per ${item.unitRule.billingUnit.singular}")
            }
        }
    }
}

private fun InventoryItem.details(): String {
    val rule = unitRule
    val packing = if (rule is UnitRule.Boxed) {
        "1 Box = ${rule.piecesPerBox} Pcs (${rule.areaPerBox.format()} Sq.Ft)"
    } else {
        description
    }
    val inStock = stock?.let { stock ->
        "Stock: " + if (rule is UnitRule.Boxed) {
            rule.describeBoxes((stock.hundredths / 100).toInt())
        } else {
            "${stock.format()} ${rule.billingUnit.label(stock)}"
        }
    }
    return listOfNotNull(packing.ifBlank { null }, inStock).joinToString(" • ")
}
