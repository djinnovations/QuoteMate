package com.djphy.quotemate.feature.quotebuilder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.BackTopBar
import com.djphy.quotemate.core.designsystem.component.BottomDock
import com.djphy.quotemate.core.designsystem.component.ButtonKind
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.model.formatLong
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.feature.quotebuilder.steps.CustomerStep
import com.djphy.quotemate.feature.quotebuilder.steps.ItemsStep
import com.djphy.quotemate.feature.quotebuilder.steps.ShareStep
import com.djphy.quotemate.feature.quotebuilder.steps.SizesStep
import com.djphy.quotemate.feature.quotebuilder.steps.TradeStep
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun QuoteBuilderScreen(
    documentId: String?,
    tradeId: String?,
    onClose: () -> Unit,
    onAddItem: (tradeId: String?) -> Unit,
    onPreview: (documentId: String) -> Unit,
    viewModel: QuoteBuilderViewModel = koinViewModel { parametersOf(QuoteBuilderArgs(documentId, tradeId)) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val focus = LocalFocusManager.current
    val quotation = state.quotation

    fun goBack() {
        if (!viewModel.back()) viewModel.saveAndThen { onClose() }
    }

    BackHandler(enabled = true, onBack = ::goBack)
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }
    if (quotation == null) return

    Column(Modifier.fillMaxSize()) {
        BackTopBar(
            title = "Instant Quote",
            subtitle = "${quotation.number} • ${quotation.issuedOn.formatLong()}",
            monoSubtitle = true,
            onBack = ::goBack,
            below = { StepProgress(state.step, quotation.customer.name) },
            actions = {
                QmButton(
                    "Close", { viewModel.saveAndThen { onClose() } }, kind = ButtonKind.Secondary, icon = QmIcon.Close,
                )
            },
        )
        Box(Modifier.weight(1f)) {
            // A fresh scroll position for each step.
            key(state.step) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    when (state.step) {
                        QuoteStep.Customer -> CustomerStep(state, viewModel::setCustomer)
                        QuoteStep.Trade -> TradeStep(state, viewModel::toggleTrade)
                        QuoteStep.Items -> ItemsStep(state, viewModel::toggleItem) {
                            onAddItem(quotation.tradeIds.firstOrNull())
                        }
                        QuoteStep.Sizes -> SizesStep(state, viewModel)
                        QuoteStep.Share -> ShareStep(state) { viewModel.saveAndThen { id -> id?.let(onPreview) } }
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        BottomDock {
            if (state.step >= QuoteStep.Sizes) GrandTotal(state)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (state.step != QuoteStep.Customer) {
                    QmButton("Back", ::goBack, kind = ButtonKind.Secondary)
                }
                QmButton(
                    state.step.nextLabel,
                    {
                        focus.clearFocus()
                        viewModel.next()
                    },
                    Modifier.weight(1f),
                    trailingIcon = QmIcon.Forward,
                    enabled = !state.isBusy,
                )
            }
        }
    }
}

@Composable
private fun StepProgress(step: QuoteStep, customerName: String) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            Text(
                "Step ${step.number} of ${QuoteStep.entries.size} • ${step.label}",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
            )
            if (customerName.isNotBlank()) {
                Text(
                    "For $customerName",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuoteStep.entries.forEach {
                val color = if (it <= step) scheme.primary else scheme.surfaceContainerHighest
                Box(Modifier.weight(1f).height(6.dp).background(color, CircleShape))
            }
        }
    }
}

@Composable
private fun GrandTotal(state: QuoteBuilderState) {
    val totals = state.totals ?: return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                if (totals.tax.isPositive) "Grand Total (incl. GST)" else "Grand Total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SupportingText(
                "Sub ${totals.subTotal.formatRounded()}" +
                    if (totals.tax.isPositive) " + Tax ${totals.tax.formatRounded()}" else " • No GST",
            )
        }
        Text(totals.grandTotal.formatRounded(), style = QuoteMateTheme.mono.large)
    }
}
