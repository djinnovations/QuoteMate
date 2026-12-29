package com.djphy.quotemate.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.BackTopBar
import com.djphy.quotemate.core.designsystem.component.BottomDock
import com.djphy.quotemate.core.designsystem.component.ChoiceChip
import com.djphy.quotemate.core.designsystem.component.QmButton
import com.djphy.quotemate.core.designsystem.component.QmCard
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.designsystem.component.QmTextField
import com.djphy.quotemate.core.designsystem.component.SupportingText
import com.djphy.quotemate.core.designsystem.theme.Spacing
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Gstin
import org.koin.compose.viewmodel.koinViewModel

private val ValidityOptions = listOf(7, 15, 30, 45)
private val AdvanceOptions = listOf(25, 50, 70, 100)

@Composable
fun ProfileScreen(onClose: () -> Unit, viewModel: ProfileViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        BackTopBar("Your Business", "Fill once, printed on every PDF", onClose)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            state.profile?.let { ProfileForm(it, state, viewModel) }
        }
        BottomDock {
            QmButton("Save Details", { viewModel.save(onClose) }, Modifier.fillMaxWidth(), icon = QmIcon.Check)
        }
    }
}

@Composable
private fun ProfileForm(profile: BusinessProfile, state: ProfileUiState, viewModel: ProfileViewModel) {
    QmCard(spacing = Spacing.md) {
        Text("Business", style = MaterialTheme.typography.titleMedium)
        QmTextField(
            profile.name, { viewModel.update { copy(name = it) } }, "Business name",
            placeholder = "e.g. UMA Industries", error = state.nameError.takeIf { state.showErrors },
            capitalization = KeyboardCapitalization.Words,
        )
        QmTextField(
            profile.phone, { viewModel.update { copy(phone = it) } }, "Phone", icon = QmIcon.Call,
            keyboardType = KeyboardType.Phone,
        )
        QmTextField(profile.address, { viewModel.update { copy(address = it) } }, "Address")
        QmTextField(
            profile.gstin, { viewModel.update { copy(gstin = Gstin.normalise(it)) } }, "GSTIN",
            placeholder = "Leave empty if not registered", error = state.gstinError.takeIf { state.showErrors },
            capitalization = KeyboardCapitalization.Characters,
        )
        SupportingText("GST and tax invoices are switched on once you add a GSTIN.")
    }
    QmCard(spacing = Spacing.md) {
        Text("Bank details", style = MaterialTheme.typography.titleMedium)
        SupportingText("Shown on PDFs so customers can pay you.")
        QmTextField(
            profile.bankName, { viewModel.update { copy(bankName = it) } }, "Bank",
            icon = QmIcon.Bank, capitalization = KeyboardCapitalization.Words,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            QmTextField(
                profile.accountNumber, { viewModel.update { copy(accountNumber = it.filter(Char::isDigit)) } },
                "Account number", Modifier.weight(1.3f), keyboardType = KeyboardType.Number,
            )
            QmTextField(
                profile.ifsc, { viewModel.update { copy(ifsc = it.uppercase().take(11)) } }, "IFSC",
                Modifier.weight(1f), capitalization = KeyboardCapitalization.Characters,
            )
        }
    }
    QmCard(spacing = Spacing.md) {
        Text("Quote defaults", style = MaterialTheme.typography.titleMedium)
        OptionRow("Quotes stay valid for", ValidityOptions, profile.quoteValidDays, "days") {
            viewModel.update { copy(quoteValidDays = it) }
        }
        OptionRow("Usual advance", AdvanceOptions, profile.advancePercent, "%") {
            viewModel.update { copy(advancePercent = it) }
        }
        QmTextField(
            profile.terms, { viewModel.update { copy(terms = it) } }, "Terms & conditions",
            singleLine = false, minHeight = 96.dp, imeAction = ImeAction.Default,
        )
    }
}

@Composable
private fun OptionRow(label: String, options: List<Int>, selected: Int, unit: String, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            options.forEach { option ->
                val text = if (unit == "%") "$option%" else "$option $unit"
                ChoiceChip(text, option == selected, { onSelect(option) }, compact = true)
            }
        }
    }
}
