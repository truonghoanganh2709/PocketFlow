package com.example.pocketflow.business;

import java.time.LocalDate;

/** Pure validation for savings-goal form values. */
public final class SavingsGoalValidator {
    public static final String VALID = "VALID";
    public static final String NAME_REQUIRED = "NAME_REQUIRED";
    public static final String TARGET_INVALID = "TARGET_INVALID";
    public static final String DATE_INVALID = "DATE_INVALID";
    private SavingsGoalValidator() { }

    public static String validate(String name, long targetAmount, String optionalTargetDate) {
        if (name == null || name.trim().isEmpty()) return NAME_REQUIRED;
        if (targetAmount <= 0) return TARGET_INVALID;
        if (optionalTargetDate != null && !optionalTargetDate.trim().isEmpty()) {
            try { LocalDate.parse(optionalTargetDate.trim()); }
            catch (RuntimeException invalid) { return DATE_INVALID; }
        }
        return VALID;
    }
}
