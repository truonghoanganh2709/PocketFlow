package com.example.pocketflow.business;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Pure recurrence rule validation and date calculation. */
public final class RecurrenceValidator {
    public static final String DAILY = "DAILY", WEEKLY = "WEEKLY", MONTHLY = "MONTHLY", YEARLY = "YEARLY";
    public static final String VALID = "VALID", FREQUENCY_INVALID = "FREQUENCY_INVALID", INTERVAL_INVALID = "INTERVAL_INVALID", DATE_INVALID = "DATE_INVALID";
    private RecurrenceValidator() { }
    public static String validate(String frequency, int interval, String start, String end) {
        if (!(DAILY.equals(frequency) || WEEKLY.equals(frequency) || MONTHLY.equals(frequency) || YEARLY.equals(frequency))) return FREQUENCY_INVALID;
        if (interval <= 0) return INTERVAL_INVALID;
        try {
            LocalDate first = LocalDate.parse(start);
            if (end != null && !end.trim().isEmpty() && LocalDate.parse(end).isBefore(first)) return DATE_INVALID;
        } catch (RuntimeException invalid) { return DATE_INVALID; }
        return VALID;
    }
    public static LocalDate nextDue(LocalDate start, LocalDate due, String frequency, int interval) {
        if (start == null || due == null || due.isBefore(start) || interval <= 0 || !isFrequency(frequency)) throw new IllegalArgumentException("Invalid recurrence inputs");
        long index = 1;
        while (true) {
            long step = Math.multiplyExact(index, interval);
            LocalDate candidate;
            switch (frequency) {
                case DAILY: candidate = start.plusDays(step); break;
                case WEEKLY: candidate = start.plusWeeks(step); break;
                case MONTHLY: candidate = start.plusMonths(step); break;
                case YEARLY: candidate = start.plusYears(step); break;
                default: throw new IllegalArgumentException("Invalid frequency");
            }
            if (candidate.isAfter(due)) return candidate;
            index++;
        }
    }
    public static boolean isWithinEndDate(LocalDate due, LocalDate end) { return due != null && (end == null || !due.isAfter(end)); }
    private static boolean isFrequency(String frequency) { return DAILY.equals(frequency) || WEEKLY.equals(frequency) || MONTHLY.equals(frequency) || YEARLY.equals(frequency); }
}
