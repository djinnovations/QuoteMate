package com.djphy.quotemate.feature.preview

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val previewModule = module {
    viewModel { (documentId: String) -> PreviewViewModel(documentId, get(), get(), get(), get(), get(), get()) }
}
