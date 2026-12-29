package com.djphy.quotemate.feature.reports

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val reportsModule = module { viewModelOf(::ReportsViewModel) }
