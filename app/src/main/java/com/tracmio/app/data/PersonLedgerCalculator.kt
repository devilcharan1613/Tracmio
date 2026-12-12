package com.tracmio.app.data

/**
 * Signed person-ledger convention: positive means the contact owes the user
 * (LEND); negative means the user owes the contact (BORROW).
 */
object PersonLedgerCalculator {
    /** Returns the first non-archived account, or null when settlement/split cannot be recorded. */
    fun firstActiveAccountId(accounts: List<com.tracmio.app.data.local.AccountEntity>): Long? =
        accounts.firstOrNull { !it.isArchived }?.id

    /** A positive balance means money is received back; a negative balance means money is paid out. */
    fun settlementTransactionType(netBalancePaise: Long): String? = when {
        netBalancePaise > 0L -> "INCOME"
        netBalancePaise < 0L -> "EXPENSE"
        else -> null
    }

    /** Long.MIN_VALUE has no positive Long representation and must not be settled silently. */
    fun settlementAmountPaise(netBalancePaise: Long): Long? =
        if (netBalancePaise == Long.MIN_VALUE) null else kotlin.math.abs(netBalancePaise)

    fun deltaPaise(type: String, amountPaise: Long): Long {
        require(amountPaise >= 0L) { "Person ledger amount cannot be negative" }
        return when (type.trim().uppercase()) {
            "LEND" -> amountPaise
            "BORROW" -> -amountPaise
            else -> 0L
        }
    }

    /** Prefer persisted paise, falling back to the legacy rupee field for pre-paise rows. */
    fun effectiveAmountPaise(amountPaise: Long, legacyRupees: Double): Long =
        if (amountPaise > 0L) amountPaise else MoneyPaise.toPaise(legacyRupees)

    /**
     * Returns null when a ledger mutation cannot be represented exactly.
     * Transaction callers should use this before persisting a person-balance
     * change so an overflow can abort the whole transaction atomically.
     */
    fun tryApplyDelta(currentBalancePaise: Long, type: String, amountPaise: Long, direction: Int = 1): Long? {
        require(direction == 1 || direction == -1) { "Direction must be 1 or -1" }
        val delta = Math.multiplyExact(deltaPaise(type, amountPaise), direction.toLong())
        return try {
            Math.addExact(currentBalancePaise, delta)
        } catch (_: ArithmeticException) {
            null
        }
    }

    /**
     * Applies a sequence of ledger deltas in memory and returns a result only
     * when every intermediate balance is exactly representable. Callers can
     * calculate edit/reversal sequences before writing any person or transaction
     * rows, then persist the returned balance in the same database transaction.
     */
    fun tryApplyDeltas(
        currentBalancePaise: Long,
        deltas: List<Triple<String, Long, Int>>
    ): Long? {
        var balance = currentBalancePaise
        for ((type, amountPaise, direction) in deltas) {
            balance = tryApplyDelta(balance, type, amountPaise, direction) ?: return null
        }
        return balance
    }

    /**
     * Applies a ledger mutation without allowing imported or legacy extreme
     * balances to wrap or crash the transaction flow.
     */
    fun applyDelta(currentBalancePaise: Long, type: String, amountPaise: Long, direction: Int = 1): Long {
        require(direction == 1 || direction == -1) { "Direction must be 1 or -1" }
        val delta = Math.multiplyExact(deltaPaise(type, amountPaise), direction.toLong())
        return when {
            delta > 0L && currentBalancePaise > Long.MAX_VALUE - delta -> Long.MAX_VALUE
            delta < 0L && currentBalancePaise < Long.MIN_VALUE - delta -> Long.MIN_VALUE
            else -> currentBalancePaise + delta
        }
    }
}
