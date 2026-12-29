package com.djphy.quotemate.shared

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.djphy.quotemate.core.designsystem.theme.QuoteMateTheme
import com.djphy.quotemate.feature.dashboard.DashboardScreen
import com.djphy.quotemate.feature.inventory.InventoryScreen
import com.djphy.quotemate.feature.inventory.ItemFormScreen
import com.djphy.quotemate.feature.preview.PreviewScreen
import com.djphy.quotemate.feature.profile.ProfileScreen
import com.djphy.quotemate.feature.quotebuilder.QuoteBuilderScreen
import com.djphy.quotemate.feature.reports.ReportsScreen

private val EnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val ExitEasing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

/** Root of the shared UI. Koin must be started first, see [initKoin]. */
@Composable
fun App() {
    QuoteMateTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            QuoteMateNavigation(rememberNavController())
        }
    }
}

/** The only place that knows how features connect. */
@Composable
private fun QuoteMateNavigation(navigation: NavHostController) {
    fun openQuote(documentId: String? = null, tradeId: String? = null) =
        navigation.navigate(QuoteBuilderRoute(documentId, tradeId)) { launchSingleTop = true }

    fun openPreview(documentId: String) = navigation.navigate(PreviewRoute(documentId)) { launchSingleTop = true }

    @Composable
    fun Home(tab: HomeTab, content: @Composable () -> Unit) = HomeScaffold(
        selected = tab,
        onSelect = { navigation.openTab(it) },
        onProfile = { navigation.navigate(ProfileRoute) },
        onNewQuote = { openQuote() },
        content = content,
    )

    NavHost(
        navigation,
        startDestination = QuotesRoute,
        enterTransition = { fadeIn(tween(220, easing = EnterEasing)) },
        exitTransition = { fadeOut(tween(150, easing = ExitEasing)) },
    ) {
        composable<QuotesRoute> {
            Home(HomeTab.Quotes) {
                DashboardScreen(
                    onNewQuote = { openQuote(tradeId = it) },
                    onEditQuote = { openQuote(documentId = it) },
                    onOpenDocument = ::openPreview,
                    onAddBusiness = { navigation.navigate(ProfileRoute) },
                )
            }
        }
        composable<InventoryRoute> {
            Home(HomeTab.Inventory) {
                InventoryScreen(
                    onAddItem = { navigation.navigate(ItemFormRoute(tradeId = it)) },
                    onEditItem = { navigation.navigate(ItemFormRoute(itemId = it)) },
                )
            }
        }
        composable<ReportsRoute> {
            Home(HomeTab.Reports) { ReportsScreen(onOpenDocument = ::openPreview) }
        }
        composable<ProfileRoute> { ProfileScreen(onClose = { navigation.popBackStack() }) }
        composable<ItemFormRoute> { entry ->
            val route = entry.toRoute<ItemFormRoute>()
            ItemFormScreen(route.itemId, route.tradeId, onClose = { navigation.popBackStack() })
        }
        composable<QuoteBuilderRoute> { entry ->
            val route = entry.toRoute<QuoteBuilderRoute>()
            QuoteBuilderScreen(
                documentId = route.documentId,
                tradeId = route.tradeId,
                onClose = { navigation.popBackStack() },
                onAddItem = { navigation.navigate(ItemFormRoute(tradeId = it)) },
                // The builder leaves the back stack, so an invoiced quote can't be edited by going back.
                onPreview = { id ->
                    navigation.navigate(PreviewRoute(id)) { popUpTo<QuoteBuilderRoute> { inclusive = true } }
                },
            )
        }
        composable<PreviewRoute> { entry ->
            PreviewScreen(
                documentId = entry.toRoute<PreviewRoute>().documentId,
                onClose = { navigation.popBackStack() },
                onEdit = { id ->
                    navigation.navigate(QuoteBuilderRoute(id)) { popUpTo<PreviewRoute> { inclusive = true } }
                },
            )
        }
    }
}

private fun NavHostController.openTab(tab: HomeTab) = navigate(tab.route) {
    popUpTo(QuotesRoute) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
