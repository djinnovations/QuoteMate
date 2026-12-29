package com.djphy.quotemate.core.data.di

import com.djphy.quotemate.core.data.repository.RoomBusinessProfileRepository
import com.djphy.quotemate.core.data.repository.RoomCatalogRepository
import com.djphy.quotemate.core.data.repository.RoomCustomerRepository
import com.djphy.quotemate.core.data.repository.RoomDocumentRepository
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import com.djphy.quotemate.core.domain.repository.CatalogRepository
import com.djphy.quotemate.core.domain.repository.CustomerRepository
import com.djphy.quotemate.core.domain.repository.DocumentRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides the [com.djphy.quotemate.core.data.db.QuoteMateDatabase] for the platform. */
internal expect val platformDatabaseModule: Module

val dataModule = module {
    includes(platformDatabaseModule)
    single<CatalogRepository> { RoomCatalogRepository(get(), get()) }
    single<CustomerRepository> { RoomCustomerRepository(get()) }
    single<BusinessProfileRepository> { RoomBusinessProfileRepository(get()) }
    single<DocumentRepository> { RoomDocumentRepository(get(), get()) }
}
