package com.djphy.quotemate.feature.preview

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.BackTopBar
import com.djphy.quotemate.core.designsystem.component.BottomDock
import com.djphy.quotemate.core.designsystem.component.ButtonKind
import com.djphy.quotemate.core.designsystem.component.ChoiceChip
import com.djphy.quotemate.core.designsystem.component.ConfirmDialog
import com.djphy.quotemate.core.designsystem.component.NumberField
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.SegmentedControl
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.document.template.DocumentStyle
import com.djphy.quotemate.core.domain.calc.balanceDue
import com.djphy.quotemate.core.domain.calc.totals
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.PaymentMethod
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.ShareChannel
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.core.domain.model.toInputText
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PreviewScreen(
    documentId: String,
    onClose: () -> Unit,
    onEdit: (id: String) -> Unit,
    viewModel: PreviewViewModel = koinViewModel { parametersOf(documentId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmConvert by remember { mutableStateOf(false) }
    var showPayment by remember { mutableStateOf(false) }
    val document = state.document

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }
    if (document == null) return
    val isInvoice = document.type == DocumentType.Invoice
    val invoiceName = if (state.business.isGstRegistered) "Tax Invoice" else "Invoice"

    Column(Modifier.fillMaxSize()) {
        BackTopBar(
            title = "Branded PDF",
            subtitle = "${document.number} • ${if (state.isIssued) "Ready to share" else "Preview"}",
            monoSubtitle = true,
            onBack = onClose,
            actions = {
                if (document.isEditable) {
                    QmButton("Edit", { onEdit(document.id) }, kind = ButtonKind.Secondary, icon = QmIcon.Edit)
                }
            },
        )
        Box(Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                if (state.hasQuotation) {
                    SegmentedControl(listOf("Quotation PDF", invoiceName), if (isInvoice) 1 else 0, { index ->
                        viewModel.show(if (index == 0) DocumentType.Quotation else DocumentType.Invoice)
                    })
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SupportingText("Template")
                    DocumentStyle.entries.forEach {
                        ChoiceChip(it.label, it == state.style, { viewModel.setStyle(it) }, compact = true)
                    }
                }
                state.pages.forEachIndexed { index, page ->
                    PageView(page, "Page ${index + 1} of ${state.pages.size}, ${document.summaryForScreenReader()}")
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        BottomDock {
            if (state.isIssued) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    QmButton(
                        "WhatsApp PDF", { viewModel.share(ShareChannel.WhatsApp) }, Modifier.weight(1f),
                        icon = QmIcon.Share, enabled = !state.isBusy,
                    )
                    QmButton(
                        "Email PDF", { viewModel.share(ShareChannel.Email) }, Modifier.weight(1f),
                        kind = ButtonKind.Secondary, icon = QmIcon.Mail, enabled = !state.isBusy,
                    )
                }
            }
            when {
                isInvoice && state.isIssued -> if (document.balanceDue.isPositive) {
                    QmButton(
                        "Record Payment • ${document.balanceDue.formatRounded()} due", { showPayment = true },
                        Modifier.fillMaxWidth(), ButtonKind.Accent, QmIcon.Payments, enabled = !state.isBusy,
                    )
                }
                // A quotation that already became an invoice can't be converted again.
                document.isEditable || !state.isIssued -> QmButton(
                    "Convert to $invoiceName", { confirmConvert = true },
                    Modifier.fillMaxWidth(), ButtonKind.Accent, QmIcon.Receipt, enabled = !state.isBusy,
                )
            }
        }
    }

    if (confirmConvert) {
        ConfirmDialog(
            title = "Create the invoice?",
            message = "It gets the next invoice number, items come out of stock, and the quote can't be edited after.",
            confirm = "Create invoice",
            onConfirm = {
                confirmConvert = false
                viewModel.convert()
            },
            onDismiss = { confirmConvert = false },
        )
    }
    if (showPayment) {
        PaymentDialog(document, state.business.advancePercent, { showPayment = false }) { amount, method ->
            showPayment = false
            viewModel.pay(amount, method)
        }
    }
}

private fun SalesDocument.summaryForScreenReader() =
    "$number for ${customer.name}, total ${totals.grandTotal.formatRounded()}"

@Composable
private fun PaymentDialog(
    invoice: SalesDocument,
    advancePercent: Int,
    onDismiss: () -> Unit,
    onConfirm: (Money, PaymentMethod) -> Unit,
) {
    val balance = invoice.balanceDue
    val advance = invoice.totals.grandTotal.percent(advancePercent * 100).roundedToRupee()
    var amount by remember { mutableStateOf(balance) }
    var method by remember { mutableStateOf(PaymentMethod.Upi) }
    val isValid = amount.isPositive && amount <= balance

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record payment", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ChoiceChip("Full balance", amount == balance, { amount = balance }, compact = true)
                    if (invoice.amountPaid.isZero && advance < balance) {
                        ChoiceChip("$advancePercent% advance", amount == advance, { amount = advance }, compact = true)
                    }
                }
                NumberField(
                    value = amount,
                    parse = { Money.parse(it) ?: Money.Zero },
                    format = { it.toInputText() },
                    onValueChange = { amount = it },
                    label = "Amount received (₹)",
                    error = if (isValid) null else "Enter up to ${balance.formatRounded()}",
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    PaymentMethod.entries.forEach {
                        ChoiceChip(it.label, it == method, { method = it }, compact = true)
                    }
                }
            }
        },
        confirmButton = { TextButton({ onConfirm(amount, method) }, enabled = isValid) { Text("Save payment") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
