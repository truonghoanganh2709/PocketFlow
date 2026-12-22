package com.example.pocketflow.business;

import com.example.pocketflow.model.Transaction;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/** Calculates current-month finance values from transaction records. */
public final class FinanceCalculator {
    private FinanceCalculator() {
    }

    public static MonthlySummary summarize(ArrayList<Transaction> transactions, YearMonth month) {
        long incomeTotal = 0;
        long expenseTotal = 0;
        Transaction largestExpense = null;
        Map<String, Long> expenseTotalsByCategory = new HashMap<>();

        for (Transaction transaction : transactions) {
            LocalDate transactionDate = LocalDate.parse(transaction.getDate());
            if (!YearMonth.from(transactionDate).equals(month)) {
                continue;
            }

            if ("INCOME".equals(transaction.getType())) {
                incomeTotal += transaction.getAmount();
            } else if ("EXPENSE".equals(transaction.getType())) {
                expenseTotal += transaction.getAmount();
                expenseTotalsByCategory.merge(transaction.getCategory(), transaction.getAmount(), Long::sum);
                if (largestExpense == null || transaction.getAmount() > largestExpense.getAmount()) {
                    largestExpense = transaction;
                }
            }
        }

        return new MonthlySummary(incomeTotal, expenseTotal, largestExpense, expenseTotalsByCategory);
    }

    public static ArrayList<Transaction> newestFirst(ArrayList<Transaction> transactions) {
        ArrayList<Transaction> ordered = new ArrayList<>(transactions);
        ordered.sort(Comparator.comparing(Transaction::getDate).reversed());
        return ordered;
    }

    public static ArrayList<Transaction> filterByType(ArrayList<Transaction> transactions, String filter) {
        if (!"INCOME".equals(filter) && !"EXPENSE".equals(filter)) {
            return new ArrayList<>(transactions);
        }
        ArrayList<Transaction> filtered = new ArrayList<>();
        for (Transaction transaction : transactions) {
            if (filter.equals(transaction.getType())) {
                filtered.add(transaction);
            }
        }
        return filtered;
    }

    public static Long calculateRemainingBudget(Long monthlyBudget, long currentMonthExpense) {
        return monthlyBudget == null ? null : Long.valueOf(monthlyBudget - currentMonthExpense);
    }

    /** Immutable values calculated for one calendar month. */
    public static final class MonthlySummary {
        private final long incomeTotal;
        private final long expenseTotal;
        private final Transaction largestExpense;
        private final Map<String, Long> expenseTotalsByCategory;

        private MonthlySummary(long incomeTotal, long expenseTotal, Transaction largestExpense,
                               Map<String, Long> expenseTotalsByCategory) {
            this.incomeTotal = incomeTotal;
            this.expenseTotal = expenseTotal;
            this.largestExpense = largestExpense;
            this.expenseTotalsByCategory = Collections.unmodifiableMap(new HashMap<>(expenseTotalsByCategory));
        }

        public long getIncomeTotal() {
            return incomeTotal;
        }

        public long getExpenseTotal() {
            return expenseTotal;
        }

        public long getBalance() {
            return incomeTotal - expenseTotal;
        }

        public Transaction getLargestExpense() {
            return largestExpense;
        }

        public Map<String, Long> getExpenseTotalsByCategory() {
            return expenseTotalsByCategory;
        }
    }
}
