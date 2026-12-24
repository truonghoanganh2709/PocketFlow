package com.example.pocketflow.model;

import java.util.ArrayList;

/**
 * Kết quả tổng hợp tài chính của một tháng (thu, chi, số dư, vay, nợ, chi lớn nhất, danh mục, gần đây).
 */
public class DashboardSummary {
    private final long totalIncome;
    private final long totalExpense;
    private final long balance;
    private final long totalDebt;
    private final long totalLoan;
    private final Transaction largestExpense;
    private final ArrayList<CategorySummary> categorySummaries;
    private final ArrayList<Transaction> recentTransactions;

    public DashboardSummary(
            long totalIncome,
            long totalExpense,
            long balance,
            Transaction largestExpense,
            ArrayList<CategorySummary> categorySummaries,
            ArrayList<Transaction> recentTransactions
    ) {
        this(totalIncome, totalExpense, balance, 0L, 0L, largestExpense, categorySummaries, recentTransactions);
    }

    public DashboardSummary(
            long totalIncome,
            long totalExpense,
            long balance,
            long totalDebt,
            long totalLoan,
            Transaction largestExpense,
            ArrayList<CategorySummary> categorySummaries,
            ArrayList<Transaction> recentTransactions
    ) {
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.balance = balance;
        this.totalDebt = totalDebt;
        this.totalLoan = totalLoan;
        this.largestExpense = largestExpense;
        this.categorySummaries = categorySummaries;
        this.recentTransactions = recentTransactions;
    }

    public long getTotalIncome() {
        return totalIncome;
    }

    public long getTotalExpense() {
        return totalExpense;
    }

    public long getBalance() {
        return balance;
    }

    public long getTotalDebt() {
        return totalDebt;
    }

    public long getTotalLoan() {
        return totalLoan;
    }

    public Transaction getLargestExpense() {
        return largestExpense;
    }

    public ArrayList<CategorySummary> getCategorySummaries() {
        return categorySummaries;
    }

    public ArrayList<Transaction> getRecentTransactions() {
        return recentTransactions;
    }
}
