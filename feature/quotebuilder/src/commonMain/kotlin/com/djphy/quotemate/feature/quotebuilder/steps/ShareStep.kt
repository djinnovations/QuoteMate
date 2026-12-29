package com.djphy.quotemate.feature.quotebuilder.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.djphy.quotemate.core.designsystem.component.Badge
import com.djphy.quotemate.core.designsystem.component.BadgeTone
import com.djphy.quotemate.core.designsystem.component.ButtonKind
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.ScreenHeading
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.component.ValueRow
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.calc.amount
import com.djphy.quotemate.core.domain.calc.quantityLabel
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.feature.quotebuilder.QuoteBuilderState

@Composable
internal fun ShareStep(state: QuoteBuilderState, onPreview: () -> Unit) {
    val quotation = state.quotation ?: return
    val totals = state.totals ?: return
    val business = state.business
    ScreenHeading("Ready to share", "Branded PDF generated with your bank details & standard terms.")
    QmCard(spacing = Spacing.sm) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "QUOTATION • ${quotation.number}",
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Badge("Valid ${quotation.validDays} Days", BadgeTone.Success)
        }
        Text(business.name.ifBlank { "Your business" }, style = MaterialTheme.typography.headlineSmall)
        val customer = quotation.customer
        SupportingText("To: " + listOf(customer.name, customer.phone).filter { it.isNotBlank() }.joinToString(" • "))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        quotation.lines.forEach { ValueRow("${it.name} (${it.quantityLabel})", it.amount.formatRounded()) }
        quotation.charges.filter { it.enabled }.forEach { ValueRow(it.name, it.amount.formatRounded()) }
        if (totals.tax.isPositive) ValueRow("GST", totals.tax.formatRounded())
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ValueRow("Grand Total", totals.grandTotal.formatRounded(), emphasised = true)
        val included = listOfNotNull(
            business.bankName.ifBlank { null },
            "T&C included".takeIf { business.terms.isNotBlank() },
        )
        if (included.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QmIcon(QmIcon.Verified, tint = QuoteMateTheme.status.success)
                SupportingText(included.joinToString(" • "))
            }
        }
    }
    QmButton(
        "Preview Full Branded PDF", onPreview, Modifier.fillMaxWidth(),
        kind = ButtonKind.Secondary, icon = QmIcon.Pdf,
    )
}
