package com.example.pocketflow.business;
import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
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
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class DashboardReadServiceTest {
    private Context context;
    @Before public void clear(){context=InstrumentationRegistry.getInstrumentation().getTargetContext();context.deleteDatabase("pocketflow.db");context.getSharedPreferences(FinancePreferences.PREFS_NAME,Context.MODE_PRIVATE).edit().clear().commit();}
    @Test public void combinesTransactionBudgetGoalAndRecurringLocalData(){
        TransactionRepository tx=new TransactionRepository(context);SavingsGoalRepository goalRepo=new SavingsGoalRepository(context);RecurringRepository recurringRepo=new RecurringRepository(context);
        tx.insert(new Transaction(-1,"Market",250,"EXPENSE","Food",LocalDate.now().toString()));
        long goalId=goalRepo.create(new SavingsGoal(0,"Trip",1000,null,SavingsGoal.ACTIVE,null,null));goalRepo.addMovement(goalId,200,"CONTRIBUTION",LocalDate.now().toString(),null);
        recurringRepo.create(new RecurringSchedule(0,"Rent",800,"EXPENSE","Bills","MONTHLY",1,LocalDate.now().toString(),null,LocalDate.now().toString(),RecurringSchedule.ACTIVE,null,null));
        new FinancePreferences(context).setMonthlyBudget(YearMonth.now(),500);
        tx.close();goalRepo.close();recurringRepo.close();
        try(DashboardReadService reads=new DashboardReadService(context)){
            DashboardReadService.Snapshot snapshot=reads.read(YearMonth.now());
            assertEquals(250,snapshot.getFinance().getExpenseTotal());assertEquals(250,snapshot.getBudget().getSpent());
            assertEquals(1,snapshot.getGoals().size());assertEquals(200,snapshot.getGoals().get(0).getProgress().getSaved());
            assertEquals(1,snapshot.getRecurring().size());assertTrue(snapshot.getAnalytics().hasTransactions());
        }
    }
}
