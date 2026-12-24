package com.example.pocketflow.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.DateUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lưu trữ và đọc ngân sách từng tháng, ngân sách từng danh mục và bộ lọc lịch sử bằng SharedPreferences.
 */
public class FinancePreferences {
    public static final String PREFS_NAME = "pocketflow_prefs";
    public static final String KEY_HISTORY_FILTER = "history_filter";
    public static final String KEY_BUDGET_PREFIX = "budget_";
    public static final String KEY_CATEGORY_BUDGET_PREFIX = "cat_budget_";

    private final SharedPreferences sharedPreferences;

    public FinancePreferences(Context context) {
        this.sharedPreferences = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public FinancePreferences(SharedPreferences sharedPreferences) {
        this.sharedPreferences = sharedPreferences;
    }

    public String getHistoryFilter() {
        String filter = sharedPreferences.getString(KEY_HISTORY_FILTER, TransactionType.FILTER_ALL);
        if (!TransactionType.isValidFilter(filter)) {
            return TransactionType.FILTER_ALL;
        }
        return filter;
    }

    public boolean setHistoryFilter(String filter) {
        if (!TransactionType.isValidFilter(filter)) {
            return false;
        }
        return sharedPreferences.edit()
                .putString(KEY_HISTORY_FILTER, filter)
                .commit();
    }

    public boolean hasMonthlyBudget(String monthKey) {
        if (!DateUtils.isValidMonthKey(monthKey)) {
            return false;
        }
        return sharedPreferences.contains(budgetKey(monthKey));
    }

    /**
     * Trả về null nếu tháng chưa đặt ngân sách (khác với ngân sách được đặt bằng 0).
     */
    public Long getMonthlyBudget(String monthKey) {
        if (!DateUtils.isValidMonthKey(monthKey)) {
            return null;
        }
        String key = budgetKey(monthKey);
        if (!sharedPreferences.contains(key)) {
            return null;
        }
        return sharedPreferences.getLong(key, 0L);
    }

    public boolean setMonthlyBudget(String monthKey, long amount) {
        if (!DateUtils.isValidMonthKey(monthKey) || amount < 0L) {
            return false;
        }
        return sharedPreferences.edit()
                .putLong(budgetKey(monthKey), amount)
                .commit();
    }

    public boolean clearMonthlyBudget(String monthKey) {
        if (!DateUtils.isValidMonthKey(monthKey)) {
            return false;
        }
        return sharedPreferences.edit()
                .remove(budgetKey(monthKey))
                .commit();
    }

    public boolean hasCategoryBudget(String monthKey, String categoryCode) {
        if (!isValidCategoryBudgetKey(monthKey, categoryCode)) {
            return false;
        }
        return sharedPreferences.contains(categoryBudgetKey(monthKey, categoryCode));
    }

    public Long getCategoryBudget(String monthKey, String categoryCode) {
        if (!isValidCategoryBudgetKey(monthKey, categoryCode)) {
            return null;
        }
        String key = categoryBudgetKey(monthKey, categoryCode);
        if (!sharedPreferences.contains(key)) {
            return null;
        }
        return sharedPreferences.getLong(key, 0L);
    }

    public boolean setCategoryBudget(String monthKey, String categoryCode, long amount) {
        if (!isValidCategoryBudgetKey(monthKey, categoryCode) || amount < 0L) {
            return false;
        }
        return sharedPreferences.edit()
                .putLong(categoryBudgetKey(monthKey, categoryCode), amount)
                .commit();
    }

    public boolean clearCategoryBudget(String monthKey, String categoryCode) {
        if (!isValidCategoryBudgetKey(monthKey, categoryCode)) {
            return false;
        }
        return sharedPreferences.edit()
                .remove(categoryBudgetKey(monthKey, categoryCode))
                .commit();
    }

    public Map<String, Long> getCategoryBudgetsForMonth(String monthKey) {
        Map<String, Long> result = new LinkedHashMap<>();
        if (!DateUtils.isValidMonthKey(monthKey)) {
            return result;
        }
        ArrayList<Category> expenseCategories = Category.getCategoriesForType(TransactionType.EXPENSE);
        for (Category category : expenseCategories) {
            Long budget = getCategoryBudget(monthKey, category.getCode());
            if (budget != null) {
                result.put(category.getCode(), budget);
            }
        }
        return result;
    }

    private boolean isValidCategoryBudgetKey(String monthKey, String categoryCode) {
        return DateUtils.isValidMonthKey(monthKey)
                && Category.isValidCategoryForType(TransactionType.EXPENSE, categoryCode);
    }

    private String budgetKey(String monthKey) {
        return KEY_BUDGET_PREFIX + monthKey;
    }

    private String categoryBudgetKey(String monthKey, String categoryCode) {
        return KEY_CATEGORY_BUDGET_PREFIX + monthKey + "_" + categoryCode;
    }
}
