package com.example.pocketflow.model;

/**
 * Một điểm dữ liệu trên biểu đồ đường theo ngày trong tháng.
 */
public class DailyPoint {
    private final int dayOfMonth;
    private final String isoDate;
    private final long totalAmount;

    public DailyPoint(int dayOfMonth, String isoDate, long totalAmount) {
        this.dayOfMonth = dayOfMonth;
        this.isoDate = isoDate;
        this.totalAmount = totalAmount;
    }

    public int getDayOfMonth() {
        return dayOfMonth;
    }

    public String getIsoDate() {
        return isoDate;
    }

    public long getTotalAmount() {
        return totalAmount;
    }
}
