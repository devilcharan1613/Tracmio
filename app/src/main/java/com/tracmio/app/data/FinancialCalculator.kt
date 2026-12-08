package com.tracmio.app.data

import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import kotlin.math.pow

object FinancialCalculator {
    private fun addPaiseSaturated(total: Long, delta: Long): Long {
        if (delta > 0L && total > Long.MAX_VALUE - delta) return Long.MAX_VALUE
        if (delta < 0L && total < Long.MIN_VALUE - delta) return Long.MIN_VALUE
        return total + delta
    }

    private fun subtractPaiseSaturated(total: Long, amount: Long): Long {
        if (amount > 0L && total < Long.MIN_VALUE + amount) return Long.MIN_VALUE
        if (amount < 0L && total > Long.MAX_VALUE + amount) return Long.MAX_VALUE
        return total - amount
    }

    private fun transactionAmountPaise(transaction: TransactionEntity): Long =
        transaction.amountPaise.takeIf { it != 0L } ?: MoneyPaise.toPaise(transaction.amount)

    fun balancePaise(account: AccountEntity, transactions: List<TransactionEntity>): Long {
        var balancePaise = if (account.balancePaise != 0L) {
            account.balancePaise
        } else {
            MoneyPaise.toPaise(account.balance)
        }
        for (tx in transactions) {
            if (tx.accountId != account.id) continue
            val amountPaise = transactionAmountPaise(tx)
            when (tx.type.uppercase()) {
                "INCOME", "TRANSFER_IN", "BORROW" -> balancePaise = addPaiseSaturated(balancePaise, amountPaise)
                "EXPENSE", "TRANSFER_OUT", "LEND", "TRANSFER" -> balancePaise = subtractPaiseSaturated(balancePaise, amountPaise)
            }
        }
        return balancePaise
    }

    fun balance(account: AccountEntity, transactions: List<TransactionEntity>): Double =
        MoneyPaise.toRupees(balancePaise(account, transactions))

    fun netCashFlow(income: Double, expense: Double): Double =
        MoneyPaise.toRupees(subtractPaiseSaturated(MoneyPaise.toPaise(income), MoneyPaise.toPaise(expense)))

    fun netCashFlow(transactions: List<TransactionEntity>): Double {
        var netPaise = 0L
        for (tx in transactions) {
            val amountPaise = transactionAmountPaise(tx)
            when (tx.type.uppercase()) {
                "INCOME", "TRANSFER_IN", "BORROW" -> netPaise = addPaiseSaturated(netPaise, amountPaise)
                "EXPENSE", "TRANSFER_OUT", "LEND", "TRANSFER" -> netPaise = subtractPaiseSaturated(netPaise, amountPaise)
            }
        }
        return MoneyPaise.toRupees(netPaise)
    }

    fun categoryTotal(
        transactions: List<TransactionEntity>,
        category: String,
        startMillis: Long = Long.MIN_VALUE,
        endMillis: Long = Long.MAX_VALUE
    ): Double {
        val totalPaise = transactions.asSequence().filter {
            it.type.equals("EXPENSE", ignoreCase = true) &&
                it.category.equals(category, ignoreCase = true) &&
                it.timestamp in startMillis..endMillis
        }.fold(0L) { total, transaction ->
            addPaiseSaturated(total, transactionAmountPaise(transaction))
        }
        return MoneyPaise.toRupees(totalPaise)
    }

    fun monthlyEmi(principal: Double, annualInterestRate: Double, months: Int): Double {
        if (months <= 0) return 0.0
        if (annualInterestRate <= 0.0) return principal / months
        val r = (annualInterestRate / 12.0) / 100.0
        val factor = (1.0 + r).pow(months.toDouble())
        return (principal * r * factor) / (factor - 1.0)
    }

    fun progress(current: Double, target: Double): Double {
        if (target <= 0.0) return 0.0
        return (current / target).coerceIn(0.0, 1.0)
    }

    fun evaluateMathExpression(expr: String): Double? {
        val cleaned = expr.replace("₹", "").replace(",", "").replace(" ", "").trim()
        if (cleaned.isEmpty()) return null
        return runCatching { SimpleMathParser(cleaned).parse() }.getOrNull()
    }

    private class SimpleMathParser(private val str: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw IllegalArgumentException("Unexpected char")
            if (!x.isFinite()) throw ArithmeticException("Expression result is not finite")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val denom = parseFactor()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x /= denom
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected character")
            }
            return x
        }
    }
}
