package com.example.pocketflow.business;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class SavingsGoalValidatorTest {
    @Test public void acceptsValidGoalWithOmittedOrValidOptionalDate() {
        assertEquals(SavingsGoalValidator.VALID, SavingsGoalValidator.validate("Trip", 100, null));
        assertEquals(SavingsGoalValidator.VALID, SavingsGoalValidator.validate("Trip", 100, ""));
        assertEquals(SavingsGoalValidator.VALID, SavingsGoalValidator.validate(" Trip ", 100, "2027-05-20"));
    }
    @Test public void rejectsBlankNamesNonPositiveTargetsAndMalformedDates() {
        assertEquals(SavingsGoalValidator.NAME_REQUIRED, SavingsGoalValidator.validate("  ", 100, null));
        assertEquals(SavingsGoalValidator.TARGET_INVALID, SavingsGoalValidator.validate("Trip", 0, null));
        assertEquals(SavingsGoalValidator.TARGET_INVALID, SavingsGoalValidator.validate("Trip", -2, null));
        assertEquals(SavingsGoalValidator.DATE_INVALID, SavingsGoalValidator.validate("Trip", 100, "2027-02-30"));
        assertEquals(SavingsGoalValidator.DATE_INVALID, SavingsGoalValidator.validate("Trip", 100, "tomorrow"));
    }
}
