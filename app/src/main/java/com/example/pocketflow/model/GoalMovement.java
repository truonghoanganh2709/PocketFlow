package com.example.pocketflow.model;

public final class GoalMovement {
    public static final String CONTRIBUTION = "CONTRIBUTION";
    public static final String WITHDRAWAL = "WITHDRAWAL";
    private final long id, goalId, amount;
    private final String direction, movementDate, note;
    public GoalMovement(long id, long goalId, long amount, String direction, String movementDate, String note) {
        this.id = id; this.goalId = goalId; this.amount = amount; this.direction = direction;
        this.movementDate = movementDate; this.note = note;
    }
    public long getId() { return id; }
    public long getGoalId() { return goalId; }
    public long getAmount() { return amount; }
    public String getDirection() { return direction; }
    public String getMovementDate() { return movementDate; }
    public String getNote() { return note; }
}
