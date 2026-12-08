package com.tracmio.app.data

import com.tracmio.app.data.local.TransactionEntity
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvParser {
    private val FORMULA_TRIGGER_CHARS = setOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeFormulaCell(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        if (clean.isEmpty()) return ""
        val firstNonSpace = clean.firstOrNull { it != ' ' }
        return if (clean.first() in FORMULA_TRIGGER_CHARS || (firstNonSpace != null && firstNonSpace in FORMULA_TRIGGER_CHARS)) {
            "'$clean"
        } else {
            clean
        }
    }

    private fun escapeCsvCell(raw: String): String {
        val safe = sanitizeFormulaCell(raw).replace("\"", "\"\"")
        return "\"$safe\""
    }

    fun exportTransactionsToCsv(transactions: List<TransactionEntity>): String {
        val sb = StringBuilder()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        sb.append("id,accountId,type,category,subcategory,amount,paymentMethod,upiApp,timestamp,date,note,hashtags,amountPaise,transferId,transferAccountId\n")
        for (tx in transactions) {
            val amountPaise = if (tx.amountPaise != 0L) tx.amountPaise else MoneyPaise.toPaise(tx.amount)
            val formattedAmt = BigDecimal.valueOf(amountPaise, 2).toPlainString()
            val dateStr = dateFmt.format(Date(tx.timestamp))
            sb.append(
                listOf(
                    tx.id.toString(),
                    tx.accountId.toString(),
                    escapeCsvCell(tx.type),
                    escapeCsvCell(tx.category),
                    escapeCsvCell(tx.subcategory),
                    formattedAmt,
                    escapeCsvCell(tx.paymentMethod),
                    escapeCsvCell(tx.upiApp),
                    tx.timestamp.toString(),
                    escapeCsvCell(dateStr),
                    escapeCsvCell(tx.note),
                    escapeCsvCell(tx.hashtags),
                    amountPaise.toString(),
                    escapeCsvCell(tx.transferId.orEmpty()),
                    tx.transferAccountId?.toString().orEmpty()
                ).joinToString(",")
            ).append('\n')
        }
        return sb.toString()
    }

    fun parseCsvTransactions(
        csvText: String,
        defaultAccountId: Long = 1L,
        validAccountIds: Set<Long>? = null
    ): List<TransactionEntity> {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size <= 1) return emptyList()
        val header = parseCsvRow(lines.first()).map { it.lowercase() }
        val hasDateColumn = header.getOrNull(9) == "date"

        val results = mutableListOf<TransactionEntity>()
        for (i in 1 until lines.size) {
            val cols = parseCsvRow(lines[i])
            if (cols.size < 4) continue
            val type = (cols.getOrNull(2) ?: "EXPENSE").uppercase()
            val category = (cols.getOrNull(3) ?: "").ifBlank { "Other" }
            val subcategory = cols.getOrNull(4) ?: ""
            val amountPaise = cols.getOrNull(12)?.toLongOrNull()
                ?: MoneyPaise.parsePaise(cols.getOrNull(5).orEmpty())
            val amount = MoneyPaise.toRupees(amountPaise)
            val csvAccountId = cols.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
            val transferId = cols.getOrNull(13)?.takeIf { it.isNotBlank() }
            val csvTransferAccountId = cols.getOrNull(14)?.toLongOrNull()?.takeIf { it > 0L }
            val accountId = csvAccountId?.takeIf { validAccountIds == null || it in validAccountIds }
                ?: defaultAccountId
            val transferAccountId = csvTransferAccountId?.takeIf {
                validAccountIds == null || it in validAccountIds
            }
            val isPairedTransfer = !transferId.isNullOrBlank() ||
                type.equals("TRANSFER_OUT", true) || type.equals("TRANSFER_IN", true)
            // A transfer is a two-account operation. Never import a detached leg or
            // point it at the fallback account when the original counterpart is absent.
            if (validAccountIds != null && isPairedTransfer &&
                (csvAccountId == null || csvAccountId !in validAccountIds || transferAccountId == null)
            ) continue
            val paymentMethod = (cols.getOrNull(6) ?: "").ifBlank { "Cash" }
            val upiApp = cols.getOrNull(7) ?: ""
            val timestamp = cols.getOrNull(8)?.toLongOrNull() ?: System.currentTimeMillis()
            val noteRaw = if (hasDateColumn) {
                cols.getOrNull(10) ?: ""
            } else {
                cols.getOrNull(9) ?: cols.getOrNull(4) ?: ""
            }
            val hashtags = if (hasDateColumn) cols.getOrNull(11) ?: "" else cols.getOrNull(10) ?: ""
            if (amount.isFinite() && amount > 0.0) {
                results.add(
                    TransactionEntity(
                        accountId = accountId,
                        transferId = transferId,
                        transferAccountId = transferAccountId,
                        type = if (type in setOf("INCOME", "EXPENSE", "TRANSFER", "TRANSFER_IN", "TRANSFER_OUT", "BORROW", "LEND")) type else "EXPENSE",
                        amount = MoneyPaise.roundRupees(amount),
                        amountPaise = amountPaise,
                        category = category,
                        subcategory = subcategory,
                        paymentMethod = paymentMethod,
                        upiApp = upiApp,
                        timestamp = timestamp,
                        note = noteRaw,
                        hashtags = hashtags
                    )
                )
            }
        }
        return results
    }

    internal fun parseCsvRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }
}
