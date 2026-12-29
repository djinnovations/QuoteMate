package com.djphy.quotemate.core.data.di

import androidx.room.Room
import com.djphy.quotemate.core.data.db.DATABASE_FILE
import com.djphy.quotemate.core.data.db.QuoteMateDatabase
import com.djphy.quotemate.core.data.db.buildQuoteMate
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

internal actual val platformDatabaseModule: Module = module {
    single { Room.databaseBuilder<QuoteMateDatabase>(name = databasePath()).buildQuoteMate() }
}

@OptIn(ExperimentalForeignApi::class)
private fun databasePath(): String {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(directory?.path) { "No application support directory" } + "/$DATABASE_FILE"
}
