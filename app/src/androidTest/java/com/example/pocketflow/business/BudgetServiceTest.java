package com.example.pocketflow.business;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import java.time.YearMonth;
import java.util.Arrays;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class BudgetServiceTest {
    private FinancePreferences preferences;
    private BudgetService service;
    private final YearMonth month = YearMonth.of(2026, 12);
    private final java.util.List<Transaction> rows = Arrays.asList(
            new Transaction(1, "Food", 800, "EXPENSE", "Food", "2026-12-10"),
            new Transaction(2, "Bills", 300, "EXPENSE", "Bills", "2026-12-11"),
            new Transaction(3, "Salary", 5000, "INCOME", "Salary", "2026-12-12"),
            new Transaction(4, "Old", 7000, "EXPENSE", "Food", "2026-11-30"));

    @Before public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences(FinancePreferences.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit();
        preferences = new FinancePreferences(context);
        service = new BudgetService(preferences);
    }

    @Test public void computesTotalCategoryRemainingAndThresholdAlerts() {
        assertTrue(preferences.setMonthlyBudget(month, 2000));
        BudgetService.Status total = service.total(month, rows);
        assertEquals(1100, total.getSpent());
        assertEquals(Long.valueOf(900), total.getRemaining());
        assertEquals(BudgetService.Alert.NONE, total.getAlert());
        assertTrue(preferences.setBudgetWarningThreshold(month.toString(), null, 50));
        assertEquals(BudgetService.Alert.WARNING, service.total(month, rows).getAlert());
        assertTrue(preferences.setMonthlyBudget(month, 1100));
        assertEquals(BudgetService.Alert.EXCEEDED, service.total(month, rows).getAlert());

        assertTrue(preferences.setMonthlyCategoryBudget(month, "Food", 1000));
        BudgetService.Status food = service.category(month, "Food", rows);
        assertEquals(800, food.getSpent());
        assertEquals(Long.valueOf(200), food.getRemaining());
        assertEquals(BudgetService.Alert.WARNING, food.getAlert());
    }

    @Test public void distinguishesUnsetAndZeroLimit() {
        BudgetService.Status unset = service.total(month, rows);
        assertFalse(unset.isConfigured());
        assertNull(unset.getRemaining());
        assertEquals(BudgetService.Alert.NONE, unset.getAlert());
        assertTrue(preferences.setMonthlyBudget(month, 0));
        assertEquals(BudgetService.Alert.EXCEEDED, service.total(month, rows).getAlert());
        assertTrue(preferences.setMonthlyBudget(month, 0));
        assertEquals(BudgetService.Alert.NONE, service.total(month,
                java.util.Collections.<Transaction>emptyList()).getAlert());
    }
}
