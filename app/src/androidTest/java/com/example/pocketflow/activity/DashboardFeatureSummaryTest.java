package com.example.pocketflow.activity;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pocketflow.R;
import com.example.pocketflow.model.RecurringSchedule;
import com.example.pocketflow.model.SavingsGoal;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.repository.RecurringRepository;
import com.example.pocketflow.repository.SavingsGoalRepository;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.*;
import org.junit.runner.RunWith;
@RunWith(AndroidJUnit4.class)
public class DashboardFeatureSummaryTest {
    private Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    @Before public void reset(){context().deleteDatabase("pocketflow.db");context().getSharedPreferences(FinancePreferences.PREFS_NAME,Context.MODE_PRIVATE).edit().clear().commit();}
    @After public void cleanup(){context().deleteDatabase("pocketflow.db");}
    @Test public void rendersAndRefreshesBudgetGoalRecurringAndTransactionSummaries(){
        TransactionRepository tx=new TransactionRepository(context());SavingsGoalRepository goalRepo=new SavingsGoalRepository(context());RecurringRepository recurring=new RecurringRepository(context());long goal;
        try{tx.insert(new Transaction(-1,"Groceries",250,"EXPENSE","Food",LocalDate.now().toString()));goal=goalRepo.create(new SavingsGoal(0,"Vacation",1000,null,SavingsGoal.ACTIVE,null,null));goalRepo.addMovement(goal,200,"CONTRIBUTION",LocalDate.now().toString(),null);recurring.create(new RecurringSchedule(0,"Rent",900,"EXPENSE","Bills","MONTHLY",1,LocalDate.now().toString(),null,LocalDate.now().toString(),RecurringSchedule.ACTIVE,null,null));new FinancePreferences(context()).setMonthlyBudget(YearMonth.now(),500);}finally{tx.close();goalRepo.close();recurring.close();}
        try(ActivityScenario<DashboardActivity> scenario=ActivityScenario.launch(DashboardActivity.class)){
            onView(withId(R.id.expenseTotal)).check(matches(withText(org.hamcrest.Matchers.containsString("250"))));
            onView(withId(R.id.remainingBudgetText)).perform(scrollTo()).check(matches(withText(org.hamcrest.Matchers.containsString("250"))));
            onView(withId(R.id.dashboardGoalsSummary)).perform(scrollTo()).check(matches(withText(org.hamcrest.Matchers.containsString("Vacation"))));
            onView(withId(R.id.dashboardRecurringSummary)).perform(scrollTo()).check(matches(withText(org.hamcrest.Matchers.containsString("Rent"))));
            SavingsGoalRepository updates=new SavingsGoalRepository(context());try{updates.addMovement(goal,300,"CONTRIBUTION",LocalDate.now().toString(),null);}finally{updates.close();}
            try(RecurringRepository update=new RecurringRepository(context())){update.create(new RecurringSchedule(0,"Utilities",100,"EXPENSE","Bills","MONTHLY",1,LocalDate.now().toString(),null,LocalDate.now().toString(),RecurringSchedule.ACTIVE,null,null));}
            scenario.recreate();
            onView(withId(R.id.dashboardGoalsSummary)).perform(scrollTo()).check(matches(withText(org.hamcrest.Matchers.containsString("50%"))));
            onView(withId(R.id.dashboardRecurringSummary)).perform(scrollTo()).check(matches(withText(org.hamcrest.Matchers.containsString("Utilities"))));
        }
    }
}
