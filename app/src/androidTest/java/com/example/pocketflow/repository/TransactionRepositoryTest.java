package com.example.pocketflow.repository;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.model.Transaction;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.ArrayList;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class TransactionRepositoryTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Test
    public void crudAndPersistenceRemainStableAcrossRepositoryRecreation() {
        Context context = context();
        String databaseName = "repository_test_" + System.nanoTime() + ".db";
        long firstId;
        long secondId;
        TransactionRepository first = new TransactionRepository(context, databaseName);
        try {
            firstId = first.insert(new Transaction(-1, "Lunch", 1200, "EXPENSE", "Food", "2026-12-20"));
            secondId = first.insert(new Transaction(-1, "Salary", 5000000, "INCOME", "Salary", "2026-12-22"));
            assertTrue(firstId > 0);
            assertTrue(secondId > firstId);
            assertEquals("Lunch", first.getById(firstId).getDescription());
            assertEquals(1200L, first.getById(firstId).getAmount());
            assertEquals(2, first.getAll().size());
            assertEquals(1, first.getByDateRangeAndType(LocalDate.parse("2026-12-21"),
                    LocalDate.parse("2026-12-22"), "ALL").size());
            assertEquals(1, first.getByDateRangeAndType(LocalDate.parse("2026-12-20"),
                    LocalDate.parse("2026-12-22"), "EXPENSE").size());
            assertTrue(first.getByDateRangeAndType(LocalDate.parse("2026-12-22"),
                    LocalDate.parse("2026-12-20"), "ALL").isEmpty());
            assertTrue(first.update(new Transaction(firstId, "Dinner", 2400, "EXPENSE", "Food", "2026-12-21")));
            assertEquals("Dinner", first.getById(firstId).getDescription());
            assertEquals(2, first.getAll().size());
        } finally {
            first.close();
        }

        TransactionRepository reopened = new TransactionRepository(context, databaseName);
        try {
            Transaction persisted = reopened.getById(firstId);
            assertNotNull(persisted);
            assertEquals("Dinner", persisted.getDescription());
            assertEquals(2400L, persisted.getAmount());
            ArrayList<Transaction> all = reopened.getAll();
            assertEquals(2, all.size());
            assertEquals(secondId, all.get(0).getId());
            assertTrue(reopened.delete(firstId));
            assertNull(reopened.getById(firstId));
            assertEquals(1, reopened.getAll().size());
            assertTrue(reopened.delete(secondId));
            assertTrue(reopened.getAll().isEmpty());
            assertFalse(reopened.delete(secondId));
            assertFalse(reopened.update(new Transaction(999, "Missing", 100, "INCOME", "Salary", "2026-12-20")));
        } finally {
            reopened.close();
            context.deleteDatabase(databaseName);
        }
    }
}
