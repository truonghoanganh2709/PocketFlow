package com.example.pocketflow.repository;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.model.GoalMovement;
import com.example.pocketflow.model.SavingsGoal;
import java.util.ArrayList;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class SavingsGoalRepositoryTest {
    private Context context;
    private SavingsGoalRepository repository;
    private long goalId;
    @Before public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("pocketflow.db");
        repository = new SavingsGoalRepository(context);
        goalId = repository.create(new SavingsGoal(0, "Trip", 1000, null, SavingsGoal.ACTIVE, null, null));
    }
    @After public void tearDown() { repository.close(); context.deleteDatabase("pocketflow.db"); }

    @Test public void persistsContributionsWithdrawalsAndNewestFirstHistory() {
        assertTrue(repository.addMovement(goalId, 500, GoalMovement.CONTRIBUTION, "2026-12-01", "first") > 0);
        assertTrue(repository.addMovement(goalId, 200, GoalMovement.WITHDRAWAL, "2026-12-02", "second") > 0);
        assertTrue(repository.addMovement(goalId, 100, GoalMovement.CONTRIBUTION, "2026-12-02", "third") > 0);
        assertEquals(400, repository.getBalance(goalId));
        ArrayList<GoalMovement> rows = repository.getMovements(goalId);
        assertEquals(3, rows.size());
        assertEquals("third", rows.get(0).getNote());
        assertEquals("second", rows.get(1).getNote());
        assertEquals("first", rows.get(2).getNote());
        assertEquals(-1, repository.addMovement(goalId, 401, GoalMovement.WITHDRAWAL, "2026-12-03", null));
        assertEquals(400, repository.getBalance(goalId));
    }

    @Test public void supportsPauseResumeCompleteAndRejectsInvalidTransitionsOrMovements() {
        assertTrue(repository.transition(goalId, SavingsGoal.PAUSED));
        assertFalse(repository.transition(goalId, SavingsGoal.COMPLETED));
        assertEquals(-1, repository.addMovement(goalId, 10, GoalMovement.CONTRIBUTION, "2026-12-01", null));
        assertTrue(repository.transition(goalId, SavingsGoal.ACTIVE));
        assertTrue(repository.transition(goalId, SavingsGoal.COMPLETED));
        assertFalse(repository.transition(goalId, SavingsGoal.ACTIVE));
        assertFalse(repository.transition(goalId, SavingsGoal.PAUSED));
        assertEquals(-1, repository.addMovement(goalId, 10, GoalMovement.CONTRIBUTION, "2026-12-01", null));
    }
}
