package com.example.pocketflow.business;

import com.example.pocketflow.model.Transaction;
import org.junit.Test;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;

public class FinanceCalculatorTest {
    private static Transaction transaction(long id, long amount, String type, String category, String date) {
        return new Transaction(id, "Transaction " + id, amount, type, category, date);
    }

    @Test public void totalsBalanceLargestExpenseAndCategoryTotalsUseOnlyRequestedMonth() {
        YearMonth month = YearMonth.of(2026, 12);
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 500000, "INCOME", "Salary", "2026-12-02"),
                transaction(2, 250000, "INCOME", "Bonus", "2026-12-18"),
                transaction(3, 40000, "EXPENSE", "Food", "2026-12-03"),
                transaction(4, 90000, "EXPENSE", "Food", "2026-12-19"),
                transaction(5, 60000, "EXPENSE", "Bills", "2026-12-22"),
                transaction(6, 999999, "INCOME", "Salary", "2026-11-30"),
                transaction(7, 888888, "EXPENSE", "Shopping", "2027-01-01")
        ));

        FinanceCalculator.MonthlySummary summary = FinanceCalculator.summarize(transactions, month);

        assertEquals(750000L, summary.getIncomeTotal());
        assertEquals(190000L, summary.getExpenseTotal());
        assertEquals(560000L, summary.getBalance());
        assertNotNull(summary.getLargestExpense());
        assertEquals(4L, summary.getLargestExpense().getId());
        assertEquals(90000L, summary.getLargestExpense().getAmount());
        assertEquals(Long.valueOf(130000L), summary.getExpenseTotalsByCategory().get("Food"));
        assertEquals(Long.valueOf(60000L), summary.getExpenseTotalsByCategory().get("Bills"));
        assertEquals(2, summary.getExpenseTotalsByCategory().size());
    }

    @Test public void emptyTransactionsProduceZeroTotalsNoLargestExpenseAndNoCategories() {
        FinanceCalculator.MonthlySummary summary = FinanceCalculator.summarize(
                new ArrayList<>(), YearMonth.of(2026, 12));

        assertEquals(0L, summary.getIncomeTotal());
        assertEquals(0L, summary.getExpenseTotal());
        assertEquals(0L, summary.getBalance());
        assertNull(summary.getLargestExpense());
        assertEquals(0, summary.getExpenseTotalsByCategory().size());
    }

    @Test public void monthBoundariesIncludeFirstAndLastDayAndExcludeAdjacentMonths() {
        YearMonth month = YearMonth.of(2026, 12);
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 10, "INCOME", "Salary", "2026-11-30"),
                transaction(2, 20, "INCOME", "Salary", "2026-12-01"),
                transaction(3, 30, "EXPENSE", "Food", "2026-12-31"),
                transaction(4, 40, "EXPENSE", "Food", "2027-01-01")
        ));

        FinanceCalculator.MonthlySummary summary = FinanceCalculator.summarize(transactions, month);

        assertEquals(20L, summary.getIncomeTotal());
        assertEquals(30L, summary.getExpenseTotal());
        assertEquals(-10L, summary.getBalance());
        assertEquals(3L, summary.getLargestExpense().getId());
        assertEquals(Long.valueOf(30L), summary.getExpenseTotalsByCategory().get("Food"));
    }

    @Test public void newestFirstOrdersDatesDescendingAndKeepsSameDateTransactions() {
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 100, "EXPENSE", "Food", "2026-12-01"),
                transaction(2, 200, "INCOME", "Salary", "2026-12-20"),
                transaction(3, 300, "EXPENSE", "Bills", "2026-12-20"),
                transaction(4, 400, "EXPENSE", "Food", "2026-12-10")
        ));

        ArrayList<Transaction> ordered = FinanceCalculator.newestFirst(transactions);

        assertEquals("2026-12-20", ordered.get(0).getDate());
        assertEquals("2026-12-20", ordered.get(1).getDate());
        assertEquals("2026-12-10", ordered.get(2).getDate());
        assertEquals("2026-12-01", ordered.get(3).getDate());
        Set<Long> sameDateIds = new HashSet<>(Arrays.asList(ordered.get(0).getId(), ordered.get(1).getId()));
        assertEquals(new HashSet<>(Arrays.asList(2L, 3L)), sameDateIds);
        assertEquals("2026-12-01", transactions.get(0).getDate());
    }

    @Test public void filterByTypeFiltersIncomeExpenseAndDefaultsToAll() {
        ArrayList<Transaction> transactions = new ArrayList<>(Arrays.asList(
                transaction(1, 100, "EXPENSE", "Food", "2026-12-22"),
                transaction(2, 200, "INCOME", "Salary", "2026-12-20"),
                transaction(3, 300, "EXPENSE", "Bills", "2026-12-18")
        ));

        ArrayList<Transaction> all = FinanceCalculator.filterByType(transactions, "ALL");
        ArrayList<Transaction> income = FinanceCalculator.filterByType(transactions, "INCOME");
        ArrayList<Transaction> expense = FinanceCalculator.filterByType(transactions, "EXPENSE");
        ArrayList<Transaction> fallbackNull = FinanceCalculator.filterByType(transactions, null);
        ArrayList<Transaction> fallbackUnknown = FinanceCalculator.filterByType(transactions, "OTHER");

        assertEquals(3, all.size());
        assertEquals(1, income.size());
        assertEquals(2L, income.get(0).getId());
        assertEquals(2, expense.size());
        assertEquals(1L, expense.get(0).getId());
        assertEquals(3L, expense.get(1).getId());
        assertEquals(3, fallbackNull.size());
        assertEquals(3, fallbackUnknown.size());
    }

    @Test public void calculateRemainingBudgetHandlesUnsetPositiveZeroAndOverBudget() {
        assertNull(FinanceCalculator.calculateRemainingBudget(null, 150000L));
        assertEquals(Long.valueOf(350000L), FinanceCalculator.calculateRemainingBudget(500000L, 150000L));
        assertEquals(Long.valueOf(0L), FinanceCalculator.calculateRemainingBudget(500000L, 500000L));
        assertEquals(Long.valueOf(-200000L), FinanceCalculator.calculateRemainingBudget(500000L, 700000L));
        assertEquals(Long.valueOf(-50000L), FinanceCalculator.calculateRemainingBudget(0L, 50000L));
    }
}
