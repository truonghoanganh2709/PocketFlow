package com.example.pocketflow.repository;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.model.RecurringOccurrence;
import com.example.pocketflow.model.RecurringSchedule;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class RecurringRepositoryTest {
    private Context context; private RecurringRepository repository; private long id;
    @Before public void setUp(){context=InstrumentationRegistry.getInstrumentation().getTargetContext();context.deleteDatabase("pocketflow.db");repository=new RecurringRepository(context);id=repository.create(new RecurringSchedule(0,"Rent",1000,"EXPENSE","Bills","MONTHLY",1,"2026-01-31",null,"2026-01-31",RecurringSchedule.ACTIVE,null,null));}
    @After public void tearDown(){repository.close();context.deleteDatabase("pocketflow.db");}
    @Test public void persistsScheduleAndUniqueOccurrenceHistory(){
        assertEquals("Rent",repository.get(id).getDescription());
        assertEquals("2026-01-31",repository.get(id).getNextDueDate());
        repository.createOccurrence(id,"2026-01-31");
        assertEquals(RecurringOccurrence.DUE,repository.getOccurrence(id,"2026-01-31").getState());
        assertEquals(1,repository.getOccurrences(id).size());
        try{repository.createOccurrence(id,"2026-01-31");fail("Duplicate occurrence should be rejected");}
        catch(SQLiteConstraintException expected){assertEquals(1,repository.getOccurrences(id).size());}
        assertTrue(repository.setStatus(id,RecurringSchedule.PAUSED));
        assertEquals(RecurringSchedule.PAUSED,repository.get(id).getStatus());
    }
}
