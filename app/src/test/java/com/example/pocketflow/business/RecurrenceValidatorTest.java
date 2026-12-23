package com.example.pocketflow.business;

import static org.junit.Assert.*;
import java.time.LocalDate;
import org.junit.Test;
public class RecurrenceValidatorTest {
    @Test public void acceptsAllFrequenciesAndRejectsInvalidFrequencyOrInterval() {
        for (String frequency : new String[]{"DAILY", "WEEKLY", "MONTHLY", "YEARLY"})
            assertEquals(RecurrenceValidator.VALID, RecurrenceValidator.validate(frequency, 1, "2026-01-01", null));
        assertEquals(RecurrenceValidator.FREQUENCY_INVALID, RecurrenceValidator.validate("HOURLY", 1, "2026-01-01", null));
        assertEquals(RecurrenceValidator.INTERVAL_INVALID, RecurrenceValidator.validate("DAILY", 0, "2026-01-01", null));
    }
    @Test public void validatesDateBoundsAndComputesDailyWeeklyMonthlyYearlyAndMonthEndDates() {
        assertEquals(RecurrenceValidator.DATE_INVALID, RecurrenceValidator.validate("MONTHLY", 1, "bad", null));
        assertEquals(RecurrenceValidator.DATE_INVALID, RecurrenceValidator.validate("MONTHLY", 1, "2026-02-02", "2026-02-01"));
        assertEquals(LocalDate.parse("2026-01-03"), RecurrenceValidator.nextDue(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-02"), "DAILY", 1));
        assertEquals(LocalDate.parse("2026-01-08"), RecurrenceValidator.nextDue(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-01"), "WEEKLY", 1));
        assertEquals(LocalDate.parse("2026-02-28"), RecurrenceValidator.nextDue(LocalDate.parse("2026-01-31"), LocalDate.parse("2026-01-31"), "MONTHLY", 1));
        assertEquals(LocalDate.parse("2026-03-31"), RecurrenceValidator.nextDue(LocalDate.parse("2026-01-31"), LocalDate.parse("2026-02-28"), "MONTHLY", 1));
        assertEquals(LocalDate.parse("2027-01-01"), RecurrenceValidator.nextDue(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-01"), "YEARLY", 1));
        assertFalse(RecurrenceValidator.isWithinEndDate(LocalDate.parse("2026-02-01"), LocalDate.parse("2026-01-31")));
    }
}
