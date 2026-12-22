package com.example.pocketflow.database;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.model.Transaction;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.ArrayList;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class TransactionDatabaseHelperTest {
    private Context context() { return InstrumentationRegistry.getInstrumentation().getTargetContext(); }

    @Test public void createsReadsUpdatesDeletesAndPersistsAcrossHelperRecreation() {
        Context context = context();
        String dbName = "crud_test_" + System.nanoTime() + ".db";
        TransactionDatabaseHelper first = new TransactionDatabaseHelper(context, dbName);
        try {
            long id = first.insert(new Transaction(-1, "Lunch", 1200, "EXPENSE", "Food", "2026-12-20"));
            long secondId = first.insert(new Transaction(-1, "Salary", 5000000, "INCOME", "Salary", "2026-12-22"));
            assertTrue(id > 0);
            assertTrue(secondId > id);
            Transaction created = first.getById(id);
            assertNotNull(created);
            assertEquals("Lunch", created.getDescription());
            assertEquals(1200, created.getAmount());
            assertEquals(2, first.getAll().size());

            assertTrue(first.update(new Transaction(id, "Dinner", 2400, "EXPENSE", "Food", "2026-12-21")));
            assertEquals(2, first.getAll().size());
            assertEquals("Dinner", first.getById(id).getDescription());
            assertEquals(2400, first.getById(id).getAmount());
            first.close();

            TransactionDatabaseHelper reopened = new TransactionDatabaseHelper(context, dbName);
            try {
                Transaction persisted = reopened.getById(id);
                assertNotNull(persisted);
                assertEquals("Dinner", persisted.getDescription());
                assertEquals(2400, persisted.getAmount());
                ArrayList<Transaction> all = reopened.getAll();
                assertEquals(2, all.size());
                assertEquals(secondId, all.get(0).getId());
                assertEquals(2, all.size());
                assertEquals("Salary", reopened.getById(secondId).getDescription());
                assertTrue(reopened.delete(id));
                assertNull(reopened.getById(id));
                assertEquals(1, reopened.getAll().size());
                assertTrue(reopened.delete(secondId));
                assertTrue(reopened.getAll().isEmpty());
            } finally { reopened.close(); }
        } finally {
            first.close();
            context.deleteDatabase(dbName);
        }
    }

    @Test public void failedWritesDoNotReportSuccess() {
        String dbName = "failed_write_test_" + System.nanoTime() + ".db";
        TransactionDatabaseHelper helper = new TransactionDatabaseHelper(context(), dbName);
        try {
            assertFalse(helper.update(new Transaction(999, "Missing", 100, "INCOME", "Salary", "2026-12-20")));
            assertFalse(helper.delete(999));
        } finally {
            helper.close();
            context().deleteDatabase(dbName);
        }
    }
}
