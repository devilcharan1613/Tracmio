package com.tracmio.app.data

/**
 * Signed person-ledger convention: positive means the contact owes the user
 * (LEND); negative means the user owes the contact (BORROW).
 */
object PersonLedgerCalculator {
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
