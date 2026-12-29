package com.djphy.quotemate.core.document.di

import com.djphy.quotemate.core.document.IosDocumentSharer
import com.djphy.quotemate.core.document.IosPdfRenderer
import com.djphy.quotemate.core.document.layout.PdfRenderer
import com.djphy.quotemate.core.document.share.DocumentSharer
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDocumentModule: Module = module {
    single<PdfRenderer> { IosPdfRenderer() }
    single<DocumentSharer> { IosDocumentSharer() }
}
