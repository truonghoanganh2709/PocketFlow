package com.example.pocketflow.model;

public final class RecurringSchedule {
    public static final String ACTIVE = "ACTIVE", PAUSED = "PAUSED", DELETED = "DELETED";
    private final long id, amount;
    private final String description, type, category, frequency, startDate, endDate, nextDueDate, status, createdAt, updatedAt;
    private final int interval;
    public RecurringSchedule(long id, String description, long amount, String type, String category,
            String frequency, int interval, String startDate, String endDate, String nextDueDate,
            String status, String createdAt, String updatedAt) {
        this.id=id; this.description=description; this.amount=amount; this.type=type; this.category=category;
        this.frequency=frequency; this.interval=interval; this.startDate=startDate; this.endDate=endDate;
        this.nextDueDate=nextDueDate; this.status=status; this.createdAt=createdAt; this.updatedAt=updatedAt;
    }
    public long getId(){return id;} public String getDescription(){return description;} public long getAmount(){return amount;}
    public String getType(){return type;} public String getCategory(){return category;} public String getFrequency(){return frequency;}
    public int getInterval(){return interval;} public String getStartDate(){return startDate;} public String getEndDate(){return endDate;}
    public String getNextDueDate(){return nextDueDate;} public String getStatus(){return status;} public String getCreatedAt(){return createdAt;} public String getUpdatedAt(){return updatedAt;}
}
