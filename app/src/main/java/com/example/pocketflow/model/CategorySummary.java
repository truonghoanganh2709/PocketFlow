package com.example.pocketflow.model;

/**
 * Tổng chi tiêu của một danh mục trong tháng hiện tại.
 */
public class CategorySummary {
    private final String categoryCode;
    private final long totalAmount;
    private final int percentage;

    public CategorySummary(String categoryCode, long totalAmount, int percentage) {
        this.categoryCode = categoryCode;
        this.totalAmount = totalAmount;
        this.percentage = percentage;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public int getPercentage() {
        return percentage;
    }
}
