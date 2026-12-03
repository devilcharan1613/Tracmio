package com.tracmio.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TracmioDatabase
import com.tracmio.app.data.local.TransactionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TracmioDatabaseTest {
    private lateinit var database: TracmioDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, TracmioDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun accountAndTransactionArePersisted() = runBlocking {
        val accountId = database.accountDao().insertAccount(
            AccountEntity(name = "Cash", accountType = "Wallet", balance = 50.0)
        )
        database.financeDao().insertTransaction(
            TransactionEntity(
                accountId = accountId,
                type = "EXPENSE",
                amount = 12.0,
                category = "Coffee",
                paymentMethod = "UPI",
                upiApp = "GPay"
            )
        )

        assertEquals(1, database.accountDao().getAccountById(accountId)?.id)
        assertEquals(1, database.financeDao().transactions().first().size)
    }

    @Test
    fun legacyRupeeValuesAreBackfilledIntoPaiseColumns() = runBlocking {
        val accountId = database.accountDao().insertAccount(
            AccountEntity(name = "Legacy Bank", accountType = "Bank", balance = 1250.75)
        )
        val transactionId = database.financeDao().insertTransaction(
            TransactionEntity(
                accountId = accountId,
                type = "EXPENSE",
                amount = 123.45,
                category = "Legacy"
            )
        )

        val sqlDb = database.openHelper.writableDatabase
        sqlDb.execSQL("UPDATE accounts SET balancePaise = 0 WHERE id = ?", arrayOf(accountId))
        sqlDb.execSQL("UPDATE transactions SET amountPaise = 0 WHERE id = ?", arrayOf(transactionId))

        TracmioDatabase.ensureCoreSchemaTablesAndColumns(sqlDb)

        sqlDb.query("SELECT balancePaise FROM accounts WHERE id = ?", arrayOf(accountId)).use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals(125_075L, cursor.getLong(0))
        }
        sqlDb.query("SELECT amountPaise FROM transactions WHERE id = ?", arrayOf(transactionId)).use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals(12_345L, cursor.getLong(0))
        }
    }
}
