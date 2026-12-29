package com.djphy.quotemate.feature.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.BackTopBar
import com.djphy.quotemate.core.designsystem.component.BottomDock
import com.djphy.quotemate.core.designsystem.component.ButtonKind
import com.djphy.quotemate.core.designsystem.component.ChoiceChip
import com.djphy.quotemate.core.designsystem.component.ConfirmDialog
import com.djphy.quotemate.core.designsystem.component.DashedButton
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.QmIconButton
import com.djphy.quotemate.core.designsystem.component.QmTextField
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.component.badgeLabel
import com.djphy.quotemate.core.designsystem.component.icon
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.model.GstRates
import com.djphy.quotemate.core.domain.model.MeasureUnit
import com.djphy.quotemate.core.domain.model.formatPercent
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ItemFormScreen(
    itemId: String?,
    tradeId: String?,
    onClose: () -> Unit,
    viewModel: ItemFormViewModel = koinViewModel { parametersOf(itemId, tradeId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        BackTopBar(
            title = if (state.isNew) "Add Inventory Item" else "Edit Item",
            subtitle = "Unit rules & custom quote fields",
            onBack = onClose,
            actions = { if (!state.isNew) QmIconButton(QmIcon.Delete, "Delete item", { confirmDelete = true }) },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            if (!state.isLoading) {
                ItemAndUnitCard(state, viewModel)
                QuickFieldsCard(state, viewModel)
                MoreDetailsCard(state, viewModel)
            }
        }
        BottomDock {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                QmButton("Cancel", onClose, kind = ButtonKind.Secondary)
                QmButton(
                    if (state.isNew) "Save Item to Inventory" else "Save Changes",
                    { viewModel.save(onClose) },
                    Modifier.weight(1f),
                    icon = QmIcon.Check,
                    enabled = !state.isLoading && !state.isSaving,
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ${state.name}?",
            message = "Quotes and invoices that already use it won't change.",
            confirm = "Delete",
            onConfirm = { viewModel.delete(onClose) },
            onDismiss = { confirmDelete = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemAndUnitCard(state: ItemFormState, viewModel: ItemFormViewModel) {
    fun shown(error: String?) = error.takeIf { state.showErrors }
    QmCard(spacing = Spacing.md) {
        Text("Item & Unit Rule", style = MaterialTheme.typography.titleMedium)
        QmTextField(
            state.name, { viewModel.update { copy(name = it) } }, "Item name",
            placeholder = "e.g. TS-23 Sliding Window", error = shown(state.nameError),
        )
        ChipGroup("Category") {
            state.trades.forEach { trade ->
                ChoiceChip(
                    trade.shortName, trade.id == state.tradeId, { viewModel.selectTrade(trade) },
                    icon = trade.icon.icon, compact = true,
                )
            }
        }
        ChipGroup("How is it measured?") {
            state.ruleOptions.forEach { rule ->
                ChoiceChip(
                    rule.badgeLabel, rule.isSameKindAs(state.unitRule), { viewModel.selectRule(rule) }, compact = true,
                )
            }
        }
        if (state.isBoxed) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                QmTextField(
                    state.piecesPerBox, { viewModel.update { copy(piecesPerBox = it) } }, "Pieces per box",
                    Modifier.weight(1f), error = shown(state.piecesError), keyboardType = KeyboardType.Number,
                )
                QmTextField(
                    state.areaPerBox, { viewModel.update { copy(areaPerBox = it) } }, "Sq.Ft per box",
                    Modifier.weight(1f), error = shown(state.areaError), keyboardType = KeyboardType.Decimal,
                )
            }
        }
        val unit = (if (state.isBoxed) MeasureUnit.Piece else state.unitRule.billingUnit).singular
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            QmTextField(
                state.rate, { viewModel.update { copy(rate = it) } }, "Rate per $unit (₹)",
                Modifier.weight(1f), error = shown(state.rateError), keyboardType = KeyboardType.Decimal,
            )
            QmTextField(
                state.costRate, { viewModel.update { copy(costRate = it) } }, "Your cost (₹)",
                Modifier.weight(1f), placeholder = "Optional", error = shown(state.costError),
                keyboardType = KeyboardType.Decimal,
            )
        }
        SupportingText("Your cost is private. It's used only to work out profit in Reports.")
    }
}

@Composable
private fun QuickFieldsCard(state: ItemFormState, viewModel: ItemFormViewModel) {
    QmCard(spacing = Spacing.sm) {
        Text("Custom Quote Fields", style = MaterialTheme.typography.titleMedium)
        SupportingText("You'll tap these while quoting. Separate options with commas.")
        state.fields.forEachIndexed { index, field ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
                    .padding(Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.Bottom,
            ) {
                QmTextField(
                    field.name, { viewModel.updateField(index, field.copy(name = it)) }, "Field ${index + 1}",
                    Modifier.weight(1f), placeholder = "Field name",
                )
                QmTextField(
                    field.options, { viewModel.updateField(index, field.copy(options = it)) }, "Quick-pick options",
                    Modifier.weight(1.3f), placeholder = "Option 1, Option 2",
                )
                QmIconButton(QmIcon.Close, "Remove field ${index + 1}", { viewModel.removeField(index) })
            }
        }
        DashedButton("Add Another Field", { viewModel.update { copy(fields = fields + FieldInput()) } })
    }
}

@Composable
private fun MoreDetailsCard(state: ItemFormState, viewModel: ItemFormViewModel) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val open = expanded || (state.showErrors && state.stockError != null)
    QmCard(spacing = Spacing.md) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GST, stock & code", style = MaterialTheme.typography.titleMedium)
                SupportingText("Optional. GST is set to ${formatPercent(state.gstBasisPoints)}.")
            }
            QmButton(if (open) "Hide" else "Show", { expanded = !open }, kind = ButtonKind.Secondary)
        }
        if (open) {
            ChipGroup("GST rate") {
                GstRates.Options.forEach { rate ->
                    ChoiceChip(
                        formatPercent(rate), rate == state.gstBasisPoints,
                        { viewModel.update { copy(gstBasisPoints = rate) } }, compact = true,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                QmTextField(
                    state.hsnCode, { viewModel.update { copy(hsnCode = it.filter(Char::isDigit).take(8)) } },
                    "HSN / SAC code", Modifier.weight(1f), keyboardType = KeyboardType.Number,
                )
                val stockUnit = if (state.isBoxed) MeasureUnit.Box else state.unitRule.billingUnit
                QmTextField(
                    state.stock, { viewModel.update { copy(stock = it) } }, "Stock (${stockUnit.plural})",
                    Modifier.weight(1f), placeholder = "Not tracked",
                    error = state.stockError.takeIf { state.showErrors }, keyboardType = KeyboardType.Decimal,
                )
            }
            QmTextField(
                state.code, { viewModel.update { copy(code = it) } }, "Item code",
                capitalization = KeyboardCapitalization.Characters,
            )
            QmTextField(state.description, { viewModel.update { copy(description = it) } }, "Short description")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(label: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) { chips() }
    }
}
