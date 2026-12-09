package com.tracmio.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyPaiseSmsParsingTest {

    @Test
    fun parsesPlainIndianAndWesternGroupedAmountsToExactPaise() {
        assertEquals(12_345L, MoneyPaise.parsePositiveSmsAmountPaise("123.45") ?: -1L)
        assertEquals(12_345_678L, MoneyPaise.parsePositiveSmsAmountPaise("1,23,456.78") ?: -1L)
        assertEquals(12_345_678L, MoneyPaise.parsePositiveSmsAmountPaise("123,456.78") ?: -1L)
        assertEquals(12_345_678L, MoneyPaise.parsePositiveSmsAmountPaise("₹1,23,456.78") ?: -1L)
    }

    @Test
    fun rejectsMalformedGroupingZeroNegativeAndMissingSmsAmounts() {
        assertNull(MoneyPaise.parsePositiveSmsAmountPaise("1,2,3.45"))
        assertNull(MoneyPaise.parsePositiveSmsAmountPaise("12,34.56"))
        assertNull(MoneyPaise.parsePositiveSmsAmountPaise("0.00"))
        assertNull(MoneyPaise.parsePositiveSmsAmountPaise("-100.00"))
        assertNull(MoneyPaise.parsePositiveSmsAmountPaise("not-an-amount"))
        assertNull(MoneyPaise.parsePositiveSmsAmountPaise(null))
    }
}
