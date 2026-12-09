package com.tracmio.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.data.local.*
import com.tracmio.app.data.repository.FinanceRepository
import com.tracmio.app.data.repository.isExactBackupLong
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DeveloperQaBackupRobolectricTest {
    @Test
    fun cleanReplaceRejectsMalformedAccountWithoutClearingExistingLedger() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TracmioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = FinanceRepository(db)
            repository.insertAccount(AccountEntity(name = "Keep Existing", accountType = "Bank", balance = 250.0))
            val malformed = """{"accounts":[{"name":"Imported","balance":"not-a-number"}]}"""
            val result = runCatching {
                repository.restoreBackupJson(malformed, FinanceRepository.BackupRestoreMode.CLEAN_REPLACE, context.filesDir)
            }
            assertTrue(result.isFailure)
            assertEquals("Keep Existing", repository.accounts.first().single().name)
        } finally {
            db.close()
        }
    }

    @Test
    fun backupPaiseFieldsMustBeExactLongValuesAndFailedReplacePreservesLedger() = runBlocking {
        assertTrue(isExactBackupLong(12_345L))
        assertTrue(isExactBackupLong(12_345.0))
        assertTrue(!isExactBackupLong(12_345.5))
        assertTrue(!isExactBackupLong(9.223372036854776E18))
        assertTrue(!isExactBackupLong(Double.NaN))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TracmioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = FinanceRepository(db)
            repository.insertAccount(AccountEntity(name = "Keep Existing", accountType = "Bank", balance = 250.0))
            val malformedBackups = listOf(
                JSONObject().put("accounts", JSONArray().put(JSONObject()
                    .put("id", 1).put("name", "Fractional balance").put("balancePaise", 123.5))).toString(),
                JSONObject()
                    .put("accounts", JSONArray().put(JSONObject().put("id", 1).put("name", "Valid account")))
                    .put("transactions", JSONArray().put(JSONObject()
                        .put("id", 1).put("accountId", 1).put("type", "EXPENSE")
                        .put("amountPaise", 12.5).put("category", "Food")
                        .put("timestamp", System.currentTimeMillis()))).toString()
            )
            malformedBackups.forEach { backup ->
                val result = runCatching {
                    repository.restoreBackupJson(backup, FinanceRepository.BackupRestoreMode.CLEAN_REPLACE, context.filesDir)
                }
                assertTrue(result.isFailure)
                assertEquals("Keep Existing", repository.accounts.first().single().name)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun cleanReplaceRestoresTransactionWithPaiseOnlyAmount() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TracmioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = FinanceRepository(db)
            val backup = JSONObject()
                .put("accounts", JSONArray().put(JSONObject().put("id", 1).put("name", "Paise Bank").put("balancePaise", 100_000L)))
                .put("transactions", JSONArray().put(JSONObject()
                    .put("id", 1)
                    .put("accountId", 1)
                    .put("type", "EXPENSE")
                    .put("amountPaise", 12_345L)
                    .put("category", "Food")
                    .put("timestamp", System.currentTimeMillis())
                ))
                .toString()
            val report = repository.restoreBackupJson(backup, FinanceRepository.BackupRestoreMode.CLEAN_REPLACE, context.filesDir)
            assertEquals(2, report.insertedCount)
            val transaction = repository.transactions.first().single()
            assertEquals(12_345L, transaction.amountPaise)
            assertEquals(123.45, transaction.amount, 0.01)
        } finally {
            db.close()
        }
    }
}
