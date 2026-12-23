package com.example.pocketflow.business;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.pocketflow.model.Transaction;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Test;

public class AnalyticsCalculatorTest {
    private Transaction transaction(long id, long amount, String type, String category, String date) {
        return new Transaction(id, "Transaction " + id, amount, type, category, date);
    }

    @Test
    public void dateRangeIncludesBothBoundariesAndReturnsEmptyForReversedOrEmptyRanges() {
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 100, "INCOME", "Salary", "2026-12-01"),
                transaction(2, 200, "EXPENSE", "Food", "2026-12-02"),
                transaction(3, 300, "INCOME", "Bonus", "2026-12-03"),
                transaction(4, 400, "EXPENSE", "Bills", "2026-12-04")));

        ArrayList<Transaction> inclusive = AnalyticsCalculator.filterByDateRangeAndType(
                transactions, LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-03"), "ALL");
        assertEquals(3, inclusive.size());
        assertEquals(1L, inclusive.get(0).getId());
        assertEquals(3L, inclusive.get(2).getId());
        assertTrue(AnalyticsCalculator.filterByDateRangeAndType(transactions,
                LocalDate.parse("2026-12-04"), LocalDate.parse("2026-12-01"), "ALL").isEmpty());
        assertTrue(AnalyticsCalculator.filterByDateRangeAndType(transactions,
                LocalDate.parse("2026-12-10"), LocalDate.parse("2026-12-12"), "ALL").isEmpty());
    }

    @Test
    public void typeFilterReturnsCorrectIncomeExpenseAndAllResults() {
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 500, "INCOME", "Salary", "2026-12-01"),
                transaction(2, 120, "EXPENSE", "Food", "2026-12-02"),
                transaction(3, 250, "EXPENSE", "Bills", "2026-12-03")));

        ArrayList<Transaction> income = AnalyticsCalculator.filterByDateRangeAndType(transactions,
                LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"), "INCOME");
        ArrayList<Transaction> expense = AnalyticsCalculator.filterByDateRangeAndType(transactions,
                LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"), "EXPENSE");
        ArrayList<Transaction> all = AnalyticsCalculator.filterByDateRangeAndType(transactions,
                LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"), null);

        assertEquals(1, income.size());
        assertEquals(500L, income.get(0).getAmount());
        assertEquals(2, expense.size());
        assertEquals(370L, AnalyticsCalculator.summarize(expense).getExpenseTotal());
        assertEquals(3, all.size());
    }

    @Test
    public void combinedDateAndTypeFiltersReturnOnlyMatchingRows() {
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 100, "INCOME", "Salary", "2026-11-30"),
                transaction(2, 200, "INCOME", "Bonus", "2026-12-02"),
                transaction(3, 300, "EXPENSE", "Food", "2026-12-02"),
                transaction(4, 400, "INCOME", "Salary", "2026-12-04")));

        ArrayList<Transaction> result = AnalyticsCalculator.filterByDateRangeAndType(transactions,
                LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-03"), "INCOME");
        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getId());
    }

    @Test
    public void dailyWeeklyAndMonthlySeriesHaveExpectedBucketsAndZeroBuckets() {
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 1000, "INCOME", "Salary", "2026-12-01"),
                transaction(2, 200, "EXPENSE", "Food", "2026-12-03"),
                transaction(3, 300, "EXPENSE", "Bills", "2027-01-05")));

        ArrayList<AnalyticsCalculator.ChartBucket> daily = AnalyticsCalculator.buildSeries(
                transactions, LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-03"),
                AnalyticsCalculator.Granularity.DAILY);
        assertEquals(3, daily.size());
        assertEquals(LocalDate.parse("2026-12-01"), daily.get(0).getStartDate());
        assertEquals(1000L, daily.get(0).getIncomeTotal());
        assertTrue(daily.get(1).isEmpty());
        assertEquals(200L, daily.get(2).getExpenseTotal());

        ArrayList<AnalyticsCalculator.ChartBucket> weekly = AnalyticsCalculator.buildSeries(
                transactions, LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-15"),
                AnalyticsCalculator.Granularity.WEEKLY);
        assertEquals(3, weekly.size());
        assertEquals(LocalDate.parse("2026-11-30"), weekly.get(0).getStartDate());
        assertEquals(1000L, weekly.get(0).getIncomeTotal());
        assertTrue(weekly.get(1).isEmpty());

        ArrayList<AnalyticsCalculator.ChartBucket> monthly = AnalyticsCalculator.buildSeries(
                transactions, LocalDate.parse("2026-12-01"), LocalDate.parse("2027-01-31"),
                AnalyticsCalculator.Granularity.MONTHLY);
        assertEquals(2, monthly.size());
        assertEquals(LocalDate.parse("2026-12-01"), monthly.get(0).getStartDate());
        assertEquals(1000L, monthly.get(0).getIncomeTotal());
        assertEquals(LocalDate.parse("2027-01-01"), monthly.get(1).getStartDate());
        assertEquals(300L, monthly.get(1).getExpenseTotal());
    }

    @Test
    public void emptyInputProducesZeroSummaryAndAllZeroChartBuckets() {
        AnalyticsCalculator.AnalyticsSummary summary = AnalyticsCalculator.summarize(new ArrayList<>());
        assertEquals(0L, summary.getIncomeTotal());
        assertEquals(0L, summary.getExpenseTotal());
        assertEquals(0L, summary.getNetTotal());
        assertFalse(summary.hasTransactions());
        assertTrue(summary.getExpenseByCategory().isEmpty());

        ArrayList<AnalyticsCalculator.ChartBucket> series = AnalyticsCalculator.buildSeries(
                new ArrayList<>(), LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-03"),
                AnalyticsCalculator.Granularity.DAILY);
        assertEquals(3, series.size());
        for (AnalyticsCalculator.ChartBucket bucket : series) {
            assertTrue(bucket.isEmpty());
            assertEquals(0L, bucket.getIncomeTotal());
            assertEquals(0L, bucket.getExpenseTotal());
        }
    }

    @Test
    public void comparesCurrentAndPreviousTotalsAndLeavesPercentUnavailableAtZeroPriorValue() {
        AnalyticsCalculator.PeriodComparison comparison = AnalyticsCalculator.compareTotals(150, 100);
        assertEquals(150L, comparison.getCurrentTotal());
        assertEquals(100L, comparison.getPreviousTotal());
        assertEquals(50L, comparison.getDifference());
        assertEquals(Double.valueOf(50.0), comparison.getPercentChange());
        assertTrue(comparison.hasPercentChange());

        AnalyticsCalculator.PeriodComparison fromZero = AnalyticsCalculator.compareTotals(70, 0);
        assertEquals(70L, fromZero.getDifference());
        assertFalse(fromZero.hasPercentChange());
        assertNull(fromZero.getPercentChange());
    }
}
