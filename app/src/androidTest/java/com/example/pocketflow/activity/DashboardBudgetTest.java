package com.example.pocketflow.activity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.pocketflow.R;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.util.DateUtils;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class DashboardBudgetTest {

    private String currentMonth;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TransactionDatabaseHelper.DATABASE_NAME);
        currentMonth = DateUtils.getCurrentMonthKey();

        FinancePreferences prefs = new FinancePreferences(context);
        prefs.clearMonthlyBudget(currentMonth);

        TransactionDatabaseHelper dbHelper = new TransactionDatabaseHelper(context);
        dbHelper.insertTransaction(new Transaction(
                "Chi lớn", 150_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), DateUtils.getTodayIsoDate()));
        dbHelper.close();
    }

    @Test
    public void unsetAndOverBudgetStates_displayCorrectly() {
        try (ActivityScenario<DashboardActivity> scenario =
                     ActivityScenario.launch(DashboardActivity.class)) {
            onView(withId(R.id.tvBudgetUnset)).check(matches(isDisplayed()));

            onView(withId(R.id.btnEditBudget)).perform(click());
            onView(withId(R.id.etBudgetAmount)).perform(replaceText("100000"));
            onView(withText(R.string.action_save)).perform(click());

            onView(withId(R.id.tvBudgetRemaining)).check(matches(withText("-50.000 ₫")));
            onView(withId(R.id.tvOverBudgetWarning)).check(matches(isDisplayed()));
        }
    }
}
