package com.example.pocketflow.activity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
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

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class TransactionHistoryActivityTest {

    private Context context;
    private TransactionDatabaseHelper dbHelper;
    private FinancePreferences prefs;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TransactionDatabaseHelper.DATABASE_NAME);
        dbHelper = new TransactionDatabaseHelper(context);
        prefs = new FinancePreferences(context);
        prefs.setHistoryFilter(TransactionType.FILTER_ALL);

        dbHelper.insertTransaction(new Transaction(
                "Lương tháng", 3_000_000L, TransactionType.INCOME, Category.SALARY.getCode(), "2026-12-01"));
        dbHelper.insertTransaction(new Transaction(
                "Ăn trưa", 35_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-05"));
    }

    @After
    public void tearDown() {
        dbHelper.close();
    }

    @Test
    public void filtersWorkAndPersistAcrossRecreation() {
        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withId(R.id.chipFilterAll)).check(matches(isChecked()));
            onView(withText("Lương tháng")).check(matches(isDisplayed()));
            onView(withText("Ăn trưa")).check(matches(isDisplayed()));

            onView(withId(R.id.chipFilterExpense)).perform(click());
            onView(withText("Ăn trưa")).check(matches(isDisplayed()));
            onView(withText("Lương tháng")).check(doesNotExist());

            scenario.recreate();
            onView(withId(R.id.chipFilterExpense)).check(matches(isChecked()));
            onView(withText("Ăn trưa")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void clickingTransactionRow_opensEditMode() {
        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withText("Ăn trưa")).perform(click());
            onView(withId(R.id.tvFormTitle)).check(matches(withText(R.string.title_edit_transaction)));
            onView(withId(R.id.btnDeleteTransaction)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void searchFiltersTransactionsAndPersistsAcrossRecreation() {
        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withId(R.id.etHistorySearch)).perform(replaceText("an trua"), closeSoftKeyboard());
            onView(withText("Ăn trưa")).check(matches(isDisplayed()));
            onView(withText("Lương tháng")).check(doesNotExist());

            scenario.recreate();
            onView(withText("Ăn trưa")).check(matches(isDisplayed()));
            onView(withText("Lương tháng")).check(doesNotExist());

            onView(withId(R.id.etHistorySearch)).perform(replaceText(""), closeSoftKeyboard());
            onView(withText("Lương tháng")).check(matches(isDisplayed()));
            onView(withText("Ăn trưa")).check(matches(isDisplayed()));
        }
    }
}
