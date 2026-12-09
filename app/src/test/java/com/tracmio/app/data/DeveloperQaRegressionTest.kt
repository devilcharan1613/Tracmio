package com.tracmio.app.data

import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import com.tracmio.app.data.repository.hasValidRestorableBackupEntities
import com.tracmio.app.data.services.NativeStatementPdf
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.Calendar
import java.util.zip.ZipInputStream

class DeveloperQaRegressionTest {
    @Test
    fun strictCurrencyAndMathParsersRejectMalformedInput() {
        assertEquals(0L, MoneyPaise.parsePaise("1,2"))
        assertEquals(12_345_678L, MoneyPaise.parsePaise("₹1,23,456.78"))
        assertEquals(123_456L, MoneyPaise.parsePaise("$1,234.56"))
        assertEquals(5.0, FinancialCalculator.evaluateMathExpression("(2 + 3)") ?: 0.0, 0.0)
        assertEquals(null, FinancialCalculator.evaluateMathExpression("(2 + 3"))
        assertEquals(null, FinancialCalculator.evaluateMathExpression("10 / 0"))
        assertEquals(null, FinancialCalculator.evaluateMathExpression("1 + 2)"))
    }

    @Test
    fun safeToSpendDoesNotSubtractPostedExpenseTwice() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 8, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val account = AccountEntity(id = 1L, name = "Bank", accountType = "Bank", balancePaise = 1_000_000L)
        val expense = TransactionEntity(id = 1L, accountId = 1L, type = "EXPENSE", amount = 1_000.0, amountPaise = 100_000L, category = "Food", timestamp = now)
        val result = NativeLedgerCalculator.computeSafeToSpend(listOf(account), listOf(expense), now)
        assertEquals(result.dailyAllowance, result.remainingToday, 0.0)
        assertEquals(1_000.0, result.spentToday, 0.01)
        assertEquals(9_000.0, result.unallocatedBalance, 0.01)
    }

    @Test
    fun paiseOnlyTransactionsAreIncludedInNativeAnalytics() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 8, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val account = AccountEntity(id = 1L, name = "Bank", accountType = "Bank", balancePaise = 1_000_000L)
        val expense = TransactionEntity(id = 2L, accountId = 1L, type = "EXPENSE", amount = 0.0, amountPaise = 50_000L, category = "Food", timestamp = now)
        val today = NativeLedgerCalculator.computeTodayExpenseSummary(listOf(account), listOf(expense), now)
        assertEquals(500.0, today.todayExpense, 0.01)
        val runway = NativeLedgerCalculator.computeEmergencyRunway(listOf(account), listOf(expense), 3, now)
        assertEquals(500.0, runway.averageMonthlyExpense, 0.01)
        val distribution = NativeLedgerCalculator.computeSpendingDistribution(listOf(expense), emptyList(), SpendingChartWindow.MONTHLY, now)
        assertEquals(500.0, distribution["Food"] ?: 0.0, 0.01)
    }

    @Test
    fun cashDenominationTotalSaturatesInsteadOfWrapping() {
        val huge = CashCountLine("NOTE", Int.MAX_VALUE, Int.MAX_VALUE)
        val result = NativeLedgerCalculator.computeCashDenominationTotal(listOf(huge, huge, huge))
        assertEquals(Long.MAX_VALUE.toDouble(), result, 0.0)
    }

    @Test
    fun xlsxExportUsesPaiseAuthoritativeValues() {
        val account = AccountEntity(id = 1L, name = "Bank", accountType = "Bank", balance = 1.0, balancePaise = 123_456L, creditLimit = 2.0, creditLimitPaise = 654_321L)
        val tx = TransactionEntity(id = 3L, accountId = 1L, type = "EXPENSE", amount = 999.99, amountPaise = 1_234L, category = "Food")
        val bytes = XlsxExporter.createWorkbookBytes(listOf(account), listOf(tx))
        var transactionSheet = ""
        var accountSheet = ""
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val xml = zip.readBytes().toString(Charsets.UTF_8)
                if (entry.name == "xl/worksheets/sheet1.xml") transactionSheet = xml
                if (entry.name == "xl/worksheets/sheet2.xml") accountSheet = xml
                zip.closeEntry()
            }
        }
        assertTrue(transactionSheet.contains("<v>12.34</v>"))
        assertTrue(accountSheet.contains("<v>1234.56</v>"))
        assertTrue(accountSheet.contains("<v>6543.21</v>"))
        val statement = NativeStatementPdf.buildStatementPlan(listOf(account), listOf(tx))
        assertEquals(12.34, statement.totalExpense, 0.01)
        val receipt = NativeStatementPdf.buildReceiptPlan(tx, "Bank")
        assertEquals(12.34, receipt.totalExpense, 0.01)
    }

    @Test
    fun backupPreflightAcceptsPaiseOnlyTransactionsAndRejectsBadAccountNumbers() {
        val paiseOnly = JSONObject("""{"transactions":[{"accountId":1,"amountPaise":12345}]}""")
        assertTrue(hasValidRestorableBackupEntities(paiseOnly))
        val malformedAccount = JSONObject("""{"accounts":[{"name":"Bank","balance":"not-a-number"}]}""")
        assertFalse(hasValidRestorableBackupEntities(malformedAccount))
        val nullBalance = JSONObject("""{"accounts":[{"name":"Bank","balance":null}]}""")
        assertFalse(hasValidRestorableBackupEntities(nullBalance))
        val emptyRows = JSONObject("""{"transactions":[{}]}""")
        assertFalse(hasValidRestorableBackupEntities(emptyRows))
    }
}
