package com.tracmio.app.data

import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.BudgetEntity
import com.tracmio.app.data.local.LoanEntity
import com.tracmio.app.data.local.LoanPaymentEntity
import com.tracmio.app.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class IntegratedFinancialRegressionTest {
    @Test
    fun decimalPaiseParsingIsExactAndSaturatesAtLongBounds() {
        assertEquals(9_007_199_254_740_993L, MoneyPaise.parsePaise("₹90,071,992,547,409.93"))
        assertEquals(Long.MAX_VALUE, MoneyPaise.parsePaise("92233720368547758.08"))
        assertEquals(Long.MIN_VALUE, MoneyPaise.parsePaise("-92233720368547758.08"))
        assertEquals(12_346L, MoneyPaise.parsePaise("₹123.455"))
        assertEquals(0L, MoneyPaise.parsePaise("not a number"))
        assertEquals(Long.MAX_VALUE, MoneyPaise.toPaise(Double.MAX_VALUE))
        assertEquals(Long.MIN_VALUE, MoneyPaise.toPaise(-Double.MAX_VALUE))
    }

    @Test
    fun financialCalculatorPrefersPaiseOverStaleDoubleValues() {
        val account = AccountEntity(
            id = 7L,
            name = "Primary",
            accountType = "Bank",
            balance = 999.99,
            balancePaise = 500_00L
        )
        val transaction = TransactionEntity(
            id = 9L,
            accountId = 7L,
            type = "EXPENSE",
            amount = 1.00,
            amountPaise = 199L,
            category = "Food"
        )
        assertEquals(498.01, FinancialCalculator.balance(account, listOf(transaction)), 0.001)
        assertEquals(-1.99, FinancialCalculator.netCashFlow(listOf(transaction)), 0.001)
    }

    @Test
    fun genericTransactionEditorRejectsPairedAndLegacyTransfers() {
        val pairedOut = TransactionEntity(
            id = 1L, accountId = 1L, type = "TRANSFER_OUT", amount = 100.0,
            category = "Transfer", transferId = "pair-1"
        )
        val pairedIn = TransactionEntity(
            id = 2L, accountId = 2L, type = "TRANSFER_IN", amount = 100.0,
            category = "Transfer", transferId = "pair-1"
        )
        val legacy = TransactionEntity(
            id = 3L, accountId = 1L, type = "TRANSFER", amount = 100.0,
            category = "Transfer"
        )
        val expense = TransactionEntity(
            id = 4L, accountId = 1L, type = "EXPENSE", amount = 100.0,
            category = "Food"
        )
        assertFalse(TransactionEditPolicy.canEditIndividually(pairedOut))
        assertFalse(TransactionEditPolicy.canEditIndividually(pairedIn))
        assertFalse(TransactionEditPolicy.canEditIndividually(legacy))
        assertTrue(TransactionEditPolicy.canEditIndividually(expense))
    }

    @Test
    fun csvRoundTripPreservesAccountPaiseAndTransferPairMetadata() {
        val tx = TransactionEntity(
            id = 42L,
            accountId = 12L,
            transferAccountId = 18L,
            transferId = "transfer-abc",
            type = "TRANSFER_OUT",
            amount = 12.34,
            amountPaise = 1_234L,
            category = "Transfer",
            note = "Between accounts",
            timestamp = 1_700_000_000_000L
        )
        val exported = CsvParser.exportTransactionsToCsv(listOf(tx))
        val restored = CsvParser.parseCsvTransactions(exported, defaultAccountId = 1L).single()
        assertEquals(12L, restored.accountId)
        assertEquals(18L, restored.transferAccountId)
        assertEquals("transfer-abc", restored.transferId)
        assertEquals(1_234L, restored.amountPaise)
        assertEquals(12.34, restored.amount, 0.001)
        assertEquals("TRANSFER_OUT", restored.type)
    }

    @Test
    fun monthlyPaceUsesCurrentMonthBudgetAndDoesNotInventDefaultBudget() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 6, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val currentKey = Calendar.getInstance().apply { timeInMillis = now }
            .let { "%04d-%02d".format(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1) }
        val pace = NativeIntelligenceCalculators.computeMonthlyPace(
            accounts = emptyList(),
            transactions = emptyList(),
            budgets = listOf(
                BudgetEntity(category = "Food", monthlyLimit = 9999.0, limitPaise = 250_000L, month = currentKey),
                BudgetEntity(category = "Old", monthlyLimit = 50000.0, month = "2020-01")
            ),
            nowMillis = now
        )
        assertEquals(2500.0, pace.totalBudget, 0.001)

        val noBudget = NativeIntelligenceCalculators.computeMonthlyPace(
            accounts = emptyList(),
            transactions = emptyList(),
            budgets = emptyList(),
            nowMillis = now
        )
        assertEquals(0.0, noBudget.totalBudget, 0.0)
        assertEquals(0.0, noBudget.dailySafeLimit, 0.0)
    }

    @Test
    fun safeToSpendCountsOnlyActiveLiquidAccountExpenses() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 6, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val accounts = listOf(
            AccountEntity(id = 1L, name = "Bank", accountType = "Bank", balancePaise = 1_000_000L),
            AccountEntity(id = 2L, name = "Card", accountType = "Credit Card", balancePaise = 0L),
            AccountEntity(id = 3L, name = "Archived", accountType = "Cash", balancePaise = 500_000L, isArchived = true)
        )
        val transactions = listOf(
            TransactionEntity(id = 1L, accountId = 1L, type = "EXPENSE", amount = 100.0, category = "Food", timestamp = now),
            TransactionEntity(id = 2L, accountId = 2L, type = "EXPENSE", amount = 500.0, category = "Shopping", timestamp = now),
            TransactionEntity(id = 3L, accountId = 3L, type = "EXPENSE", amount = 700.0, category = "Travel", timestamp = now)
        )
        val summary = NativeLedgerCalculator.computeTodayExpenseSummary(accounts, transactions, now)
        assertEquals(1, summary.todayTxCount)
        assertEquals(100.0, summary.todayExpense, 0.001)
    }

    @Test
    fun debtPayoffInterestCannotOverflowLoanBalanceOrInterestTotal() {
        val loan = LoanEntity(
            id = 991L,
            name = "Extreme APR",
            principal = 1.0,
            principalPaise = Long.MAX_VALUE,
            interestRate = 1200.0,
            emiPaise = 10_000L
        )
        val result = NativeLedgerCalculator.simulateDebtPayoff(
            loans = listOf(loan),
            payments = emptyList<LoanPaymentEntity>(),
            extraMonthlyPayment = 0.0,
            isAvalanche = true
        )
        assertTrue(result.nonAmortizing)
        assertTrue(result.totalInterestPaid > 0.0)
        assertTrue(result.totalInterestPaid.isFinite())
        assertTrue(result.orderOfPayoff.isEmpty())
    }

    @Test
    fun csvImportDoesNotCreateDetachedTransferWhenCounterpartAccountIsMissing() {
        val tx = TransactionEntity(
            id = 43L,
            accountId = 12L,
            transferAccountId = 18L,
            transferId = "transfer-safe",
            type = "TRANSFER_OUT",
            amount = 25.0,
            amountPaise = 2_500L,
            category = "Transfer",
            timestamp = 1_700_000_000_000L
        )
        val csv = CsvParser.exportTransactionsToCsv(listOf(tx))
        assertEquals(1, CsvParser.parseCsvTransactions(csv, 99L, setOf(12L, 18L)).size)
        assertTrue(CsvParser.parseCsvTransactions(csv, 99L, setOf(12L)).isEmpty())
    }

    @Test
    fun signedAccountPaiseBalancesPreserveCreditLiabilities() {
        val bank = AccountEntity(id = 1L, name = "Bank", accountType = "Bank", balance = 1000.0, balancePaise = 100_000L)
        val card = AccountEntity(id = 2L, name = "Card", accountType = "Credit Card", balance = -400.0, balancePaise = -40_000L)
        val total = listOf(bank, card).fold(0L) { sum, account ->
            MoneyPaise.addSignedPaiseSaturated(sum, FinancialCalculator.balancePaise(account, emptyList()))
        }
        assertEquals(60_000L, total)
        assertEquals(600.0, MoneyPaise.toRupees(total), 0.001)
    }
    @Test
    fun categoryTotalUsesAuthoritativePaiseAndIgnoresOtherCategories() {
        val transactions = listOf(
            TransactionEntity(id = 1L, accountId = 1L, type = "EXPENSE", amount = 99.99, amountPaise = 125L, category = "Food"),
            TransactionEntity(id = 2L, accountId = 1L, type = "EXPENSE", amount = 20.00, amountPaise = 275L, category = "Food"),
            TransactionEntity(id = 3L, accountId = 1L, type = "EXPENSE", amount = 50.00, amountPaise = 9_999L, category = "Travel"),
            TransactionEntity(id = 4L, accountId = 1L, type = "INCOME", amount = 10.00, amountPaise = 1_000L, category = "Food")
        )
        assertEquals(4.0, FinancialCalculator.categoryTotal(transactions, "Food"), 0.001)
    }

}
