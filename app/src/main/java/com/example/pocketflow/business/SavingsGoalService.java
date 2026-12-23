package com.example.pocketflow.business;

import com.example.pocketflow.model.GoalMovement;
import com.example.pocketflow.model.SavingsGoal;
import com.example.pocketflow.repository.SavingsGoalRepository;
import java.time.LocalDate;

/** Applies goal validation and lifecycle rules over the SQLite repository. */
public final class SavingsGoalService {
    public static final class Progress {
        private final long saved, target;
        private final double percent;
        private Progress(long saved, long target) { this.saved = saved; this.target = target; this.percent = saved * 100.0 / target; }
        public long getSaved() { return saved; }
        public long getTarget() { return target; }
        public double getPercent() { return percent; }
        public boolean isReached() { return saved >= target; }
    }
    private final SavingsGoalRepository repository;
    public SavingsGoalService(SavingsGoalRepository repository) {
        if (repository == null) throw new IllegalArgumentException("Repository is required");
        this.repository = repository;
    }
    public long create(String name, long targetAmount, String targetDate) {
        if (!SavingsGoalValidator.VALID.equals(SavingsGoalValidator.validate(name, targetAmount, targetDate))) return -1;
        String now = String.valueOf(System.currentTimeMillis());
        return repository.create(new SavingsGoal(0, name.trim(), targetAmount, normalizeDate(targetDate),
                SavingsGoal.ACTIVE, now, now));
    }
    public boolean edit(long id, String name, long targetAmount, String targetDate) {
        if (!SavingsGoalValidator.VALID.equals(SavingsGoalValidator.validate(name, targetAmount, targetDate))) return false;
        SavingsGoal existing = repository.get(id);
        if (existing == null || SavingsGoal.COMPLETED.equals(existing.getStatus())) return false;
        return repository.update(new SavingsGoal(id, name.trim(), targetAmount, normalizeDate(targetDate),
                existing.getStatus(), existing.getCreatedAt(), String.valueOf(System.currentTimeMillis())));
    }
    public boolean contribute(long id, long amount, String note) {
        return repository.addMovement(id, amount, GoalMovement.CONTRIBUTION, LocalDate.now().toString(), note) > 0;
    }
    public boolean withdraw(long id, long amount, String note) {
        return repository.addMovement(id, amount, GoalMovement.WITHDRAWAL, LocalDate.now().toString(), note) > 0;
    }
    public boolean pause(long id) { return repository.transition(id, SavingsGoal.PAUSED); }
    public boolean resume(long id) { return repository.transition(id, SavingsGoal.ACTIVE); }
    public boolean complete(long id) { return repository.transition(id, SavingsGoal.COMPLETED); }
    public Progress progress(long id) {
        SavingsGoal goal = repository.get(id);
        if (goal == null) return null;
        return new Progress(repository.getBalance(id), goal.getTargetAmount());
    }
    private String normalizeDate(String date) { return date == null || date.trim().isEmpty() ? null : date.trim(); }
}
