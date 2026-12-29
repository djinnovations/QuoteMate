package com.djphy.quotemate.feature.quotebuilder.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.djphy.quotemate.core.designsystem.component.Badge
import com.djphy.quotemate.core.designsystem.component.BadgeTone
import com.djphy.quotemate.core.designsystem.component.ButtonKind
import com.djphy.quotemate.core.designsystem.component.ChoiceChip
import com.djphy.quotemate.core.designsystem.component.DashedButton
import com.djphy.quotemate.core.designsystem.component.NumberField
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.QmIconButton
import com.djphy.quotemate.core.designsystem.component.ScreenHeading
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.calc.amount
import com.djphy.quotemate.core.domain.calc.areaOf
import com.djphy.quotemate.core.domain.calc.boxesToCover
import com.djphy.quotemate.core.domain.calc.describeBoxes
import com.djphy.quotemate.core.domain.calc.quantityLabel
import com.djphy.quotemate.core.domain.model.Charge
import com.djphy.quotemate.core.domain.model.LineItem
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.MeasureUnit
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.model.format
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.core.domain.model.toInputText
import com.djphy.quotemate.feature.quotebuilder.QuoteBuilderState
import com.djphy.quotemate.feature.quotebuilder.QuoteBuilderViewModel
import com.djphy.quotemate.feature.quotebuilder.QuoteStep

private const val MAX_MM = 99_999
private const val MAX_COUNT = 9_999
private const val MAX_PIECES = 999_999

@Composable
internal fun SizesStep(state: QuoteBuilderState, viewModel: QuoteBuilderViewModel) {
    val quotation = state.quotation ?: return
    ScreenHeading("Confirm sizes & units", "Adjust W×H or counts. Totals update live.")
    quotation.lines.forEach { line ->
        key(line.id) {
            LineCard(
                line = line,
                onChange = viewModel::updateLine,
                onDuplicate = { viewModel.duplicateLine(line) },
                onRemove = { viewModel.removeLine(line) },
            )
        }
    }
    DashedButton("Add More Items", { viewModel.goTo(QuoteStep.Items) })
    ChargesCard(state, viewModel)
}

@Composable
private fun LineCard(line: LineItem, onChange: (LineItem) -> Unit, onDuplicate: () -> Unit, onRemove: () -> Unit) {
    QmCard(spacing = Spacing.md) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Column(Modifier.weight(1f)) {
                Text(line.name, style = MaterialTheme.typography.titleMedium)
                SupportingText(line.quantityLabel)
            }
            Text(line.amount.formatRounded(), style = QuoteMateTheme.mono.medium)
        }
        MeasurementInput(line) { onChange(line.copy(measurement = it)) }
        line.fields.forEach { field ->
            QuickPick(field.name, field.options, line.selections[field.name]) { option ->
                onChange(line.copy(selections = line.selections + (field.name to option)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.Bottom) {
            NumberField(
                value = line.rate,
                parse = { Money.parse(it) ?: Money.Zero },
                format = { it.toInputText() },
                onValueChange = { onChange(line.copy(rate = it)) },
                label = "Rate (₹ / ${line.unitRule.billingUnit.singular})",
                modifier = Modifier.weight(1f),
            )
            val duplicateLabel = if (line.unitRule == UnitRule.Area) "Another size" else "Duplicate"
            QmButton(duplicateLabel, onDuplicate, kind = ButtonKind.Secondary, icon = QmIcon.Copy)
            QmIconButton(QmIcon.Delete, "Remove ${line.name}", onRemove)
        }
    }
}

/** One input per kind of [Measurement]; a new unit rule plugs its control in here. */
@Composable
private fun MeasurementInput(line: LineItem, onChange: (Measurement) -> Unit) {
    val rule = line.unitRule
    when (val measurement = line.measurement) {
        is Measurement.Dimensions -> InputPanel { DimensionsInput(measurement, line.quantityLabel, onChange) }
        is Measurement.Pieces -> if (rule is UnitRule.Boxed) InputPanel { BoxedInput(rule, measurement, onChange) }
        is Measurement.Count -> InputPanel {
            Stepper(
                value = measurement.quantity,
                step = Quantity.One,
                label = rule.billingUnit.plural,
                parse = { Quantity.parse(it) ?: Quantity.Zero },
                format = { it.toInputText() },
                onChange = { onChange(Measurement.Count(it)) },
            )
        }
    }
}

@Composable
private fun InputPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        content = content,
    )
}

@Composable
private fun DimensionsInput(value: Measurement.Dimensions, area: String, onChange: (Measurement) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        WholeNumberField(value.widthMm, MAX_MM, "Width (mm)", Modifier.weight(1.2f)) { onChange(value.copy(widthMm = it)) }
        WholeNumberField(value.heightMm, MAX_MM, "Height (mm)", Modifier.weight(1.2f)) {
            onChange(value.copy(heightMm = it))
        }
        WholeNumberField(value.count, MAX_COUNT, "Nos", Modifier.weight(0.8f)) { onChange(value.copy(count = it)) }
    }
    Badge("Area $area", BadgeTone.Accent)
}

@Composable
private fun WholeNumberField(value: Int, max: Int, label: String, modifier: Modifier, onChange: (Int) -> Unit) {
    NumberField(
        value = value,
        parse = { (it.toLongOrNull() ?: 0L).coerceAtMost(max.toLong()).toInt() },
        format = { it.toString() },
        onValueChange = onChange,
        label = label,
        modifier = modifier,
        decimal = false,
    )
}

@Composable
private fun BoxedInput(rule: UnitRule.Boxed, value: Measurement.Pieces, onChange: (Measurement) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        listOf(MeasureUnit.Box, MeasureUnit.SquareFoot, MeasureUnit.Piece).forEach { unit ->
            ChoiceChip(unit.plural, unit == value.entryUnit, { onChange(value.copy(entryUnit = unit)) }, compact = true)
        }
    }
    fun update(pieces: Int) = onChange(value.copy(pieces = pieces.coerceIn(0, MAX_PIECES)))
    val perBox = rule.piecesPerBox
    key(value.entryUnit) {
        when (value.entryUnit) {
            MeasureUnit.Piece -> Stepper(
                value.pieces, 1, "Pcs",
                parse = { it.wholeNumber() }, format = { it.toString() }, onChange = ::update,
            )
            // Area is rounded up to whole boxes, because that is how tiles are sold.
            MeasureUnit.SquareFoot -> Stepper(
                value.pieces, perBox, "Sq.Ft to cover",
                parse = { text ->
                    val boxes = rule.boxesToCover(Quantity.parse(text) ?: Quantity.Zero).toLong()
                    (boxes * perBox).coerceAtMost(MAX_PIECES.toLong()).toInt()
                },
                format = { rule.areaOf(it).toInputText() }, onChange = ::update,
            )
            // The field holds whole boxes; loose pieces entered as "Pcs" are shown in the line below it.
            else -> Stepper(
                value.pieces - value.pieces % perBox, perBox, "Boxes",
                parse = { (it.wholeNumber().toLong() * perBox).coerceAtMost(MAX_PIECES.toLong()).toInt() },
                format = { (it / perBox).toString() }, onChange = ::update,
            )
        }
    }
    SupportingText(
        "${rule.describeBoxes(value.pieces)} • ${rule.areaOf(value.pieces).format()} Sq.Ft • ${value.pieces} Pcs",
    )
}

private fun String.wholeNumber(): Int = (toLongOrNull() ?: 0L).coerceAtMost(MAX_PIECES.toLong()).toInt()

@Composable
private fun Stepper(
    value: Int,
    step: Int,
    label: String,
    parse: (String) -> Int,
    format: (Int) -> String,
    onChange: (Int) -> Unit,
) = StepperRow(
    onMinus = { onChange((value - step).coerceAtLeast(0)) },
    onPlus = { onChange(value + step) },
) { modifier -> NumberField(value, parse, format, onChange, label, modifier) }

@Composable
private fun Stepper(
    value: Quantity,
    step: Quantity,
    label: String,
    parse: (String) -> Quantity,
    format: (Quantity) -> String,
    onChange: (Quantity) -> Unit,
) = StepperRow(
    onMinus = { onChange(Quantity((value.hundredths - step.hundredths).coerceAtLeast(0))) },
    onPlus = { onChange(minOf(value + step, Quantity.MaxInput)) },
) { modifier -> NumberField(value, parse, format, onChange, label, modifier) }

@Composable
private fun StepperRow(onMinus: () -> Unit, onPlus: () -> Unit, field: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.Bottom) {
        QmButton("−", onMinus, kind = ButtonKind.Secondary)
        field(Modifier.weight(1f))
        QmButton("+", onPlus, kind = ButtonKind.Secondary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickPick(name: String, options: List<String>, selected: String?, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            options.forEach { ChoiceChip(it, it == selected, { onSelect(it) }, compact = true) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChargesCard(state: QuoteBuilderState, viewModel: QuoteBuilderViewModel) {
    val quotation = state.quotation ?: return
    QmCard(spacing = Spacing.md) {
        Text("Charges & GST", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            quotation.charges.forEach { charge ->
                ChoiceChip(
                    "${charge.name} ${charge.amount.formatRounded()}", charge.enabled,
                    { viewModel.toggleCharge(charge) }, showCheck = true, icon = QmIcon.Add,
                )
            }
            ChoiceChip("GST", quotation.gstEnabled, viewModel::toggleGst, showCheck = true, icon = QmIcon.Add)
        }
        quotation.charges.filter(Charge::enabled).forEach { charge ->
            key(charge.name) {
                NumberField(
                    value = charge.amount,
                    parse = { Money.parse(it) ?: Money.Zero },
                    format = { it.toInputText() },
                    onValueChange = { viewModel.setChargeAmount(charge, it) },
                    label = "${charge.name} (₹)",
                )
            }
        }
    }
}
