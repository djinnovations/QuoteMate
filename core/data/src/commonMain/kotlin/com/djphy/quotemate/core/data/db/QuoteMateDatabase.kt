package com.djphy.quotemate.core.data.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val DATABASE_FILE = "quotemate.db"

@Database(
    entities = [
        TradeEntity::class,
        ItemEntity::class,
        CustomerEntity::class,
        DocumentEntity::class,
        PaymentEntity::class,
        CounterEntity::class,
        BusinessProfileEntity::class,
    ],
    version = 1,
)
@ConstructedBy(QuoteMateDatabaseConstructor::class)
abstract class QuoteMateDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun customerDao(): CustomerDao
    abstract fun documentDao(): DocumentDao
    abstract fun businessProfileDao(): BusinessProfileDao
}

/** Room generates the actual implementations. */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object QuoteMateDatabaseConstructor : RoomDatabaseConstructor<QuoteMateDatabase> {
    override fun initialize(): QuoteMateDatabase
}

internal fun RoomDatabase.Builder<QuoteMateDatabase>.buildQuoteMate(): QuoteMateDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

/** Runs [block] atomically; DAO calls inside it join the same transaction. */
internal suspend fun <T> QuoteMateDatabase.transaction(block: suspend () -> T): T =
    useWriterConnection { connection -> connection.immediateTransaction { block() } }
