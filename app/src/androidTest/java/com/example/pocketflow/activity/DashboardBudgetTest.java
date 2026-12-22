package com.example.pocketflow.activity;

import android.content.Context;
import android.content.Intent;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.text.NumberFormat;
import java.util.Locale;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;

@RunWith(AndroidJUnit4.class)
public class DashboardBudgetTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Before
    public void setUp() {
        resetStorage();
    }

    @After
    public void tearDown() {
        resetStorage();
    }

    private void resetStorage() {
        Context context = context();
        context.deleteDatabase("pocketflow.db");
        context.getSharedPreferences(FinancePreferences.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit();
    }

    private void seedTransactions(Transaction... transactions) {
        TransactionDatabaseHelper helper = new TransactionDatabaseHelper(context());
        try {
            for (Transaction transaction : transactions) {
                helper.insert(transaction);
            }
        } finally {
            helper.close();
        }
    }

    private String formatVnd(long amount) {
        NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        money.setMaximumFractionDigits(0);
        return money.format(amount);
    }

    private Intent intentForMonth(String monthKey) {
        return new Intent(context(), DashboardActivity.class)
                .putExtra(DashboardActivity.EXTRA_CURRENT_MONTH, monthKey);
    }

    @Test
    public void showsUnsetStateAndDistinguishesConfiguredZeroBudget() {
        seedTransactions(
                new Transaction(-1, "Coffee", 50000, "EXPENSE", "Food", "2026-12-10")
        );

        try (ActivityScenario<DashboardActivity> scenario =
                     ActivityScenario.launch(intentForMonth("2026-12"))) {
            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(R.string.budget_unset)));
            onView(withId(R.id.remainingBudgetText))
                    .perform(scrollTo())
                    .check(matches(withText(R.string.budget_remaining_unset)));
            onView(withId(R.id.budgetStatusText)).check(matches(not(isDisplayed())));

            onView(withId(R.id.budgetInput))
                    .perform(scrollTo(), replaceText("0"), closeSoftKeyboard());
            onView(withId(R.id.saveBudgetButton)).perform(scrollTo(), click());

            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(0L))));
            onView(withId(R.id.remainingBudgetText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(-50000L))));
            onView(withId(R.id.budgetStatusText))
                    .perform(scrollTo())
                    .check(matches(isDisplayed()));
        }
    }

    @Test
    public void displaysBudgetRemainingAndNegativeOverBudgetValue() {
        seedTransactions(
                new Transaction(-1, "Salary", 5000000, "INCOME", "Salary", "2026-12-01"),
                new Transaction(-1, "Lunch", 200000, "EXPENSE", "Food", "2026-12-05"),
                new Transaction(-1, "Bills", 300000, "EXPENSE", "Bills", "2026-12-15"),
                new Transaction(-1, "Prev month", 900000, "EXPENSE", "Shopping", "2026-11-28")
        );

        try (ActivityScenario<DashboardActivity> scenario =
                     ActivityScenario.launch(intentForMonth("2026-12"))) {
            onView(withId(R.id.budgetInput))
                    .perform(scrollTo(), replaceText("800000"), closeSoftKeyboard());
            onView(withId(R.id.saveBudgetButton)).perform(scrollTo(), click());

            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(800000L))));
            onView(withId(R.id.remainingBudgetText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(300000L))));
            onView(withId(R.id.budgetStatusText)).check(matches(not(isDisplayed())));

            onView(withId(R.id.budgetInput))
                    .perform(scrollTo(), replaceText("400000"), closeSoftKeyboard());
            onView(withId(R.id.saveBudgetButton)).perform(scrollTo(), click());

            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(400000L))));
            onView(withId(R.id.remainingBudgetText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(-100000L))));
            onView(withId(R.id.budgetStatusText))
                    .perform(scrollTo())
                    .check(matches(isDisplayed()));
        }
    }

    @Test
    public void rejectsInvalidAndNegativeInputWithoutChangingSavedBudget() {
        new FinancePreferences(context()).setMonthlyBudget("2026-12", 1000000L);

        try (ActivityScenario<DashboardActivity> scenario =
                     ActivityScenario.launch(intentForMonth("2026-12"))) {
            onView(withId(R.id.budgetInput))
                    .perform(scrollTo(), replaceText("-50000"), closeSoftKeyboard());
            onView(withId(R.id.saveBudgetButton)).perform(scrollTo(), click());

            onView(withId(R.id.budgetErrorText))
                    .perform(scrollTo())
                    .check(matches(isDisplayed()))
                    .check(matches(withText(R.string.budget_error_negative)));
            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(1000000L))));

            onView(withId(R.id.budgetInput))
                    .perform(scrollTo(), replaceText("abc"), closeSoftKeyboard());
            onView(withId(R.id.saveBudgetButton)).perform(scrollTo(), click());

            onView(withId(R.id.budgetErrorText))
                    .perform(scrollTo())
                    .check(matches(isDisplayed()))
                    .check(matches(withText(R.string.budget_error_invalid)));
            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(1000000L))));

            onView(withId(R.id.budgetInput))
                    .perform(scrollTo(), replaceText(""), closeSoftKeyboard());
            onView(withId(R.id.saveBudgetButton)).perform(scrollTo(), click());

            onView(withId(R.id.budgetErrorText))
                    .perform(scrollTo())
                    .check(matches(isDisplayed()))
                    .check(matches(withText(R.string.budget_error_empty)));
            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(1000000L))));
        }
    }

    @Test
    public void advancingMonthStartsUnsetWhilePreservingPriorMonthBudget() {
        FinancePreferences preferences = new FinancePreferences(context());
        preferences.setMonthlyBudget("2026-12", 2000000L);

        try (ActivityScenario<DashboardActivity> january =
                     ActivityScenario.launch(intentForMonth("2027-01"))) {
            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(R.string.budget_unset)));
            onView(withId(R.id.remainingBudgetText))
                    .perform(scrollTo())
                    .check(matches(withText(R.string.budget_remaining_unset)));
        }

        try (ActivityScenario<DashboardActivity> december =
                     ActivityScenario.launch(intentForMonth("2026-12"))) {
            onView(withId(R.id.budgetAmountText))
                    .perform(scrollTo())
                    .check(matches(withText(formatVnd(2000000L))));
        }
    }
}
