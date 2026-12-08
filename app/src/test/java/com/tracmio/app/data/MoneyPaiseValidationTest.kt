package com.tracmio.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyPaiseValidationTest {
    @Test
    fun parsesPlainRupeeAmountExactly() {
        assertEquals("plain decimal", 12345L, MoneyPaise.parsePaiseOrNull("123.45"))
    }

    @Test
    fun parsesIndianGroupedRupeeAmountExactly() {
        assertEquals("Indian grouping with rupee prefix", 123456789L, MoneyPaise.parsePaiseOrNull("₹12,34,567.89"))
    }

    @Test
    fun parsesRsPrefixedAmountExactly() {
        assertEquals("Rs prefix", 50000L, MoneyPaise.parsePaiseOrNull("Rs. 500"))
    }

    @Test
    fun parsesNegativeRupeeAmountExactly() {
        assertEquals("negative amount", -125L, MoneyPaise.parsePaiseOrNull("-1.25"))
    }

    @Test
    fun rejectsMalformedAndAmbiguousAmountsInsteadOfTreatingThemAsZero() {
        listOf("", "abc123", "1,23.45", "12.345", "1..2", "--1", "₹", "1,234,56")
            .forEach { assertNull("Should reject '$it'", MoneyPaise.parsePaiseOrNull(it)) }
    }

    @Test
    fun rejectsValuesOutsideLongPaiseRange() {
        assertNull(MoneyPaise.parsePaiseOrNull("92233720368547758.08"))
        assertNull(MoneyPaise.parsePaiseOrNull("-92233720368547758.09"))
    }

    @Test
    fun preservesLegacyZeroFallbackWhileExposingValidationResult() {
        assertNull(MoneyPaise.parsePaiseOrNull("not money"))
        assertEquals(0L, MoneyPaise.parsePaise("not money"))
    }
}
