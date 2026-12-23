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
    public static final String KEY_MONTHLY_CATEGORY_BUDGET_PREFIX = "monthly_category_budget_";
    public static final String KEY_BUDGET_WARNING_THRESHOLD_PREFIX = "budget_warning_threshold_";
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

    public static String categoryBudgetPreferenceKey(String monthKey, String category) {
        String categoryKey = categoryKey(category);
        return isValidMonthKey(monthKey) && categoryKey != null
                ? KEY_MONTHLY_CATEGORY_BUDGET_PREFIX + monthKey + "_" + categoryKey : null;
    }

    private static String categoryKey(String category) {
        if ("Food".equals(category)) return "food";
        if ("Transportation".equals(category)) return "transportation";
        if ("Shopping".equals(category)) return "shopping";
        if ("Entertainment".equals(category)) return "entertainment";
        if ("Bills".equals(category)) return "bills";
        if ("Healthcare".equals(category)) return "healthcare";
        if ("Education".equals(category)) return "education";
        if ("Other expenses".equals(category)) return "other_expenses";
        return null;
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

    public boolean clearMonthlyBudget(String monthKey) {
        return isValidMonthKey(monthKey)
                && preferences.edit().remove(budgetPreferenceKey(monthKey)).commit();
    }

    public Long getMonthlyCategoryBudget(String monthKey, String category) {
        String key = categoryBudgetPreferenceKey(monthKey, category);
        if (key == null || !preferences.contains(key)) return null;
        try {
            long amount = preferences.getLong(key, -1L);
            return amount >= 0 ? Long.valueOf(amount) : null;
        } catch (ClassCastException exception) {
            return null;
        }
    }

    public Long getMonthlyCategoryBudget(YearMonth month, String category) {
        return month == null ? null : getMonthlyCategoryBudget(monthKey(month), category);
    }

    public boolean hasMonthlyCategoryBudget(String monthKey, String category) {
        return getMonthlyCategoryBudget(monthKey, category) != null;
    }

    public boolean setMonthlyCategoryBudget(String monthKey, String category, long amount) {
        String key = categoryBudgetPreferenceKey(monthKey, category);
        if (key == null || !isValidBudgetAmount(amount)) return false;
        return preferences.edit().putLong(key, amount).commit();
    }

    public boolean setMonthlyCategoryBudget(YearMonth month, String category, long amount) {
        return month != null && setMonthlyCategoryBudget(monthKey(month), category, amount);
    }

    public boolean clearMonthlyCategoryBudget(String monthKey, String category) {
        String key = categoryBudgetPreferenceKey(monthKey, category);
        return key != null && preferences.edit().remove(key).commit();
    }

    public static String budgetWarningThresholdPreferenceKey(String monthKey, String category) {
        if (!isValidMonthKey(monthKey)) return null;
        String scope = category == null ? "total" : categoryKey(category);
        return scope == null ? null : KEY_BUDGET_WARNING_THRESHOLD_PREFIX + monthKey + "_" + scope;
    }

    public int getBudgetWarningThreshold(String monthKey, String category) {
        String key = budgetWarningThresholdPreferenceKey(monthKey, category);
        if (key == null) return 80;
        int value = preferences.getInt(key, 80);
        return value >= 1 && value <= 100 ? value : 80;
    }

    public boolean setBudgetWarningThreshold(String monthKey, String category, int threshold) {
        String key = budgetWarningThresholdPreferenceKey(monthKey, category);
        return key != null && threshold >= 1 && threshold <= 100
                && preferences.edit().putInt(key, threshold).commit();
    }
}
