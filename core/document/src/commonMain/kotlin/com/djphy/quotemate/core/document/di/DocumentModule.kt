package com.djphy.quotemate.core.document.di

import com.djphy.quotemate.core.document.ShareDocumentUseCase
import com.djphy.quotemate.core.document.layout.DocumentLayout
import com.djphy.quotemate.core.document.layout.PdfRenderer
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides the platform's [PdfRenderer] and DocumentSharer. */
internal expect val platformDocumentModule: Module

val documentModule = module {
    includes(platformDocumentModule)
    factory { DocumentLayout(get<PdfRenderer>().textMeasure) }
    factory { ShareDocumentUseCase(get(), get(), get(), get()) }
}
