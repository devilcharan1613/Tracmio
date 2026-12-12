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

    /**
     * Parses user-entered rupees without silently converting malformed input to zero.
     * Accepts an optional ₹/Rs prefix and correctly grouped thousands separators.
     * Returns null for empty, malformed, over-precision, or out-of-range values.
     */
    fun parsePaiseOrNull(raw: String): Long? {
        val normalized = raw.trim()
            .replace(Regex("(?i)^rs\\.?\\s*"), "")
            .removePrefix("₹")
            .replace(Regex("\\s+"), "")
        if (normalized.isEmpty()) return null

        val validAmount = Regex("[+-]?(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})+,[0-9]{3})(?:\\.[0-9]{1,2})?")
        if (!validAmount.matches(normalized)) return null

        return runCatching {
            val paise = BigDecimal(normalized.replace(",", ""))
                .movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact()
            paise
        }.getOrNull()
    }

    /**
     * Legacy fallback retained for existing callers. New form validation should use
     * [parsePaiseOrNull] so invalid input cannot be mistaken for a legitimate zero.
     */
    fun parsePaise(raw: String): Long = parsePaiseOrNull(raw) ?: 0L
}
