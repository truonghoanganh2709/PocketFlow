package com.example.pocketflow.activity;

import android.content.Context;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.adapter.TransactionAdapter;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@RunWith(AndroidJUnit4.class)
public class TransactionHistoryActivityTest {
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

    @Test
    public void displaysTransactionsNewestFirstAndFiltersAllIncomeAndExpense() {
        seedTransactions(
                new Transaction(-1, "Older expense", 45000, "EXPENSE", "Food", "2026-12-01"),
                new Transaction(-1, "Middle income", 5000000, "INCOME", "Salary", "2026-12-10"),
                new Transaction(-1, "Newest expense", 120000, "EXPENSE", "Bills", "2026-12-20")
        );

        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withId(R.id.filterAllButton)).check(matches(isChecked()));
            scenario.onActivity(activity -> {
                RecyclerView recyclerView = activity.findViewById(R.id.historyRecyclerView);
                TransactionAdapter adapter = (TransactionAdapter) recyclerView.getAdapter();
                assertNotNull(adapter);
                assertEquals(3, adapter.getItemCount());
                assertEquals("Newest expense", adapter.getTransactionAt(0).getDescription());
                assertEquals("Middle income", adapter.getTransactionAt(1).getDescription());
                assertEquals("Older expense", adapter.getTransactionAt(2).getDescription());
            });

            onView(withId(R.id.filterIncomeButton)).perform(click());
            scenario.onActivity(activity -> {
                RecyclerView recyclerView = activity.findViewById(R.id.historyRecyclerView);
                TransactionAdapter adapter = (TransactionAdapter) recyclerView.getAdapter();
                assertNotNull(adapter);
                assertEquals(1, adapter.getItemCount());
                assertEquals("Middle income", adapter.getTransactionAt(0).getDescription());
            });

            onView(withId(R.id.filterExpenseButton)).perform(click());
            scenario.onActivity(activity -> {
                RecyclerView recyclerView = activity.findViewById(R.id.historyRecyclerView);
                TransactionAdapter adapter = (TransactionAdapter) recyclerView.getAdapter();
                assertNotNull(adapter);
                assertEquals(2, adapter.getItemCount());
                assertEquals("Newest expense", adapter.getTransactionAt(0).getDescription());
                assertEquals("Older expense", adapter.getTransactionAt(1).getDescription());
            });

            onView(withId(R.id.filterAllButton)).perform(click());
            scenario.onActivity(activity -> {
                RecyclerView recyclerView = activity.findViewById(R.id.historyRecyclerView);
                TransactionAdapter adapter = (TransactionAdapter) recyclerView.getAdapter();
                assertNotNull(adapter);
                assertEquals(3, adapter.getItemCount());
            });
        }
    }

    @Test
    public void restoresSelectedFilterAfterRecreationAndRelaunch() {
        seedTransactions(
                new Transaction(-1, "Income item", 1000000, "INCOME", "Bonus", "2026-12-15"),
                new Transaction(-1, "Expense item", 80000, "EXPENSE", "Food", "2026-12-18")
        );

        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withId(R.id.filterIncomeButton)).perform(click());
            scenario.recreate();

            onView(withId(R.id.filterIncomeButton)).check(matches(isChecked()));
            scenario.onActivity(activity -> {
                RecyclerView recyclerView = activity.findViewById(R.id.historyRecyclerView);
                TransactionAdapter adapter = (TransactionAdapter) recyclerView.getAdapter();
                assertNotNull(adapter);
                assertEquals(1, adapter.getItemCount());
                assertEquals("Income item", adapter.getTransactionAt(0).getDescription());
            });
        }

        try (ActivityScenario<TransactionHistoryActivity> relaunched =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withId(R.id.filterIncomeButton)).check(matches(isChecked()));
            relaunched.onActivity(activity -> {
                RecyclerView recyclerView = activity.findViewById(R.id.historyRecyclerView);
                TransactionAdapter adapter = (TransactionAdapter) recyclerView.getAdapter();
                assertNotNull(adapter);
                assertEquals(1, adapter.getItemCount());
                assertEquals("Income item", adapter.getTransactionAt(0).getDescription());
            });
        }
    }

    @Test
    public void showsLocalizedEmptyStateWhenFilterHasNoMatches() {
        seedTransactions(
                new Transaction(-1, "Only expense", 50000, "EXPENSE", "Food", "2026-12-18")
        );

        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withId(R.id.filterIncomeButton)).perform(click());
            onView(withId(R.id.historyEmptyText))
                    .check(matches(isDisplayed()))
                    .check(matches(withText(R.string.history_empty_income)));
            onView(withId(R.id.historyRecyclerView)).check(matches(not(isDisplayed())));
        }
    }

    @Test
    public void clickingRowOpensTransactionInEditMode() {
        seedTransactions(
                new Transaction(-1, "Coffee morning", 35000, "EXPENSE", "Food", "2026-12-19")
        );

        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withText("Coffee morning")).perform(click());

            onView(withId(R.id.descriptionInput)).check(matches(withText("Coffee morning")));
            onView(withId(R.id.amountInput)).check(matches(withText("35000")));
            onView(withId(R.id.deleteButton)).check(matches(isDisplayed()));
        }
    }
}
