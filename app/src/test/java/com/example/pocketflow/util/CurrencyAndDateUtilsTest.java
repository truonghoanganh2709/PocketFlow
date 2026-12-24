package com.example.pocketflow.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CurrencyAndDateUtilsTest {

    @Test
    public void formatVnd_formatsZeroPositiveNegativeAndSigned() {
        assertEquals("0 ₫", CurrencyUtils.formatVnd(0L));
        assertEquals("1.500.000 ₫", CurrencyUtils.formatVnd(1_500_000L));
        assertEquals("-50.000 ₫", CurrencyUtils.formatVnd(-50_000L));
        assertEquals("+3.000.000 ₫", CurrencyUtils.formatSignedVnd(3_000_000L, true));
        assertEquals("-35.000 ₫", CurrencyUtils.formatSignedVnd(35_000L, false));
    }

    @Test
    public void dateUtils_parsesFormatsAndValidatesStrictIsoDates() {
        int[] parts = DateUtils.parseIsoDateParts("2026-12-22");
        assertNotNull(parts);
        assertEquals(2026, parts[0]);
        assertEquals(12, parts[1]);
        assertEquals(22, parts[2]);

        assertEquals("22/12/2026", DateUtils.formatDisplayDate("2026-12-22"));
        assertEquals("12/2026", DateUtils.formatDisplayMonth("2026-12"));
        assertEquals("2026-01-05", DateUtils.formatIsoDate(2026, 1, 5));

        assertNull(DateUtils.parseIsoDateParts("2026-02-30"));
        assertNull(DateUtils.parseIsoDateParts("2026-13-01"));
        assertNull(DateUtils.parseIsoDateParts("22/12/2026"));

        assertTrue(DateUtils.isValidMonthKey("2026-12"));
        assertFalse(DateUtils.isValidMonthKey("2026-00"));
        assertFalse(DateUtils.isValidMonthKey("2026-13"));

        assertTrue(DateUtils.isFutureDate("2026-12-23", "2026-12-22"));
        assertFalse(DateUtils.isFutureDate("2026-12-22", "2026-12-22"));
        assertFalse(DateUtils.isFutureDate("2026-12-01", "2026-12-22"));

        assertEquals("2026-11", DateUtils.shiftMonthKey("2026-12", -1));
        assertEquals("2025-12", DateUtils.shiftMonthKey("2026-01", -1));
        assertEquals("2026-01", DateUtils.shiftMonthKey("2025-12", 1));
        assertTrue(DateUtils.isAfterMonth("2026-12", "2026-11"));
        assertFalse(DateUtils.isAfterMonth("2026-12", "2026-12"));

        assertEquals(29, DateUtils.getDaysInMonth("2024-02"));
        assertEquals(28, DateUtils.getDaysInMonth("2026-02"));
        assertEquals(30, DateUtils.getDaysInMonth("2026-11"));
        assertEquals(31, DateUtils.getDaysInMonth("2026-12"));

        assertEquals("0", CurrencyUtils.formatCompactVnd(0L));
        assertEquals("500", CurrencyUtils.formatCompactVnd(500L));
        assertEquals("50K", CurrencyUtils.formatCompactVnd(50_000L));
        assertEquals("1,5K", CurrencyUtils.formatCompactVnd(1_500L));
        assertEquals("1,5Tr", CurrencyUtils.formatCompactVnd(1_500_000L));
        assertEquals("3Tr", CurrencyUtils.formatCompactVnd(3_000_000L));
        assertEquals("1,2T\u1EF7", CurrencyUtils.formatCompactVnd(1_200_000_000L));
    }

    @Test
    public void daysBetweenAndShiftIsoDate_handleBoundariesCorrectly() {
        assertEquals(0, DateUtils.daysBetweenIsoDates("2026-12-24", "2026-12-24"));
        assertEquals(2, DateUtils.daysBetweenIsoDates("2026-12-24", "2026-12-26"));
        assertEquals(-1, DateUtils.daysBetweenIsoDates("2026-12-24", "2026-12-23"));
        assertEquals(10, DateUtils.daysBetweenIsoDates("2026-12-26", "2027-01-05"));
        assertEquals(Integer.MAX_VALUE, DateUtils.daysBetweenIsoDates("bad", "2026-12-24"));

        assertEquals("2026-12-26", DateUtils.shiftIsoDate("2026-12-24", 2));
        assertEquals("2026-12-23", DateUtils.shiftIsoDate("2026-12-24", -1));
        assertEquals("2027-01-02", DateUtils.shiftIsoDate("2026-12-31", 2));
        assertEquals("bad", DateUtils.shiftIsoDate("bad", 3));
    }
}
