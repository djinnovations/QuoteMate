package com.djphy.quotemate.feature.quotebuilder

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val quoteBuilderModule = module {
    factoryOf(::QuoteBuilderSources)
    viewModel { (args: QuoteBuilderArgs) -> QuoteBuilderViewModel(args, get(), get(), get(), get(), get(), get()) }
}
