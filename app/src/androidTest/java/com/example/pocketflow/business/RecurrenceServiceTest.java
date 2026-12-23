package com.example.pocketflow.business;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.model.RecurringSchedule;
import com.example.pocketflow.repository.RecurringRepository;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class RecurrenceServiceTest {
    private Context context; private RecurringRepository schedules; private TransactionRepository transactions; private RecurrenceService service;
    @Before public void setUp(){context=InstrumentationRegistry.getInstrumentation().getTargetContext();context.deleteDatabase("pocketflow.db");schedules=new RecurringRepository(context);transactions=new TransactionRepository(context);service=new RecurrenceService(schedules);}
    @After public void tearDown(){transactions.close();schedules.close();context.deleteDatabase("pocketflow.db");}
    private long create(String start){return service.create("Rent",1000,"EXPENSE","Bills","DAILY",1,start,null);}
    @Test public void pauseResumeDeleteAndNoAutoTransactionRules(){
        String today=LocalDate.now().toString();long id=create(today);assertTrue(id>0);
        assertTrue(service.pause(id));assertFalse(service.pause(id));assertEquals(-1,service.confirm(id,LocalDate.now()));
        assertEquals(0,transactions.getAll().size());
        assertTrue(service.resume(id));assertFalse(service.resume(id));
        assertTrue(service.delete(id));assertFalse(service.delete(id));assertFalse(service.isDue(schedules.get(id),LocalDate.now()));
        assertEquals(0,transactions.getAll().size());
    }
    @Test public void confirmsAtomicallyOnceAndDoesNotCreateFutureTransactions(){
        long id=create(LocalDate.now().toString());
        long transactionId=service.confirm(id,LocalDate.now());assertTrue(transactionId>0);
        assertEquals(transactionId,service.confirm(id,LocalDate.now()));
        assertEquals(1,transactions.getAll().size());
        assertEquals(LocalDate.now().plusDays(1).toString(),schedules.get(id).getNextDueDate());
        assertEquals(1,service.getOccurrences(id).size());
        long future=create(LocalDate.now().plusDays(1).toString());
        assertFalse(service.isDue(schedules.get(future),LocalDate.now()));
        assertEquals(-1,service.confirm(future,LocalDate.now().plusDays(1)));
        assertEquals(1,transactions.getAll().size());
    }
}
