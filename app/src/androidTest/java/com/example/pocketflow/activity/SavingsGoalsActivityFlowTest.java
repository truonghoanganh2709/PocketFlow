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
import org.junit.*;
import org.junit.runner.RunWith;
@RunWith(AndroidJUnit4.class)
public class SavingsGoalsActivityFlowTest {
    @Before public void reset(){InstrumentationRegistry.getInstrumentation().getTargetContext().deleteDatabase("pocketflow.db");}
    @Test public void createsGoalOptionalDateAndShowsProgressMovementHistory(){
        try(ActivityScenario<SavingsGoalsActivity> scenario=ActivityScenario.launch(SavingsGoalsActivity.class)){
            onView(withId(R.id.createGoal)).perform(click());
            onView(withHint(R.string.goal_name)).perform(replaceText("Vacation"));
            onView(withHint(R.string.goal_target)).perform(replaceText("1000"));
            onView(withText(R.string.save)).perform(click());
            onView(withText("Vacation")).check(matches(isDisplayed()));
            onView(withText(R.string.goal_contribute)).perform(click());
            onView(withHint(R.string.goal_movement_amount)).perform(replaceText("400"));
            onView(withText(R.string.save)).perform(click());
            onView(withText(R.string.goal_withdraw)).perform(click());
            onView(withHint(R.string.goal_movement_amount)).perform(replaceText("100"));
            onView(withText(R.string.save)).perform(click());
            onView(withText(R.string.goal_pause)).perform(click());
            onView(withText(R.string.goal_resume)).perform(click());
            onView(withText(R.string.goal_history)).perform(click());
            onView(withText(org.hamcrest.Matchers.containsString("400"))).check(matches(isDisplayed()));
        }
    }
    @After public void cleanup(){InstrumentationRegistry.getInstrumentation().getTargetContext().deleteDatabase("pocketflow.db");}
}
