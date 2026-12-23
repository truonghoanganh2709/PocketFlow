package com.example.pocketflow.activity;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.repository.TransactionRepository;
import com.example.pocketflow.repository.RecurringRepository;
import com.example.pocketflow.business.RecurrenceService;
import java.time.LocalDate;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertEquals;
@RunWith(AndroidJUnit4.class)
public class RecurringTransactionsActivityFlowTest {
    private Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    @Before public void reset(){context().deleteDatabase("pocketflow.db");}
    @After public void cleanup(){context().deleteDatabase("pocketflow.db");}
    @Test public void explicitConfirmationCreatesOneCurrentDueTransaction(){
        RecurringRepository setup=new RecurringRepository(context());try{new RecurrenceService(setup).create("Rent",250000,"EXPENSE","Bills","DAILY",1,LocalDate.now().toString(),null);}finally{setup.close();}
        try(ActivityScenario<RecurringTransactionsActivity> scenario=ActivityScenario.launch(RecurringTransactionsActivity.class)){
            onView(withText(R.string.recurring_confirm)).perform(click());
            onView(withText(R.string.recurring_confirm)).perform(click());
            TransactionRepository transactions=new TransactionRepository(context());
            try{assertEquals(1,transactions.getAll().size());}finally{transactions.close();}
        }
    }
    @Test public void createsScheduleFromScreen(){
        try(ActivityScenario<RecurringTransactionsActivity> scenario=ActivityScenario.launch(RecurringTransactionsActivity.class)){
            onView(withId(R.id.createRecurring)).perform(click());
            onView(withId(R.id.recurringDescription)).perform(replaceText("Salary"));
            onView(withId(R.id.recurringAmount)).perform(replaceText("250000"));
            onView(withText(R.string.save)).perform(click());
            RecurringRepository schedules=new RecurringRepository(context());
            try{org.junit.Assert.assertEquals(1,schedules.getAll().size());}finally{schedules.close();}
        }
    }
    @Test public void rejectsInvalidScheduleForm(){
        try(ActivityScenario<RecurringTransactionsActivity> scenario=ActivityScenario.launch(RecurringTransactionsActivity.class)){
            onView(withId(R.id.createRecurring)).perform(click());
            onView(withText(R.string.save)).perform(click());
            RecurringRepository schedules=new RecurringRepository(context());
            try{org.junit.Assert.assertTrue(schedules.getAll().isEmpty());}finally{schedules.close();}
        }
    }
}
