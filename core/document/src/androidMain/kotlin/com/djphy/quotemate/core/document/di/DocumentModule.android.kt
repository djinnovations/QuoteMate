package com.djphy.quotemate.core.document.di

import com.djphy.quotemate.core.document.AndroidDocumentSharer
import com.djphy.quotemate.core.document.AndroidPdfRenderer
import com.djphy.quotemate.core.document.layout.PdfRenderer
import com.djphy.quotemate.core.document.share.DocumentSharer
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDocumentModule: Module = module {
    single<PdfRenderer> { AndroidPdfRenderer() }
    single<DocumentSharer> { AndroidDocumentSharer(androidContext()) }
}
