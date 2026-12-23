package com.example.pocketflow.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class RecurringDatabaseMigrationTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    private String newDatabaseName(String prefix) {
        return prefix + System.nanoTime() + ".db";
    }

    @Test
    public void versionTwoUpgradePreservesTransactionsAndGoalsAndEnforcesRecurringConstraints() {
        Context context = context();
        String name = newDatabaseName("recurring_migration_");
        createVersionTwoFixture(context, name);
        TransactionDatabaseHelper upgraded = new TransactionDatabaseHelper(context, name);
        try {
            SQLiteDatabase database = upgraded.getWritableDatabase();
            assertEquals(3, database.getVersion());
            assertEquals(2, count(database, "transactions"));
            assertEquals(1, count(database, "savings_goals"));
            assertEquals(1, count(database, "goal_movements"));
            assertTableExists(database, "recurring_schedules", true);
            assertTableExists(database, "recurring_occurrences", true);

            try (Cursor transaction = database.query("transactions", null, "id=?",
                    new String[]{"33"}, null, null, null)) {
                assertTrue(transaction.moveToFirst());
                assertEquals("Salary", transaction.getString(transaction.getColumnIndexOrThrow("category")));
                assertEquals(250000L, transaction.getLong(transaction.getColumnIndexOrThrow("amount")));
                assertEquals("2026-12-23", transaction.getString(transaction.getColumnIndexOrThrow("date")));
            }
            try (Cursor goal = database.query("savings_goals", null, "id=?",
                    new String[]{"5"}, null, null, null)) {
                assertTrue(goal.moveToFirst());
                assertEquals("Emergency fund", goal.getString(goal.getColumnIndexOrThrow("name")));
                assertEquals(2000000L, goal.getLong(goal.getColumnIndexOrThrow("target_amount")));
                assertEquals("ACTIVE", goal.getString(goal.getColumnIndexOrThrow("status")));
            }

            long scheduleId = database.insertOrThrow("recurring_schedules", null, validSchedule());
            ContentValues invalidSchedule = validSchedule();
            invalidSchedule.put("frequency", "BIWEEKLY");
            assertConstraintViolation(() -> database.insertOrThrow("recurring_schedules", null, invalidSchedule));
            ContentValues reversedDates = validSchedule();
            reversedDates.put("end_date", "2026-11-01");
            assertConstraintViolation(() -> database.insertOrThrow("recurring_schedules", null, reversedDates));

            ContentValues occurrence = new ContentValues();
            occurrence.put("schedule_id", scheduleId);
            occurrence.put("occurrence_date", "2026-12-23");
            occurrence.put("state", "DUE");
            occurrence.putNull("resulting_transaction_id");
            database.insertOrThrow("recurring_occurrences", null, occurrence);
            assertConstraintViolation(() -> database.insertOrThrow("recurring_occurrences", null, occurrence));

            ContentValues invalidOccurrence = new ContentValues();
            invalidOccurrence.put("schedule_id", scheduleId);
            invalidOccurrence.put("occurrence_date", "2026-12-24");
            invalidOccurrence.put("state", "PENDING");
            assertConstraintViolation(() -> database.insertOrThrow("recurring_occurrences", null, invalidOccurrence));

            ContentValues orphanOccurrence = new ContentValues();
            orphanOccurrence.put("schedule_id", 99999);
            orphanOccurrence.put("occurrence_date", "2026-12-25");
            orphanOccurrence.put("state", "DUE");
            assertConstraintViolation(() -> database.insertOrThrow("recurring_occurrences", null, orphanOccurrence));
            try (Cursor foreignKeys = database.rawQuery("PRAGMA foreign_keys", null)) {
                assertTrue(foreignKeys.moveToFirst());
                assertEquals(1, foreignKeys.getInt(0));
            }
            try (Cursor violations = database.rawQuery("PRAGMA foreign_key_check", null)) {
                assertFalse(violations.moveToFirst());
            }
        } finally {
            upgraded.close();
            context.deleteDatabase(name);
        }
    }

    @Test
    public void failedRecurringUpgradeRollsBackAndKeepsVersionTwoDataUsable() {
        Context context = context();
        String name = newDatabaseName("recurring_rollback_");
        createVersionTwoFixture(context, name);
        TransactionDatabaseHelper failing = new TransactionDatabaseHelper(context, name, 3) {
            @Override
            public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
                super.onUpgrade(database, oldVersion, newVersion);
                throw new SQLiteException("Induced recurring migration failure");
            }
        };
        try {
            try {
                failing.getWritableDatabase();
                fail("Expected the migration failure to escape SQLiteOpenHelper");
            } catch (SQLiteException expected) {
                assertTrue(expected.getMessage().contains("Induced recurring migration failure"));
            }
        } finally {
            failing.close();
        }

        VersionTwoFixture reopened = new VersionTwoFixture(context, name);
        try {
            SQLiteDatabase database = reopened.getWritableDatabase();
            assertEquals(2, database.getVersion());
            assertEquals(2, count(database, "transactions"));
            assertEquals(1, count(database, "savings_goals"));
            assertEquals(1, count(database, "goal_movements"));
            assertTableExists(database, "recurring_schedules", false);
            assertTableExists(database, "recurring_occurrences", false);
            try (Cursor transaction = database.query("transactions", null, "id=?",
                    new String[]{"33"}, null, null, null)) {
                assertTrue(transaction.moveToFirst());
                assertEquals("Monthly pay", transaction.getString(transaction.getColumnIndexOrThrow("description")));
            }
            try (Cursor goal = database.query("savings_goals", null, "id=?",
                    new String[]{"5"}, null, null, null)) {
                assertTrue(goal.moveToFirst());
                assertEquals("Emergency fund", goal.getString(goal.getColumnIndexOrThrow("name")));
            }
        } finally {
            reopened.close();
            context.deleteDatabase(name);
        }
    }

    private ContentValues validSchedule() {
        ContentValues values = new ContentValues();
        values.put("description", "Rent");
        values.put("amount", 450000);
        values.put("type", "EXPENSE");
        values.put("category", "Bills");
        values.put("frequency", "MONTHLY");
        values.put("interval", 1);
        values.put("start_date", "2026-12-01");
        values.putNull("end_date");
        values.put("next_due_date", "2026-12-23");
        values.put("status", "ACTIVE");
        values.put("created_at", "2026-12-23T12:00:00");
        values.put("updated_at", "2026-12-23T12:00:00");
        return values;
    }

    private void createVersionTwoFixture(Context context, String name) {
        VersionTwoFixture fixture = new VersionTwoFixture(context, name);
        SQLiteDatabase database = fixture.getWritableDatabase();
        ContentValues pay = new ContentValues();
        pay.put("id", 33);
        pay.put("description", "Monthly pay");
        pay.put("amount", 250000);
        pay.put("type", "INCOME");
        pay.put("category", "Salary");
        pay.put("date", "2026-12-23");
        database.insertOrThrow("transactions", null, pay);
        ContentValues meal = new ContentValues();
        meal.put("id", 34);
        meal.put("description", "Lunch");
        meal.put("amount", 45000);
        meal.put("type", "EXPENSE");
        meal.put("category", "Food");
        meal.put("date", "2026-12-22");
        database.insertOrThrow("transactions", null, meal);

        ContentValues goal = new ContentValues();
        goal.put("id", 5);
        goal.put("name", "Emergency fund");
        goal.put("target_amount", 2000000);
        goal.putNull("target_date");
        goal.put("status", "ACTIVE");
        goal.put("created_at", "2026-12-20T09:00:00");
        goal.put("updated_at", "2026-12-20T09:00:00");
        database.insertOrThrow("savings_goals", null, goal);
        ContentValues movement = new ContentValues();
        movement.put("id", 17);
        movement.put("goal_id", 5);
        movement.put("amount", 100000);
        movement.put("direction", "CONTRIBUTION");
        movement.put("movement_date", "2026-12-22");
        database.insertOrThrow("goal_movements", null, movement);
        fixture.close();
    }

    private int count(SQLiteDatabase database, String table) {
        try (Cursor cursor = database.rawQuery("SELECT COUNT(*) FROM " + table, null)) {
            assertTrue(cursor.moveToFirst());
            return cursor.getInt(0);
        }
    }

    private void assertConstraintViolation(Runnable insert) {
        try {
            insert.run();
            fail("Expected a schema constraint to reject the row");
        } catch (SQLiteConstraintException expected) {
            // Expected database-level constraint enforcement.
        }
    }

    private void assertTableExists(SQLiteDatabase database, String table, boolean expected) {
        try (Cursor cursor = database.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name=?", new String[]{table})) {
            assertEquals(expected, cursor.moveToFirst());
        }
    }

    private static final class VersionTwoFixture extends SQLiteOpenHelper {
        VersionTwoFixture(Context context, String name) {
            super(context, name, null, 2);
        }

        @Override
        public void onCreate(SQLiteDatabase database) {
            database.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, description TEXT NOT NULL, amount INTEGER NOT NULL, type TEXT NOT NULL, category TEXT NOT NULL, date TEXT NOT NULL)");
            database.execSQL("CREATE TABLE savings_goals (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL CHECK(length(trim(name)) > 0), target_amount INTEGER NOT NULL CHECK(target_amount > 0), target_date TEXT, status TEXT NOT NULL CHECK(status IN ('ACTIVE','PAUSED','COMPLETED')), created_at TEXT NOT NULL, updated_at TEXT NOT NULL)");
            database.execSQL("CREATE TABLE goal_movements (id INTEGER PRIMARY KEY AUTOINCREMENT, goal_id INTEGER NOT NULL, amount INTEGER NOT NULL CHECK(amount > 0), direction TEXT NOT NULL CHECK(direction IN ('CONTRIBUTION','WITHDRAWAL')), movement_date TEXT NOT NULL, note TEXT, FOREIGN KEY(goal_id) REFERENCES savings_goals(id) ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX idx_goal_movements_goal_date ON goal_movements(goal_id, movement_date DESC, id DESC)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        }
    }
}
