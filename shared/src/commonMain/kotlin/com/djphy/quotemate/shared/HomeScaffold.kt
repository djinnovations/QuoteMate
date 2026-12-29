package com.djphy.quotemate.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.djphy.quotemate.core.designsystem.component.BrandTopBar
import com.djphy.quotemate.core.designsystem.component.QmIcon
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import org.koin.compose.koinInject

internal enum class HomeTab(val label: String, val icon: QmIcon, val route: Any) {
    Quotes("Quotes", QmIcon.Receipt, QuotesRoute),
    Inventory("Inventory", QmIcon.Inventory, InventoryRoute),
    Reports("Reports", QmIcon.Chart, ReportsRoute),
}

/** Shared frame of the three home tabs. */
@Composable
internal fun HomeScaffold(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
    onProfile: () -> Unit,
    onNewQuote: () -> Unit,
    profiles: BusinessProfileRepository = koinInject(),
    content: @Composable () -> Unit,
) {
    val profile by remember(profiles) { profiles.observe() }.collectAsStateWithLifecycle(BusinessProfile())
    Column(Modifier.fillMaxSize()) {
        BrandTopBar(profile.name, onProfile, onNewQuote)
        Box(Modifier.weight(1f)) { content() }
        Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) {
                HomeTab.entries.forEach { tab ->
                    TabItem(tab, tab == selected, Modifier.weight(1f)) { onSelect(tab) }
                }
            }
        }
    }
}

@Composable
private fun TabItem(tab: HomeTab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.run { if (selected) primary else onSurfaceVariant }
    Column(
        modifier.heightIn(min = 56.dp).selectable(selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        QmIcon(tab.icon, size = 22.dp, tint = color)
        Text(tab.label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}
