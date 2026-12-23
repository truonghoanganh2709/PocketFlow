package com.example.pocketflow.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.LayoutInflater;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.pocketflow.R;
import com.example.pocketflow.business.DashboardReadService;
import com.example.pocketflow.business.BudgetService;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {
    public static final String EXTRA_CURRENT_MONTH = "current_month";

    private DashboardReadService dashboardReads;
    private FinancePreferences preferences;
    private LinearLayout transactionList;
    private LinearLayout categoryList;
    private TextView monthLabel;
    private TextView transactionEmpty;
    private TextView categoryEmpty;
    private TextView largestExpense;
    private TextView incomeTotal;
    private TextView expenseTotal;
    private TextView balanceTotal;
    private TextView budgetAmountText;
    private TextView remainingBudgetText;
    private TextView budgetStatusText;
    private EditText budgetInput;
    private TextView budgetErrorText;
    private TextView goalsSummary;
    private TextView recurringSummary;
    private ActivityResultLauncher<Intent> transactionEditor;
    private ActivityResultLauncher<Intent> historyLauncher;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_dashboard);
        dashboardReads = new DashboardReadService(this);
        preferences = new FinancePreferences(this);
        monthLabel = findViewById(R.id.monthLabel);
        transactionList = findViewById(R.id.transactionList);
        transactionEmpty = findViewById(R.id.emptyText);
        categoryList = findViewById(R.id.categoryBreakdownList);
        categoryEmpty = findViewById(R.id.categoryEmptyText);
        largestExpense = findViewById(R.id.largestExpenseText);
        incomeTotal = findViewById(R.id.incomeTotal);
        expenseTotal = findViewById(R.id.expenseTotal);
        balanceTotal = findViewById(R.id.balanceTotal);
        budgetAmountText = findViewById(R.id.budgetAmountText);
        remainingBudgetText = findViewById(R.id.remainingBudgetText);
        budgetStatusText = findViewById(R.id.budgetStatusText);
        budgetInput = findViewById(R.id.budgetInput);
        budgetErrorText = findViewById(R.id.budgetErrorText);
        goalsSummary = findViewById(R.id.dashboardGoalsSummary);
        recurringSummary = findViewById(R.id.dashboardRecurringSummary);

        transactionEditor = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) renderDashboard();
        });
        historyLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) renderDashboard();
        });
        findViewById(R.id.addButton).setOnClickListener(v -> openTransactionEditor(-1));
        findViewById(R.id.historyButton).setOnClickListener(v ->
                historyLauncher.launch(new Intent(this, TransactionHistoryActivity.class)));
        findViewById(R.id.saveBudgetButton).setOnClickListener(v -> saveCurrentMonthBudget());
        findViewById(R.id.analyticsButton).setOnClickListener(v -> startActivity(new Intent(this, AnalyticsActivity.class)));
        findViewById(R.id.budgetButton).setOnClickListener(v -> startActivity(new Intent(this, BudgetActivity.class)));
        findViewById(R.id.goalsButton).setOnClickListener(v -> startActivity(new Intent(this, SavingsGoalsActivity.class)));
        findViewById(R.id.recurringButton).setOnClickListener(v -> startActivity(new Intent(this, RecurringTransactionsActivity.class)));
    }

    @Override protected void onResume() {
        super.onResume();
        renderDashboard();
    }

    private YearMonth resolveCurrentMonth() {
        Intent intent = getIntent();
        if (intent != null) {
            String extra = intent.getStringExtra(EXTRA_CURRENT_MONTH);
            if (FinancePreferences.isValidMonthKey(extra)) {
                return YearMonth.parse(extra);
            }
        }
        return YearMonth.now();
    }

    private void renderDashboard() {
        YearMonth currentMonth = resolveCurrentMonth();
        monthLabel.setText(getString(R.string.month_label_format,
                currentMonth.getMonthValue(), currentMonth.getYear()));
        NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        money.setMaximumFractionDigits(0);
        try {
            DashboardReadService.Snapshot snapshot = dashboardReads.read(currentMonth);
            ArrayList<Transaction> allTransactions = snapshot.getTransactions();
            FinanceCalculator.MonthlySummary summary = snapshot.getFinance();

            incomeTotal.setText(money.format(summary.getIncomeTotal()));
            expenseTotal.setText(money.format(summary.getExpenseTotal()));
            balanceTotal.setText(money.format(summary.getBalance()));
            renderBudget(currentMonth, summary.getExpenseTotal(), money, snapshot.getBudget());
            renderGoals(snapshot);
            renderRecurring(snapshot);
            renderLargestExpense(summary.getLargestExpense(), money);
            renderCategories(summary.getExpenseTotalsByCategory(), money);
            renderRecentTransactions(FinanceCalculator.newestFirst(allTransactions), money);
        } catch (RuntimeException exception) {
            renderBudgetStorageState(currentMonth, money);
            transactionList.removeAllViews();
            transactionList.setVisibility(View.GONE);
            transactionEmpty.setText(R.string.storage_error);
            transactionEmpty.setVisibility(View.VISIBLE);
            categoryList.removeAllViews();
            categoryList.setVisibility(View.GONE);
            categoryEmpty.setText(R.string.storage_error);
            categoryEmpty.setVisibility(View.VISIBLE);
            largestExpense.setText(R.string.storage_error);
            goalsSummary.setText(R.string.storage_error);
            recurringSummary.setText(R.string.storage_error);
        }
    }

    private void renderBudget(YearMonth currentMonth, long currentMonthExpense, NumberFormat money,
            BudgetService.Status status) {
        Long budget = preferences.getMonthlyBudget(currentMonth);
        if (budget == null) {
            budgetAmountText.setText(R.string.budget_unset);
            budgetAmountText.setTextColor(getColor(R.color.muted));
            remainingBudgetText.setText(R.string.budget_remaining_unset);
            remainingBudgetText.setTextColor(getColor(R.color.muted));
            budgetStatusText.setVisibility(View.GONE);
            return;
        }
        budgetAmountText.setText(money.format(budget));
        budgetAmountText.setTextColor(getColor(R.color.navy));
        long remaining = FinanceCalculator.calculateRemainingBudget(budget, currentMonthExpense);
        remainingBudgetText.setText(money.format(remaining));
        if (remaining < 0) {
            remainingBudgetText.setTextColor(getColor(R.color.danger));
            budgetStatusText.setVisibility(View.VISIBLE);
        } else {
            remainingBudgetText.setTextColor(getColor(R.color.emerald));
            budgetStatusText.setVisibility(View.GONE);
        }
        if (status.getAlert() == BudgetService.Alert.WARNING) {
            budgetStatusText.setText(getString(R.string.budget_warning_dashboard, status.getThreshold()));
            budgetStatusText.setTextColor(getColor(R.color.amber));
            budgetStatusText.setVisibility(View.VISIBLE);
        } else if (status.getAlert() == BudgetService.Alert.EXCEEDED) {
            budgetStatusText.setTextColor(getColor(R.color.danger));
        }
    }

    private void renderGoals(DashboardReadService.Snapshot snapshot) {
        if (snapshot.getGoals().isEmpty()) { goalsSummary.setText(R.string.dashboard_no_goals); return; }
        StringBuilder text = new StringBuilder();
        int count = Math.min(3, snapshot.getGoals().size());
        for (int i = 0; i < count; i++) {
            DashboardReadService.GoalSummary item = snapshot.getGoals().get(i);
            text.append(item.getGoal().getName()).append(" · ")
                    .append(String.format(Locale.getDefault(), "%.0f%%", item.getProgress().getPercent()));
            if (i + 1 < count) text.append('\n');
        }
        goalsSummary.setText(text.toString());
    }

    private void renderRecurring(DashboardReadService.Snapshot snapshot) {
        if (snapshot.getRecurring().isEmpty()) { recurringSummary.setText(R.string.dashboard_no_recurring); return; }
        StringBuilder text = new StringBuilder();
        int count = Math.min(3, snapshot.getRecurring().size());
        for (int i = 0; i < count; i++) {
            com.example.pocketflow.model.RecurringSchedule schedule = snapshot.getRecurring().get(i);
            text.append(schedule.getDescription()).append(" · ").append(schedule.getNextDueDate());
            if (i + 1 < count) text.append('\n');
        }
        recurringSummary.setText(text.toString());
    }

    private void renderBudgetStorageState(YearMonth currentMonth, NumberFormat money) {
        Long budget = preferences.getMonthlyBudget(currentMonth);
        if (budget == null) {
            budgetAmountText.setText(R.string.budget_unset);
            budgetAmountText.setTextColor(getColor(R.color.muted));
        } else {
            budgetAmountText.setText(money.format(budget));
            budgetAmountText.setTextColor(getColor(R.color.navy));
        }
        remainingBudgetText.setText(R.string.storage_error);
        remainingBudgetText.setTextColor(getColor(R.color.danger));
        budgetStatusText.setVisibility(View.GONE);
    }

    private void saveCurrentMonthBudget() {
        String raw = budgetInput.getText().toString().trim();
        if (raw.isEmpty()) {
            showBudgetError(R.string.budget_error_empty);
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            showBudgetError(R.string.budget_error_invalid);
            return;
        }
        if (amount < 0) {
            showBudgetError(R.string.budget_error_negative);
            return;
        }
        if (!preferences.setMonthlyBudget(resolveCurrentMonth(), amount)) {
            showBudgetError(R.string.storage_error);
            Toast.makeText(this, R.string.storage_error, Toast.LENGTH_LONG).show();
            return;
        }
        budgetErrorText.setVisibility(View.GONE);
        budgetInput.setText("");
        Toast.makeText(this, R.string.budget_saved, Toast.LENGTH_SHORT).show();
        renderDashboard();
    }

    private void showBudgetError(int messageResId) {
        budgetErrorText.setText(messageResId);
        budgetErrorText.setVisibility(View.VISIBLE);
    }

    private void renderLargestExpense(Transaction transaction, NumberFormat money) {
        if (transaction == null) {
            largestExpense.setText(R.string.no_expenses_this_month);
            return;
        }
        largestExpense.setText(getString(R.string.largest_expense_value,
                transaction.getDescription(), money.format(transaction.getAmount())));
    }

    private void renderCategories(Map<String, Long> totals, NumberFormat money) {
        categoryList.removeAllViews();
        boolean hasCategories = !totals.isEmpty();
        categoryEmpty.setVisibility(hasCategories ? View.GONE : View.VISIBLE);
        categoryList.setVisibility(hasCategories ? View.VISIBLE : View.GONE);
        for (Map.Entry<String, Long> entry : totals.entrySet()) {
            TextView row = new TextView(this);
            row.setText(getString(R.string.category_total_value,
                    localizedCategory(entry.getKey()), money.format(entry.getValue())));
            row.setTextColor(getColor(R.color.navy));
            row.setTextSize(15);
            int rowPadding = getResources().getDimensionPixelSize(R.dimen.dashboard_row_padding);
            row.setPadding(rowPadding, rowPadding, rowPadding, rowPadding);
            row.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_transaction_card));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.bottomMargin = getResources().getDimensionPixelSize(R.dimen.dashboard_row_gap);
            categoryList.addView(row, params);
        }
    }

    private void renderRecentTransactions(ArrayList<Transaction> transactions, NumberFormat money) {
        transactionList.removeAllViews();
        boolean hasTransactions = !transactions.isEmpty();
        transactionEmpty.setVisibility(hasTransactions ? View.GONE : View.VISIBLE);
        transactionList.setVisibility(hasTransactions ? View.VISIBLE : View.GONE);
        int count = Math.min(5, transactions.size());
        for (int i = 0; i < count; i++) {
            Transaction transaction = transactions.get(i);
            View card = LayoutInflater.from(this).inflate(R.layout.item_transaction, transactionList, false);
            boolean isIncome = "INCOME".equals(transaction.getType());
            TextView description = card.findViewById(R.id.transactionDescription);
            TextView typeCategory = card.findViewById(R.id.transactionTypeCategory);
            TextView date = card.findViewById(R.id.transactionDate);
            TextView amount = card.findViewById(R.id.transactionAmount);
            description.setText(transaction.getDescription());
            typeCategory.setText(getString(R.string.transaction_type_category,
                    getString(isIncome ? R.string.income : R.string.expense), localizedCategory(transaction.getCategory())));
            date.setText(transaction.getDate());
            amount.setText((isIncome ? "+ " : "− ") + money.format(transaction.getAmount()));
            amount.setTextColor(getColor(isIncome ? R.color.emerald : R.color.navy));
            card.setOnClickListener(v -> openTransactionEditor(transaction.getId()));
            transactionList.addView(card);
        }
    }

    private String localizedCategory(String category) {
        String[] values;
        String[] keys;
        if ("Salary".equals(category) || "Bonus".equals(category)
                || "Investment".equals(category) || "Other income".equals(category)) {
            keys = new String[]{"Salary", "Bonus", "Investment", "Other income"};
            values = getResources().getStringArray(R.array.income_categories);
        } else {
            keys = new String[]{"Food", "Transportation", "Shopping", "Entertainment", "Bills", "Healthcare", "Education", "Other expenses"};
            values = getResources().getStringArray(R.array.expense_categories);
        }
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(category)) return values[i];
        }
        return getString(R.string.category_other);
    }

    private void openTransactionEditor(long transactionId) {
        Intent intent = new Intent(this, AddEditTransactionActivity.class);
        if (transactionId >= 0) intent.putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, transactionId);
        transactionEditor.launch(intent);
    }

    @Override protected void onDestroy() {
        dashboardReads.close();
        super.onDestroy();
    }
}
