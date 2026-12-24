package com.example.pocketflow.model;

/**
 * Hằng số loại giao dịch và bộ lọc lịch sử.
 */
public final class TransactionType {
    public static final String INCOME = "INCOME";
    public static final String EXPENSE = "EXPENSE";
    public static final String DEBT = "DEBT"; // Đi vay / Thu nợ (+vào ví)
    public static final String LOAN = "LOAN"; // Cho vay / Trả nợ (-khỏi ví)
    public static final String FILTER_ALL = "ALL";

    private TransactionType() {
    }

    public static boolean isValidType(String type) {
        return INCOME.equals(type)
                || EXPENSE.equals(type)
                || DEBT.equals(type)
                || LOAN.equals(type);
    }

    public static boolean isValidFilter(String filter) {
        return FILTER_ALL.equals(filter) || isValidType(filter);
    }

    /**
     * Trả về true nếu giao dịch làm tăng số dư ví (Thu nhập hoặc Đi vay/Thu nợ).
     */
    public static boolean isCashInflow(String type) {
        return INCOME.equals(type) || DEBT.equals(type);
    }
}
