package com.example.pocketflow.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.GoalMovement;
import com.example.pocketflow.model.SavingsGoal;
import java.util.ArrayList;

/** Owns persistence and atomic balance-checked movement insertion for savings goals. */
public final class SavingsGoalRepository implements AutoCloseable {
    private final TransactionDatabaseHelper helper;
    public SavingsGoalRepository(Context context) { helper = new TransactionDatabaseHelper(context.getApplicationContext()); }
    public long create(SavingsGoal goal) {
        if (goal == null) throw new IllegalArgumentException("Goal is required");
        long now = System.currentTimeMillis();
        ContentValues values = goalValues(goal);
        if (goal.getCreatedAt() == null) values.put("created_at", String.valueOf(now));
        if (goal.getUpdatedAt() == null) values.put("updated_at", String.valueOf(now));
        values.remove("id");
        return db().insertOrThrow("savings_goals", null, values);
    }
    public boolean update(SavingsGoal goal) {
        if (goal == null || goal.getId() <= 0) return false;
        ContentValues values = goalValues(goal);
        values.put("updated_at", String.valueOf(System.currentTimeMillis()));
        values.remove("created_at"); values.remove("id");
        return db().update("savings_goals", values, "id=?", new String[]{String.valueOf(goal.getId())}) == 1;
    }
    public SavingsGoal get(long id) {
        try (Cursor c = db().query("savings_goals", null, "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? readGoal(c) : null;
        }
    }
    public ArrayList<SavingsGoal> getAll() {
        ArrayList<SavingsGoal> rows = new ArrayList<>();
        try (Cursor c = db().query("savings_goals", null, null, null, null, null, "updated_at DESC, id DESC")) {
            while (c.moveToNext()) rows.add(readGoal(c));
        }
        return rows;
    }
    public boolean delete(long id) { return db().delete("savings_goals", "id=?", new String[]{String.valueOf(id)}) == 1; }

    public boolean transition(long id, String nextStatus) {
        SavingsGoal goal = get(id);
        if (goal == null || nextStatus == null || SavingsGoal.COMPLETED.equals(goal.getStatus())) return false;
        boolean allowed = SavingsGoal.ACTIVE.equals(goal.getStatus())
                ? SavingsGoal.PAUSED.equals(nextStatus) || SavingsGoal.COMPLETED.equals(nextStatus)
                : SavingsGoal.PAUSED.equals(goal.getStatus()) && SavingsGoal.ACTIVE.equals(nextStatus);
        if (!allowed) return false;
        ContentValues values = new ContentValues(); values.put("status", nextStatus);
        values.put("updated_at", String.valueOf(System.currentTimeMillis()));
        return db().update("savings_goals", values, "id=?", new String[]{String.valueOf(id)}) == 1;
    }

    public long addMovement(long goalId, long amount, String direction, String date, String note) {
        if (goalId <= 0 || amount <= 0 || date == null || date.trim().isEmpty()
                || !(GoalMovement.CONTRIBUTION.equals(direction) || GoalMovement.WITHDRAWAL.equals(direction))) return -1;
        SQLiteDatabase database = db();
        database.beginTransaction();
        try {
            SavingsGoal goal = get(goalId);
            if (goal == null || !SavingsGoal.ACTIVE.equals(goal.getStatus())) return -1;
            if (GoalMovement.WITHDRAWAL.equals(direction) && amount > getBalance(goalId)) return -1;
            ContentValues values = new ContentValues();
            values.put("goal_id", goalId); values.put("amount", amount); values.put("direction", direction);
            values.put("movement_date", date); values.put("note", note);
            long id = database.insertOrThrow("goal_movements", null, values);
            database.setTransactionSuccessful();
            return id;
        } finally { database.endTransaction(); }
    }
    public long getBalance(long goalId) {
        long balance = 0;
        try (Cursor c = db().rawQuery("SELECT direction, amount FROM goal_movements WHERE goal_id=?",
                new String[]{String.valueOf(goalId)})) {
            while (c.moveToNext()) balance += GoalMovement.CONTRIBUTION.equals(c.getString(0)) ? c.getLong(1) : -c.getLong(1);
        }
        return balance;
    }
    public ArrayList<GoalMovement> getMovements(long goalId) {
        ArrayList<GoalMovement> rows = new ArrayList<>();
        try (Cursor c = db().query("goal_movements", null, "goal_id=?", new String[]{String.valueOf(goalId)},
                null, null, "movement_date DESC, id DESC")) {
            while (c.moveToNext()) rows.add(new GoalMovement(c.getLong(0), c.getLong(1), c.getLong(2),
                    c.getString(3), c.getString(4), c.getString(5)));
        }
        return rows;
    }
    private ContentValues goalValues(SavingsGoal goal) {
        ContentValues values = new ContentValues(); values.put("id", goal.getId()); values.put("name", goal.getName());
        values.put("target_amount", goal.getTargetAmount()); values.put("target_date", goal.getTargetDate());
        values.put("status", goal.getStatus()); values.put("created_at", goal.getCreatedAt()); values.put("updated_at", goal.getUpdatedAt());
        return values;
    }
    private SavingsGoal readGoal(Cursor c) { return new SavingsGoal(c.getLong(0), c.getString(1), c.getLong(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6)); }
    private SQLiteDatabase db() { return helper.getWritableDatabase(); }
    @Override public void close() { helper.close(); }
}
