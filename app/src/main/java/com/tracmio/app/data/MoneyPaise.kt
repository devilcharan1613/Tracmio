package com.tracmio.app.data

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyPaise {
    fun toPaise(rupees: Double): Long {
        if (!rupees.isFinite()) return 0L
        val paise = BigDecimal.valueOf(rupees)
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
        return clampPaise(paise)
    }

    fun addPaiseSaturated(total: Long, amount: Long): Long {
        if (amount <= 0L) return total
        return if (total > Long.MAX_VALUE - amount) Long.MAX_VALUE else total + amount
    }

    fun addSignedPaiseSaturated(total: Long, delta: Long): Long {
        if (delta > 0L && total > Long.MAX_VALUE - delta) return Long.MAX_VALUE
        if (delta < 0L && total < Long.MIN_VALUE - delta) return Long.MIN_VALUE
        return total + delta
    }

    fun toRupees(paise: Long): Double {
        return BigDecimal.valueOf(paise)
            .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun roundRupees(rupees: Double): Double {
        if (!rupees.isFinite()) return 0.0
        return toRupees(toPaise(rupees))
    }

    fun fromPaise(paise: Long): Double = toRupees(paise)

    fun formatRupees(paise: Long, symbol: String = "₹"): String {
        val r = toRupees(paise)
        return "$symbol%,.2f".format(r)
    }

    fun formatCurrency(amount: Double, symbol: String = "₹", stealthMode: Boolean = false, privacyMask: Boolean = false): String {
        if (privacyMask) return "$symbol••••••"
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val effective = if (stealthMode) {
            val hash = kotlin.math.abs(safeAmount.hashCode() % 155) + 25
            hash.toDouble()
        } else {
            safeAmount
        }
        return if (effective % 1.0 == 0.0) {
            "$symbol%,.0f".format(effective)
        } else {
            "$symbol%,.2f".format(effective)
        }
    }

    /**
     * Strict positive amount parser for bank/UPI alert extraction.
     * Invalid grouping and zero/negative amounts are rejected instead of
     * being coerced into a plausible transaction amount.
     */
    fun parsePositiveSmsAmountPaise(raw: String?): Long? {
        val candidate = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return parsePaise(candidate).takeIf { it > 0L }
    }

    fun parsePaise(raw: String): Long {
        val cleaned = raw.trim()
            .replace(Regex("(?i)^(?:INR|USD|EUR|GBP|JPY|CAD|AUD|Rs\\.?)\\s*"), "")
            .replace(Regex("^\\p{Sc}\\s*|\\s*\\p{Sc}$"), "")
            .replace(Regex("\\s+"), "")
        if (cleaned.isEmpty()) return 0L

        val ungrouped = when {
            cleaned.matches(Regex("-?\\d+(?:\\.\\d*)?")) -> cleaned
            cleaned.matches(Regex("-?\\d{1,3}(?:,\\d{3})+(?:\\.\\d*)?")) ->
                cleaned.replace(",", "")
            cleaned.matches(Regex("-?\\d{1,2}(?:,\\d{2})+,\\d{3}(?:\\.\\d*)?")) ->
                cleaned.replace(",", "")
            else -> return 0L
        }

        return runCatching {
            val paise = BigDecimal(ungrouped)
                .multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
            when {
                paise > BigDecimal.valueOf(Long.MAX_VALUE) -> Long.MAX_VALUE
                paise < BigDecimal.valueOf(Long.MIN_VALUE) -> Long.MIN_VALUE
                else -> paise.toLong()
            }
        }.getOrDefault(0L)
    }

    private fun decimalRupeesToPaise(rupees: BigDecimal): Long {
        val roundedPaise = rupees.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP)
        return clampPaise(roundedPaise)
    }

    private fun clampPaise(paise: BigDecimal): Long {
        return when {
            paise > LONG_MAX_DECIMAL -> Long.MAX_VALUE
            paise < LONG_MIN_DECIMAL -> Long.MIN_VALUE
            else -> paise.toLong()
        }
    }

    private val LONG_MAX_DECIMAL = BigDecimal.valueOf(Long.MAX_VALUE)
    private val LONG_MIN_DECIMAL = BigDecimal.valueOf(Long.MIN_VALUE)
}
