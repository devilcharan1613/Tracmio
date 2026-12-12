package com.tracmio.app.data

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyPaise {
    fun toPaise(rupees: Double): Long {
        if (!rupees.isFinite()) return 0L
        val paise = BigDecimal.valueOf(rupees)
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
        val max = BigDecimal.valueOf(Long.MAX_VALUE)
        val min = BigDecimal.valueOf(Long.MIN_VALUE)
        return when {
            paise > max -> Long.MAX_VALUE
            paise < min -> Long.MIN_VALUE
            else -> paise.toLong()
        }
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
        return parsePaiseOrNull(raw) ?: 0L
    }

    /** Parses a rupee amount exactly; malformed grouping, excess decimals, and overflow are rejected. */
    fun parsePaiseOrNull(raw: String): Long? {
        var input = raw.trim()
        if (input.isEmpty()) return null
        input = input
            .replace(Regex("(?i)^(?:INR|USD|EUR|GBP|JPY|CAD|AUD|Rs\\.?)\\s*"), "")
            .replace(Regex("^\\p{Sc}\\s*|\\s*\\p{Sc}$"), "")
            .replace(Regex("\\s+"), "")

        val integerPart = "(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})+,[0-9]{3})"
        if (!Regex("[+-]?$integerPart(?:\\.[0-9]{1,2})?").matches(input)) return null

        return runCatching {
            BigDecimal(input.replace(",", ""))
                .multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()
    }
}
