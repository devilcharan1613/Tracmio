package com.tracmio.app.data

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyPaise {
    fun toPaise(rupees: Double): Long {
        if (!rupees.isFinite()) return 0L
        return runCatching {
            BigDecimal.valueOf(rupees)
                .multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrDefault(0L)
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
     * Parses a user-entered rupee amount without silently turning malformed text
     * into a different amount (for example, "abc12" must not become ₹12).
     * Supports plain digits, decimal amounts, common currency symbols, and
     * correctly grouped western or Indian thousands separators.
     *
     * Invalid or overflowing input returns 0, preserving the existing API contract.
     */
    fun parsePaise(raw: String): Long {
        val input = raw.trim()
        if (input.isEmpty()) return 0L

        val withoutCurrency = input
            .replace("₹", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace(Regex("\\s+"), "")
        if (withoutCurrency.isEmpty()) return 0L

        val unsigned = withoutCurrency.removePrefix("-").removePrefix("+")
        val validNumber = Regex(
            "(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})*,[0-9]{3})(?:\\.[0-9]+)?"
        )
        if (!validNumber.matches(unsigned)) return 0L

        return runCatching {
            BigDecimal(withoutCurrency.replace(",", ""))
                .multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrDefault(0L)
    }
}
