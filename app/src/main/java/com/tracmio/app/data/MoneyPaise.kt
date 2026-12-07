package com.tracmio.app.data

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyPaise {
    /** Adds signed paise values without allowing overflow to wrap a financial total. */
    fun sumPaiseSaturated(values: Iterable<Long>): Long = values.fold(0L) { total, value ->
        when {
            value > 0L && total > Long.MAX_VALUE - value -> Long.MAX_VALUE
            value < 0L && total < Long.MIN_VALUE - value -> Long.MIN_VALUE
            else -> total + value
        }
    }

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
        val cleaned = raw.replace(Regex("[^0-9.-]"), "").trim()
        val num = cleaned.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
        return toPaise(num)
    }
}
