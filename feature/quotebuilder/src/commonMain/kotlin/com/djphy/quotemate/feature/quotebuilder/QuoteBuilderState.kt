package com.djphy.quotemate.feature.quotebuilder

import com.djphy.quotemate.core.domain.calc.billedQuantity
import com.djphy.quotemate.core.domain.calc.calculateTotals
import com.djphy.quotemate.core.domain.calc.DocumentTotals
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Customer
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.Trade

enum class QuoteStep(val label: String, val nextLabel: String) {
    Customer("Customer", "Next: Choose Trade"),
    Trade("Trade", "Next: Pick Items"),
    Items("Pick Items", "Next: Sizes & Units"),
    Sizes("Sizes & Units", "Next: Review & Share"),
    Share("Share PDF", "Send on WhatsApp"),
    ;

    val number: Int get() = ordinal + 1
    val previous: QuoteStep? get() = entries.getOrNull(ordinal - 1)
    val next: QuoteStep? get() = entries.getOrNull(ordinal + 1)
}

data class QuoteBuilderState(
    val step: QuoteStep = QuoteStep.Customer,
    /** Null while loading. */
    val quotation: SalesDocument? = null,
    val business: BusinessProfile = BusinessProfile(),
    val trades: List<Trade> = emptyList(),
    val items: List<InventoryItem> = emptyList(),
    val recentCustomers: List<Customer> = emptyList(),
    val isBusy: Boolean = false,
    val message: String? = null,
) {
    val totals: DocumentTotals?
        get() = quotation?.run { calculateTotals(lines, charges, gstEnabled, interState) }

    val selectedTrades: List<Trade> get() = trades.filter { it.id in quotation?.tradeIds.orEmpty() }

    val availableItems: List<InventoryItem> get() = items.filter { it.tradeId in quotation?.tradeIds.orEmpty() }

    /** What still needs doing on this step, or null when the user can move on. */
    val blocker: String?
        get() {
            val quote = quotation ?: return "Loading"
            return when (step) {
                QuoteStep.Customer -> "Add a customer name".takeIf { quote.customer.name.isBlank() }
                QuoteStep.Trade -> "Pick at least one trade".takeIf { quote.tradeIds.isEmpty() }
                QuoteStep.Items -> "Tap at least one item".takeIf { quote.lines.isEmpty() }
                QuoteStep.Sizes, QuoteStep.Share -> when {
                    quote.lines.isEmpty() -> "Add at least one item"
                    quote.lines.any { it.billedQuantity == Quantity.Zero } -> "Enter a size or quantity for every item"
                    else -> null
                }
            }
        }
}
