package com.djphy.quotemate.feature.quotebuilder.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.djphy.quotemate.core.designsystem.component.Badge
import com.djphy.quotemate.core.designsystem.component.ChoiceChip
import com.djphy.quotemate.core.designsystem.component.DashedButton
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.QmTextField
import com.djphy.quotemate.core.designsystem.component.ScreenHeading
import com.djphy.quotemate.core.designsystem.component.SelectionMark
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.component.badgeLabel
import com.djphy.quotemate.core.designsystem.component.badgeTone
import com.djphy.quotemate.core.designsystem.component.icon
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.Gstin
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.model.format
import com.djphy.quotemate.feature.quotebuilder.QuoteBuilderState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomerStep(state: QuoteBuilderState, onChange: (Customer) -> Unit) {
    val customer = state.quotation?.customer ?: return
    var showGstin by rememberSaveable { mutableStateOf(customer.gstin.isNotBlank()) }
    val hasRecent = state.recentCustomers.isNotEmpty()

    ScreenHeading(
        "Who is this quote for?",
        if (hasRecent) "Tap a recent customer or type a name once to auto-fill."
        else "Type a name once. Next time it's a single tap.",
    )
    if (hasRecent) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            state.recentCustomers.forEach { recent ->
                val selected = recent.name == customer.name && recent.phone == customer.phone
                ChoiceChip(recent.name, selected, { onChange(recent) }, showCheck = true)
            }
        }
    }
    QmCard(spacing = Spacing.md) {
        QmTextField(
            customer.name, { onChange(customer.copy(name = it)) }, "Customer name",
            placeholder = "e.g. Mr. Darshan", capitalization = KeyboardCapitalization.Words,
        )
        QmTextField(
            customer.phone, { onChange(customer.copy(phone = it)) }, "WhatsApp / Mobile",
            placeholder = "+91", icon = QmIcon.Call, keyboardType = KeyboardType.Phone,
        )
        if (showGstin || customer.gstin.isNotBlank()) {
            QmTextField(
                customer.gstin, { onChange(customer.copy(gstin = Gstin.normalise(it))) }, "Customer GSTIN",
                placeholder = "29AABCU9603R1ZM", capitalization = KeyboardCapitalization.Characters,
                error = "Check the GSTIN, it isn't complete yet"
                    .takeIf { customer.gstin.isNotBlank() && !Gstin.isValid(customer.gstin) },
            )
            if (state.quotation.interState) SupportingText("Different state from yours, so IGST applies.")
        } else {
            DashedButton("Business customer? Add GSTIN", { showGstin = true })
        }
    }
}

@Composable
internal fun TradeStep(state: QuoteBuilderState, onToggle: (Trade) -> Unit) {
    ScreenHeading("What work is this for?", "Tap one or more. Matching items and units load automatically.")
    state.trades.forEach { trade ->
        val selected = trade.id in state.quotation?.tradeIds.orEmpty()
        val scheme = MaterialTheme.colorScheme
        QmCard(selected = selected, onClick = { onToggle(trade) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(44.dp).background(
                        if (selected) scheme.primary else scheme.surfaceContainerLow, MaterialTheme.shapes.medium,
                    ),
                    contentAlignment = Alignment.Center,
                ) { QmIcon(trade.icon.icon, tint = if (selected) scheme.onPrimary else scheme.primary) }
                Column(Modifier.weight(1f)) {
                    Text(trade.name, style = MaterialTheme.typography.titleMedium)
                    SupportingText("Fields: ${trade.fieldsHint}")
                }
                SelectionMark(selected)
            }
        }
    }
}

@Composable
internal fun ItemsStep(state: QuoteBuilderState, onToggle: (InventoryItem) -> Unit, onAddItem: () -> Unit) {
    ScreenHeading("Pick items for this quote", "Tap what you need from inventory. We'll set sizes & units next.")
    state.availableItems.forEach { item ->
        val selected = state.quotation?.lines.orEmpty().any { it.itemId == item.id }
        QmCard(selected = selected, onClick = { onToggle(item) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Badge(item.unitRule.badgeLabel, item.unitRule.badgeTone)
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    if (item.description.isNotBlank()) SupportingText(item.description)
                    Text(
                        "${item.rate.format()} / ${item.unitRule.billingUnit.singular}",
                        style = QuoteMateTheme.mono.small,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SelectionMark(selected)
            }
        }
    }
    if (state.availableItems.isEmpty()) SupportingText("No saved items for this trade yet. Add your first one below.")
    DashedButton("Add New Item to Inventory", onAddItem)
}
