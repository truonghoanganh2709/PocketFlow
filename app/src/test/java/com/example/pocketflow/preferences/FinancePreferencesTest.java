package com.example.pocketflow.preferences;

import android.content.SharedPreferences;
import org.junit.Test;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FinancePreferencesTest {
    @Test
    public void defaultsToAllWhenUnset() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);

        assertEquals(FinancePreferences.FILTER_ALL, preferences.getHistoryFilter());
    }

    @Test
    public void persistsAndRestoresAllIncomeAndExpenseFilters() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences writer = new FinancePreferences(storage);

        assertTrue(writer.setHistoryFilter(FinancePreferences.FILTER_INCOME));
        assertEquals(FinancePreferences.FILTER_INCOME, new FinancePreferences(storage).getHistoryFilter());

        assertTrue(writer.setHistoryFilter(FinancePreferences.FILTER_EXPENSE));
        assertEquals(FinancePreferences.FILTER_EXPENSE, new FinancePreferences(storage).getHistoryFilter());

        assertTrue(writer.setHistoryFilter(FinancePreferences.FILTER_ALL));
        assertEquals(FinancePreferences.FILTER_ALL, new FinancePreferences(storage).getHistoryFilter());
    }

    @Test
    public void rejectsInvalidOrNullFilterWithoutChangingSavedValue() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);

        assertTrue(preferences.setHistoryFilter(FinancePreferences.FILTER_INCOME));
        assertFalse(preferences.setHistoryFilter("INVALID"));
        assertFalse(preferences.setHistoryFilter(""));
        assertFalse(preferences.setHistoryFilter(null));
        assertEquals(FinancePreferences.FILTER_INCOME, preferences.getHistoryFilter());
    }

    @Test
    public void fallsBackToAllWhenStoredValueIsUnrecognized() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        storage.values.put(FinancePreferences.KEY_HISTORY_FILTER, "CORRUPTED");
        FinancePreferences preferences = new FinancePreferences(storage);

        assertEquals(FinancePreferences.FILTER_ALL, preferences.getHistoryFilter());
    }

    @Test
    public void returnsFalseAndKeepsPriorValueWhenCommitFails() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);
        assertTrue(preferences.setHistoryFilter(FinancePreferences.FILTER_EXPENSE));

        storage.commitResult = false;
        assertFalse(preferences.setHistoryFilter(FinancePreferences.FILTER_INCOME));
        assertEquals(FinancePreferences.FILTER_EXPENSE, preferences.getHistoryFilter());
    }

    @Test
    public void distinguishesUnsetMonthFromConfiguredZeroBudget() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);
        YearMonth dec = YearMonth.of(2026, 12);

        assertFalse(preferences.hasMonthlyBudget(dec));
        assertNull(preferences.getMonthlyBudget(dec));

        assertTrue(preferences.setMonthlyBudget(dec, 0L));
        FinancePreferences reopened = new FinancePreferences(storage);
        assertTrue(reopened.hasMonthlyBudget(dec));
        assertEquals(Long.valueOf(0L), reopened.getMonthlyBudget(dec));
    }

    @Test
    public void isolatesMonthlyBudgetsAcrossMonthKeysAndRetainsHistory() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences writer = new FinancePreferences(storage);
        YearMonth nov = YearMonth.of(2026, 11);
        YearMonth dec = YearMonth.of(2026, 12);
        YearMonth jan = YearMonth.of(2027, 1);

        assertTrue(writer.setMonthlyBudget(nov, 3000000L));
        assertTrue(writer.setMonthlyBudget(dec, 5000000L));
        assertTrue(writer.setMonthlyBudget(dec, 4500000L));

        FinancePreferences reader = new FinancePreferences(storage);
        assertEquals(Long.valueOf(3000000L), reader.getMonthlyBudget(nov));
        assertEquals(Long.valueOf(4500000L), reader.getMonthlyBudget(dec));
        assertNull(reader.getMonthlyBudget(jan));
        assertFalse(reader.hasMonthlyBudget(jan));
    }

    @Test
    public void rejectsNegativeBudgetAmountsAndInvalidMonthKeys() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);

        assertTrue(preferences.setMonthlyBudget("2026-12", 2000000L));
        assertFalse(preferences.setMonthlyBudget("2026-12", -1L));
        assertFalse(preferences.setMonthlyBudget("2026-12", -50000L));
        assertFalse(preferences.setMonthlyBudget((String) null, 100000L));
        assertFalse(preferences.setMonthlyBudget("", 100000L));
        assertFalse(preferences.setMonthlyBudget("2026-13", 100000L));
        assertFalse(preferences.setMonthlyBudget("2026-00", 100000L));
        assertFalse(preferences.setMonthlyBudget("2026/12", 100000L));
        assertFalse(preferences.setMonthlyBudget((YearMonth) null, 100000L));

        assertEquals(Long.valueOf(2000000L), preferences.getMonthlyBudget("2026-12"));
        assertNull(preferences.getMonthlyBudget("2026-13"));
        assertNull(preferences.getMonthlyBudget((String) null));
    }

    @Test
    public void returnsFalseAndKeepsPriorBudgetWhenCommitFails() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);
        assertTrue(preferences.setMonthlyBudget("2026-12", 1000000L));

        storage.commitResult = false;
        assertFalse(preferences.setMonthlyBudget("2026-12", 2500000L));
        assertEquals(Long.valueOf(1000000L), preferences.getMonthlyBudget("2026-12"));
    }

    @Test
    public void categoryBudgetsUseDistinctKeysAndRemainIsolatedByMonthAndScope() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);
        assertEquals("monthly_category_budget_2026-12_food",
                FinancePreferences.categoryBudgetPreferenceKey("2026-12", "Food"));
        assertNull(preferences.getMonthlyCategoryBudget("2026-12", "Food"));
        assertFalse(preferences.hasMonthlyCategoryBudget("2026-12", "Food"));

        assertTrue(preferences.setMonthlyBudget("2026-12", 900000L));
        assertTrue(preferences.setMonthlyCategoryBudget("2026-12", "Food", 0L));
        assertTrue(preferences.setMonthlyCategoryBudget("2026-12", "Bills", 250000L));
        assertTrue(preferences.setMonthlyCategoryBudget("2027-01", "Food", 400000L));

        FinancePreferences reopened = new FinancePreferences(storage);
        assertEquals(Long.valueOf(900000L), reopened.getMonthlyBudget("2026-12"));
        assertEquals(Long.valueOf(0L), reopened.getMonthlyCategoryBudget("2026-12", "Food"));
        assertTrue(reopened.hasMonthlyCategoryBudget("2026-12", "Food"));
        assertEquals(Long.valueOf(250000L), reopened.getMonthlyCategoryBudget("2026-12", "Bills"));
        assertEquals(Long.valueOf(400000L), reopened.getMonthlyCategoryBudget("2027-01", "Food"));
        assertNull(reopened.getMonthlyCategoryBudget("2027-01", "Bills"));
        assertEquals(Long.valueOf(0L), reopened.getMonthlyCategoryBudget("2026-12", "Food"));
    }

    @Test
    public void rejectsInvalidCategoryBudgetWithoutChangingStoredValue() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);
        assertTrue(preferences.setMonthlyCategoryBudget("2026-12", "Food", 100000L));
        assertFalse(preferences.setMonthlyCategoryBudget("2026-12", "Income", 50000L));
        assertFalse(preferences.setMonthlyCategoryBudget("2026-13", "Food", 50000L));
        assertFalse(preferences.setMonthlyCategoryBudget("2026-12", "Food", -1L));
        assertEquals(Long.valueOf(100000L), preferences.getMonthlyCategoryBudget("2026-12", "Food"));
    }

    @Test
    public void warningThresholdsDefaultToEightyAndAreScopedByMonthAndCategory() {
        FakeSharedPreferences storage = new FakeSharedPreferences();
        FinancePreferences preferences = new FinancePreferences(storage);
        assertEquals(80, preferences.getBudgetWarningThreshold("2026-12", null));
        assertTrue(preferences.setBudgetWarningThreshold("2026-12", null, 90));
        assertTrue(preferences.setBudgetWarningThreshold("2026-12", "Food", 60));
        assertEquals(90, preferences.getBudgetWarningThreshold("2026-12", null));
        assertEquals(60, preferences.getBudgetWarningThreshold("2026-12", "Food"));
        assertEquals(80, preferences.getBudgetWarningThreshold("2027-01", null));
        assertFalse(preferences.setBudgetWarningThreshold("2026-12", null, 0));
        assertFalse(preferences.setBudgetWarningThreshold("2026-12", null, 101));
        assertFalse(preferences.setBudgetWarningThreshold("2026-12", "Unknown", 50));
        assertEquals(90, preferences.getBudgetWarningThreshold("2026-12", null));
    }

    private static final class FakeSharedPreferences implements SharedPreferences {
        final Map<String, Object> values = new HashMap<>();
        boolean commitResult = true;

        @Override
        public Map<String, ?> getAll() {
            return new HashMap<>(values);
        }

        @Override
        public String getString(String key, String defValue) {
            Object value = values.get(key);
            return value instanceof String ? (String) value : defValue;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object value = values.get(key);
            return value instanceof Set ? new HashSet<>((Set<String>) value) : defValues;
        }

        @Override
        public int getInt(String key, int defValue) {
            Object value = values.get(key);
            return value instanceof Integer ? (Integer) value : defValue;
        }

        @Override
        public long getLong(String key, long defValue) {
            Object value = values.get(key);
            return value instanceof Long ? (Long) value : defValue;
        }

        @Override
        public float getFloat(String key, float defValue) {
            Object value = values.get(key);
            return value instanceof Float ? (Float) value : defValue;
        }

        @Override
        public boolean getBoolean(String key, boolean defValue) {
            Object value = values.get(key);
            return value instanceof Boolean ? (Boolean) value : defValue;
        }

        @Override
        public boolean contains(String key) {
            return values.containsKey(key);
        }

        @Override
        public Editor edit() {
            return new FakeEditor();
        }

        @Override
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }

        @Override
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }

        private final class FakeEditor implements Editor {
            private final Map<String, Object> pending = new HashMap<>();
            private final Set<String> removals = new HashSet<>();
            private boolean clearRequested;

            @Override
            public Editor putString(String key, String value) {
                if (value == null) {
                    removals.add(key);
                    pending.remove(key);
                } else {
                    pending.put(key, value);
                    removals.remove(key);
                }
                return this;
            }

            @Override
            public Editor putStringSet(String key, Set<String> values) {
                if (values == null) {
                    removals.add(key);
                    pending.remove(key);
                } else {
                    pending.put(key, new HashSet<>(values));
                    removals.remove(key);
                }
                return this;
            }

            @Override
            public Editor putInt(String key, int value) {
                pending.put(key, value);
                removals.remove(key);
                return this;
            }

            @Override
            public Editor putLong(String key, long value) {
                pending.put(key, value);
                removals.remove(key);
                return this;
            }

            @Override
            public Editor putFloat(String key, float value) {
                pending.put(key, value);
                removals.remove(key);
                return this;
            }

            @Override
            public Editor putBoolean(String key, boolean value) {
                pending.put(key, value);
                removals.remove(key);
                return this;
            }

            @Override
            public Editor remove(String key) {
                removals.add(key);
                pending.remove(key);
                return this;
            }

            @Override
            public Editor clear() {
                clearRequested = true;
                pending.clear();
                removals.clear();
                return this;
            }

            @Override
            public boolean commit() {
                if (!commitResult) {
                    return false;
                }
                if (clearRequested) {
                    values.clear();
                    clearRequested = false;
                }
                for (String key : removals) {
                    values.remove(key);
                }
                values.putAll(pending);
                removals.clear();
                pending.clear();
                return true;
            }

            @Override
            public void apply() {
                commit();
            }
        }
    }
}
