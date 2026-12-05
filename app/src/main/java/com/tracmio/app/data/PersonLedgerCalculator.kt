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

    fun applyDelta(currentBalancePaise: Long, type: String, amountPaise: Long, direction: Int = 1): Long {
        require(direction == 1 || direction == -1) { "Direction must be 1 or -1" }
        return Math.addExact(currentBalancePaise, Math.multiplyExact(deltaPaise(type, amountPaise), direction.toLong()))
    }
}
