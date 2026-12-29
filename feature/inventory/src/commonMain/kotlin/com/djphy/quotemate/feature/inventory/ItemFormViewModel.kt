package com.djphy.quotemate.feature.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.djphy.quotemate.core.domain.model.GstRates
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.QuickField
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.model.toInputText
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.usecase.IdGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FieldInput(val name: String = "", val options: String = "")

/** Form text is kept as typed and only turned into an [InventoryItem] on save. */
data class ItemFormState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val trades: List<Trade> = emptyList(),
    val tradeId: String = "",
    val name: String = "",
    val rate: String = "",
    val costRate: String = "",
    val unitRule: UnitRule = UnitRule.Area,
    val piecesPerBox: String = "",
    val areaPerBox: String = "",
    val fields: List<FieldInput> = emptyList(),
    val code: String = "",
    val description: String = "",
    val hsnCode: String = "",
    val gstBasisPoints: Int = GstRates.STANDARD,
    /** In boxes for boxed items, in billing units otherwise. */
    val stock: String = "",
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
) {
    val trade: Trade? get() = trades.find { it.id == tradeId }

    /** Unit rules offered for the trade, plus the item's own if it's an unusual one. */
    val ruleOptions: List<UnitRule>
        get() {
            val offered = trade?.unitRules.orEmpty()
            return if (offered.any { it.isSameKindAs(unitRule) }) offered else offered + unitRule
        }

    val nameError get() = "Enter a name".takeIf { name.isBlank() }
    val rateError get() = "Enter a rate".takeIf { Money.parse(rate)?.isPositive != true }
    val costError get() = "Check this amount".takeIf { costRate.isNotBlank() && Money.parse(costRate) == null }
    val piecesError get() = "Enter pieces".takeIf { isBoxed && parsedPieces == null }
    val areaError get() = "Enter area".takeIf { isBoxed && parsedArea == null }
    val stockError get() = "Check this number".takeIf { stock.isNotBlank() && Quantity.parse(stock) == null }
    val isValid
        get() = listOf(nameError, rateError, costError, piecesError, areaError, stockError).all { it == null }

    val isBoxed get() = unitRule is UnitRule.Boxed
    private val parsedPieces get() = piecesPerBox.toIntOrNull()?.takeIf { it in 1..10_000 }
    private val parsedArea get() = Quantity.parse(areaPerBox)?.takeIf { it > Quantity.Zero }

    fun toItem(id: String): InventoryItem {
        val rule = if (isBoxed) UnitRule.Boxed(parsedPieces!!, parsedArea!!) else unitRule
        val enteredStock = Quantity.parse(stock)
        return InventoryItem(
            id = id,
            tradeId = tradeId,
            name = name.trim(),
            code = code.trim(),
            description = description.trim(),
            rate = Money.parse(rate)!!,
            costRate = Money.parse(costRate),
            hsnCode = hsnCode.trim(),
            gstBasisPoints = gstBasisPoints,
            unitRule = rule,
            fields = fields.mapNotNull { it.toQuickField() }.distinctBy { it.name },
            stock = if (rule is UnitRule.Boxed) enteredStock?.times(rule.piecesPerBox) else enteredStock,
        )
    }
}

internal fun UnitRule.isSameKindAs(other: UnitRule): Boolean =
    this == other || (this is UnitRule.Boxed && other is UnitRule.Boxed)

private fun FieldInput.toQuickField(): QuickField? {
    val choices = options.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    return if (name.isBlank() || choices.isEmpty()) null else QuickField(name.trim(), choices)
}

private fun QuickField.toInput() = FieldInput(name, options.joinToString(", "))

class ItemFormViewModel(
    private val itemId: String?,
    private val initialTradeId: String?,
    private val catalog: CatalogRepository,
    private val ids: IdGenerator,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ItemFormState())
    val state: StateFlow<ItemFormState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val trades = catalog.observeTrades().first()
            val item = itemId?.let { catalog.getItem(it) }
            mutableState.value = if (item != null) {
                item.toForm(trades)
            } else {
                val trade = trades.find { it.id == initialTradeId } ?: trades.first()
                ItemFormState(isLoading = false, trades = trades).withTrade(trade)
            }
        }
    }

    fun update(change: ItemFormState.() -> ItemFormState) = mutableState.update(change)

    fun selectTrade(trade: Trade) = update { withTrade(trade) }

    fun selectRule(rule: UnitRule) = update { withRule(rule) }

    fun updateField(index: Int, field: FieldInput) = update {
        copy(fields = fields.mapIndexed { i, old -> if (i == index) field else old })
    }

    fun removeField(index: Int) = update { copy(fields = fields.filterIndexed { i, _ -> i != index }) }

    fun save(onSaved: () -> Unit) {
        val form = state.value
        if (form.isSaving) return
        if (!form.isValid) {
            update { copy(showErrors = true) }
            return
        }
        update { copy(isSaving = true) }
        viewModelScope.launch {
            catalog.saveItem(form.toItem(itemId ?: ids.newId()))
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = itemId ?: return
        viewModelScope.launch {
            catalog.deleteItem(id)
            onDeleted()
        }
    }
}

/** Choosing a trade fills in its units, quick-pick fields and GST rate. */
private fun ItemFormState.withTrade(trade: Trade) = copy(
    tradeId = trade.id,
    fields = trade.defaultFields.map { it.toInput() },
    gstBasisPoints = trade.defaultGstBasisPoints,
).withRule(trade.unitRules.first())

private fun ItemFormState.withRule(rule: UnitRule) = copy(
    unitRule = rule,
    piecesPerBox = (rule as? UnitRule.Boxed)?.piecesPerBox?.toString() ?: piecesPerBox,
    areaPerBox = (rule as? UnitRule.Boxed)?.areaPerBox?.toInputText() ?: areaPerBox,
)

private fun InventoryItem.toForm(trades: List<Trade>): ItemFormState {
    val boxed = unitRule as? UnitRule.Boxed
    return ItemFormState(
        isLoading = false,
        isNew = false,
        trades = trades,
        tradeId = tradeId,
        name = name,
        rate = rate.toInputText(),
        costRate = costRate?.toInputText().orEmpty(),
        unitRule = unitRule,
        piecesPerBox = boxed?.piecesPerBox?.toString().orEmpty(),
        areaPerBox = boxed?.areaPerBox?.toInputText().orEmpty(),
        fields = fields.map { it.toInput() },
        code = code,
        description = description,
        hsnCode = hsnCode,
        gstBasisPoints = gstBasisPoints,
        stock = stock?.let { if (boxed != null) Quantity(it.hundredths / boxed.piecesPerBox) else it }
            ?.toInputText().orEmpty(),
    )
}
