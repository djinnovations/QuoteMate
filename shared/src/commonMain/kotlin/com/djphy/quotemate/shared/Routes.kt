package com.djphy.quotemate.shared

import kotlinx.serialization.Serializable

@Serializable
data object QuotesRoute

@Serializable
data object InventoryRoute

@Serializable
data object ReportsRoute

@Serializable
data object ProfileRoute

@Serializable
data class ItemFormRoute(val itemId: String? = null, val tradeId: String? = null)

@Serializable
data class QuoteBuilderRoute(val documentId: String? = null, val tradeId: String? = null)

@Serializable
data class PreviewRoute(val documentId: String)
