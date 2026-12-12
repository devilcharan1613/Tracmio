package com.tracmio.app.data

import com.tracmio.app.data.local.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.text.ParsePosition

enum class TransactionSortOrder(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    HIGHEST_AMOUNT("Highest amount"),
    LOWEST_AMOUNT("Lowest amount")
}

enum class ExportDatePreset(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom"),
    ALL("All")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    XLSX("Excel (.xlsx)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("PDF Statement", "pdf", "application/pdf"),
    CSV("CSV (.csv)", "csv", "text/csv")
}

data class TransactionFilterCriteria(
    val searchQuery: String = "",
    val txType: String = "ALL",
    val accountId: Long? = null,
    val category: String? = null,
    val subcategory: String? = null,
    val paymentMethod: String? = null,
    val quickDateRange: String = "All dates",
    val fromDate: String = "",
    val toDate: String = "",
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val hashtag: String? = null,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST
)

data class ExportPreviewSummary(
    val recordCount: Int,
    val totalIncome: Double,
    val totalExpense: Double,
    val netAmount: Double
)

object TransactionFilterEngine {

    fun activeFilterCount(criteria: TransactionFilterCriteria): Int {
        var count = 0
        if (!criteria.txType.equals("ALL", ignoreCase = true)) count++
        if (criteria.accountId != null) count++
        if (!criteria.category.isNullOrBlank()) count++
        if (!criteria.subcategory.isNullOrBlank()) count++
        if (!criteria.paymentMethod.isNullOrBlank()) count++
        if (criteria.quickDateRange != "All dates") count++
        if (criteria.fromDate.isNotBlank() || criteria.toDate.isNotBlank()) count++
        if (criteria.minAmount != null || criteria.maxAmount != null) count++
        if (!criteria.hashtag.isNullOrBlank()) count++
        return count
    }

    fun filterAndSort(
        transactions: List<TransactionEntity>,
        accountNamesById: Map<Long, String>,
        criteria: TransactionFilterCriteria,
        nowMillis: Long = System.currentTimeMillis()
    ): List<TransactionEntity> {
        val monthStartMillis = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val weekStartMillis = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis > nowMillis) add(Calendar.DAY_OF_YEAR, -7)
        }.timeInMillis

        val sevenDaysStartMillis = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val fromMillis = parseDateStartMillis(criteria.fromDate)
        val toMillis = parseDateEndMillis(criteria.toDate)
        val cleanQuery = criteria.searchQuery.trim()
        val cleanTag = criteria.hashtag?.trim()?.takeIf { it.isNotBlank() }

        val filtered = transactions.filter { tx ->
            val typeMatch = when {
                criteria.txType.equals("ALL", ignoreCase = true) -> true
                criteria.txType.equals("TRANSFER", ignoreCase = true) ->
                    tx.type.startsWith("TRANSFER", ignoreCase = true)
                else -> tx.type.equals(criteria.txType, ignoreCase = true)
            }

            val accMatch = criteria.accountId == null ||
                tx.accountId == criteria.accountId ||
                tx.transferAccountId == criteria.accountId

            val categoryMatch = criteria.category.isNullOrBlank() ||
                tx.category.equals(criteria.category, ignoreCase = true)

            val subcategoryMatch = criteria.subcategory.isNullOrBlank() ||
                tx.subcategory.equals(criteria.subcategory, ignoreCase = true)

            val paymentMatch = criteria.paymentMethod.isNullOrBlank() ||
                tx.paymentMethod.equals(criteria.paymentMethod, ignoreCase = true) ||
                tx.upiApp.equals(criteria.paymentMethod, ignoreCase = true)

            val dateMatch = when (criteria.quickDateRange) {
                "Today" -> NativeLedgerCalculator.dayKey(tx.timestamp) == NativeLedgerCalculator.dayKey(nowMillis)
                "Yesterday" -> NativeLedgerCalculator.dayKey(tx.timestamp) == NativeLedgerCalculator.dayKey(nowMillis - 86_400_000L)
                "This week" -> tx.timestamp >= weekStartMillis
                "Last 7 days" -> tx.timestamp >= sevenDaysStartMillis
                "This month" -> tx.timestamp >= monthStartMillis
                else -> true
            }

            val customFromMatch = fromMillis == null || tx.timestamp >= fromMillis
            val customToMatch = toMillis == null || tx.timestamp <= toMillis

            val minMatch = criteria.minAmount == null || tx.amount >= criteria.minAmount
            val maxMatch = criteria.maxAmount == null || tx.amount <= criteria.maxAmount

            val tagMatch = cleanTag == null ||
                tx.hashtags.contains(cleanTag, ignoreCase = true) ||
                tx.note.contains(cleanTag, ignoreCase = true)

            val accName = accountNamesById[tx.accountId].orEmpty()
            val queryMatch = cleanQuery.isEmpty() ||
                tx.category.contains(cleanQuery, ignoreCase = true) ||
                tx.subcategory.contains(cleanQuery, ignoreCase = true) ||
                tx.note.contains(cleanQuery, ignoreCase = true) ||
                tx.hashtags.contains(cleanQuery, ignoreCase = true) ||
                tx.paymentMethod.contains(cleanQuery, ignoreCase = true) ||
                tx.upiApp.contains(cleanQuery, ignoreCase = true) ||
                tx.type.contains(cleanQuery, ignoreCase = true) ||
                accName.contains(cleanQuery, ignoreCase = true) ||
                tx.amount.toString().contains(cleanQuery)

            typeMatch &&
                accMatch &&
                categoryMatch &&
                subcategoryMatch &&
                paymentMatch &&
                dateMatch &&
                customFromMatch &&
                customToMatch &&
                minMatch &&
                maxMatch &&
                tagMatch &&
                queryMatch
        }

        return when (criteria.sortOrder) {
            TransactionSortOrder.NEWEST -> filtered.sortedWith(compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id })
            TransactionSortOrder.OLDEST -> filtered.sortedWith(compareBy<TransactionEntity> { it.timestamp }.thenBy { it.id })
            TransactionSortOrder.HIGHEST_AMOUNT -> filtered.sortedWith(compareByDescending<TransactionEntity> { it.amount }.thenByDescending { it.timestamp })
            TransactionSortOrder.LOWEST_AMOUNT -> filtered.sortedWith(compareBy<TransactionEntity> { it.amount }.thenByDescending { it.timestamp })
        }
    }

    fun filterForExport(
        transactions: List<TransactionEntity>,
        preset: ExportDatePreset,
        customFrom: String,
        customTo: String,
        baseCriteria: TransactionFilterCriteria?,
        accountNamesById: Map<Long, String>,
        applyActiveFilters: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<TransactionEntity> {
        val baseFiltered = if (applyActiveFilters && baseCriteria != null) {
            filterAndSort(
                transactions = transactions,
                accountNamesById = accountNamesById,
                criteria = baseCriteria.copy(
                    quickDateRange = "All dates",
                    fromDate = "",
                    toDate = ""
                ),
                nowMillis = nowMillis
            )
        } else {
            transactions.sortedWith(compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id })
        }

        return when (preset) {
            ExportDatePreset.TODAY -> filterAndSort(
                baseFiltered, accountNamesById, TransactionFilterCriteria(quickDateRange = "Today"), nowMillis
            )
            ExportDatePreset.THIS_WEEK -> filterAndSort(
                baseFiltered, accountNamesById, TransactionFilterCriteria(quickDateRange = "This week"), nowMillis
            )
            ExportDatePreset.THIS_MONTH -> filterAndSort(
                baseFiltered, accountNamesById, TransactionFilterCriteria(quickDateRange = "This month"), nowMillis
            )
            ExportDatePreset.CUSTOM -> filterAndSort(
                baseFiltered, accountNamesById, TransactionFilterCriteria(fromDate = customFrom, toDate = customTo), nowMillis
            )
            ExportDatePreset.ALL -> if (applyActiveFilters && baseCriteria != null) {
                filterAndSort(transactions, accountNamesById, baseCriteria, nowMillis)
            } else {
                baseFiltered
            }
        }
    }

    fun summarizeExport(transactions: List<TransactionEntity>): ExportPreviewSummary {
        val incomePaise = transactions
            .filter { it.type.equals("INCOME", ignoreCase = true) }
            .sumOf { if (it.amountPaise > 0L) it.amountPaise else MoneyPaise.toPaise(it.amount) }
        val expensePaise = transactions
            .filter { it.type.equals("EXPENSE", ignoreCase = true) }
            .sumOf { if (it.amountPaise > 0L) it.amountPaise else MoneyPaise.toPaise(it.amount) }
        val income = MoneyPaise.toRupees(incomePaise)
        val expense = MoneyPaise.toRupees(expensePaise)
        val net = MoneyPaise.toRupees(incomePaise - expensePaise)
        return ExportPreviewSummary(
            recordCount = transactions.size,
            totalIncome = income,
            totalExpense = expense,
            netAmount = net
        )
    }

    fun parseDateStartMillis(dateStr: String): Long? {
        val clean = dateStr.trim()
        if (clean.length != 10) return null
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val position = ParsePosition(0)
            val parsed = sdf.parse(clean, position) ?: return@runCatching null
            if (position.index != clean.length || sdf.format(parsed) != clean) {
                return@runCatching null
            }
            parsed.time
        }.getOrNull()
    }

    fun parseDateEndMillis(dateStr: String): Long? {
        val start = parseDateStartMillis(dateStr) ?: return null
        return Calendar.getInstance().run {
            timeInMillis = start
            add(Calendar.DAY_OF_MONTH, 1)
            timeInMillis - 1L
        }
    }
}
