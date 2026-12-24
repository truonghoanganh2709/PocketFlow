package com.example.pocketflow.activity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.pocketflow.R;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.preferences.FinancePreferences;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ActivityRecreationTest {

    @Test
    public void addEditForm_preservesStateAcrossRecreation() {
        try (ActivityScenario<AddEditTransactionActivity> scenario =
                     ActivityScenario.launch(AddEditTransactionActivity.class)) {
            onView(withId(R.id.rbIncome)).perform(click());
            onView(withId(R.id.etAmount)).perform(replaceText("250000"));
            onView(withId(R.id.etDescription)).perform(replaceText("Thưởng nóng"));

            scenario.recreate();

            onView(withId(R.id.rbIncome)).check(matches(isChecked()));
            onView(withId(R.id.etAmount)).check(matches(withText("250000")));
            onView(withId(R.id.etDescription)).check(matches(withText("Thưởng nóng")));
        }
    }

    @Test
    public void historyActivity_preservesFilterAcrossRecreation() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        FinancePreferences prefs = new FinancePreferences(context);
        prefs.setHistoryFilter(TransactionType.INCOME);

        try (ActivityScenario<TransactionHistoryActivity> scenario =
                     ActivityScenario.launch(TransactionHistoryActivity.class)) {
            onView(withId(R.id.chipFilterIncome)).check(matches(isChecked()));
            scenario.recreate();
            onView(withId(R.id.chipFilterIncome)).check(matches(isChecked()));
        }
    }
}
