package com.example.pocketflow.activity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.preferences.FinancePreferences;
import java.time.YearMonth;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class BudgetActivitySmokeTest {
    private Context context() { return InstrumentationRegistry.getInstrumentation().getTargetContext(); }

    @Before public void clearState() {
        context().deleteDatabase("pocketflow.db");
        context().getSharedPreferences(FinancePreferences.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test public void savesAndDeletesCurrentMonthBudget() {
        try (ActivityScenario<BudgetActivity> scenario = ActivityScenario.launch(BudgetActivity.class)) {
            onView(withId(R.id.budgetTotalInput)).perform(replaceText("1000000"));
            onView(withId(R.id.saveTotalBudget)).perform(scrollTo(), click());
            FinancePreferences preferences = new FinancePreferences(context());
            org.junit.Assert.assertEquals(Long.valueOf(1000000), preferences.getMonthlyBudget(YearMonth.now()));
            onView(withId(R.id.deleteTotalBudget)).perform(scrollTo(), click());
            org.junit.Assert.assertNull(preferences.getMonthlyBudget(YearMonth.now()));
        }
    }
}
