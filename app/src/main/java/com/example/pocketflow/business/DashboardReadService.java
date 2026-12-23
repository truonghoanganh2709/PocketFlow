package com.example.pocketflow.business;

import android.content.Context;
import com.example.pocketflow.model.AnalyticsFilter;
import com.example.pocketflow.model.AnalyticsResult;
import com.example.pocketflow.model.RecurringSchedule;
import com.example.pocketflow.model.SavingsGoal;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.repository.RecurringRepository;
import com.example.pocketflow.repository.SavingsGoalRepository;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;

/** Reads and combines one consistent set of local dashboard feature data. */
public final class DashboardReadService implements AutoCloseable {
    public static final class GoalSummary {
        private final SavingsGoal goal; private final SavingsGoalService.Progress progress;
        private GoalSummary(SavingsGoal goal,SavingsGoalService.Progress progress){this.goal=goal;this.progress=progress;}
        public SavingsGoal getGoal(){return goal;} public SavingsGoalService.Progress getProgress(){return progress;}
    }
    public static final class Snapshot {
        private final FinanceCalculator.MonthlySummary finance; private final AnalyticsResult analytics;
        private final BudgetService.Status budget; private final ArrayList<GoalSummary> goals;
        private final ArrayList<RecurringSchedule> recurring; private final ArrayList<Transaction> transactions;
        private Snapshot(FinanceCalculator.MonthlySummary f,AnalyticsResult a,BudgetService.Status b,ArrayList<GoalSummary> g,ArrayList<RecurringSchedule> r,ArrayList<Transaction> t){finance=f;analytics=a;budget=b;goals=g;recurring=r;transactions=t;}
        public FinanceCalculator.MonthlySummary getFinance(){return finance;} public AnalyticsResult getAnalytics(){return analytics;}
        public BudgetService.Status getBudget(){return budget;} public ArrayList<GoalSummary> getGoals(){return new ArrayList<>(goals);}
        public ArrayList<RecurringSchedule> getRecurring(){return new ArrayList<>(recurring);} public ArrayList<Transaction> getTransactions(){return new ArrayList<>(transactions);}
    }
    private final TransactionRepository transactions; private final SavingsGoalRepository goals;
    private final RecurringRepository recurring; private final FinancePreferences preferences;
    public DashboardReadService(Context context){transactions=new TransactionRepository(context);goals=new SavingsGoalRepository(context);recurring=new RecurringRepository(context);preferences=new FinancePreferences(context);}
    public Snapshot read(YearMonth month){
        if(month==null)throw new IllegalArgumentException("Month is required");
        ArrayList<Transaction> all=transactions.getAll();
        FinanceCalculator.MonthlySummary finance=FinanceCalculator.summarize(all,month);
        AnalyticsResult analytics=new AnalyticsService(transactions).calculate(new AnalyticsFilter(month.atDay(1),LocalDate.now().isBefore(month.atEndOfMonth())?LocalDate.now():month.atEndOfMonth(),AnalyticsFilter.TYPE_ALL,AnalyticsFilter.DAILY));
        BudgetService.Status budget=new BudgetService(preferences).total(month,all);
        SavingsGoalService goalService=new SavingsGoalService(goals);ArrayList<GoalSummary> goalSummaries=new ArrayList<>();
        for(SavingsGoal goal:goals.getAll())goalSummaries.add(new GoalSummary(goal,goalService.progress(goal.getId())));
        ArrayList<RecurringSchedule> schedules=new ArrayList<>();for(RecurringSchedule s:recurring.getAll())if(RecurringSchedule.ACTIVE.equals(s.getStatus()))schedules.add(s);
        return new Snapshot(finance,analytics,budget,goalSummaries,schedules,all);
    }
    @Override public void close(){transactions.close();goals.close();recurring.close();}
}
