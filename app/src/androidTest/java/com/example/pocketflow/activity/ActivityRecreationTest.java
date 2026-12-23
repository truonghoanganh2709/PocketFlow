package com.example.pocketflow.activity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.preferences.FinancePreferences;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ActivityRecreationTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Test
    public void dashboardRemainsActiveAndPreservesBudgetInputAfterRecreation() {
        Intent intent = new Intent(context(), DashboardActivity.class);
        intent.putExtra(DashboardActivity.EXTRA_CURRENT_MONTH, "2098-04");

        try (ActivityScenario<DashboardActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.budgetInput))
                    .perform(scrollTo(), replaceText("275000"));
            scenario.onActivity(activity ->
                    activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));

            onView(withText(R.string.dashboard_title)).perform(scrollTo()).check(matches(isDisplayed()));
            onView(withId(R.id.budgetInput))
                    .perform(scrollTo())
                    .check(matches(withText("275000")));
            scenario.onActivity(activity ->
                    activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            onView(withId(R.id.budgetInput))
                    .perform(scrollTo())
                    .check(matches(withText("275000")));
        }
    }

    @Test
    public void historyRemainsActiveAndRestoresSelectedFilterAfterRecreation() {
        FinancePreferences preferences = new FinancePreferences(context());
        assertTrue(preferences.setHistoryFilter(FinancePreferences.FILTER_EXPENSE));

        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(new Intent(context(), TransactionHistoryActivity.class))) {
            onView(withId(R.id.filterExpenseButton))
                    .check(matches(isDisplayed()))
                    .check(matches(isChecked()));
            scenario.recreate();

            onView(withText(R.string.history_title)).check(matches(isDisplayed()));
            onView(withId(R.id.filterExpenseButton))
                    .check(matches(isDisplayed()))
                    .check(matches(isChecked()));
            assertEquals(FinancePreferences.FILTER_EXPENSE, preferences.getHistoryFilter());
        }
        assertTrue(preferences.setHistoryFilter(FinancePreferences.FILTER_ALL));
    }
}
