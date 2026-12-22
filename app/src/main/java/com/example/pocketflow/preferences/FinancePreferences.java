package com.example.pocketflow.preferences;

import android.content.Context;
import android.content.SharedPreferences;

/** Persists user finance preferences such as the selected history filter. */
public class FinancePreferences {
    public static final String PREFS_NAME = "pocketflow_preferences";
    public static final String KEY_HISTORY_FILTER = "history_filter";
    public static final String FILTER_ALL = "ALL";
    public static final String FILTER_INCOME = "INCOME";
    public static final String FILTER_EXPENSE = "EXPENSE";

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
}
