package com.djphy.quotemate.shared

import com.djphy.quotemate.core.data.di.dataModule
import com.djphy.quotemate.core.document.di.documentModule
import com.djphy.quotemate.core.domain.di.domainModule
import com.djphy.quotemate.feature.dashboard.dashboardModule
import com.djphy.quotemate.feature.inventory.inventoryModule
import com.djphy.quotemate.feature.preview.previewModule
import com.djphy.quotemate.feature.profile.profileModule
import com.djphy.quotemate.feature.quotebuilder.quoteBuilderModule
import com.djphy.quotemate.feature.reports.reportsModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/** Starts dependency injection. Call once at launch; [platform] adds things like the Android context. */
fun initKoin(platform: KoinAppDeclaration = {}) {
    startKoin {
        platform()
        modules(
            domainModule,
            dataModule,
            documentModule,
            dashboardModule,
            inventoryModule,
            quoteBuilderModule,
            previewModule,
            reportsModule,
            profileModule,
        )
    }
}
