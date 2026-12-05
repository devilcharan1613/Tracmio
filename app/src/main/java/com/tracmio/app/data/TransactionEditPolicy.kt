package com.tracmio.app.data

import com.tracmio.app.data.local.TransactionEntity

/**
 * A transfer changes two account ledgers. The generic transaction editor only
 * edits one row, so it must not be used for either side of a transfer.
 */
object TransactionEditPolicy {
    fun canEditIndividually(transaction: TransactionEntity): Boolean {
        return transaction.transferId.isNullOrBlank() &&
            !transaction.type.equals("TRANSFER", ignoreCase = true) &&
            !transaction.type.equals("TRANSFER_IN", ignoreCase = true) &&
            !transaction.type.equals("TRANSFER_OUT", ignoreCase = true)
    }
}
