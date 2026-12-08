package com.tracmio.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY createdAt DESC")
    fun getAllAccountsIncludingArchived(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :accountId LIMIT 1")
    suspend fun getAccountById(accountId: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("UPDATE accounts SET isArchived = 1, updatedAt = :timestamp WHERE id = :accountId")
    suspend fun archiveAccount(
        accountId: Long,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE accounts SET isArchived = 0, updatedAt = :timestamp WHERE id = :accountId")
    suspend fun restoreAccount(
        accountId: Long,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()

    @Query("""
        SELECT CAST(COALESCE(SUM(
            CASE WHEN balancePaise != 0 THEN balancePaise
                 ELSE CAST(ROUND(balance * 100.0) AS INTEGER)
            END
        ), 0) AS REAL) / 100.0
        FROM accounts WHERE isArchived = 0
    """)
    fun getTotalBalance(): Flow<Double?>

    @Query("""
        SELECT CAST(
            (CASE WHEN a.balancePaise != 0 THEN a.balancePaise
                  ELSE CAST(ROUND(a.balance * 100.0) AS INTEGER)
             END) +
            COALESCE((
                SELECT SUM(
                    CASE WHEN t.type IN ('INCOME', 'TRANSFER_IN', 'BORROW')
                         THEN CASE WHEN t.amountPaise != 0 THEN t.amountPaise ELSE CAST(ROUND(t.amount * 100.0) AS INTEGER) END
                         ELSE -CASE WHEN t.amountPaise != 0 THEN t.amountPaise ELSE CAST(ROUND(t.amount * 100.0) AS INTEGER) END
                    END
                )
                FROM transactions t WHERE t.accountId = a.id
            ), 0)
        AS REAL) / 100.0
        FROM accounts a WHERE a.id = :accountId AND a.isArchived = 0
    """)
    fun getBalance(accountId: Long): Flow<Double>

    @Query("""
        SELECT CAST(COALESCE(SUM(
            (CASE WHEN a.balancePaise != 0 THEN a.balancePaise
                  ELSE CAST(ROUND(a.balance * 100.0) AS INTEGER)
             END) +
            COALESCE((
                SELECT SUM(
                    CASE WHEN t.type IN ('INCOME', 'TRANSFER_IN', 'BORROW')
                         THEN CASE WHEN t.amountPaise != 0 THEN t.amountPaise ELSE CAST(ROUND(t.amount * 100.0) AS INTEGER) END
                         ELSE -CASE WHEN t.amountPaise != 0 THEN t.amountPaise ELSE CAST(ROUND(t.amount * 100.0) AS INTEGER) END
                    END
                )
                FROM transactions t WHERE t.accountId = a.id
            ), 0)
        ), 0) AS REAL) / 100.0
        FROM accounts a WHERE a.isArchived = 0
    """)
    fun getComputedTotalBalance(): Flow<Double>
}
