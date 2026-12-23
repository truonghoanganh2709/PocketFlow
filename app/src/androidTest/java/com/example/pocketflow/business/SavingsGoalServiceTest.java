package com.example.pocketflow.business;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.repository.SavingsGoalRepository;
import java.time.LocalDate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class SavingsGoalServiceTest {
    private Context context;
    private SavingsGoalRepository repository;
    private SavingsGoalService service;
    private long id;
    @Before public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("pocketflow.db");
        repository = new SavingsGoalRepository(context);
        service = new SavingsGoalService(repository);
        id = service.create("Laptop", 1000, null);
    }
    @After public void tearDown() { repository.close(); context.deleteDatabase("pocketflow.db"); }

    @Test public void createEditAndOptionalTargetDateAreValidated() {
        assertTrue(id > 0);
        assertTrue(service.create("Trip", 1, "2027-01-20") > 0);
        assertEquals(-1, service.create(" ", 500, null));
        assertEquals(-1, service.create("Trip", 0, null));
        assertEquals(-1, service.create("Trip", 500, "2027-02-30"));
        assertTrue(service.edit(id, "New laptop", 2000, null));
        assertEquals("New laptop", repository.get(id).getName());
    }
    @Test public void progressReportsBelowReachedAndExceededTargets() {
        assertTrue(service.contribute(id, 500, null));
        assertEquals(50.0, service.progress(id).getPercent(), 0.001);
        assertFalse(service.progress(id).isReached());
        assertTrue(service.contribute(id, 500, null));
        assertEquals(100.0, service.progress(id).getPercent(), 0.001);
        assertTrue(service.progress(id).isReached());
        assertTrue(service.contribute(id, 250, null));
        assertEquals(125.0, service.progress(id).getPercent(), 0.001);
        assertTrue(service.progress(id).isReached());
    }
}
