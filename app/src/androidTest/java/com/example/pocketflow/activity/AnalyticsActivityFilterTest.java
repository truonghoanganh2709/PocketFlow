package com.example.pocketflow.activity;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import org.junit.*;
import org.junit.runner.RunWith;
@RunWith(AndroidJUnit4.class)
public class AnalyticsActivityFilterTest {
    private Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    @Before public void reset(){context().deleteDatabase("pocketflow.db");TransactionRepository r=new TransactionRepository(context());try{r.insert(new Transaction(-1,"Pay",300,"INCOME","Salary",LocalDate.now().toString()));r.insert(new Transaction(-1,"Meal",100,"EXPENSE","Food",LocalDate.now().toString()));}finally{r.close();}}
    @After public void cleanup(){context().deleteDatabase("pocketflow.db");}
    @Test public void appliesTypeAndChartGranularityFiltersAndRendersData(){
        try(ActivityScenario<AnalyticsActivity> scenario=ActivityScenario.launch(AnalyticsActivity.class)){
            onView(withId(R.id.analyticsStartDateButton)).perform(click());
            onView(withId(android.R.id.button1)).check(matches(isDisplayed()));
            androidx.test.espresso.Espresso.pressBack();
            onView(withId(R.id.analyticsChartList)).perform(scrollTo()).check(matches(isDisplayed()));
            onView(withId(R.id.analyticsExpenseButton)).perform(scrollTo(), click());
            onView(withId(R.id.analyticsExpenseTotal)).check(matches(isDisplayed()));
            onView(withId(R.id.analyticsWeeklyButton)).perform(scrollTo(), click());
            onView(withId(R.id.analyticsChartList)).perform(scrollTo()).check(matches(isDisplayed()));
            scenario.onActivity(activity->{org.junit.Assert.assertTrue(((android.widget.TextView)activity.findViewById(R.id.analyticsExpenseTotal)).getText().toString().contains("100"));org.junit.Assert.assertTrue(((android.widget.TextView)activity.findViewById(R.id.analyticsIncomeTotal)).getText().toString().contains("0"));});
        }
    }
}
