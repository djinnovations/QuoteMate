package com.djphy.quotemate.core.data.di

import androidx.room.Room
import com.djphy.quotemate.core.data.db.DATABASE_FILE
import com.djphy.quotemate.core.data.db.QuoteMateDatabase
import com.djphy.quotemate.core.data.db.buildQuoteMate
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDatabaseModule: Module = module {
    single {
        Room.databaseBuilder(androidContext(), QuoteMateDatabase::class.java, DATABASE_FILE).buildQuoteMate()
    }
}
