package com.tracmio.app.data

import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.LoanEntity
import com.tracmio.app.data.local.LoanPaymentEntity
import com.tracmio.app.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FinancialPaiseOverflowTest {
    private fun today(): Long = Calendar.getInstance().timeInMillis

    @Test
    fun rupeeConversionClampsValuesOutsideThePaiseLongRange() {
        assertEquals(Long.MAX_VALUE, MoneyPaise.toPaise(Double.MAX_VALUE))
        assertEquals(Long.MIN_VALUE, MoneyPaise.toPaise(-Double.MAX_VALUE))
    }

    @Test
    fun runwayAndCategoryDistributionSaturateExtremeExpenseTotals() {
        val now = today()
        val account = AccountEntity(id = 1L, name = "Bank", accountType = "Bank", balancePaise = 100_000L)
        val transactions = listOf(
            TransactionEntity(id = 1L, accountId = 1L, type = "EXPENSE", amount = 1.0, amountPaise = Long.MAX_VALUE, category = "Food", timestamp = now),
            TransactionEntity(id = 2L, accountId = 1L, type = "EXPENSE", amount = 1.0, amountPaise = 1L, category = "Food", timestamp = now)
        )

        val runway = NativeLedgerCalculator.computeEmergencyRunway(
            accounts = listOf(account),
            transactions = transactions,
            lookbackMonths = 1,
            nowMillis = now
        )
        assertEquals(MoneyPaise.toRupees(Long.MAX_VALUE), runway.averageMonthlyExpense, 0.0)

        val distribution = NativeLedgerCalculator.computeSpendingDistribution(
            transactions = transactions,
            categories = listOf("Food"),
            window = SpendingChartWindow.DAILY,
            nowMillis = now
        )
        assertEquals(MoneyPaise.toRupees(Long.MAX_VALUE), distribution["Food"] ?: 0.0, 0.0)
        assertTrue(runway.averageMonthlyExpense > 0.0)
    }

    @Test
    fun liquidSavingsAndHashtagTotalsDoNotWrapNegative() {
        val accounts = listOf(
            AccountEntity(id = 1L, name = "Bank A", accountType = "Bank", balancePaise = Long.MAX_VALUE),
            AccountEntity(id = 2L, name = "Bank B", accountType = "Bank", balancePaise = 1L)
        )
        val savings = NativeLedgerCalculator.computeEmergencyRunway(
            accounts = accounts,
            transactions = emptyList(),
            lookbackMonths = 1,
            nowMillis = today()
        )
        assertEquals(MoneyPaise.toRupees(Long.MAX_VALUE), savings.liquidSavings, 0.0)

        val transactions = listOf(
            TransactionEntity(id = 3L, accountId = 1L, type = "EXPENSE", amount = 1.0, amountPaise = Long.MAX_VALUE, category = "Food", note = "#overflow"),
            TransactionEntity(id = 4L, accountId = 1L, type = "EXPENSE", amount = 1.0, amountPaise = 1L, category = "Food", note = "#overflow")
        )
        val hashtag = NativeLedgerCalculator.summarizeHashtags(transactions).single()
        assertEquals(MoneyPaise.toRupees(Long.MAX_VALUE), hashtag.totalExpense, 0.0)
    }

    @Test
    fun safeToSpendAndTodayExpenseTotalsSaturateInsteadOfWrapping() {
        val now = today()
        val accounts = listOf(
            AccountEntity(id = 10L, name = "Bank A", accountType = "Bank", balancePaise = Long.MAX_VALUE),
            AccountEntity(id = 11L, name = "Bank B", accountType = "Bank", balancePaise = 1L)
        )
        val transactions = listOf(
            TransactionEntity(id = 10L, accountId = 10L, type = "EXPENSE", amount = 1.0, amountPaise = Long.MAX_VALUE, category = "Food", timestamp = now),
            TransactionEntity(id = 11L, accountId = 10L, type = "EXPENSE", amount = 1.0, amountPaise = 1L, category = "Food", timestamp = now)
        )

        val todaySummary = NativeLedgerCalculator.computeTodayExpenseSummary(accounts, transactions, now)
        assertEquals(MoneyPaise.toRupees(Long.MAX_VALUE), todaySummary.todayExpense, 0.0)

        val safeToSpend = NativeLedgerCalculator.computeSafeToSpend(accounts, emptyList(), now)
        assertEquals(MoneyPaise.toRupees(Long.MAX_VALUE), safeToSpend.unallocatedBalance, 0.0)
        assertTrue(safeToSpend.unallocatedBalance > 0.0)
    }

    @Test
    fun loanPaymentsSaturateBeforeRemainingPrincipalIsCalculated() {
        val loan = LoanEntity(id = 9L, name = "Test loan", principal = 1000.0, principalPaise = 100_000L)
        val payments = listOf(
            LoanPaymentEntity(id = 1L, loanId = 9L, amount = 1.0, amountPaise = Long.MAX_VALUE),
            LoanPaymentEntity(id = 2L, loanId = 9L, amount = 1.0, amountPaise = 1L)
        )
        assertEquals(0L, NativeLedgerCalculator.loanRemainingPaise(loan, payments))
    }

    @Test
    fun debtPayoffInterestAndMonthlyBalancesSaturateInsteadOfWrapping() {
        val loan = LoanEntity(
            id = 99L,
            name = "Extreme APR loan",
            principal = 1.0,
            principalPaise = Long.MAX_VALUE,
            interestRate = Double.MAX_VALUE,
            monthlyPayment = 100.0,
            emiPaise = 10_000L
        )

        val result = NativeLedgerCalculator.simulateDebtPayoff(
            loans = listOf(loan),
            payments = emptyList(),
            extraMonthlyPayment = 0.0,
            isAvalanche = true
        )

        assertEquals(MoneyPaise.toRupees(Long.MAX_VALUE), result.totalInterestPaid, 0.0)
        assertTrue(result.nonAmortizing)
        assertTrue(result.totalMonths in 12..600)
    }
}
