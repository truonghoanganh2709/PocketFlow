package com.example.pocketflow.activity;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
@RunWith(AndroidJUnit4.class)
public class RecurringTransactionsActivitySmokeTest {
    @Before public void clearDatabase(){InstrumentationRegistry.getInstrumentation().getTargetContext().deleteDatabase("pocketflow.db");}
    @Test public void showsEmptySchedulesAndCreationForm(){
        try(ActivityScenario<RecurringTransactionsActivity> scenario=ActivityScenario.launch(RecurringTransactionsActivity.class)){
            onView(withId(R.id.recurringEmpty)).check(matches(isDisplayed()));
            onView(withId(R.id.createRecurring)).perform(click());
            onView(withId(R.id.recurringDescription)).check(matches(isDisplayed()));
        }
    }
}
