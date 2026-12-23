package com.example.pocketflow.business;

import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import java.time.YearMonth;
import java.util.List;

/** Calculates current-month budget status from local preferences and transaction data. */
public final class BudgetService {
    public enum Alert { NONE, WARNING, EXCEEDED }

    public static final class Status {
        private final boolean configured;
        private final long limit;
        private final long spent;
        private final Long remaining;
        private final int threshold;
        private final Alert alert;

        private Status(boolean configured, long limit, long spent, Long remaining,
                int threshold, Alert alert) {
            this.configured = configured;
            this.limit = limit;
            this.spent = spent;
            this.remaining = remaining;
            this.threshold = threshold;
            this.alert = alert;
        }
        public boolean isConfigured() { return configured; }
        public long getLimit() { return limit; }
        public long getSpent() { return spent; }
        public Long getRemaining() { return remaining; }
        public int getThreshold() { return threshold; }
        public Alert getAlert() { return alert; }
    }

    private final FinancePreferences preferences;
    public BudgetService(FinancePreferences preferences) {
        if (preferences == null) throw new IllegalArgumentException("Preferences are required");
        this.preferences = preferences;
    }

    public Status total(YearMonth month, List<Transaction> transactions) {
        if (month == null) throw new IllegalArgumentException("Month is required");
        Long limit = preferences.getMonthlyBudget(month);
        return calculate(month, null, limit, transactions);
    }

    public Status category(YearMonth month, String category, List<Transaction> transactions) {
        if (month == null || category == null ||
                FinancePreferences.categoryBudgetPreferenceKey(month.toString(), category) == null) {
            throw new IllegalArgumentException("Valid month and expense category are required");
        }
        return calculate(month, category, preferences.getMonthlyCategoryBudget(month, category), transactions);
    }

    private Status calculate(YearMonth month, String category, Long limit, List<Transaction> transactions) {
        if (transactions == null) throw new IllegalArgumentException("Transactions are required");
        long spent = 0;
        for (Transaction transaction : transactions) {
            if (transaction == null || !"EXPENSE".equals(transaction.getType())
                    || (category != null && !category.equals(transaction.getCategory()))) continue;
            try {
                if (YearMonth.from(java.time.LocalDate.parse(transaction.getDate())).equals(month)) {
                    spent = Math.addExact(spent, transaction.getAmount());
                }
            } catch (java.time.DateTimeException | ArithmeticException ignored) {
                // Malformed legacy rows do not contribute to a monthly total.
            }
        }
        int threshold = preferences.getBudgetWarningThreshold(month.toString(), category);
        if (limit == null) return new Status(false, 0, spent, null, threshold, Alert.NONE);
        Alert alert = limit == 0 ? (spent > 0 ? Alert.EXCEEDED : Alert.NONE)
                : spent >= limit ? Alert.EXCEEDED
                : ((double) spent / limit * 100 >= threshold ? Alert.WARNING : Alert.NONE);
        return new Status(true, limit, spent, limit - spent, threshold, alert);
    }
}
