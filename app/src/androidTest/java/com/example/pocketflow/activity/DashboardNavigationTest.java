package com.example.pocketflow.activity;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
@RunWith(AndroidJUnit4.class)
public class DashboardNavigationTest {
    @Before public void reset(){Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();c.deleteDatabase("pocketflow.db");}
    @Test public void dashboardOpensEveryFeatureScreen(){
        try(ActivityScenario<DashboardActivity> scenario=ActivityScenario.launch(DashboardActivity.class)){
            onView(withId(R.id.analyticsButton)).perform(click());onView(withId(R.id.analyticsTitle)).check(matches(isDisplayed()));androidx.test.espresso.Espresso.pressBack();
            onView(withId(R.id.budgetButton)).perform(click());onView(withId(R.id.budgetMonth)).check(matches(isDisplayed()));androidx.test.espresso.Espresso.pressBack();
            onView(withId(R.id.goalsButton)).perform(androidx.test.espresso.action.ViewActions.scrollTo(),click());onView(withId(R.id.goalsTitle)).check(matches(isDisplayed()));androidx.test.espresso.Espresso.pressBack();
            onView(withId(R.id.recurringButton)).perform(androidx.test.espresso.action.ViewActions.scrollTo(),click());onView(withId(R.id.recurringEmpty)).check(matches(isDisplayed()));
        }
    }
}
