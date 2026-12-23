package com.example.pocketflow.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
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
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.repository.TransactionRepository;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class TransactionDatabaseMigrationTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    private String newDatabaseName(String prefix) {
        return prefix + System.nanoTime() + ".db";
    }

    @Test
    public void versionOneUpgradePreservesAllTransactionFieldsAndAddsGoalConstraints() {
        Context context = context();
        String name = newDatabaseName("goals_migration_");
        createVersionOneFixture(context, name);

        TransactionDatabaseHelper upgraded = new TransactionDatabaseHelper(context, name, 2);
        try {
            SQLiteDatabase database = upgraded.getWritableDatabase();
            assertEquals(2, database.getVersion());
            assertTableExists(database, "savings_goals", true);
            assertTableExists(database, "goal_movements", true);

            TransactionRepository transactions = new TransactionRepository(context, name);
            try {
                assertEquals(2, transactions.getAll().size());
                Transaction first = transactions.getById(7);
                assertNotNull(first);
                assertEquals("Pay", first.getDescription());
                assertEquals(125000L, first.getAmount());
                assertEquals("INCOME", first.getType());
                assertEquals("Salary", first.getCategory());
                assertEquals("2026-11-30", first.getDate());
                Transaction second = transactions.getById(12);
                assertNotNull(second);
                assertEquals("Rent", second.getDescription());
                assertEquals(450000L, second.getAmount());
                assertEquals("EXPENSE", second.getType());
                assertEquals("Bills", second.getCategory());
                assertEquals("2026-12-01", second.getDate());

                assertTrue(transactions.update(new Transaction(7, "Pay adjusted", 130000L,
                        "INCOME", "Salary", "2026-11-30")));
                long created = transactions.insert(new Transaction(-1, "Food", 25000L,
                        "EXPENSE", "Food", "2026-12-02"));
                assertTrue(created > 12);
                assertTrue(transactions.delete(created));
                assertEquals(2, transactions.getAll().size());
            } finally {
                transactions.close();
            }

            assertGoalConstraints(database);
        } finally {
            upgraded.close();
            context.deleteDatabase(name);
        }
    }

    @Test
    public void failedGoalUpgradeRollsBackNewTablesAndLeavesVersionOneUsable() {
        Context context = context();
        String name = newDatabaseName("goals_rollback_");
        createVersionOneFixture(context, name);

        TransactionDatabaseHelper failing = new TransactionDatabaseHelper(context, name, 2) {
            @Override
            public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
                super.onUpgrade(database, oldVersion, newVersion);
                throw new SQLiteException("Induced goal migration failure");
            }
        };
        try {
            try {
                failing.getWritableDatabase();
                fail("Expected the migration failure to escape SQLiteOpenHelper");
            } catch (SQLiteException expected) {
                assertTrue(expected.getMessage().contains("Induced goal migration failure"));
            }
        } finally {
            failing.close();
        }

        VersionOneFixture reopened = new VersionOneFixture(context, name);
        try {
            SQLiteDatabase database = reopened.getWritableDatabase();
            assertEquals(1, database.getVersion());
            assertTableExists(database, "savings_goals", false);
            assertTableExists(database, "goal_movements", false);
            try (Cursor cursor = database.query("transactions", null, null, null,
                    null, null, "id ASC")) {
                assertEquals(2, cursor.getCount());
                assertTrue(cursor.moveToFirst());
                assertEquals(7L, cursor.getLong(cursor.getColumnIndexOrThrow("id")));
                assertEquals("Pay", cursor.getString(cursor.getColumnIndexOrThrow("description")));
                assertTrue(cursor.moveToNext());
                assertEquals(12L, cursor.getLong(cursor.getColumnIndexOrThrow("id")));
                assertEquals("Rent", cursor.getString(cursor.getColumnIndexOrThrow("description")));
            }
        } finally {
            reopened.close();
            context.deleteDatabase(name);
        }
    }

    private void createVersionOneFixture(Context context, String name) {
        VersionOneFixture fixture = new VersionOneFixture(context, name);
        SQLiteDatabase database = fixture.getWritableDatabase();
        ContentValues pay = new ContentValues();
        pay.put("id", 7);
        pay.put("description", "Pay");
        pay.put("amount", 125000);
        pay.put("type", "INCOME");
        pay.put("category", "Salary");
        pay.put("date", "2026-11-30");
        database.insertOrThrow("transactions", null, pay);
        ContentValues rent = new ContentValues();
        rent.put("id", 12);
        rent.put("description", "Rent");
        rent.put("amount", 450000);
        rent.put("type", "EXPENSE");
        rent.put("category", "Bills");
        rent.put("date", "2026-12-01");
        database.insertOrThrow("transactions", null, rent);
        fixture.close();
    }

    private void assertGoalConstraints(SQLiteDatabase database) {
        ContentValues invalidGoal = new ContentValues();
        invalidGoal.put("name", "Trip");
        invalidGoal.put("target_amount", 0);
        invalidGoal.put("status", "ACTIVE");
        invalidGoal.put("created_at", "2026-12-23T12:00:00");
        invalidGoal.put("updated_at", "2026-12-23T12:00:00");
        assertConstraintViolation(() -> database.insertOrThrow("savings_goals", null, invalidGoal));

        ContentValues validGoal = new ContentValues();
        validGoal.put("name", "Trip");
        validGoal.put("target_amount", 1000000);
        validGoal.putNull("target_date");
        validGoal.put("status", "ACTIVE");
        validGoal.put("created_at", "2026-12-23T12:00:00");
        validGoal.put("updated_at", "2026-12-23T12:00:00");
        long goalId = database.insertOrThrow("savings_goals", null, validGoal);

        ContentValues invalidMovement = new ContentValues();
        invalidMovement.put("goal_id", goalId);
        invalidMovement.put("amount", 10);
        invalidMovement.put("direction", "TRANSFER");
        invalidMovement.put("movement_date", "2026-12-23");
        assertConstraintViolation(() -> database.insertOrThrow("goal_movements", null, invalidMovement));

        ContentValues orphanMovement = new ContentValues();
        orphanMovement.put("goal_id", 99999);
        orphanMovement.put("amount", 10);
        orphanMovement.put("direction", "CONTRIBUTION");
        orphanMovement.put("movement_date", "2026-12-23");
        assertConstraintViolation(() -> database.insertOrThrow("goal_movements", null, orphanMovement));
        assertFalse(database.isReadOnly());
        try (Cursor foreignKeys = database.rawQuery("PRAGMA foreign_keys", null)) {
            assertTrue(foreignKeys.moveToFirst());
            assertEquals(1, foreignKeys.getInt(0));
        }
        try (Cursor violations = database.rawQuery("PRAGMA foreign_key_check", null)) {
            assertFalse(violations.moveToFirst());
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

    private static final class VersionOneFixture extends SQLiteOpenHelper {
        VersionOneFixture(Context context, String name) {
            super(context, name, null, 1);
        }

        @Override
        public void onCreate(SQLiteDatabase database) {
            database.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, description TEXT NOT NULL, amount INTEGER NOT NULL, type TEXT NOT NULL, category TEXT NOT NULL, date TEXT NOT NULL)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        }
    }
}
