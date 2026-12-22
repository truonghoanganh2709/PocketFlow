package com.example.pocketflow.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.YearMonth;
import java.util.regex.Pattern;

/** Persists user finance preferences such as the selected history filter and monthly budgets. */
public class FinancePreferences {
    public static final String PREFS_NAME = "pocketflow_preferences";
    public static final String KEY_HISTORY_FILTER = "history_filter";
    public static final String KEY_MONTHLY_BUDGET_PREFIX = "monthly_budget_";
    public static final String FILTER_ALL = "ALL";
    public static final String FILTER_INCOME = "INCOME";
    public static final String FILTER_EXPENSE = "EXPENSE";
    private static final Pattern MONTH_KEY_PATTERN = Pattern.compile("^\\d{4}-(0[1-9]|1[0-2])$");

    private final SharedPreferences preferences;

    public FinancePreferences(Context context) {
        this((context.getApplicationContext() != null ? context.getApplicationContext() : context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE));
    }

    public FinancePreferences(SharedPreferences preferences) {
        if (preferences == null) {
            throw new IllegalArgumentException("SharedPreferences must not be null");
        }
        this.preferences = preferences;
    }

    public static boolean isValidHistoryFilter(String filter) {
        return FILTER_ALL.equals(filter)
                || FILTER_INCOME.equals(filter)
                || FILTER_EXPENSE.equals(filter);
    }

    public String getHistoryFilter() {
        String stored = preferences.getString(KEY_HISTORY_FILTER, FILTER_ALL);
        return isValidHistoryFilter(stored) ? stored : FILTER_ALL;
    }

    public boolean setHistoryFilter(String filter) {
        if (!isValidHistoryFilter(filter)) {
            return false;
        }
        return preferences.edit().putString(KEY_HISTORY_FILTER, filter).commit();
    }

    public static String monthKey(YearMonth month) {
        if (month == null) {
            throw new IllegalArgumentException("YearMonth must not be null");
        }
        return month.toString();
    }

    public static boolean isValidMonthKey(String monthKey) {
        return monthKey != null && MONTH_KEY_PATTERN.matcher(monthKey).matches();
    }

    public static String budgetPreferenceKey(String monthKey) {
        return KEY_MONTHLY_BUDGET_PREFIX + monthKey;
    }

    public static boolean isValidBudgetAmount(long amount) {
        return amount >= 0;
    }

    public boolean hasMonthlyBudget(String monthKey) {
        return getMonthlyBudget(monthKey) != null;
    }

    public boolean hasMonthlyBudget(YearMonth month) {
        return getMonthlyBudget(month) != null;
    }

    public Long getMonthlyBudget(String monthKey) {
        if (!isValidMonthKey(monthKey)) {
            return null;
        }
        String key = budgetPreferenceKey(monthKey);
        if (!preferences.contains(key)) {
            return null;
        }
        try {
            long amount = preferences.getLong(key, -1L);
            return amount >= 0 ? Long.valueOf(amount) : null;
        } catch (ClassCastException exception) {
            return null;
        }
    }

    public Long getMonthlyBudget(YearMonth month) {
        return month == null ? null : getMonthlyBudget(monthKey(month));
    }

    public boolean setMonthlyBudget(String monthKey, long amount) {
        if (!isValidMonthKey(monthKey) || !isValidBudgetAmount(amount)) {
            return false;
        }
        return preferences.edit().putLong(budgetPreferenceKey(monthKey), amount).commit();
    }

    public boolean setMonthlyBudget(YearMonth month, long amount) {
        return month != null && setMonthlyBudget(monthKey(month), amount);
    }
}
