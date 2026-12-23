package com.example.pocketflow.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Owns only transaction database creation, versioning, upgrades, and connection lifetime. */
public class TransactionDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "pocketflow.db";
    private static final int DATABASE_VERSION = 3;
    private final int databaseVersion;

    public TransactionDatabaseHelper(Context context) {
        this(context, DATABASE_NAME);
    }

    /** Database-name seam used by isolated repository instrumentation tests. */
    public TransactionDatabaseHelper(Context context, String databaseName) {
        this(context, databaseName, DATABASE_VERSION);
    }

    /** Version seam for deterministic migration and rollback instrumentation tests. */
    public TransactionDatabaseHelper(Context context, String databaseName, int databaseVersion) {
        super(context, databaseName, null, databaseVersion);
        this.databaseVersion = databaseVersion;
    }

    @Override
    public void onConfigure(SQLiteDatabase database) {
        super.onConfigure(database);
        database.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, description TEXT NOT NULL, amount INTEGER NOT NULL, type TEXT NOT NULL, category TEXT NOT NULL, date TEXT NOT NULL)");
        if (databaseVersion >= 2) createSavingsGoalSchema(database);
        if (databaseVersion >= 3) createRecurringSchema(database);
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        if (oldVersion < 2 && newVersion >= 2) {
            createSavingsGoalSchema(database);
        }
        if (oldVersion < 3 && newVersion >= 3) {
            createRecurringSchema(database);
        }
    }

    private void createSavingsGoalSchema(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE savings_goals ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL CHECK(length(trim(name)) > 0), "
                + "target_amount INTEGER NOT NULL CHECK(target_amount > 0), "
                + "target_date TEXT, "
                + "status TEXT NOT NULL CHECK(status IN ('ACTIVE','PAUSED','COMPLETED')), "
                + "created_at TEXT NOT NULL, "
                + "updated_at TEXT NOT NULL"
                + ")");
        database.execSQL("CREATE TABLE goal_movements ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "goal_id INTEGER NOT NULL, "
                + "amount INTEGER NOT NULL CHECK(amount > 0), "
                + "direction TEXT NOT NULL CHECK(direction IN ('CONTRIBUTION','WITHDRAWAL')), "
                + "movement_date TEXT NOT NULL, "
                + "note TEXT, "
                + "FOREIGN KEY(goal_id) REFERENCES savings_goals(id) ON DELETE CASCADE"
                + ")");
        database.execSQL("CREATE INDEX idx_goal_movements_goal_date "
                + "ON goal_movements(goal_id, movement_date DESC, id DESC)");
    }

    private void createRecurringSchema(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE recurring_schedules ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "description TEXT NOT NULL CHECK(length(trim(description)) > 0), "
                + "amount INTEGER NOT NULL CHECK(amount > 0), "
                + "type TEXT NOT NULL CHECK(type IN ('INCOME','EXPENSE')), "
                + "category TEXT NOT NULL CHECK(length(trim(category)) > 0), "
                + "frequency TEXT NOT NULL CHECK(frequency IN ('DAILY','WEEKLY','MONTHLY','YEARLY')), "
                + "interval INTEGER NOT NULL CHECK(interval > 0), "
                + "start_date TEXT NOT NULL, "
                + "end_date TEXT CHECK(end_date IS NULL OR end_date >= start_date), "
                + "next_due_date TEXT NOT NULL CHECK(next_due_date >= start_date), "
                + "status TEXT NOT NULL CHECK(status IN ('ACTIVE','PAUSED','DELETED')), "
                + "created_at TEXT NOT NULL, "
                + "updated_at TEXT NOT NULL"
                + ")");
        database.execSQL("CREATE TABLE recurring_occurrences ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "schedule_id INTEGER NOT NULL, "
                + "occurrence_date TEXT NOT NULL, "
                + "state TEXT NOT NULL CHECK(state IN ('DUE','CONFIRMED','SKIPPED')), "
                + "resulting_transaction_id INTEGER, "
                + "UNIQUE(schedule_id, occurrence_date), "
                + "FOREIGN KEY(schedule_id) REFERENCES recurring_schedules(id) ON DELETE CASCADE, "
                + "FOREIGN KEY(resulting_transaction_id) REFERENCES transactions(id) ON DELETE SET NULL"
                + ")");
        database.execSQL("CREATE INDEX idx_recurring_schedules_status_due "
                + "ON recurring_schedules(status, next_due_date)");
        database.execSQL("CREATE INDEX idx_recurring_occurrences_schedule_date "
                + "ON recurring_occurrences(schedule_id, occurrence_date DESC)");
    }
}
