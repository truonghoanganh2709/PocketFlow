package com.example.pocketflow.model;

/**
 * Trạng thái ngân sách của một danh mục chi tiêu trong một tháng cụ thể.
 */
public class CategoryBudgetStatus {
    private final String categoryCode;
    private final Long budgetAmount; // null = chưa thiết lập
    private final long spentAmount;
    private final Long remainingAmount; // null nếu chưa thiết lập; âm khi vượt ngân sách
    private final int usagePercent;

    public CategoryBudgetStatus(String categoryCode, Long budgetAmount, long spentAmount) {
        this.categoryCode = categoryCode;
        this.budgetAmount = budgetAmount;
        this.spentAmount = spentAmount;
        if (budgetAmount == null) {
            this.remainingAmount = null;
            this.usagePercent = 0;
        } else {
            this.remainingAmount = budgetAmount - spentAmount;
            if (budgetAmount == 0L) {
                this.usagePercent = spentAmount > 0L ? 100 : 0;
            } else {
                // Chặn trên để không tràn kiểu int khi ngân sách rất nhỏ
                this.usagePercent = (int) Math.min(
                        Integer.MAX_VALUE,
                        Math.round((spentAmount * 100.0) / budgetAmount)
                );
            }
        }
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public Long getBudgetAmount() {
        return budgetAmount;
    }

    public long getSpentAmount() {
        return spentAmount;
    }

    public Long getRemainingAmount() {
        return remainingAmount;
    }

    public int getUsagePercent() {
        return usagePercent;
    }

    public boolean isBudgetSet() {
        return budgetAmount != null;
    }

    public boolean isOverBudget() {
        return remainingAmount != null && remainingAmount < 0L;
    }
}
