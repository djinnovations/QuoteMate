package com.djphy.quotemate.core.domain.di

import com.djphy.quotemate.core.domain.usecase.ConvertToInvoiceUseCase
import com.djphy.quotemate.core.domain.usecase.CreateLineUseCase
import com.djphy.quotemate.core.domain.usecase.CreateQuotationUseCase
import com.djphy.quotemate.core.domain.usecase.DuplicateDocumentUseCase
import com.djphy.quotemate.core.domain.usecase.IdGenerator
import com.djphy.quotemate.core.domain.usecase.MarkSharedUseCase
import com.djphy.quotemate.core.domain.usecase.ObserveDashboardUseCase
import com.djphy.quotemate.core.domain.usecase.ObserveSalesReportUseCase
import com.djphy.quotemate.core.domain.usecase.RecordPaymentUseCase
import com.djphy.quotemate.core.domain.usecase.SaveQuotationUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import kotlin.time.Clock

val domainModule = module {
    single<Clock> { Clock.System }
    single<IdGenerator> { IdGenerator.Random }
    factoryOf(::CreateQuotationUseCase)
    factoryOf(::CreateLineUseCase)
    factoryOf(::SaveQuotationUseCase)
    factoryOf(::MarkSharedUseCase)
    factoryOf(::DuplicateDocumentUseCase)
    factoryOf(::ConvertToInvoiceUseCase)
    factoryOf(::RecordPaymentUseCase)
    factoryOf(::ObserveDashboardUseCase)
    factoryOf(::ObserveSalesReportUseCase)
}
