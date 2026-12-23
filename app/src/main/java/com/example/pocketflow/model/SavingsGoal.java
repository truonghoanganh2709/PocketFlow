package com.example.pocketflow.model;

public final class SavingsGoal {
    public static final String ACTIVE = "ACTIVE";
    public static final String PAUSED = "PAUSED";
    public static final String COMPLETED = "COMPLETED";
    private final long id;
    private final String name;
    private final long targetAmount;
    private final String targetDate;
    private final String status;
    private final String createdAt;
    private final String updatedAt;
    public SavingsGoal(long id, String name, long targetAmount, String targetDate, String status,
            String createdAt, String updatedAt) {
        this.id = id; this.name = name; this.targetAmount = targetAmount; this.targetDate = targetDate;
        this.status = status; this.createdAt = createdAt; this.updatedAt = updatedAt;
    }
    public long getId() { return id; }
    public String getName() { return name; }
    public long getTargetAmount() { return targetAmount; }
    public String getTargetDate() { return targetDate; }
    public String getStatus() { return status; }
    public String getCreatedAt() { return createdAt; }
    public String getUpdatedAt() { return updatedAt; }
}
