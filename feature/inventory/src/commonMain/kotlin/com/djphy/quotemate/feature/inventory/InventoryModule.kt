package com.djphy.quotemate.feature.inventory

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val inventoryModule = module {
    viewModelOf(::InventoryViewModel)
    viewModel { (itemId: String?, tradeId: String?) -> ItemFormViewModel(itemId, tradeId, get(), get()) }
}
