package com.example.pocketflow.preferences;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import com.example.pocketflow.model.TransactionType;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class FinancePreferencesTest {

    private InMemorySharedPreferences fakePrefs;
    private FinancePreferences financePreferences;

    @Before
    public void setUp() {
        fakePrefs = new InMemorySharedPreferences();
        financePreferences = new FinancePreferences(fakePrefs);
    }

    @Test
    public void historyFilter_defaultsToAllAndPersistsValidValues() {
        assertEquals(TransactionType.FILTER_ALL, financePreferences.getHistoryFilter());

        assertTrue(financePreferences.setHistoryFilter(TransactionType.EXPENSE));
        assertEquals(TransactionType.EXPENSE, financePreferences.getHistoryFilter());

        assertTrue(financePreferences.setHistoryFilter(TransactionType.INCOME));
        assertEquals(TransactionType.INCOME, financePreferences.getHistoryFilter());

        assertTrue(financePreferences.setHistoryFilter(TransactionType.DEBT));
        assertEquals(TransactionType.DEBT, financePreferences.getHistoryFilter());

        assertTrue(financePreferences.setHistoryFilter(TransactionType.LOAN));
        assertEquals(TransactionType.LOAN, financePreferences.getHistoryFilter());

        assertFalse(financePreferences.setHistoryFilter("UNKNOWN"));
        assertEquals(TransactionType.LOAN, financePreferences.getHistoryFilter());

        fakePrefs.edit().putString(FinancePreferences.KEY_HISTORY_FILTER, "CORRUPT").commit();
        assertEquals(TransactionType.FILTER_ALL, financePreferences.getHistoryFilter());
    }

    @Test
    public void monthlyBudget_distinguishesUnsetFromZeroAndIsolatesMonths() {
        assertFalse(financePreferences.hasMonthlyBudget("2026-12"));
        assertNull(financePreferences.getMonthlyBudget("2026-12"));

        assertTrue(financePreferences.setMonthlyBudget("2026-12", 0L));
        assertTrue(financePreferences.hasMonthlyBudget("2026-12"));
        Long decBudget = financePreferences.getMonthlyBudget("2026-12");
        assertNotNull(decBudget);
        assertEquals(0L, decBudget.longValue());

        assertTrue(financePreferences.setMonthlyBudget("2026-11", 2_500_000L));
        assertEquals(2_500_000L, financePreferences.getMonthlyBudget("2026-11").longValue());
        assertEquals(0L, financePreferences.getMonthlyBudget("2026-12").longValue());
        assertNull(financePreferences.getMonthlyBudget("2027-01"));

        assertFalse(financePreferences.setMonthlyBudget("2026-12", -100L));
        assertFalse(financePreferences.setMonthlyBudget("2026-13", 100_000L));
        assertEquals(0L, financePreferences.getMonthlyBudget("2026-12").longValue());

        assertTrue(financePreferences.clearMonthlyBudget("2026-12"));
        assertNull(financePreferences.getMonthlyBudget("2026-12"));
        assertEquals(2_500_000L, financePreferences.getMonthlyBudget("2026-11").longValue());
    }

    @Test
    public void categoryBudget_isolatesCategoriesAndMonthsAndRejectsInvalid() {
        assertFalse(financePreferences.hasCategoryBudget("2026-12", "FOOD"));
        assertNull(financePreferences.getCategoryBudget("2026-12", "FOOD"));

        assertTrue(financePreferences.setCategoryBudget("2026-12", "FOOD", 0L));
        assertTrue(financePreferences.hasCategoryBudget("2026-12", "FOOD"));
        assertEquals(0L, financePreferences.getCategoryBudget("2026-12", "FOOD").longValue());

        assertTrue(financePreferences.setCategoryBudget("2026-12", "TRANSPORT", 300_000L));
        assertTrue(financePreferences.setCategoryBudget("2026-11", "FOOD", 500_000L));

        assertEquals(0L, financePreferences.getCategoryBudget("2026-12", "FOOD").longValue());
        assertEquals(300_000L, financePreferences.getCategoryBudget("2026-12", "TRANSPORT").longValue());
        assertEquals(500_000L, financePreferences.getCategoryBudget("2026-11", "FOOD").longValue());

        // Reject negative and income categories
        assertFalse(financePreferences.setCategoryBudget("2026-12", "FOOD", -100L));
        assertFalse(financePreferences.setCategoryBudget("2026-12", "SALARY", 1_000_000L));
        assertFalse(financePreferences.setCategoryBudget("2026-13", "FOOD", 100_000L));

        assertEquals(2, financePreferences.getCategoryBudgetsForMonth("2026-12").size());
        assertEquals(1, financePreferences.getCategoryBudgetsForMonth("2026-11").size());

        assertTrue(financePreferences.clearCategoryBudget("2026-12", "FOOD"));
        assertNull(financePreferences.getCategoryBudget("2026-12", "FOOD"));
        assertEquals(500_000L, financePreferences.getCategoryBudget("2026-11", "FOOD").longValue());
    }

    private static final class InMemorySharedPreferences implements SharedPreferences {
        private final Map<String, Object> data = new HashMap<>();

        @Override
        public Map<String, ?> getAll() {
            return new HashMap<>(data);
        }

        @Override
        public String getString(String key, String defValue) {
            Object val = data.get(key);
            return val instanceof String ? (String) val : defValue;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object val = data.get(key);
            return val instanceof Set ? new HashSet<>((Set<String>) val) : defValues;
        }

        @Override
        public int getInt(String key, int defValue) {
            Object val = data.get(key);
            return val instanceof Integer ? (Integer) val : defValue;
        }

        @Override
        public long getLong(String key, long defValue) {
            Object val = data.get(key);
            return val instanceof Long ? (Long) val : defValue;
        }

        @Override
        public float getFloat(String key, float defValue) {
            Object val = data.get(key);
            return val instanceof Float ? (Float) val : defValue;
        }

        @Override
        public boolean getBoolean(String key, boolean defValue) {
            Object val = data.get(key);
            return val instanceof Boolean ? (Boolean) val : defValue;
        }

        @Override
        public boolean contains(String key) {
            return data.containsKey(key);
        }

        @Override
        public Editor edit() {
            return new InMemoryEditor(data);
        }

        @Override
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }

        @Override
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }
    }

    private static final class InMemoryEditor implements SharedPreferences.Editor {
        private final Map<String, Object> target;
        private final Map<String, Object> pending = new HashMap<>();
        private final Set<String> removals = new HashSet<>();
        private boolean clearAll = false;

        InMemoryEditor(Map<String, Object> target) {
            this.target = target;
        }

        @Override
        public SharedPreferences.Editor putString(String key, String value) {
            pending.put(key, value);
            removals.remove(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor putStringSet(String key, Set<String> values) {
            pending.put(key, values == null ? null : new HashSet<>(values));
            removals.remove(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor putInt(String key, int value) {
            pending.put(key, value);
            removals.remove(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor putLong(String key, long value) {
            pending.put(key, value);
            removals.remove(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor putFloat(String key, float value) {
            pending.put(key, value);
            removals.remove(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor putBoolean(String key, boolean value) {
            pending.put(key, value);
            removals.remove(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor remove(String key) {
            removals.add(key);
            pending.remove(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor clear() {
            clearAll = true;
            pending.clear();
            return this;
        }

        @Override
        public boolean commit() {
            apply();
            return true;
        }

        @Override
        public void apply() {
            if (clearAll) {
                target.clear();
                clearAll = false;
            }
            for (String key : removals) {
                target.remove(key);
            }
            target.putAll(pending);
            pending.clear();
            removals.clear();
        }
    }
}
