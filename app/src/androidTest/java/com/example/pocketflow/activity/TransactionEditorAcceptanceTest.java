package com.example.pocketflow.activity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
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
public class TransactionEditorAcceptanceTest {
    private Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    @Before
    public void resetDatabase() {
        context().deleteDatabase("pocketflow.db");
    }

    @After
    public void clearDatabase() {
        context().deleteDatabase("pocketflow.db");
    }

    private TransactionRepository database() {
        return new TransactionRepository(context());
    }

    private long seedExpense() {
        TransactionRepository helper = database();
        try {
            return helper.insert(new Transaction(-1, "Cà phê", 35000, "EXPENSE", "Food", LocalDate.now().toString()));
        } finally {
            helper.close();
        }
    }

    private Intent editorIntent(long id) {
        return new Intent(context(), AddEditTransactionActivity.class)
                .putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, id);
    }

    @Test
    public void createsAndEditsOneTransactionWithoutDuplicatingIt() {
        try (ActivityScenario<AddEditTransactionActivity> create =
                     ActivityScenario.launch(new Intent(context(), AddEditTransactionActivity.class))) {
            onView(withId(R.id.descriptionInput)).perform(replaceText("Lương tháng"), closeSoftKeyboard());
            onView(withId(R.id.amountInput)).perform(replaceText("15000000"), closeSoftKeyboard());
            onView(withId(R.id.saveButton)).perform(click());
        }

        TransactionRepository helper = database();
        long id;
        try {
            assertEquals(1, helper.getAll().size());
            Transaction created = helper.getAll().get(0);
            id = created.getId();
            assertEquals("Lương tháng", created.getDescription());
            assertEquals("INCOME", created.getType());
            assertEquals(LocalDate.now().toString(), created.getDate());
        } finally {
            helper.close();
        }

        try (ActivityScenario<AddEditTransactionActivity> edit = ActivityScenario.launch(editorIntent(id))) {
            onView(withId(R.id.descriptionInput)).perform(replaceText("Lương đã sửa"), closeSoftKeyboard());
            onView(withId(R.id.amountInput)).perform(replaceText("16000000"), closeSoftKeyboard());
            onView(withId(R.id.saveButton)).perform(click());
        }

        helper = database();
        try {
            assertEquals(1, helper.getAll().size());
            Transaction updated = helper.getById(id);
            assertNotNull(updated);
            assertEquals("Lương đã sửa", updated.getDescription());
            assertEquals(16000000L, updated.getAmount());
        } finally {
            helper.close();
        }
    }

    @Test
    public void rejectsInvalidInputAndRequiresDeleteConfirmation() {
        long id = seedExpense();
        try (ActivityScenario<AddEditTransactionActivity> edit = ActivityScenario.launch(editorIntent(id))) {
            onView(withId(R.id.amountInput)).perform(replaceText("0"), closeSoftKeyboard());
            onView(withId(R.id.saveButton)).perform(click());
            onView(withId(R.id.saveButton)).check(matches(isDisplayed()));

            TransactionRepository helper = database();
            try {
                assertEquals(1, helper.getAll().size());
                assertEquals(35000L, helper.getById(id).getAmount());
            } finally {
                helper.close();
            }

            onView(withId(R.id.deleteButton)).perform(click());
            onView(withText(R.string.cancel)).inRoot(isDialog()).perform(click());
            helper = database();
            try {
                assertNotNull(helper.getById(id));
            } finally {
                helper.close();
            }

            onView(withId(R.id.deleteButton)).perform(click());
            onView(withText(R.string.delete)).inRoot(isDialog()).perform(click());
        }

        TransactionRepository helper = database();
        try {
            assertNull(helper.getById(id));
            assertTrue(helper.getAll().isEmpty());
        } finally {
            helper.close();
        }
    }
}
