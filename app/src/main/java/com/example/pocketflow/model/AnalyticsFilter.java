package com.example.pocketflow.model;

import java.time.LocalDate;

/** Immutable date, transaction-type, and chart-granularity selection. */
public final class AnalyticsFilter {
    public static final String TYPE_ALL = "ALL";
    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_EXPENSE = "EXPENSE";
    public static final String DAILY = "DAILY";
    public static final String WEEKLY = "WEEKLY";
    public static final String MONTHLY = "MONTHLY";

    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String transactionType;
    private final String granularity;

    public AnalyticsFilter(LocalDate startDate, LocalDate endDate,
            String transactionType, String granularity) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.transactionType = isType(transactionType) ? transactionType : TYPE_ALL;
        this.granularity = isGranularity(granularity) ? granularity : DAILY;
    }

    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getTransactionType() { return transactionType; }
    public String getGranularity() { return granularity; }

    private boolean isType(String value) {
        return TYPE_ALL.equals(value) || TYPE_INCOME.equals(value) || TYPE_EXPENSE.equals(value);
    }

    private boolean isGranularity(String value) {
        return DAILY.equals(value) || WEEKLY.equals(value) || MONTHLY.equals(value);
    }
}
