package com.example.pocketflow.business;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.model.AnalyticsFilter;
import com.example.pocketflow.model.AnalyticsResult;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class AnalyticsServiceTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Test
    public void returnsPeriodTotalsCategoryRankingAndChartSeriesFromRepositoryData() {
        String name = "analytics_service_" + System.nanoTime() + ".db";
        TransactionRepository repository = new TransactionRepository(context(), name);
        try {
            repository.insert(new Transaction(-1, "Prior pay", 50, "INCOME", "Salary", "2026-12-01"));
            repository.insert(new Transaction(-1, "Prior meal", 100, "EXPENSE", "Food", "2026-12-02"));
            repository.insert(new Transaction(-1, "Pay", 100, "INCOME", "Salary", "2026-12-08"));
            repository.insert(new Transaction(-1, "Groceries", 200, "EXPENSE", "Food", "2026-12-10"));
            repository.insert(new Transaction(-1, "Power", 100, "EXPENSE", "Bills", "2026-12-12"));
            repository.insert(new Transaction(-1, "Outside", 999, "EXPENSE", "Food", "2026-12-15"));

            AnalyticsFilter filter = new AnalyticsFilter(LocalDate.parse("2026-12-08"),
                    LocalDate.parse("2026-12-14"), AnalyticsFilter.TYPE_ALL, AnalyticsFilter.WEEKLY);
            AnalyticsResult result = new AnalyticsService(repository).calculate(filter);

            assertEquals(100L, result.getIncomeTotal());
            assertEquals(300L, result.getExpenseTotal());
            assertEquals(-200L, result.getNetTotal());
            assertEquals(3, result.getTransactionCount());
            assertEquals(2, result.getCategoryRanking().size());
            assertEquals("Food", result.getCategoryRanking().get(0).getCategory());
            assertEquals(200L, result.getCategoryRanking().get(0).getAmount());
            assertEquals(2, result.getChartPoints().size());
            assertEquals(LocalDate.parse("2026-12-07"), result.getChartPoints().get(0).getStartDate());
            assertEquals(300L, result.getChartPoints().get(0).getExpenseTotal());
            assertEquals(LocalDate.parse("2026-12-14"), result.getChartPoints().get(1).getStartDate());
            assertEquals(0, result.getChartPoints().get(1).getTransactionCount());
            assertEquals(50L, result.getPreviousPeriod().getIncomeTotal());
            assertEquals(100L, result.getPreviousPeriod().getExpenseTotal());
            assertEquals(50L, result.getPreviousPeriod().getIncomeDifference());
            assertEquals(200L, result.getPreviousPeriod().getExpenseDifference());
            assertEquals(Double.valueOf(100.0), result.getPreviousPeriod().getIncomePercentChange());
            assertEquals(Double.valueOf(200.0), result.getPreviousPeriod().getExpensePercentChange());
        } finally {
            repository.close();
            context().deleteDatabase(name);
        }
    }

    @Test
    public void zeroPriorPeriodHasNoInfinitePercentageAndEmptySelectionHasZeroBuckets() {
        String name = "analytics_empty_" + System.nanoTime() + ".db";
        TransactionRepository repository = new TransactionRepository(context(), name);
        try {
            repository.insert(new Transaction(-1, "One expense", 100, "EXPENSE", "Food", "2026-12-10"));
            AnalyticsFilter filter = new AnalyticsFilter(LocalDate.parse("2026-12-10"),
                    LocalDate.parse("2026-12-10"), AnalyticsFilter.TYPE_ALL, AnalyticsFilter.DAILY);
            AnalyticsResult result = new AnalyticsService(repository).calculate(filter);
            assertTrue(result.hasTransactions());
            assertEquals(100L, result.getExpenseTotal());
            assertEquals(0L, result.getPreviousPeriod().getExpenseTotal());
            assertEquals(100L, result.getPreviousPeriod().getExpenseDifference());
            assertNull(result.getPreviousPeriod().getExpensePercentChange());

            AnalyticsResult empty = new AnalyticsService(repository).calculate(new AnalyticsFilter(
                    LocalDate.parse("2027-01-01"), LocalDate.parse("2027-01-02"),
                    AnalyticsFilter.TYPE_ALL, AnalyticsFilter.DAILY));
            assertFalse(empty.hasTransactions());
            assertEquals(2, empty.getChartPoints().size());
            assertEquals(0, empty.getChartPoints().get(0).getTransactionCount());
            assertEquals(0L, empty.getIncomeTotal());
            assertEquals(0L, empty.getExpenseTotal());
        } finally {
            repository.close();
            context().deleteDatabase(name);
        }
    }
}
