package com.djphy.quotemate.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM trades ORDER BY sortOrder")
    fun observeTrades(): Flow<List<TradeEntity>>

    @Query("SELECT COUNT(*) FROM trades")
    suspend fun tradeCount(): Int

    @Upsert
    suspend fun upsertTrades(trades: List<TradeEntity>)

    @Query("SELECT * FROM items ORDER BY createdAt DESC, name")
    fun observeItems(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItem(id: String): ItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItems(items: List<ItemEntity>)

    @Upsert
    suspend fun upsertItem(item: ItemEntity)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteItem(id: String)

    @Query("UPDATE items SET stockHundredths = MAX(0, stockHundredths - :sold) WHERE id = :id AND stockHundredths IS NOT NULL")
    suspend fun reduceStock(id: String, sold: Long)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY lastUsedAt DESC")
    fun observeRecent(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE name = :name AND phone = :phone")
    suspend fun find(name: String, phone: String): CustomerEntity?

    @Upsert
    suspend fun upsert(customer: CustomerEntity)
}

@Dao
interface DocumentDao {
    @Query(
        "SELECT d.*, (SELECT COALESCE(SUM(p.amountPaise), 0) FROM payments p WHERE p.documentId = d.id) " +
            "AS amountPaidPaise FROM documents d ORDER BY d.updatedAt DESC",
    )
    fun observeAll(): Flow<List<DocumentWithPaid>>

    @Query(
        "SELECT d.*, (SELECT COALESCE(SUM(p.amountPaise), 0) FROM payments p WHERE p.documentId = d.id) " +
            "AS amountPaidPaise FROM documents d WHERE d.id = :id",
    )
    fun observe(id: String): Flow<DocumentWithPaid?>

    @Query(
        "SELECT d.*, (SELECT COALESCE(SUM(p.amountPaise), 0) FROM payments p WHERE p.documentId = d.id) " +
            "AS amountPaidPaise FROM documents d WHERE d.id = :id",
    )
    suspend fun get(id: String): DocumentWithPaid?

    @Upsert
    suspend fun upsert(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id AND status = 'Draft'")
    suspend fun deleteDraft(id: String)

    @Query("SELECT lastNumber FROM counters WHERE series = :series")
    suspend fun lastNumber(series: String): Long?

    @Upsert
    suspend fun upsertCounter(counter: CounterEntity)

    @Query("SELECT * FROM payments")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Insert
    suspend fun insertPayment(payment: PaymentEntity)
}

@Dao
interface BusinessProfileDao {
    @Query("SELECT * FROM business_profile WHERE id = 1")
    fun observe(): Flow<BusinessProfileEntity?>

    @Upsert
    suspend fun upsert(profile: BusinessProfileEntity)
}
