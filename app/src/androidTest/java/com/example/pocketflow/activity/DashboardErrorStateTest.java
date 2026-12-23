package com.example.pocketflow.activity;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import org.junit.Test;
import org.junit.runner.RunWith;
@RunWith(AndroidJUnit4.class)
public class DashboardErrorStateTest {
    @Test public void showsStorageErrorWhenDatabaseSchemaCannotBeRead(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();context.deleteDatabase("pocketflow.db");
        SQLiteDatabase malformed=context.openOrCreateDatabase("pocketflow.db",Context.MODE_PRIVATE,null);malformed.setVersion(3);malformed.close();
        try(ActivityScenario<DashboardActivity> scenario=ActivityScenario.launch(DashboardActivity.class)){
            onView(withId(R.id.emptyText)).perform(scrollTo()).check(matches(withText(R.string.storage_error)));
            onView(withId(R.id.dashboardGoalsSummary)).perform(scrollTo()).check(matches(withText(R.string.storage_error)));
        }finally{context.deleteDatabase("pocketflow.db");}
    }
}
