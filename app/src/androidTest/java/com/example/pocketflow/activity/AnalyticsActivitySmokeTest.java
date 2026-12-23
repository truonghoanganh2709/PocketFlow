package com.example.pocketflow.activity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class AnalyticsActivitySmokeTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Before
    @After
    public void clearDatabase() {
        context().deleteDatabase("pocketflow.db");
    }

    @Test
    public void showsDateTypeGranularityAndEmptyState() {
        try (ActivityScenario<AnalyticsActivity> scenario =
                     ActivityScenario.launch(AnalyticsActivity.class)) {
            onView(withId(R.id.analyticsTitle)).check(matches(withText(R.string.analytics_title)));
            onView(withId(R.id.analyticsStartDateButton)).check(matches(isDisplayed()));
            onView(withId(R.id.analyticsEndDateButton)).check(matches(isDisplayed()));
            onView(withId(R.id.analyticsTypeGroup)).check(matches(isDisplayed()));
            onView(withId(R.id.analyticsGranularityGroup)).check(matches(isDisplayed()));
            onView(withId(R.id.analyticsEmptyText))
                    .perform(scrollTo())
                    .check(matches(isDisplayed()))
                    .check(matches(withText(R.string.analytics_empty)));
        }
    }

    @Test
    public void rendersVietnameseCategoryAndAccessibleChartDescriptions() {
        TransactionRepository repository = new TransactionRepository(context());
        try {
            repository.insert(new Transaction(-1, "Groceries", 150000, "EXPENSE", "Food",
                    LocalDate.now().toString()));
        } finally {
            repository.close();
        }

        try (ActivityScenario<AnalyticsActivity> scenario =
                     ActivityScenario.launch(AnalyticsActivity.class)) {
            onView(withId(R.id.analyticsChartList)).perform(scrollTo()).check(matches(isDisplayed()));
            onView(withId(R.id.analyticsCategoryTitle)).perform(scrollTo()).check(matches(isDisplayed()));
            scenario.onActivity(activity -> {
                LinearLayout chart = activity.findViewById(R.id.analyticsChartList);
                boolean amountFound = false;
                boolean incomeLegendFound = false;
                for (int i = 0; i < chart.getChildCount(); i++) {
                    LinearLayout row = (LinearLayout) chart.getChildAt(i);
                    TextView description = (TextView) row.getChildAt(1);
                    ProgressBar incomeBar = (ProgressBar) row.getChildAt(2);
                    amountFound |= description.getContentDescription().toString().contains("150.000");
                    incomeLegendFound |= incomeBar.getContentDescription().toString().contains("Thu");
                }
                assertTrue(amountFound);
                assertTrue(incomeLegendFound);

                LinearLayout categories = activity.findViewById(R.id.analyticsCategoryList);
                TextView category = (TextView) categories.getChildAt(0);
                assertTrue(category.getText().toString().contains("Ăn uống"));
            });
        }
    }
}
