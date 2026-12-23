package com.example.pocketflow.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable display data produced by AnalyticsService. */
public final class AnalyticsResult {
    private final long incomeTotal;
    private final long expenseTotal;
    private final int transactionCount;
    private final List<CategoryTotal> categoryRanking;
    private final List<ChartPoint> chartPoints;
    private final PeriodTotals previousPeriod;

    public AnalyticsResult(long incomeTotal, long expenseTotal, int transactionCount,
            List<CategoryTotal> categoryRanking, List<ChartPoint> chartPoints,
            PeriodTotals previousPeriod) {
        this.incomeTotal = incomeTotal;
        this.expenseTotal = expenseTotal;
        this.transactionCount = transactionCount;
        this.categoryRanking = Collections.unmodifiableList(new ArrayList<>(categoryRanking));
        this.chartPoints = Collections.unmodifiableList(new ArrayList<>(chartPoints));
        this.previousPeriod = previousPeriod;
    }

    public long getIncomeTotal() { return incomeTotal; }
    public long getExpenseTotal() { return expenseTotal; }
    public long getNetTotal() { return incomeTotal - expenseTotal; }
    public int getTransactionCount() { return transactionCount; }
    public boolean hasTransactions() { return transactionCount > 0; }
    public List<CategoryTotal> getCategoryRanking() { return categoryRanking; }
    public List<ChartPoint> getChartPoints() { return chartPoints; }
    public PeriodTotals getPreviousPeriod() { return previousPeriod; }

    public static final class CategoryTotal {
        private final String category;
        private final long amount;

        public CategoryTotal(String category, long amount) {
            this.category = category;
            this.amount = amount;
        }

        public String getCategory() { return category; }
        public long getAmount() { return amount; }
    }

    public static final class ChartPoint {
        private final LocalDate startDate;
        private final long incomeTotal;
        private final long expenseTotal;
        private final int transactionCount;

        public ChartPoint(LocalDate startDate, long incomeTotal, long expenseTotal,
                int transactionCount) {
            this.startDate = startDate;
            this.incomeTotal = incomeTotal;
            this.expenseTotal = expenseTotal;
            this.transactionCount = transactionCount;
        }

        public LocalDate getStartDate() { return startDate; }
        public long getIncomeTotal() { return incomeTotal; }
        public long getExpenseTotal() { return expenseTotal; }
        public int getTransactionCount() { return transactionCount; }
    }

    public static final class PeriodTotals {
        private final long incomeTotal;
        private final long expenseTotal;
        private final long incomeDifference;
        private final long expenseDifference;
        private final Double incomePercentChange;
        private final Double expensePercentChange;

        public PeriodTotals(long incomeTotal, long expenseTotal, long incomeDifference,
                long expenseDifference, Double incomePercentChange, Double expensePercentChange) {
            this.incomeTotal = incomeTotal;
            this.expenseTotal = expenseTotal;
            this.incomeDifference = incomeDifference;
            this.expenseDifference = expenseDifference;
            this.incomePercentChange = incomePercentChange;
            this.expensePercentChange = expensePercentChange;
        }

        public long getIncomeTotal() { return incomeTotal; }
        public long getExpenseTotal() { return expenseTotal; }
        public long getIncomeDifference() { return incomeDifference; }
        public long getExpenseDifference() { return expenseDifference; }
        public Double getIncomePercentChange() { return incomePercentChange; }
        public Double getExpensePercentChange() { return expensePercentChange; }
    }
}
