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
}
