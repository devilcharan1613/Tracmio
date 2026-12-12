package com.tracmio.app.data

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyPaise {
    fun toPaise(rupees: Double): Long {
        if (!rupees.isFinite()) return 0L
        return BigDecimal.valueOf(rupees)
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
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

    fun parsePaise(raw: String): Long {
        val cleaned = raw.trim()
            .replace("₹", "")
            .replace(Regex("(?i)INR"), "")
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
}
